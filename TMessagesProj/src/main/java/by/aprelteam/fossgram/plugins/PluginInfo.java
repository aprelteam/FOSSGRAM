package by.aprelteam.fossgram.plugins;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Parsed plugin manifest. */
public final class PluginInfo {

    public String id = "";
    public String name = "";
    public String version = "0.0.0";
    public int versionCode = 0;
    public String author = "";
    public String description = "";
    public String homepage = "";
    public String license = "";
    public String icon = "";
    /** Minimum client SDK API version required. */
    public int minApiVersion = 1;
    /** Fully-qualified Java class implementing {@link Plugin}. */
    public String entry = "";
    /** Python main module, recorded for Python packages. */
    public String pythonMain = "";
    /** Raw type hint from manifest ("java"/"python"/"elyx"/...). */
    public String typeHint = "";
    public List<String> permissions = new ArrayList<>();
    public List<String> dependencies = new ArrayList<>();

    public PluginInfo copy() {
        PluginInfo c = new PluginInfo();
        c.id = id; c.name = name; c.version = version; c.versionCode = versionCode;
        c.author = author; c.description = description; c.homepage = homepage; c.license = license;
        c.icon = icon; c.minApiVersion = minApiVersion; c.entry = entry; c.pythonMain = pythonMain;
        c.typeHint = typeHint;
        c.permissions = new ArrayList<>(permissions);
        c.dependencies = new ArrayList<>(dependencies);
        return c;
    }

    public static PluginInfo fromJson(JSONObject o) {
        PluginInfo info = new PluginInfo();
        if (o == null) return info;
        // Many packages nest real fields under "metainfo" or "manifest".
        JSONObject m = o.optJSONObject("metainfo");
        if (m == null) m = o.optJSONObject("manifest");
        JSONObject src = m != null ? merge(o, m) : o;

        info.id = firstNonEmpty(src, "id", "plugin_id", "package", "name");
        info.name = firstNonEmpty(src, "name", "title", "id", "plugin_id");
        if (info.id.isEmpty()) info.id = info.name;
        if (info.name.isEmpty()) info.name = info.id;
        info.version = firstNonEmpty(src, "version", "version_name", "pluginVersion");
        if (info.version.isEmpty()) info.version = "0.0.0";
        info.versionCode = src.optInt("versionCode", src.optInt("version_code", 0));
        info.author = firstNonEmpty(src, "author", "authors", "creator", "developer");
        info.description = firstNonEmpty(src, "description", "summary", "subtext");
        info.homepage = firstNonEmpty(src, "homepage", "url", "repo", "website");
        info.license = firstNonEmpty(src, "license");
        info.icon = firstNonEmpty(src, "icon", "icon_path");
        info.minApiVersion = src.optInt("minApiVersion", src.optInt("min_api_version", src.optInt("api", 1)));
        info.entry = firstNonEmpty(src, "entry", "mainClass", "main_class", "class", "entrypoint", "entryPoint");
        info.pythonMain = firstNonEmpty(src, "main", "python_main", "script");
        info.typeHint = firstNonEmpty(src, "type", "runtime", "engine", "language");
        info.permissions = readStringList(src.optJSONArray("permissions"));
        info.dependencies = readStringList(src.optJSONArray("dependencies"));
        if (info.dependencies.isEmpty()) info.dependencies = readStringList(src.optJSONArray("requires"));
        return info;
    }

    private static JSONObject merge(JSONObject base, JSONObject extra) {
        JSONObject out = new JSONObject();
        try {
            java.util.Iterator<String> it = base.keys();
            while (it.hasNext()) { String k = it.next(); out.put(k, base.get(k)); }
            it = extra.keys();
            while (it.hasNext()) { String k = it.next(); out.put(k, extra.get(k)); }
        } catch (Exception ignored) {
        }
        return out;
    }

    private static String firstNonEmpty(JSONObject o, String... keys) {
        for (String k : keys) {
            String v = o.optString(k, "");
            if (v != null && !v.trim().isEmpty()) return v.trim();
        }
        return "";
    }

    private static List<String> readStringList(JSONArray a) {
        if (a == null) return Collections.emptyList();
        List<String> out = new ArrayList<>();
        for (int i = 0; i < a.length(); i++) {
            Object v = a.opt(i);
            if (v == null) continue;
            if (v instanceof JSONObject) {
                JSONObject o = (JSONObject) v;
                String s = o.optString("name", o.optString("id", ""));
                if (!s.isEmpty()) out.add(s);
            } else {
                String s = String.valueOf(v).trim();
                if (!s.isEmpty()) out.add(s);
            }
        }
        return out;
    }
}
