package by.aprelteam.fossgram.plugins;

import android.content.Context;
import android.content.SharedPreferences;

/** Per-plugin persistent key/value settings. */
public final class PluginSettings {

    private final SharedPreferences prefs;

    public PluginSettings(Context context, String pluginId) {
        String safe = pluginId == null ? "unknown" : pluginId.replaceAll("[^A-Za-z0-9_.-]", "_");
        this.prefs = context.getSharedPreferences(PluginConstants.PREFS_NAME + "." + safe, Context.MODE_PRIVATE);
    }

    public boolean getBoolean(String key, boolean def) { return prefs.getBoolean(key, def); }
    public int getInt(String key, int def) { return prefs.getInt(key, def); }
    public long getLong(String key, long def) { return prefs.getLong(key, def); }
    public float getFloat(String key, float def) { return prefs.getFloat(key, def); }
    public String getString(String key, String def) { return prefs.getString(key, def); }

    public void setBoolean(String key, boolean v) { prefs.edit().putBoolean(key, v).apply(); }
    public void setInt(String key, int v) { prefs.edit().putInt(key, v).apply(); }
    public void setLong(String key, long v) { prefs.edit().putLong(key, v).apply(); }
    public void setFloat(String key, float v) { prefs.edit().putFloat(key, v).apply(); }
    public void setString(String key, String v) { prefs.edit().putString(key, v).apply(); }

    public SharedPreferences raw() { return prefs; }
}
