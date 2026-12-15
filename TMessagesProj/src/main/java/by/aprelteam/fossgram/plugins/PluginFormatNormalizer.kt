package by.aprelteam.fossgram.plugins

import java.io.File

/**
 * Compatibility facade over [PluginPackage]. Older code called this object to
 * rewrite `.meow` / `.aptm` names; now every intake path uses the same
 * signature-based normalizer, so aliases and archives cannot lose their runtime.
 */
object PluginFormatNormalizer {

    fun normalizeAlias(source: File, outputDirectory: File): File {
        return PluginPackage.prepare(source, outputDirectory).file
    }

    fun prepare(source: File, outputDirectory: File): PreparedPlugin =
        PluginPackage.prepare(source, outputDirectory)

    fun sniffSuffix(source: File): String = when (PluginPackage.detectKind(source)) {
        PluginPackage.Kind.PYTHON -> PluginsConstants.PLUGINS_EXT
        PluginPackage.Kind.ELYX -> ".elyx"
        PluginPackage.Kind.JAVASCRIPT -> ".js"
        PluginPackage.Kind.JAR -> ".jar"
        PluginPackage.Kind.DEX -> ".dex"
        PluginPackage.Kind.XPOSED -> ".xposed"
        PluginPackage.Kind.UNKNOWN -> PluginsConstants.PLUGINS_EXT
    }

    fun runtimeSuffix(detectedSuffix: String): String = when (detectedSuffix.lowercase()) {
        ".elyx", ".elyx.zip", ".eaf", ".eaf.zip" -> ".elyx"
        ".js.zip" -> ".js"
        ".py.zip", ".plugin.zip" -> PluginsConstants.PLUGINS_EXT
        ".xposed.jar" -> ".jar"
        ".xposed.dex" -> ".dex"
        ".xposed" -> ".xposed"
        else -> if (detectedSuffix.isBlank()) PluginsConstants.PLUGINS_EXT else detectedSuffix
    }
}

/** `.meow` / `.aptm` are accepted aliases for every supported plugin source. */
fun File.isPluginSourceName(): Boolean = PluginFormat.isPluginName(name)
