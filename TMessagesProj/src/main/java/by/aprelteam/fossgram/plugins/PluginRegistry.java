package by.aprelteam.fossgram.plugins;

import android.content.Context;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/** Tracks installed plugins and per-plugin enabled state. */
public final class PluginRegistry {

    public static final class Entry {
        public String id;
        public String name = "";
        public String version = "";
        public String author = "";
        public String description = "";
        public boolean enabled = true;
        public PluginType type = PluginType.UNKNOWN;
        public PluginLoadState state = PluginLoadState.INSTALLED;
        public String lastError = null;
        public File packageFile;
        public Plugin plugin;          // runtime, not persisted
        public PluginContext context;  // runtime, not persisted
    }

    private final Context appContext;
    private final File pluginsDir;
    private final File registryFile;
    private final Map<String, Boolean> enabled = new HashMap<>();
    private final List<Entry> entries = new ArrayList<>();

    public PluginRegistry(Context appContext, File pluginsDir) {
        this.appContext = appContext;
        this.pluginsDir = pluginsDir;
        this.pluginsDir.mkdirs();
        this.registryFile = new File(pluginsDir, PluginConstants.REGISTRY_FILE);
        loadPersisted();
    }

    public synchronized List<Entry> getEntries() {
        return new ArrayList<>(entries);
    }

    public synchronized File getPluginsDir() { return pluginsDir; }

    public synchronized Entry find(String id) {
        for (Entry e : entries) if (e.id != null && e.id.equals(id)) return e;
        return null;
    }

    public synchronized boolean isEnabled(String id) {
        Boolean v = enabled.get(id);
        return v == null || v;
    }

    public synchronized void setEnabled(String id, boolean on) {
        enabled.put(id, on);
        Entry e = find(id);
        if (e != null) e.enabled = on;
        persist();
    }

    public synchronized void put(Entry e) {
        Entry existing = find(e.id);
        if (existing != null) entries.remove(existing);
        entries.add(e);
        Collections.sort(entries, Comparator.comparing((Entry x) -> x.name == null ? "" : x.name.toLowerCase(java.util.Locale.ROOT)));
        persist();
    }

    public synchronized void remove(String id) {
        Entry e = find(id);
        if (e != null) {
            entries.remove(e);
            deleteRecursively(new File(pluginsDir, sanitize(id)));
            deleteRecursively(new File(pluginsDir, sanitize(id) + "-data"));
            File pkg = e.packageFile;
            if (pkg != null && pkg.exists() && pkg.getParentFile() != null
                    && pkg.getParentFile().getAbsolutePath().equals(pluginsDir.getAbsolutePath())) {
                pkg.delete();
            }
            enabled.remove(id);
            persist();
        }
    }

    public synchronized void clear() {
        entries.clear();
        persist();
    }

    private void loadPersisted() {
        enabled.clear();
        if (!registryFile.isFile()) return;
        try {
            String raw = PluginPackage.readFullyFile(registryFile);
            JSONObject root = new JSONObject(raw);
            JSONObject en = root.optJSONObject("enabled");
            if (en != null) {
                Iterator<String> it = en.keys();
                while (it.hasNext()) {
                    String k = it.next();
                    enabled.put(k, en.optBoolean(k, true));
                }
            }
        } catch (Throwable ignored) {
        }
    }

    public synchronized void persist() {
        try {
            JSONObject root = new JSONObject();
            JSONObject en = new JSONObject();
            for (Map.Entry<String, Boolean> kv : enabled.entrySet()) {
                en.put(kv.getKey(), kv.getValue() == null || kv.getValue());
            }
            // include ids of known entries
            for (Entry e : entries) {
                if (!en.has(e.id)) en.put(e.id, e.enabled);
            }
            root.put("enabled", en);
            try (FileOutputStream out = new FileOutputStream(registryFile)) {
                out.write(root.toString(2).getBytes("UTF-8"));
            }
        } catch (Throwable ignored) {
        }
    }

    private static String sanitize(String s) {
        return s == null ? "plugin" : s.replaceAll("[^A-Za-z0-9_.-]", "_");
    }

    private static void deleteRecursively(File f) {
        if (f == null || !f.exists()) return;
        if (f.isDirectory()) {
            File[] kids = f.listFiles();
            if (kids != null) for (File k : kids) deleteRecursively(k);
        }
        f.delete();
    }
}
