/*
 * FOSSGRAM JavaScript plugin runtime.
 *
 * Parses the Inugram `==InuPlugin==` header, plus a permissive fallback for
 * plain `.js` files that only carry `// @key value` comments. The parser is
 * intentionally line based: plugin banners are not JavaScript and must not be
 * evaluated by QuickJS.
 */

package by.aprelteam.fossgram.plugins.js

import java.io.File
import java.util.Locale

internal data class InuMetadata(
    val id: String,
    val name: String,
    val author: String?,
    val version: String?,
    val description: String?,
    val icon: String?,
    val pluginApi: String?,
    val platform: String?,
    val grants: List<String>,
) {
    companion object {
        private const val BANNER_START = "==InuPlugin=="
        private const val BANNER_END = "==/InuPlugin=="

        private val bannerLine = Regex("""^\s*(?://|/\*|\*)?\s*@([\w.-]+)\s+(.+?)\s*(?:\*/)?\s*$""")
        private val idPattern = Regex("^[A-Za-z][A-Za-z0-9._-]{0,63}$")

        fun parse(file: File): InuMetadata? {
            if (!file.isFile) return null
            val text = try {
                file.readText(Charsets.UTF_8)
            } catch (_: Throwable) {
                return null
            }
            return parse(text, file.name)
        }

        fun fallback(fileName: String): InuMetadata {
            val fallback = deriveName(fileName)
            return InuMetadata(
                id = sanitizeId(fallback),
                name = fallback,
                author = null,
                version = null,
                description = null,
                icon = null,
                pluginApi = null,
                platform = null,
                grants = emptyList(),
            )
        }

        fun parse(text: String, fileName: String): InuMetadata? {
            val header = extractBanner(text) ?: extractLeadingComments(text)
            if (header.isNullOrBlank()) return null

            val values = LinkedHashMap<String, String>()
            val grants = ArrayList<String>()
            for (rawLine in header.lineSequence()) {
                val match = bannerLine.find(rawLine) ?: continue
                val key = match.groupValues[1].lowercase(Locale.ROOT)
                val value = match.groupValues[2].trim()
                if (value.isEmpty()) continue
                if (key == "grant") {
                    grants.add(value)
                } else {
                    values.putIfAbsent(key, value)
                }
            }

            val declaredId = values["id"]
            val declaredName = values["name"]
            val fallback = deriveName(fileName)
            val id = when {
                !declaredId.isNullOrBlank() -> declaredId
                !declaredName.isNullOrBlank() -> sanitizeId(declaredName)
                else -> sanitizeId(fallback)
            }
            if (!idPattern.matches(id)) return null

            return InuMetadata(
                id = id,
                name = declaredName ?: fallback,
                author = values["author"],
                version = values["version"],
                description = values["description"] ?: values["summary"],
                icon = values["icon"],
                pluginApi = values["plugin-api"] ?: values["plugin_api"],
                platform = values["platform"],
                grants = grants,
            )
        }

        private fun extractBanner(text: String): String? {
            val start = text.indexOf(BANNER_START)
            if (start < 0) return null
            val end = text.indexOf(BANNER_END, start + BANNER_START.length)
            if (end < 0) return null
            return text.substring(start + BANNER_START.length, end)
        }

        /**
         * Plain scripts without a banner: only the comment block before the
         * first statement is considered, so `@` characters in code are never
         * mistaken for metadata.
         */
        private fun extractLeadingComments(text: String): String {
            val builder = StringBuilder()
            for (rawLine in text.lineSequence().take(80)) {
                val line = rawLine.trim()
                if (line.isEmpty()) {
                    builder.append('\n')
                    continue
                }
                if (line.startsWith("//") || line.startsWith("/*") || line.startsWith("*") || line.startsWith("*/")) {
                    builder.append(line).append('\n')
                    continue
                }
                break
            }
            return builder.toString()
        }

        private fun deriveName(fileName: String): String {
            var name = fileName
            for (suffix in listOf(".inu.js", ".js", ".mjs", ".cjs")) {
                if (name.lowercase(Locale.ROOT).endsWith(suffix)) {
                    name = name.dropLast(suffix.length)
                    break
                }
            }
            return name.ifBlank { "Plugin" }
        }

        private fun sanitizeId(value: String): String {
            val cleaned = value.lowercase(Locale.ROOT)
                .replace(Regex("[^a-z0-9._-]+"), "-")
                .trim('-', '.')
            val prefixed = if (cleaned.isEmpty() || !cleaned[0].isLetter()) "plugin-$cleaned" else cleaned
            return prefixed.take(64)
        }
    }
}
