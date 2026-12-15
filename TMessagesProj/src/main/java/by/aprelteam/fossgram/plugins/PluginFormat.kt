package by.aprelteam.fossgram.plugins

import java.io.File
import java.util.Locale

/**
 * One format registry for every plugin source supported by FOSSGRAM.
 *
 * `.meow` and `.aptm` are transparent aliases: renaming any supported source
 * does not change its contents or the runtime selected for it. Both may wrap
 * another supported extension (for example `plugin.meow`, `script.aptm`) or a
 * renamed source retained in metadata; [aliasTargetSuffix] resolves an embedded
 * original suffix. Content sniffing and archive normalization are performed by [PluginPackage].
 */
object PluginFormat {
    const val ALIAS_MEOW = ".meow"
    const val ALIAS_APTM = ".aptm"

    val sourceExtensions = listOf(
        ".plugin",
        ".plugin.zip",
        ".elyx",
        ".elyx.zip",
        ".eaf",
        ".eaf.zip",
        ".js",
        ".mjs",
        ".cjs",
        ".js.zip",
        ".py",
        ".py.zip",
        ".jar",
        ".zip",
        ".dex",
        ".xposed",
        ".xposed.jar",
        ".xposed.dex",
        ".inu.js",
    )

    val aliasExtensions = listOf(ALIAS_MEOW, ALIAS_APTM)
    val aliasArchiveExtensions = listOf(
        "$ALIAS_MEOW.zip", "$ALIAS_APTM.zip",
        ".meow.aptm", ".aptm.meow",
    )

    val supportedExtensions: List<String> = sourceExtensions + aliasExtensions + aliasArchiveExtensions
    val supportedMimeTypes = listOf(
        "application/octet-stream",
        "application/zip",
        "application/java-archive",
        "application/vnd.android.dex",
        "text/javascript",
        "application/javascript",
        "text/x-python",
        "text/plain",
    )

    val supportedFormatsText: String = supportedExtensions.joinToString(", ")

    fun lowerName(name: String): String = name.lowercase(Locale.ROOT)

    fun isAlias(name: String): Boolean {
        val lower = lowerName(name)
        return aliasExtensions.any(lower::endsWith) || aliasArchiveExtensions.any(lower::endsWith)
    }

    fun isPluginName(name: String?): Boolean {
        if (name.isNullOrBlank()) return false
        val lower = lowerName(name)
        if (supportedExtensions.any(lower::endsWith)) return true
        // `.meow` / `.aptm` renamed variants keep the original extension in
        // `name.meow`, `name.aptm`, `name.meow.zip`, etc.
        return aliasExtensions.any { alias -> lower.removeSuffix(".zip").endsWith(alias) }
    }

    fun stripAlias(name: String): String {
        var result = name
        // Repeatedly strip packaging wrappers, not the original plugin format.
        val wrappers = listOf(".zip") + aliasExtensions + aliasArchiveExtensions
        var changed = true
        while (changed) {
            changed = false
            for (suffix in wrappers.sortedByDescending { it.length }) {
                if (result.lowercase(Locale.ROOT).endsWith(suffix)) {
                    result = result.dropLast(suffix.length)
                    changed = true
                    break
                }
            }
        }
        return result
    }

    fun sourceName(name: String): String = if (isAlias(name)) stripAlias(name) else name

    fun matchingSupportedSuffix(name: String): String? {
        val lower = lowerName(name)
        return supportedExtensions.sortedByDescending { it.length }.firstOrNull(lower::endsWith)
    }

    /**
     * Detect a renamed source by original suffix embedded before `.meow` /
     * `.aptm`, e.g. `plugin.meow`, `script.aptm`, `archive.meow.zip`. If no
     * original suffix is present, [defaultSuffix] is used by the caller after
     * content sniffing.
     */
    fun aliasTargetSuffix(name: String, defaultSuffix: String): String {
        val strippedZip = name.dropLast(if (name.lowercase(Locale.ROOT).endsWith(".zip")) 4 else 0)
        val withoutAlias = aliasExtensions.fold(strippedZip) { acc, alias ->
            if (acc.lowercase(Locale.ROOT).endsWith(alias)) acc.dropLast(alias.length) else acc
        }
        val embedded = sourceExtensions.sortedByDescending { it.length }
            .firstOrNull { withoutAlias.lowercase(Locale.ROOT).endsWith(it) }
        return embedded ?: defaultSuffix
    }

    fun copyToRuntimeName(source: File, runtimeDirectory: File, runtimeName: String, suffix: String): File {
        val target = File(runtimeDirectory, runtimeName + suffix)
        target.parentFile?.mkdirs()
        source.inputStream().use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        }
        return target
    }
}

/** Internal normalization shared by all intake paths. */
fun normalizePluginSourceName(name: String): String {
    if (!PluginFormat.isAlias(name)) return name
    val suffix = PluginFormat.aliasTargetSuffix(name, PluginsConstants.PLUGINS_EXT)
    val base = PluginFormat.stripAlias(name).ifBlank { "plugin" }
    return base + suffix
}
