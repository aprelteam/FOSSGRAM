/*
 * FOSSGRAM plugin SDK.
 *
 * Clean-room plugin framework living entirely under {@code by.aprelteam.fossgram.plugins}.
 * No references to any other fork; nothing here depends on Telegram core
 * beyond the Android framework and org.json.
 */
package by.aprelteam.fossgram.plugins;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class PluginConstants {

    private PluginConstants() {
    }

    /** Package every plugin SDK class lives in. */
    public static final String PLUGINS_PACKAGE = "by.aprelteam.fossgram.plugins";

    /** FOSSGRAM app package. */
    public static final String APP_PACKAGE = "by.aprelteam.fossgram";

    /** Retained for compatibility; package is NOT changed between builds. */
    public static final String PLUGINS_APP_SUFFIX = ".plugins";

    /** SDK API version this client speaks. */
    public static final int API_VERSION = 1;

    /** Directory inside app files where plugins are installed. */
    public static final String PLUGINS_DIR = "plugins";

    /** Registry file name inside {@link #PLUGINS_DIR}. */
    public static final String REGISTRY_FILE = "registry.json";

    /* ------------------------------------------------------------------ */
    /* Plugin package formats.                                             */
    /* ------------------------------------------------------------------ */

    /** Classic plugin package extension. */
    public static final String PLUGINS_EXT = ".plugin";

    /**
     * FOSSGRAM alias: a file named {@code *.meow} is accepted everywhere a
     * plugin package is accepted, no matter which of the supported formats
     * the original file used. {@code *.meow.zip} is accepted too.
     */
    public static final String MEOW_EXT = ".meow";

    /** Whether {@code .meow} is accepted as an alias for every plugin format. */
    public static final boolean MEOW_ALIAS_ENABLED = true;

    /** Elyx package extension. */
    public static final String ELYX_EXT = ".elyx";

    /** Elyx-AF package extension. */
    public static final String EAF_EXT = ".eaf";

    /** Elyx zip variants. */
    public static final String ELYX_ZIP_EXT = ".elyx.zip";
    public static final String EAF_ZIP_EXT = ".eaf.zip";
    public static final String MEOW_ZIP_EXT = ".meow.zip";
    public static final String PLUGIN_ZIP_EXT = ".plugin.zip";

    /** Plain Java packaging. */
    public static final String JAR_EXT = ".jar";
    public static final String ZIP_EXT = ".zip";

    /** Manifest file names searched inside a plugin package, in priority order. */
    public static final List<String> MANIFEST_NAMES = Collections.unmodifiableList(Arrays.asList(
            "plugin.json",
            "plugin.toml",
            "manifest.json",
            "elyx.toml",
            "elyx.json",
            "eaf.toml",
            "eaf.json",
            "metainfo.json"
    ));

    /** Java entry class discovery inside a package. */
    public static final List<String> DEX_NAMES = Collections.unmodifiableList(Arrays.asList(
            "classes.dex",
            "classes.jar",
            "plugin.jar",
            "plugin.dex"
    ));

    /** Main Python module names recorded from Python packages (not executed). */
    public static final List<String> PYTHON_ENTRY_NAMES = Collections.unmodifiableList(Arrays.asList(
            "main.py",
            "plugin.py",
            "__init__.py"
    ));

    /* ------------------------------------------------------------------ */
    /* Lifecycle hook names (stable strings, no vendor prefix).            */
    /* ------------------------------------------------------------------ */

    public static final String SEND_MESSAGE_HOOK = "send_message_hook";
    public static final String APP_START = "app_start";
    public static final String APP_STOP = "app_stop";
    public static final String APP_PAUSE = "app_pause";
    public static final String APP_RESUME = "app_resume";
    public static final String ON_APP_EVENT = "on_app_event";
    public static final String ON_PLUGIN_LOAD = "on_plugin_load";
    public static final String ON_PLUGIN_UNLOAD = "on_plugin_unload";
    public static final String CREATE_SETTINGS = "create_settings";

    public static final String STRATEGY = "strategy";
    public static final String PARAMS = "params";
    public static final String UPDATE = "update";

    /* Send-message strategies. */
    public static final String STRATEGY_DEFAULT = "DEFAULT";
    public static final String STRATEGY_MODIFY = "MODIFY";
    public static final String STRATEGY_MODIFY_FINAL = "MODIFY_FINAL";
    public static final String STRATEGY_CANCEL = "CANCEL";

    /* ------------------------------------------------------------------ */
    /* Master preferences.                                                 */
    /* ------------------------------------------------------------------ */

    public static final String PREFS_NAME = "by.aprelteam.fossgram.plugins";
    public static final String PREF_PLUGINS_ENABLED = "plugins_enabled";
    public static final boolean PLUGINS_ENABLED_DEFAULT = true;

    /** BuildConfig field name read reflectively on the app BuildConfig. */
    public static final String BUILD_CONFIG_FLAG = "PLUGINS_ENABLED";

    /** Application BuildConfig class (not visible to the library at compile time). */
    public static final String APP_BUILD_CONFIG_CLASS = "org.telegram.messenger.regular.BuildConfig";
}
