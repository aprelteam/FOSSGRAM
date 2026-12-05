package by.aprelteam.fossgram.plugins;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Supported plugin package formats.
 *
 * <p>{@code .meow} ({@link #MEOW}) and {@code .meow.zip} ({@link #MEOW_ZIP})
 * are accepted everywhere any other plugin format is accepted: a renamed
 * {@code .meow} file is treated exactly like the original package.</p>
 */
public enum PluginFormat {
    PLUGIN(PluginConstants.PLUGINS_EXT),
    MEOW(PluginConstants.MEOW_EXT),
    ELYX(PluginConstants.ELYX_EXT),
    EAF(PluginConstants.EAF_EXT),
    ELYX_ZIP(PluginConstants.ELYX_ZIP_EXT),
    EAF_ZIP(PluginConstants.EAF_ZIP_EXT),
    MEOW_ZIP(PluginConstants.MEOW_ZIP_EXT),
    PLUGIN_ZIP(PluginConstants.PLUGIN_ZIP_EXT),
    JAR(PluginConstants.JAR_EXT),
    ZIP(PluginConstants.ZIP_EXT),
    UNKNOWN("");

    public final String extension;

    PluginFormat(String extension) {
        this.extension = extension;
    }

    /** All extensions accepted for plugin packages, longest first. */
    public static List<String> acceptedExtensions() {
        List<String> out = new ArrayList<>();
        for (PluginFormat f : values()) {
            if (f != UNKNOWN && !f.extension.isEmpty()) out.add(f.extension);
        }
        Collections.sort(out, (a, b) -> Integer.compare(b.length(), a.length()));
        return out;
    }

    public static boolean isMeowName(String name) {
        if (name == null) return false;
        String n = name.toLowerCase(Locale.ROOT);
        return n.endsWith(PluginConstants.MEOW_EXT) || n.endsWith(PluginConstants.MEOW_ZIP_EXT);
    }

    public static PluginFormat detect(String name) {
        if (name == null) return UNKNOWN;
        String n = name.toLowerCase(Locale.ROOT);
        // Strip a leading path just in case.
        int slash = Math.max(n.lastIndexOf('/'), n.lastIndexOf('\\'));
        if (slash >= 0) n = n.substring(slash + 1);

        // Longest extensions first so *.elyx.zip beats *.zip, *.meow.zip beats *.meow, etc.
        if (n.endsWith(PluginConstants.ELYX_ZIP_EXT)) return ELYX_ZIP;
        if (n.endsWith(PluginConstants.EAF_ZIP_EXT)) return EAF_ZIP;
        if (n.endsWith(PluginConstants.MEOW_ZIP_EXT)) return MEOW_ZIP;
        if (n.endsWith(PluginConstants.PLUGIN_ZIP_EXT)) return PLUGIN_ZIP;

        // .meow is an alias for every supported plugin format.
        if (PluginConstants.MEOW_ALIAS_ENABLED && n.endsWith(PluginConstants.MEOW_EXT)) return MEOW;

        if (n.endsWith(PluginConstants.PLUGINS_EXT)) return PLUGIN;
        if (n.endsWith(PluginConstants.ELYX_EXT)) return ELYX;
        if (n.endsWith(PluginConstants.EAF_EXT)) return EAF;
        if (n.endsWith(PluginConstants.JAR_EXT)) return JAR;
        if (n.endsWith(PluginConstants.ZIP_EXT)) return ZIP;
        return UNKNOWN;
    }

    /**
     * True if {@code name} looks like a plugin package. {@code .meow} (and
     * {@code .meow.zip}) always count when the alias is enabled.
     */
    public static boolean isPluginFileName(String name) {
        PluginFormat f = detect(name);
        return f != UNKNOWN;
    }

    /** True for any archive-style plugin package (everything except bare JAR-less unknowns). */
    public boolean isPackage() {
        return this != UNKNOWN;
    }

    /** True if this format is the {@code .meow} alias. */
    public boolean isMeowAlias() {
        return this == MEOW || this == MEOW_ZIP;
    }

    /** True for Elyx/EAF style packages. */
    public boolean isElyx() {
        return this == ELYX || this == EAF || this == ELYX_ZIP || this == EAF_ZIP;
    }

    public static List<String> supportedExtensionsList() {
        return Collections.unmodifiableList(acceptedExtensions());
    }
}
