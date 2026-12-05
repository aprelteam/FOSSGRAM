package by.aprelteam.fossgram.plugins;

import android.content.Context;
import android.util.Log;

import java.io.File;
import java.util.List;

import dalvik.system.DexClassLoader;

/** Loads Java plugins from packages; classifies non-Java packages. */
public final class PluginLoader {

    private static final String TAG = "FOSSGRAM-Plugin";

    private PluginLoader() {}

    public static final class Loaded {
        public final PluginInfo info;
        public final Plugin plugin;        // null for non-Java
        public final PluginType type;
        public final PluginLoadState state;
        public final String lastError;
        public final File packageDir;      // extracted
        public final File originalPackage; // original package file
        public final PluginContext context;

        Loaded(PluginInfo info, Plugin plugin, PluginType type, PluginLoadState state,
               String lastError, File packageDir, File originalPackage, PluginContext context) {
            this.info = info; this.plugin = plugin; this.type = type; this.state = state;
            this.lastError = lastError; this.packageDir = packageDir;
            this.originalPackage = originalPackage; this.context = context;
        }
    }

    public static Loaded load(Context appContext, File pkgFile, File workRoot) {
        PluginInfo info = new PluginInfo();
        try {
            PluginPackage pkg = PluginPackage.open(pkgFile);
            info = pkg.readManifest();

            String id = info.id.isEmpty()
                    ? stripExtension(pkgFile.getName())
                    : info.id;
            if (info.id.isEmpty()) info.id = id;
            if (info.name.isEmpty()) info.name = id;

            File extracted = new File(workRoot, sanitize(id));
            extracted.mkdirs();
            pkg.extractTo(extracted);

            // refresh manifest from extracted copy if root manifest was nested
            if (extracted.isDirectory()) {
                for (String name : PluginConstants.MANIFEST_NAMES) {
                    File mf = new File(extracted, name);
                    if (mf.isFile()) {
                        try {
                            PluginInfo fromDisk = PluginInfo.fromJson(
                                    new org.json.JSONObject(PluginPackage.readFullyFile(mf)));
                            mergeInto(info, fromDisk);
                        } catch (Throwable ignored) {
                        }
                        break;
                    }
                }
            }

            PluginType type = classify(pkg, extracted, info);
            File dataDir = new File(workRoot, sanitize(id) + "-data");
            dataDir.mkdirs();

            // reject packages needing a newer SDK
            if (info.minApiVersion > PluginConstants.API_VERSION) {
                return new Loaded(info, null, type, PluginLoadState.ERROR,
                        "requires plugin API " + info.minApiVersion + " > " + PluginConstants.API_VERSION,
                        extracted, pkgFile, null);
            }

            if (type != PluginType.JAVA) {
                // Recognized package; no executable runtime for Python/Elyx here.
                return new Loaded(info, null, type, PluginLoadState.UNSUPPORTED_RUNTIME,
                        "no runtime for type " + type, extracted, pkgFile, null);
            }

            Plugin plugin = instantiate(appContext, info, extracted);
            if (plugin == null) {
                return new Loaded(info, null, type, PluginLoadState.ERROR,
                        "could not instantiate entry " + info.entry, extracted, pkgFile, null);
            }

            File optimized = new File(extracted, ".odex");
            optimized.mkdirs();
            PluginContext ctx = new PluginContext(appContext, info, extracted, dataDir,
                    plugin.getClass().getClassLoader());
            plugin.onPluginLoad(ctx);
            return new Loaded(info, plugin, type, PluginLoadState.LOADED, null, extracted, pkgFile, ctx);
        } catch (Throwable t) {
            Log.e(TAG, "load failed for " + pkgFile, t);
            return new Loaded(info, null, PluginType.UNKNOWN, PluginLoadState.ERROR,
                    String.valueOf(t), null, pkgFile, null);
        }
    }

    private static PluginType classify(PluginPackage pkg, File extracted, PluginInfo info) {
        List<File> code = PluginPackage.findCodePaths(extracted);
        boolean hasJava = !code.isEmpty() || (info.entry != null && !info.entry.isEmpty());
        if (hasJava) return PluginType.JAVA;

        String hint = info.typeHint == null ? "" : info.typeHint.toLowerCase(java.util.Locale.ROOT);
        if (hint.contains("python") || hint.contains("elyx") || hint.contains("eaf")) return PluginType.PYTHON;
        if (pkg.format != null && pkg.format.isElyx()) return PluginType.ELYX;
        if (PluginPackage.hasPythonEntry(extracted)) return PluginType.PYTHON;
        if (!hint.isEmpty()) return PluginType.PYTHON;
        return PluginType.UNKNOWN;
    }

    private static Plugin instantiate(Context appContext, PluginInfo info, File extracted) throws Exception {
        String entry = info.entry;
        if (entry == null || entry.isEmpty()) {
            // default convention: <id>.Plugin, then `Plugin`
            entry = sanitizePackage(info.id) + ".Plugin";
        }
        List<File> code = PluginPackage.findCodePaths(extracted);
        StringBuilder dexPath = new StringBuilder();
        for (File c : code) {
            if (dexPath.length() > 0) dexPath.append(File.pathSeparator);
            dexPath.append(c.getAbsolutePath());
        }
        // also try app classpath if no dex inside
        ClassLoader parent = Plugin.class.getClassLoader();
        Class<?> clazz;
        if (dexPath.length() > 0) {
            File optimized = new File(extracted, ".odex");
            optimized.mkdirs();
            DexClassLoader cl = new DexClassLoader(dexPath.toString(), optimized.getAbsolutePath(), null, parent);
            clazz = Class.forName(entry, true, cl);
        } else {
            clazz = Class.forName(entry, true, parent);
        }
        if (!Plugin.class.isAssignableFrom(clazz)) throw new IllegalStateException(entry + " is not a Plugin");
        return (Plugin) clazz.getDeclaredConstructor().newInstance();
    }

    private static void mergeInto(PluginInfo dst, PluginInfo src) {
        if (src.id != null && !src.id.isEmpty()) dst.id = src.id;
        if (src.name != null && !src.name.isEmpty()) dst.name = src.name;
        if (src.version != null && !src.version.isEmpty()) dst.version = src.version;
        if (src.author != null && !src.author.isEmpty()) dst.author = src.author;
        if (src.description != null && !src.description.isEmpty()) dst.description = src.description;
        if (src.entry != null && !src.entry.isEmpty()) dst.entry = src.entry;
        if (src.pythonMain != null && !src.pythonMain.isEmpty()) dst.pythonMain = src.pythonMain;
        if (src.typeHint != null && !src.typeHint.isEmpty()) dst.typeHint = src.typeHint;
        if (src.minApiVersion > 0) dst.minApiVersion = src.minApiVersion;
    }

    private static String stripExtension(String name) {
        String n = name;
        for (String ext : PluginFormat.acceptedExtensions()) {
            if (n.toLowerCase(java.util.Locale.ROOT).endsWith(ext)) {
                return n.substring(0, n.length() - ext.length());
            }
        }
        int dot = n.lastIndexOf('.');
        return dot > 0 ? n.substring(0, dot) : n;
    }

    private static String sanitize(String s) {
        return s == null ? "plugin" : s.replaceAll("[^A-Za-z0-9_.-]", "_");
    }

    private static String sanitizePackage(String s) {
        String n = sanitize(s).replace('-', '_');
        if (n.isEmpty()) n = "plugin";
        if (Character.isDigit(n.charAt(0))) n = "_" + n;
        return n;
    }
}
