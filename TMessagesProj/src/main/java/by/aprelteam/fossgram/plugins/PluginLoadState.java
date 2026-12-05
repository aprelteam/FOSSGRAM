package by.aprelteam.fossgram.plugins;

/** Runtime state of an installed plugin. */
public enum PluginLoadState {
    /** Installed, not yet loaded. */
    INSTALLED,
    /** Loaded and active. */
    LOADED,
    /** Recognized package, but no runtime available for its type. */
    UNSUPPORTED_RUNTIME,
    /** Failed to load; see {@code lastError}. */
    ERROR,
    /** Disabled by user. */
    DISABLED
}
