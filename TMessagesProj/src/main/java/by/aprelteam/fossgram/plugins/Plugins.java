package by.aprelteam.fossgram.plugins;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Static facade for the FOSSGRAM plugin system.
 *
 * <p>Everything lives under {@code by.aprelteam.fossgram.plugins}; no other fork or
 * vendor namespace is used. Core app touch-points are intentionally tiny so
 * pulling in a new Telegram release only needs re-applying a couple of
 * one-line hooks.</p>
 */
public final class Plugins {

    private static final String TAG = "FOSSGRAM-Plugin";

    private Plugins() {}

    private static volatile Context appContext;
    private static volatile PluginRegistry registry;
    private static volatile boolean initialized;
    private static volatile boolean appStarted;

    /** name -> hooks */
    private static final Map<String, List<RegisteredHook>> hooks = new ConcurrentHashMap<>();

    private static final class RegisteredHook {
        final PluginHook hook;
        final String ownerId;
        RegisteredHook(PluginHook hook, String ownerId) { this.hook = hook; this.ownerId = ownerId; }
        PluginContext ownerContext() { return Plugins.ownerContext(ownerId); }
    }

    /* ------------------------------------------------------------------ */
    /* Compile-time + runtime availability                                 */
    /* ------------------------------------------------------------------ */

    /**
     * True if this APK was built with plugin support (plugin flavor).
     *
     * <p>Does NOT rely on a R8-kept {@code BuildConfig} field: the plugin
     * flavor uses {@code applicationIdSuffix=".plugins"}, so a package-name
     * check is stable. Falls back to reflectively reading
     * {@code PLUGINS_ENABLED} if a kept field happens to exist.</p>
     */
    /** Set by the app module (compile-time reference keeps BuildConfig.PLUGINS_ENABLED from R8 stripping). */
    private static volatile boolean compiledInFlag;

    /** App module calls this with BuildConfig.PLUGINS_ENABLED before app start. */
    public static void setPluginSupportCompiledIn(boolean compiledIn) {
        compiledInFlag = compiledIn;
    }

    public static boolean isCompiledIn() {
        // No package-name check: both builds share applicationId; difference is PLUGINS_ENABLED only.
        if (compiledInFlag) return true;
        // Fallback reflective read (field also kept via proguard).
        try {
            Class<?> bc = Class.forName(PluginConstants.APP_BUILD_CONFIG_CLASS);
            return bc.getField(PluginConstants.BUILD_CONFIG_FLAG).getBoolean(null);
        } catch (Throwable t) {
            return false;
        }
    }

    /** Plugin support compiled in AND not disabled. */
    public static boolean isAvailable() {
        return isCompiledIn();
    }

    /** User toggle («Плагины» / Plugins). */
    public static boolean isEnabled() {
        if (appContext == null) return PluginConstants.PLUGINS_ENABLED_DEFAULT;
        return prefs().getBoolean(PluginConstants.PREF_PLUGINS_ENABLED, PluginConstants.PLUGINS_ENABLED_DEFAULT);
    }

    public static void setEnabled(boolean enabled) {
        if (appContext == null) return;
        prefs().edit().putBoolean(PluginConstants.PREF_PLUGINS_ENABLED, enabled).apply();
        if (enabled) reload(); else unloadAll();
    }

    /** Plugin support compiled in + enabled by user. */
    public static boolean isActive() {
        return isCompiledIn() && isEnabled();
    }

    /* ------------------------------------------------------------------ */
    /* Lifecycle                                                           */
    /* ------------------------------------------------------------------ */

    /** Called once from the app; safe to call multiple times. */
    public static synchronized void init(Context context) {
        if (context == null) return;
        appContext = context.getApplicationContext();
        if (!isCompiledIn()) { initialized = true; return; }
        if (registry == null) registry = new PluginRegistry(appContext, pluginsDir(appContext));
        initialized = true;
        if (isEnabled()) reload();
    }

    public static boolean isInitialized() { return initialized; }

    public static Context getAppContext() { return appContext; }

    public static synchronized void shutdown() {
        unloadAll();
        appStarted = false;
        initialized = false;
    }

    public static void fireAppStart() {
        appStarted = true;
        if (!isActive()) return;
        forEachPlugin((p, ctx) -> safe(() -> p.onAppStart(ctx)));
        dispatch(PluginConstants.APP_START, new Object[0]);
    }

    public static void fireAppStop() {
        if (!isActive()) { appStarted = false; return; }
        forEachPlugin((p, ctx) -> safe(() -> p.onAppStop(ctx)));
        dispatch(PluginConstants.APP_STOP, new Object[0]);
        appStarted = false;
    }

    public static void fireAppPause() {
        if (!isActive()) return;
        forEachPlugin((p, ctx) -> safe(() -> p.onAppPause(ctx)));
        dispatch(PluginConstants.APP_PAUSE, new Object[0]);
    }

    public static void fireAppResume() {
        if (!isActive()) return;
        forEachPlugin((p, ctx) -> safe(() -> p.onAppResume(ctx)));
        dispatch(PluginConstants.APP_RESUME, new Object[0]);
    }

    public static void fireAppEvent(String event, Object... args) {
        if (!isActive()) return;
        Object[] safeArgs = args == null ? new Object[0] : args;
        forEachPlugin((p, ctx) -> safe(() -> p.onAppEvent(ctx, event, safeArgs)));
        Object[] hookArgs = new Object[safeArgs.length + 1];
        hookArgs[0] = event;
        System.arraycopy(safeArgs, 0, hookArgs, 1, safeArgs.length);
        dispatch(PluginConstants.ON_APP_EVENT, hookArgs);
    }

    public static boolean isAppStarted() { return appStarted; }

    /* ------------------------------------------------------------------ */
    /* Hooks                                                               */
    /* ------------------------------------------------------------------ */

    public static void registerHook(PluginHook hook, String ownerId) {
        if (hook == null || hook.name() == null) return;
        hooks.computeIfAbsent(hook.name(), k -> new CopyOnWriteArrayList<>()).add(new RegisteredHook(hook, ownerId));
    }

    public static void unregisterOwner(String ownerId) {
        for (List<RegisteredHook> list : hooks.values()) {
            list.removeIf(r -> ownerId != null && ownerId.equals(r.ownerId));
        }
    }

    public static List<HookResult> dispatch(String name, Object... args) {
        List<HookResult> results = new ArrayList<>();
        if (!isActive()) return results;
        List<RegisteredHook> list = hooks.get(name);
        if (list == null) return results;
        for (RegisteredHook r : list) {
            try {
                HookResult res = r.hook.onHook(r.ownerContext(), args == null ? new Object[0] : args);
                if (res != null) results.add(res);
                if (res != null && res.isModifyFinal()) break;
            } catch (Throwable t) {
                Log.e(TAG, "hook " + name + " failed", t);
            }
        }
        return results;
    }

    /* ------------------------------------------------------------------ */
    /* Send-message hook                                                   */
    /* ------------------------------------------------------------------ */

    /**
     * Run send-message hooks. Returns final params, or null if cancelled.
     * Strategies: DEFAULT / CANCEL / MODIFY / MODIFY_FINAL.
     */
    public static SendMessageParams dispatchSendMessage(SendMessageParams params) {
        if (!isActive() || params == null) return params;
        SendMessageParams current = params.copy();
        // named hooks
        List<RegisteredHook> list = hooks.get(PluginConstants.SEND_MESSAGE_HOOK);
        // per-plugin onSendMessage
        List<PluginRegistry.Entry> snapshot;
        synchronized (Plugins.class) { snapshot = registry != null ? registry.getEntries() : new ArrayList<>(); }

        for (PluginRegistry.Entry e : snapshot) {
            if (e.plugin == null || !e.enabled) continue;
            try {
                HookResult r = e.plugin.onSendMessage(e.context, current.copy());
                current = applySendMessage(current, r);
                if (r != null && r.isCancel()) return null;
                if (r != null && r.isModifyFinal()) return current;
            } catch (Throwable t) { Log.e(TAG, "onSendMessage failed", t); }
        }
        if (list != null) {
            for (RegisteredHook rh : list) {
                try {
                    HookResult r = rh.hook.onHook(rh.ownerContext(), current.copy());
                    current = applySendMessage(current, r);
                    if (r != null && r.isCancel()) return null;
                    if (r != null && r.isModifyFinal()) return current;
                } catch (Throwable t) { Log.e(TAG, "send_message_hook failed", t); }
            }
        }
        return current;
    }

    private static SendMessageParams applySendMessage(SendMessageParams current, HookResult r) {
        if (r == null || r.getStrategy() == HookResult.Strategy.DEFAULT) return current;
        if (r.getValue() instanceof SendMessageParams) return ((SendMessageParams) r.getValue()).copy();
        if (r.getValue() instanceof CharSequence) { current.message = r.getValue().toString(); }
        return current;
    }

    /* ------------------------------------------------------------------ */
    /* Install / uninstall                                                 */
    /* ------------------------------------------------------------------ */

    public static synchronized PluginRegistry getRegistry() {
        if (registry == null && appContext != null) registry = new PluginRegistry(appContext, pluginsDir(appContext));
        return registry;
    }

    public static File pluginsDir(Context context) {
        File dir = new File(context.getFilesDir(), PluginConstants.PLUGINS_DIR);
        dir.mkdirs();
        return dir;
    }

    /** Install a plugin package file into the plugins directory. Returns entry or null. */
    public static synchronized PluginRegistry.Entry install(Context context, File pkgFile) {
        if (appContext == null) appContext = context.getApplicationContext();
        PluginRegistry reg = getRegistry();
        try {
            PluginPackage pkg = PluginPackage.open(pkgFile);
            PluginInfo probe = pkg.readManifest();
            String id = !probe.id.isEmpty() ? probe.id : stripExtension(pkgFile.getName());
            // copy package into our plugins dir
            File target = new File(reg.getPluginsDir(), pkgFile.getName());
            if (!pkgFile.getAbsolutePath().equals(target.getAbsolutePath()) && !pkgFile.isDirectory()) {
                copyFile(pkgFile, target);
            }
            File installedFile = pkgFile.isDirectory() ? pkgFile : target;
            return reloadOne(reg, installedFile, id);
        } catch (Throwable t) {
            Log.e(TAG, "install failed", t);
            return null;
        }
    }

    /** Install from a content stream (e.g. SAF). */
    public static synchronized PluginRegistry.Entry installFromStream(Context context, InputStream in, String displayName) {
        if (appContext == null) appContext = context.getApplicationContext();
        try {
            PluginRegistry reg = getRegistry();
            String name = displayName == null || displayName.isEmpty() ? "plugin.plugin" : displayName;
            // `.meow` alias: keep name; accept any supported extension
            File tmp = new File(reg.getPluginsDir(), sanitizeFileName(name));
            try (FileOutputStream out = new FileOutputStream(tmp)) {
                copy(in, out);
            }
            return install(context, tmp);
        } catch (Throwable t) {
            Log.e(TAG, "installFromStream failed", t);
            return null;
        }
    }

    public static synchronized void uninstall(String id) {
        PluginRegistry reg = getRegistry();
        if (reg == null) return;
        PluginRegistry.Entry e = reg.find(id);
        if (e != null && e.plugin != null) {
            try { e.plugin.onPluginUnload(e.context); } catch (Throwable t) { Log.e(TAG, "unload", t); }
        }
        unregisterOwner(id);
        reg.remove(id);
    }

    public static synchronized void reload() {
        unloadAll();
        PluginRegistry reg = getRegistry();
        if (reg == null) return;
        reg.clear();
        File dir = reg.getPluginsDir();
        File[] kids = dir.listFiles();
        if (kids == null) return;
        for (File kid : kids) {
            if (kid.isFile() && PluginPackage.isPluginFile(kid)) {
                reloadOne(reg, kid, null);
            }
        }
    }

    private static PluginRegistry.Entry reloadOne(PluginRegistry reg, File pkgFile, String idHint) {
        File workRoot = reg.getPluginsDir();
        PluginLoader.Loaded loaded = PluginLoader.load(appContext, pkgFile, workRoot);
        PluginRegistry.Entry e = new PluginRegistry.Entry();
        e.id = !loaded.info.id.isEmpty() ? loaded.info.id : (idHint != null ? idHint : stripExtension(pkgFile.getName()));
        e.name = loaded.info.name.isEmpty() ? e.id : loaded.info.name;
        e.version = loaded.info.version;
        e.author = loaded.info.author;
        e.description = loaded.info.description;
        e.type = loaded.type;
        e.state = loaded.state;
        e.lastError = loaded.lastError;
        e.packageFile = pkgFile;
        e.plugin = loaded.plugin;
        e.context = loaded.context;
        e.enabled = reg.isEnabled(e.id);
        reg.put(e);
        if (e.state == PluginLoadState.LOADED && e.plugin != null) {
            for (PluginHook h : safeHooks(e.plugin, e.context)) registerHook(h, e.id);
            // also register send_message hook owner context
            registerSendMessageOwner(e);
        }
        return e;
    }

    private static void registerSendMessageOwner(PluginRegistry.Entry e) {
        // per-plugin onSendMessage handled directly in dispatchSendMessage
    }

    private static List<PluginHook> safeHooks(Plugin plugin, PluginContext ctx) {
        try {
            List<PluginHook> h = plugin.getHooks();
            return h == null ? new ArrayList<>() : h;
        } catch (Throwable t) { return new ArrayList<>(); }
    }

    public static synchronized void unloadAll() {
        PluginRegistry reg = registry;
        if (reg != null) {
            for (PluginRegistry.Entry e : reg.getEntries()) {
                if (e.plugin != null) {
                    try { e.plugin.onPluginUnload(e.context); } catch (Throwable t) { Log.e(TAG, "unload", t); }
                }
            }
            reg.clear();
        }
        hooks.clear();
    }

    /* ------------------------------------------------------------------ */
    /* PluginsContext helpers for hook dispatch                            */
    /* ------------------------------------------------------------------ */

    private static PluginContext ownerContext(String ownerId) {
        synchronized (Plugins.class) {
            if (registry == null) return null;
            PluginRegistry.Entry e = registry.find(ownerId);
            return e != null ? e.context : null;
        }
    }

    private interface PluginAction { void run(Plugin p, PluginContext ctx); }
    private static void forEachPlugin(PluginAction action) {
        List<PluginRegistry.Entry> snapshot;
        synchronized (Plugins.class) { snapshot = registry != null ? registry.getEntries() : new ArrayList<>(); }
        for (PluginRegistry.Entry e : snapshot) {
            if (e.plugin == null || !e.enabled || e.state != PluginLoadState.LOADED) continue;
            action.run(e.plugin, e.context);
        }
    }

    private static void safe(Runnable r) { try { r.run(); } catch (Throwable t) { Log.e(TAG, "plugin callback", t); } }

    private static SharedPreferences prefs() {
        return appContext.getSharedPreferences(PluginConstants.PREFS_NAME, Context.MODE_PRIVATE);
    }

    private static String stripExtension(String name) {
        if (name == null) return "plugin";
        for (String ext : PluginFormat.acceptedExtensions()) {
            if (name.toLowerCase(java.util.Locale.ROOT).endsWith(ext)) return name.substring(0, name.length() - ext.length());
        }
        int dot = name.lastIndexOf('.');
        return dot > 0 ? name.substring(0, dot) : name;
    }

    private static String sanitizeFileName(String name) {
        String n = name.replace('\\', '/');
        int slash = n.lastIndexOf('/');
        if (slash >= 0) n = n.substring(slash + 1);
        return n.replaceAll("[^A-Za-z0-9._-]", "_");
    }

    private static void copyFile(File src, File dst) throws IOException {
        try (FileInputStream in = new FileInputStream(src); FileOutputStream out = new FileOutputStream(dst)) { copy(in, out); }
    }

    private static void copy(InputStream in, java.io.OutputStream out) throws IOException {
        byte[] buf = new byte[16 * 1024]; int r;
        while ((r = in.read(buf)) != -1) out.write(buf, 0, r);
    }
}
