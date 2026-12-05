package by.aprelteam.fossgram.plugins;

/** What kind of plugin a package provides. */
public enum PluginType {
    /** Java/Dex plugin implementing {@link Plugin}. */
    JAVA,
    /** Python plugin package (recorded; needs a Python runtime to execute). */
    PYTHON,
    /** Elyx/EAF plugin package. */
    ELYX,
    /** Unknown / manifest only. */
    UNKNOWN
}
