package by.aprelteam.fossgram.plugins;

import android.util.Log;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * A plugin package on disk.
 *
 * <p>Supported containers: {@code .plugin}, {@code .meow}, {@code .elyx},
 * {@code .eaf}, {@code .elyx.zip}, {@code .eaf.zip}, {@code .meow.zip},
 * {@code .plugin.zip}, {@code .jar}, {@code .zip}, or an already-unpacked
 * directory. {@code .meow} is an alias for every supported format.</p>
 */
public final class PluginPackage {

    private static final String TAG = "FOSSGRAM-Plugin";

    public final File file;
    public final PluginFormat format;
    public final boolean directory;

    private PluginPackage(File file, PluginFormat format, boolean directory) {
        this.file = file;
        this.format = format;
        this.directory = directory;
    }

    public static boolean isPluginFile(File f) {
        return f != null && PluginFormat.isPluginFileName(f.getName());
    }

    public static PluginPackage open(File file) throws IOException {
        if (file == null || !file.exists()) throw new IOException("not found: " + file);
        if (file.isDirectory()) return new PluginPackage(file, PluginFormat.ZIP, true);
        PluginFormat fmt = PluginFormat.detect(file.getName());
        return new PluginPackage(file, fmt, false);
    }

    /** Read and parse the manifest. Returns empty info if none found. */
    public PluginInfo readManifest() {
        try {
            String raw = readManifestRaw();
            if (raw == null || raw.trim().isEmpty()) return new PluginInfo();
            return PluginInfo.fromJson(parseManifest(raw));
        } catch (Throwable t) {
            Log.w(TAG, "manifest parse failed for " + file + ": " + t);
            return new PluginInfo();
        }
    }

    private String readManifestRaw() throws IOException {
        if (directory) {
            for (String name : PluginConstants.MANIFEST_NAMES) {
                File f = new File(file, name);
                if (f.isFile()) return readFully(new FileInputStream(f));
            }
            return null;
        }
        try (ZipFile zip = new ZipFile(file)) {
            for (String name : PluginConstants.MANIFEST_NAMES) {
                String found = findZipEntry(zip, name);
                if (found != null) {
                    try (InputStream in = zip.getInputStream(zip.getEntry(found))) {
                        return readFully(in);
                    }
                }
            }
        }
        return null;
    }

    /** Manifest may be JSON or a tiny TOML subset. */
    private static JSONObject parseManifest(String raw) {
        String trimmed = raw.trim();
        if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
            try {
                return new JSONObject(trimmed);
            } catch (Throwable ignored) {
            }
        }
        return tomlLite(trimmed);
    }

    /** Minimal TOML reader: `key = value`, strings, numbers, bools, [section]. */
    private static JSONObject tomlLite(String raw) {
        JSONObject root = new JSONObject();
        JSONObject current = root;
        for (String lineRaw : raw.split("\\r?\\n")) {
            String line = lineRaw.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            if (line.startsWith("[") && line.endsWith("]")) {
                String section = line.substring(1, line.length() - 1).trim();
                current = new JSONObject();
                try {
                    root.put(section, current);
                } catch (Throwable ignored) {
                }
                continue;
            }
            int eq = line.indexOf('=');
            if (eq <= 0) continue;
            String key = line.substring(0, eq).trim();
            String value = line.substring(eq + 1).trim();
            // strip inline comment
            int hash = value.indexOf(" #");
            if (hash >= 0) value = value.substring(0, hash).trim();
            try {
                current.put(key, tomlValue(value));
            } catch (Throwable ignored) {
            }
        }
        return root;
    }

    private static Object tomlValue(String v) {
        if (v.startsWith("\"") && v.endsWith("\"") && v.length() >= 2) return v.substring(1, v.length() - 1);
        if (v.startsWith("'") && v.endsWith("'") && v.length() >= 2) return v.substring(1, v.length() - 1);
        if ("true".equalsIgnoreCase(v)) return Boolean.TRUE;
        if ("false".equalsIgnoreCase(v)) return Boolean.FALSE;
        try { return Integer.parseInt(v); } catch (NumberFormatException ignored) { }
        try { return Long.parseLong(v); } catch (NumberFormatException ignored) { }
        try { return Double.parseDouble(v); } catch (NumberFormatException ignored) { }
        return v;
    }

    /** Extract a zip package to {@code dest}; returns dest. No-op for directories. */
    public File extractTo(File dest) throws IOException {
        if (directory) return file;
        dest.mkdirs();
        try (ZipFile zip = new ZipFile(file)) {
            Enumeration<? extends ZipEntry> e = zip.entries();
            while (e.hasMoreElements()) {
                ZipEntry entry = e.nextElement();
                String name = sanitizeEntryName(entry.getName());
                if (name.isEmpty()) continue;
                File out = new File(dest, name);
                if (!isInside(dest, out)) continue; // zip-slip guard
                if (entry.isDirectory()) { out.mkdirs(); continue; }
                File parent = out.getParentFile();
                if (parent != null) parent.mkdirs();
                try (InputStream in = zip.getInputStream(entry); FileOutputStream os = new FileOutputStream(out)) {
                    copy(in, os);
                }
            }
        }
        return dest;
    }

    /** Candidate dex/jar paths inside an extracted package directory. */
    public static List<File> findCodePaths(File extractedDir) {
        List<File> out = new ArrayList<>();
        if (extractedDir == null || !extractedDir.isDirectory()) return out;
        for (String name : PluginConstants.DEX_NAMES) {
            File f = new File(extractedDir, name);
            if (f.isFile()) out.add(f);
        }
        File classesDir = new File(extractedDir, "classes.dex");
        if (classesDir.isFile() && !out.contains(classesDir)) out.add(classesDir);
        // nested `dex/` and `lib/` folders
        addIfExists(out, new File(extractedDir, "dex" + File.separator + "classes.dex"));
        addIfExists(out, new File(extractedDir, "lib" + File.separator + "classes.jar"));
        return out;
    }

    private static void addIfExists(List<File> out, File f) {
        if (f.isFile() && !out.contains(f)) out.add(f);
    }

    /** True if a Python entry exists in the extracted package. */
    public static boolean hasPythonEntry(File extractedDir) {
        if (extractedDir == null || !extractedDir.isDirectory()) return false;
        for (String name : PluginConstants.PYTHON_ENTRY_NAMES) {
            if (new File(extractedDir, name).isFile()) return true;
        }
        return false;
    }

    private static String findZipEntry(ZipFile zip, String wantedName) {
        // exact at root first
        if (zip.getEntry(wantedName) != null) return wantedName;
        Enumeration<? extends ZipEntry> e = zip.entries();
        String lower = wantedName.toLowerCase(Locale.ROOT);
        while (e.hasMoreElements()) {
            ZipEntry entry = e.nextElement();
            String name = entry.getName();
            if (entry.isDirectory()) continue;
            String n = name.toLowerCase(Locale.ROOT);
            if (n.equals(lower)) return name;
            // `<dir>/<wanted>` one level deep
            int slash = n.indexOf('/');
            if (slash >= 0 && n.substring(slash + 1).equals(lower)) return name;
        }
        return null;
    }

    private static String sanitizeEntryName(String name) {
        String n = name.replace('\\', '/');
        while (n.startsWith("/")) n = n.substring(1);
        if (n.contains("..")) n = n.replace("..", "_");
        return n;
    }

    private static boolean isInside(File dir, File child) throws IOException {
        String base = dir.getCanonicalPath();
        String path = child.getCanonicalPath();
        return path.equals(base) || path.startsWith(base + File.separator);
    }

    private static String readFully(InputStream in) throws IOException {
        try (InputStream i = in; ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            copy(i, out);
            return out.toString("UTF-8");
        }
    }

    private static void copy(InputStream in, java.io.OutputStream out) throws IOException {
        byte[] buf = new byte[16 * 1024];
        int r;
        while ((r = in.read(buf)) != -1) out.write(buf, 0, r);
    }

    static String readFullyFile(File f) throws IOException {
        try (FileInputStream in = new FileInputStream(f)) { return readFully(in); }
    }
}
