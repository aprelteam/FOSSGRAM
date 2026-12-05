package by.aprelteam.fossgram.plugins;

import android.content.Context;
import android.util.Log;

import java.io.File;

/** Context handed to a plugin. */
public final class PluginContext {

    private final Context appContext;
    private final PluginInfo info;
    private final File packageDir;
    private final File dataDir;
    private final PluginSettings settings;
    private final ClassLoader classLoader;

    public PluginContext(Context appContext, PluginInfo info, File packageDir, File dataDir, ClassLoader classLoader) {
        this.appContext = appContext;
        this.info = info;
        this.packageDir = packageDir;
        this.dataDir = dataDir;
        this.settings = new PluginSettings(appContext, info.id);
        this.classLoader = classLoader;
    }

    public Context getAppContext() { return appContext; }
    public PluginInfo getInfo() { return info; }
    /** Extracted plugin package directory. */
    public File getPackageDir() { return packageDir; }
    /** Writable per-plugin data directory. */
    public File getDataDir() { return dataDir; }
    public PluginSettings getSettings() { return settings; }
    public ClassLoader getClassLoader() { return classLoader; }

    public int getApiVersion() { return PluginConstants.API_VERSION; }

    public void log(String message) { Log.i("FOSSGRAM-Plugin", "[" + info.id + "] " + message); }
    public void logError(String message, Throwable t) { Log.e("FOSSGRAM-Plugin", "[" + info.id + "] " + message, t); }

    /** Register a named hook on the global plugin registry. */
    public void registerHook(PluginHook hook) { Plugins.registerHook(hook, info.id); }

    /** Fire an app event to all plugins. */
    public void emitAppEvent(String event, Object... args) { Plugins.fireAppEvent(event, args); }
}
