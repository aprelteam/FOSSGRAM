package by.aprelteam.fossgram.plugins;

import java.util.ArrayList;
import java.util.List;

/** Builds plugin settings entries (mirrors classic plugin settings types). */
public final class PluginSettingsBuilder {

    public enum Type { SWITCH, INPUT, SELECTOR, HEADER, DIVIDER, TEXT, EDIT_TEXT }

    public static final class Item {
        public Type type = Type.TEXT;
        public String key = "";
        public String text = "";
        public String subtext = "";
        public String icon = "";
        public String hint = "";
        public Object def;
        public List<String> items = new ArrayList<>();
        public boolean accent;
        public boolean red;
    }

    private final List<Item> items = new ArrayList<>();

    public PluginSettingsBuilder header(String text) {
        Item i = new Item(); i.type = Type.HEADER; i.text = text; items.add(i); return this;
    }
    public PluginSettingsBuilder divider() {
        Item i = new Item(); i.type = Type.DIVIDER; items.add(i); return this;
    }
    public PluginSettingsBuilder text(String text, String subtext) {
        Item i = new Item(); i.type = Type.TEXT; i.text = text; i.subtext = subtext; items.add(i); return this;
    }
    public PluginSettingsBuilder switchItem(String key, String text, String subtext, boolean def) {
        Item i = new Item(); i.type = Type.SWITCH; i.key = key; i.text = text; i.subtext = subtext; i.def = def; items.add(i); return this;
    }
    public PluginSettingsBuilder input(String key, String text, String hint, String def) {
        Item i = new Item(); i.type = Type.INPUT; i.key = key; i.text = text; i.hint = hint; i.def = def; items.add(i); return this;
    }
    public PluginSettingsBuilder selector(String key, String text, List<String> options, int def) {
        Item i = new Item(); i.type = Type.SELECTOR; i.key = key; i.text = text; i.items = new ArrayList<>(options); i.def = def; items.add(i); return this;
    }
    public List<Item> build() { return new ArrayList<>(items); }
}
