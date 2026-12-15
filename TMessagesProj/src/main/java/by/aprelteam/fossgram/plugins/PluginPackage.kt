/*

  This is the source code of FOSSGRAM for Android.

  One intake pipeline for every plugin format FOSSGRAM accepts. Files opened from
  a file manager, shared into the app or picked in Settings are copied here,
  classified by signature (not by extension) and normalized to the name the
  matching runtime expects. Archives are never executed in place.

*/

package by.aprelteam.fossgram.plugins

import android.util.Base64
import org.json.JSONObject
import org.telegram.messenger.FileLog
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.util.Locale
import java.util.zip.GZIPInputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

/**
 * Result of normalizing an incoming file.
 *
 * [file] is always a local copy with a canonical extension. [engine] is the id
 * of the runtime that can execute it, or null when the format is recognized but
 * this build has no runtime for it.
 */
data class PreparedPlugin(
    val file: File,
    val engine: String?,
    val kind: PluginPackage.Kind,
    val originalName: String,
    val warnings: List<String> = emptyList(),
)

object PluginPackage {

    enum class Kind {
        PYTHON,
        ELYX,
        JAVASCRIPT,
        JAR,
        DEX,
        XPOSED,
        UNKNOWN,
    }

    const val ENGINE_PYTHON = PluginsConstants.PYTHON
    const val ENGINE_ELYX = "elyx-py"
    const val ENGINE_JAVASCRIPT = PluginsConstants.JAVASCRIPT

    private const val MAX_ENTRY_BYTES = 64L * 1024L * 1024L
    private const val MAX_TOTAL_BYTES = 256L * 1024L * 1024L
    private const val MAX_ENTRIES = 4096
    private const val SNIFF_BYTES = 8192

    private val pythonComment = Regex("""(?m)^\s*#\s*@([\w.-]+)\s+(.+?)\s*$""")
    private val jsComment = Regex("""(?m)^\s*(?://|/\*|\*)\s*@([\w.-]+)\s+(.+?)\s*(?:\*/)?\s*$""")
    private val pythonAssignment = Regex(
        """(?m)^(__id__|__name__|__description__|__author__|__version__|__icon__|__app_version__|__sdk_version__|__min_version__|__requirements__|__category__)\s*=\s*(.+?)\s*$"""
    )

    fun isRecognizedName(name: String): Boolean = PluginFormat.isPluginName(name)

    /**
     * Classify an existing file. Unlike [prepare] this does not extract anything,
     * so it is safe to call from UI and message-tap paths.
     */
    fun detectEngine(file: File?): String? {
        if (file == null || !file.isFile) return null
        val kind = classify(file)
        return engineFor(kind)
    }

    fun detectKind(file: File?): Kind {
        if (file == null || !file.isFile) return Kind.UNKNOWN
        return classify(file)
    }

    /**
     * Copy [source] into [outputDirectory] under a canonical name and return the
     * runtime that should handle it. Gzip/tar wrappers are unpacked, ZIP archives
     * are inspected, and plain sources are copied as-is.
     */
    @Throws(IOException::class)
    fun prepare(source: File, outputDirectory: File): PreparedPlugin {
        if (!source.isFile) throw IOException("Plugin file not found")
        if (source.length() > MAX_TOTAL_BYTES) throw IOException("Plugin file is too large")
        outputDirectory.mkdirs()
        val warnings = ArrayList<String>()
        val header = readHeader(source, SNIFF_BYTES)

        val zipOffset = indexOf(header, ZIP_MAGIC)
        if (zipOffset >= 0) {
            val archive = if (zipOffset == 0) source else copyFromOffset(source, zipOffset, outputDirectory)
            return prepareZip(archive, outputDirectory, source.name, warnings)
        }

        val gzipOffset = indexOf(header, GZIP_MAGIC)
        if (gzipOffset >= 0) {
            val unpacked = gunzip(source, gzipOffset, outputDirectory)
            return prepare(unpacked, outputDirectory).copy(originalName = source.name, warnings = warnings + "Gzip container unpacked")
        }

        if (isTar(header)) {
            return prepareTar(source, outputDirectory, source.name, warnings)
        }

        if (header.startsWithAscii("dex\n")) {
            if (source.length() > MAX_ENTRY_BYTES) throw IOException("Plugin file is too large")
            return copyAs(source, outputDirectory, Kind.DEX, ".dex")
        }

        val kind = classifyText(header, source.name)
        if (source.length() > MAX_ENTRY_BYTES) throw IOException("Plugin file is too large")
        val suffix = when (kind) {
            Kind.JAVASCRIPT ->
                if (looksLikeInugram(header) || source.name.lowercase(Locale.ROOT).endsWith(".inu.js")) ".inu.js"
                else ".js"
            Kind.PYTHON -> ".plugin"
            Kind.ELYX -> ".elyx"
            Kind.JAR -> ".jar"
            Kind.DEX -> ".dex"
            Kind.XPOSED -> ".xposed"
            Kind.UNKNOWN -> ".bin"
        }
        return copyAs(source, outputDirectory, kind, suffix, warnings)
    }

    /** Best-effort metadata reader for formats the Python SDK cannot parse. */
    fun parseMetadata(file: File): Map<String, String> {
        val result = LinkedHashMap<String, String>()
        if (!file.isFile) return result
        try {
            val header = readHeader(file, SNIFF_BYTES)
            val zipOffset = indexOf(header, ZIP_MAGIC)
            if (zipOffset >= 0) {
                val archive = if (zipOffset == 0) file else null
                if (archive != null) {
                    ZipFile(archive).use { zip ->
                        val names = zip.entries().toList().map { it.name.lowercase(Locale.ROOT) }
                        val metaName = names.firstOrNull {
                            it == "metainfo.yaml" || it == "metainfo.yml" || it == "metainfo.json"
                        }
                        if (metaName != null) {
                            val entry = zip.getEntry(metaName) ?: zip.getEntry(metaName.replace("/", "\\"))
                            if (entry != null) {
                                val bytes = readEntry(zip, entry)
                                parseFlatMetadata(String(bytes, Charsets.UTF_8), result)
                            }
                        }
                        if (result["id"].isNullOrBlank()) {
                            val py = names.firstOrNull { it == "plugin.py" || it == "main.py" }
                                ?: names.filter { it.endsWith(".py") }.maxByOrNull { zip.getEntry(it)?.size ?: 0L }
                            if (py != null) {
                                val entry = zip.getEntry(py)
                                if (entry != null) {
                                    parsePythonMetadata(String(readEntry(zip, entry), Charsets.UTF_8), result)
                                }
                            }
                        }
                    }
                }
            } else {
                val text = header.toString(Charsets.UTF_8)
                if (looksLikeInugram(header) || file.name.lowercase(Locale.ROOT).endsWith(".js")) {
                    parseJsMetadata(text, result)
                }
                parsePythonMetadata(text, result)
            }
        } catch (t: Throwable) {
            FileLog.e("Failed to read plugin metadata from ${file.name}", t)
        }
        normalizeMetadataKeys(result)
        return result
    }

    // ---------------------------------------------------------------------
    // Classification
    // ---------------------------------------------------------------------

    private fun classify(file: File): Kind {
        val header = readHeader(file, SNIFF_BYTES)
        val zipOffset = indexOf(header, ZIP_MAGIC)
        if (zipOffset >= 0) {
            if (zipOffset != 0) return Kind.UNKNOWN
            return classifyZip(file, header)
        }
        val gzipOffset = indexOf(header, GZIP_MAGIC)
        if (gzipOffset >= 0) return Kind.UNKNOWN
        if (isTar(header)) return Kind.UNKNOWN
        if (header.startsWithAscii("dex\n")) return Kind.DEX
        return classifyText(header, file.name)
    }

    private fun classifyText(header: ByteArray, name: String): Kind {
        val lower = name.lowercase(Locale.ROOT)
        val text = header.toString(Charsets.UTF_8)
        val trimmed = text.trimStart('\uFEFF', ' ', '\t', '\r', '\n')
        if (hasBinaryByte(header)) return Kind.UNKNOWN
        if (trimmed.contains("==InuPlugin==") || looksLikeInugram(header)) return Kind.JAVASCRIPT
        if (trimmed.contains("__id__") || trimmed.contains("BasePlugin") ||
            trimmed.startsWith("#!/usr/bin/env python") || trimmed.startsWith("#!/usr/bin/python")
        ) {
            return Kind.PYTHON
        }
        if (trimmed.contains("module.exports") || trimmed.contains("export default") ||
            trimmed.contains("require(") || trimmed.startsWith("#!/usr/bin/env node") ||
            trimmed.contains("inu.") || trimmed.contains("inu.xposed")
        ) {
            return Kind.JAVASCRIPT
        }
        val matchName = if (PluginFormat.isAlias(lower)) {
            PluginFormat.aliasTargetSuffix(lower, lower).lowercase(Locale.ROOT)
        } else {
            lower
        }
        val extensionKind = when {
            matchName.endsWith(".elyx") || matchName.endsWith(".elyx.zip") ||
                matchName.endsWith(".eaf") || matchName.endsWith(".eaf.zip") -> Kind.ELYX
            matchName.endsWith(".jar") || matchName.endsWith(".xposed.jar") -> Kind.JAR
            matchName.endsWith(".xposed.dex") -> Kind.DEX
            matchName.endsWith(".xposed") -> Kind.XPOSED
            matchName.endsWith(".dex") -> Kind.DEX
            matchName.endsWith(".js") || matchName.endsWith(".mjs") ||
                matchName.endsWith(".cjs") || matchName.endsWith(".inu.js") -> Kind.JAVASCRIPT
            matchName.endsWith(".py") || matchName.endsWith(".plugin") ||
                matchName.endsWith(".py.zip") || matchName.endsWith(".plugin.zip") -> Kind.PYTHON
            else -> Kind.UNKNOWN
        }
        if (extensionKind != Kind.UNKNOWN) return extensionKind
        return if (trimmed.contains("import ") || trimmed.contains("def ")) Kind.PYTHON else Kind.UNKNOWN
    }

    private fun classifyZip(file: File, @Suppress("UNUSED_PARAMETER") header: ByteArray): Kind {
        return try {
            ZipFile(file).use { zip ->
                val entries = zip.entries().toList()
                val names = entries.map { it.name.lowercase(Locale.ROOT) }
                val hasMetainfo = names.any {
                    it == "metainfo.yaml" || it == "metainfo.yml" || it == "metainfo.json" ||
                        it.endsWith("/metainfo.yaml") || it.endsWith("/metainfo.yml") || it.endsWith("/metainfo.json")
                }
                when {
                    names.any { it.endsWith(".class") || it == "meta-inf/manifest.mf" } -> Kind.JAR
                    names.any { it.endsWith(".dex") } -> Kind.DEX
                    // A ZIP that carries metainfo can be either an Elyx package
                    // or an ordinary Python plugin shipped with extra metadata
                    // (common for `.meow` builds). A main module declaring
                    // `__id__` is a plain Python plugin and must not be sent to
                    // the Elyx runtime.
                    else -> {
                        val mainPy = pickPythonEntry(zip, entries)
                        if (mainPy != null && (!hasMetainfo || declaresPluginId(zip, mainPy))) {
                            Kind.PYTHON
                        } else if (hasMetainfo) {
                            Kind.ELYX
                        } else if (mainPy != null) {
                            Kind.PYTHON
                        } else if (names.any { it.endsWith(".js") || it.endsWith(".inu.js") }) {
                            Kind.JAVASCRIPT
                        } else {
                            Kind.UNKNOWN
                        }
                    }
                }
            }
        } catch (t: Throwable) {
            FileLog.w("Cannot inspect ZIP plugin ${file.name}: ${t.message}")
            Kind.UNKNOWN
        }
    }

    /** Whether the plugin's main Python file declares a classic `__id__`. */
    private fun declaresPluginId(zip: ZipFile, entry: ZipEntry): Boolean {
        return try {
            val buffer = ByteArray(SNIFF_BYTES)
            val text = zip.getInputStream(entry).use { input ->
                var offset = 0
                while (offset < buffer.size) {
                    val read = input.read(buffer, offset, buffer.size - offset)
                    if (read <= 0) break
                    offset += read
                }
                String(buffer, 0, offset, Charsets.UTF_8)
            }
            text.contains("__id__")
        } catch (t: Throwable) {
            false
        }
    }

    private fun engineFor(kind: Kind): String? = when (kind) {
        Kind.PYTHON -> ENGINE_PYTHON
        Kind.ELYX -> ENGINE_ELYX
        Kind.JAVASCRIPT -> ENGINE_JAVASCRIPT
        else -> null
    }

    // ---------------------------------------------------------------------
    // ZIP / TAR / GZIP
    // ---------------------------------------------------------------------

    @Throws(IOException::class)
    private fun prepareZip(
        archive: File,
        outputDirectory: File,
        originalName: String,
        warnings: MutableList<String>,
    ): PreparedPlugin {
        val entries = ArrayList<ZipEntry>()
        try {
            ZipFile(archive).use { zip ->
                var total = 0L
                val enumeration = zip.entries()
                while (enumeration.hasMoreElements()) {
                    val entry = enumeration.nextElement()
                    validateEntry(entry.name)
                    if (entries.size >= MAX_ENTRIES) throw IOException("Archive has too many entries")
                    if (!entry.isDirectory) {
                        if (entry.size > MAX_ENTRY_BYTES) throw IOException("Archive entry is too large: ${entry.name}")
                        total += entry.size.coerceAtLeast(0)
                        if (total > MAX_TOTAL_BYTES) throw IOException("Archive is too large")
                    }
                    entries.add(entry)
                }

                val names = entries.map { it.name.lowercase(Locale.ROOT) }
                val hasMetainfo = names.any {
                    it == "metainfo.yaml" || it == "metainfo.yml" || it == "metainfo.json" ||
                        it.endsWith("/metainfo.yaml") || it.endsWith("/metainfo.yml") || it.endsWith("/metainfo.json")
                }

                // A Java JAR is a ZIP, but it must never be mistaken for a
                // Python ZIP just because it bundles helper .py files.
                if (names.any { it.endsWith(".class") || it == "meta-inf/manifest.mf" }) {
                    return copyAs(archive, outputDirectory, Kind.JAR, ".jar", warnings)
                }

                val mainPy = pickPythonEntry(zip, entries)
                val pythonPlugin = mainPy != null && (!hasMetainfo || declaresPluginId(zip, mainPy))
                if (pythonPlugin && mainPy != null) {
                    val output = File(outputDirectory, "plugin_${System.nanoTime()}.plugin")
                    zip.getInputStream(mainPy).use { input ->
                        output.outputStream().use { out -> copyLimited(input, out, MAX_ENTRY_BYTES) }
                    }
                    warnings.add("Extracted ${mainPy.name} from archive")
                    return PreparedPlugin(output, ENGINE_PYTHON, Kind.PYTHON, originalName, warnings)
                }

                if (hasMetainfo) {
                    return copyAs(archive, outputDirectory, Kind.ELYX, ".elyx", warnings)
                }

                if (mainPy != null) {
                    val output = File(outputDirectory, "plugin_${System.nanoTime()}.plugin")
                    zip.getInputStream(mainPy).use { input ->
                        output.outputStream().use { out -> copyLimited(input, out, MAX_ENTRY_BYTES) }
                    }
                    warnings.add("Extracted ${mainPy.name} from archive")
                    return PreparedPlugin(output, ENGINE_PYTHON, Kind.PYTHON, originalName, warnings)
                }

                val js = entries.firstOrNull {
                    !it.isDirectory && it.name.lowercase(Locale.ROOT).endsWith(".js")
                }
                if (js != null) {
                    val jsName = js.name.lowercase(Locale.ROOT)
                    val output = File(outputDirectory, "plugin_${System.nanoTime()}${if (jsName.endsWith(".inu.js")) ".inu.js" else ".js"}")
                    zip.getInputStream(js).use { input ->
                        output.outputStream().use { out -> copyLimited(input, out, MAX_ENTRY_BYTES) }
                    }
                    warnings.add("Extracted ${js.name} from archive")
                    return PreparedPlugin(output, ENGINE_JAVASCRIPT, Kind.JAVASCRIPT, originalName, warnings)
                }
            }
        } catch (e: IOException) {
            throw IOException("Cannot read plugin archive: ${e.message}", e)
        }
        // Unknown ZIP: keep it so the user gets a clear "unsupported" message
        // instead of a silent no-op.
        return copyAs(archive, outputDirectory, Kind.UNKNOWN, ".bin", warnings)
    }

    private fun pickPythonEntry(zip: ZipFile, entries: List<ZipEntry>): ZipEntry? {
        val py = entries.filter {
            !it.isDirectory && it.name.lowercase(Locale.ROOT).endsWith(".py") &&
                !it.name.lowercase(Locale.ROOT).contains("__pycache__")
        }
        if (py.isEmpty()) return null
        return py.firstOrNull { it.name.substringAfterLast('/').equals("plugin.py", true) }
            ?: py.firstOrNull { it.name.substringAfterLast('/').equals("main.py", true) }
            ?: py.maxByOrNull { runCatching { zip.getEntry(it.name)?.size ?: 0L }.getOrDefault(0L) }
            ?: py.first()
    }

    @Throws(IOException::class)
    private fun prepareTar(
        source: File,
        outputDirectory: File,
        originalName: String,
        warnings: MutableList<String>,
    ): PreparedPlugin {
        val extracted = File(outputDirectory, "tar_${System.nanoTime()}")
        extracted.mkdirs()
        try {
            extractTar(source, extracted)
            val root = findArchiveRoot(extracted)
            val meta = File(root, "metainfo.yaml")
            val metaYml = File(root, "metainfo.yml")
            val metaJson = File(root, "metainfo.json")
            if (meta.isFile || metaYml.isFile || metaJson.isFile) {
                val output = File(outputDirectory, "plugin_${System.nanoTime()}.elyx")
                zipDirectory(root, output)
                warnings.add("Repacked tar archive as Elyx")
                return PreparedPlugin(output, ENGINE_ELYX, Kind.ELYX, originalName, warnings)
            }
            val py = findFile(root) { it.extension.equals("py", true) }
            if (py != null) {
                val output = File(outputDirectory, "plugin_${System.nanoTime()}.plugin")
                py.copyTo(output, overwrite = true)
                warnings.add("Extracted ${py.name} from tar archive")
                return PreparedPlugin(output, ENGINE_PYTHON, Kind.PYTHON, originalName, warnings)
            }
            val js = findFile(root) { it.extension.equals("js", true) }
            if (js != null) {
                val output = File(outputDirectory, "plugin_${System.nanoTime()}.js")
                js.copyTo(output, overwrite = true)
                warnings.add("Extracted ${js.name} from tar archive")
                return PreparedPlugin(output, ENGINE_JAVASCRIPT, Kind.JAVASCRIPT, originalName, warnings)
            }
            return copyAs(source, outputDirectory, Kind.UNKNOWN, ".bin", warnings)
        } finally {
            extracted.deleteRecursively()
        }
    }

    @Throws(IOException::class)
    private fun gunzip(source: File, offset: Int, outputDirectory: File): File {
        val output = File(outputDirectory, "unpacked_${System.nanoTime()}.bin")
        FileInputStream(source).use { raw ->
            skipFully(raw, offset.toLong())
            BufferedInputStream(GZIPInputStream(raw)).use { gzip ->
                output.outputStream().use { out -> copyLimited(gzip, out, MAX_TOTAL_BYTES) }
            }
        }
        return output
    }

    private fun copyAs(
        source: File,
        outputDirectory: File,
        kind: Kind,
        suffix: String,
        warnings: MutableList<String> = ArrayList(),
    ): PreparedPlugin {
        outputDirectory.mkdirs()
        val output = File(outputDirectory, "plugin_${System.nanoTime()}$suffix")
        source.copyTo(output, overwrite = true)
        return PreparedPlugin(output, engineFor(kind), kind, source.name, warnings)
    }

    private fun copyFromOffset(source: File, offset: Int, outputDirectory: File): File {
        val output = File(outputDirectory, "archive_${System.nanoTime()}.bin")
        FileInputStream(source).use { raw ->
            skipFully(raw, offset.toLong())
            output.outputStream().use { out -> copyLimited(raw, out, MAX_TOTAL_BYTES) }
        }
        return output
    }

    // ---------------------------------------------------------------------
    // Tar reader (ustar / GNU, regular files only)
    // ---------------------------------------------------------------------

    @Throws(IOException::class)
    private fun extractTar(source: File, target: File) {
        FileInputStream(source).use { input ->
            val header = ByteArray(512)
            var total = 0L
            while (true) {
                if (!readFully(input, header, 512)) break
                if (header.all { it.toInt() == 0 }) break
                val name = readString(header, 0, 100)
                if (name.isEmpty()) break
                val size = readOctal(header, 124, 12)
                val prefix = readString(header, 345, 155)
                val type = header[156].toInt().toChar()
                val fullName = if (prefix.isNotEmpty()) "$prefix/$name" else name
                validateEntry(fullName)
                if (size < 0 || size > MAX_ENTRY_BYTES) throw IOException("Unsafe tar entry size")
                val targetFile = File(target, fullName)
                if (type == '5') {
                    targetFile.mkdirs()
                    skipFully(input, padded(size))
                    continue
                }
                if (type != '0' && type != '\u0000' && type != '7') {
                    skipFully(input, padded(size))
                    continue
                }
                total += size
                if (total > MAX_TOTAL_BYTES) throw IOException("Tar archive is too large")
                targetFile.parentFile?.mkdirs()
                FileOutputStream(targetFile).use { out ->
                    val remaining = size
                    var left = remaining
                    val buffer = ByteArray(16384)
                    while (left > 0) {
                        val read = input.read(buffer, 0, minOf(buffer.size.toLong(), left).toInt())
                        if (read <= 0) break
                        out.write(buffer, 0, read)
                        left -= read
                    }
                    if (left > 0) throw IOException("Truncated tar archive")
                }
                skipFully(input, padded(size) - size)
            }
        }
    }

    private fun fileHeaderSize(size: Long): Long = ((size + 511) / 512) * 512

    private fun padded(size: Long): Long = fileHeaderSize(size)

    // ---------------------------------------------------------------------
    // Metadata
    // ---------------------------------------------------------------------

    private fun parseFlatMetadata(text: String, result: MutableMap<String, String>) {
        if (text.trimStart().startsWith("{")) {
            runCatching {
                val json = JSONObject(text)
                for (key in json.keys()) {
                    val raw = json.opt(key)
                    if (raw != null && raw !is JSONObject) result[key] = raw.toString()
                }
            }
        }
        for (line in text.lineSequence()) {
            val trimmed = line.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#")) continue
            val index = trimmed.indexOf(':')
            if (index <= 0) continue
            val key = trimmed.substring(0, index).trim().trim('"', '\'')
            var value = trimmed.substring(index + 1).trim()
            if (value.isEmpty()) continue
            value = value.trim('"', '\'')
            if (value.startsWith("[") && value.endsWith("]")) {
                value = value.removePrefix("[").removeSuffix("]")
                    .split(',').joinToString(",") { it.trim().trim('"', '\'') }
            }
            result.putIfAbsent(key, value)
        }
    }

    private fun parsePythonMetadata(text: String, result: MutableMap<String, String>) {
        for (match in pythonAssignment.findAll(text)) {
            val key = match.groupValues[1].removePrefix("__").removeSuffix("__")
            var value = match.groupValues[2].trim()
            value = value.substringBefore("  #").trim()
            if ((value.startsWith("\"") && value.endsWith("\"")) ||
                (value.startsWith("'") && value.endsWith("'"))
            ) {
                value = value.substring(1, value.length - 1)
            }
            value = value.replace("\\n", "\n").replace("\\\"", "\"").replace("\\\\", "\\")
            if (value.isNotEmpty()) result.putIfAbsent(key, value)
        }
        for (match in pythonComment.findAll(text)) {
            val key = match.groupValues[1].lowercase(Locale.ROOT)
            val value = match.groupValues[2].trim()
            if (key in METADATA_KEYS && value.isNotEmpty()) result.putIfAbsent(key, value)
        }
        val requirements = result["requirements"]
        if (requirements != null && requirements.startsWith("[")) {
            result["requirements"] = requirements.removePrefix("[").removeSuffix("]")
                .split(',').joinToString(",") { it.trim().trim('"', '\'') }
        }
    }

    private fun parseJsMetadata(text: String, result: MutableMap<String, String>) {
        for (match in jsComment.findAll(text)) {
            val key = match.groupValues[1].lowercase(Locale.ROOT)
            val value = match.groupValues[2].trim()
            if (key in METADATA_KEYS && value.isNotEmpty()) result.putIfAbsent(key, value)
        }
    }

    private fun normalizeMetadataKeys(result: MutableMap<String, String>) {
        if (result["id"].isNullOrBlank()) {
            val generatedId = result["name"]?.lowercase(Locale.ROOT)
                ?.replace(Regex("[^a-z0-9_-]"), "_")?.take(32)
            result["id"] = result.remove("__id__") ?: generatedId ?: "plugin"
        }
        if (result["name"].isNullOrBlank()) result["name"] = result["id"] ?: "Plugin"
        val minVersion = result.remove("min_version")
        if (!minVersion.isNullOrBlank() && result["app_version"].isNullOrBlank()) {
            result["app_version"] = ">=$minVersion"
        }
        result.remove("__id__")
        result.remove("__name__")
    }

    // ---------------------------------------------------------------------
    // Utilities
    // ---------------------------------------------------------------------

    private fun validateEntry(name: String) {
        if (name.isBlank()) throw IOException("Empty archive entry")
        val normalized = name.replace('\\', '/')
        if (normalized.startsWith("/") || normalized == ".." || normalized.contains("../") ||
            normalized.startsWith("../") || normalized.contains(":/") ||
            normalized.matches(Regex("^[A-Za-z]:.*"))
        ) {
            throw IOException("Unsafe path inside plugin archive: $name")
        }
    }

    private fun readEntry(zip: ZipFile, entry: ZipEntry): ByteArray {
        if (entry.size > MAX_ENTRY_BYTES) throw IOException("Metadata entry is too large")
        return zip.getInputStream(entry).use { input ->
            val out = ByteArrayOutputStream()
            copyLimited(input, out, MAX_ENTRY_BYTES)
            out.toByteArray()
        }
    }

    private fun findArchiveRoot(directory: File): File {
        if (File(directory, "metainfo.yaml").isFile || File(directory, "metainfo.yml").isFile ||
            File(directory, "metainfo.json").isFile || File(directory, "main.py").isFile
        ) {
            return directory
        }
        val children = directory.listFiles()?.filter { it.isDirectory } ?: return directory
        if (children.size == 1) return children[0]
        return directory
    }

    private fun findFile(root: File, predicate: (File) -> Boolean): File? {
        val stack = ArrayDeque<File>()
        stack.add(root)
        while (stack.isNotEmpty()) {
            val current = stack.removeFirst()
            if (current.isFile && predicate(current)) return current
            current.listFiles()?.forEach { stack.add(it) }
        }
        return null
    }

    private fun zipDirectory(source: File, output: File) {
        ZipOutputStream(output.outputStream().buffered()).use { zip ->
            val base = source.toPath()
            source.walkTopDown().filter { it.isFile }.forEach { file ->
                val relative = base.relativize(file.toPath()).toString().replace('\\', '/')
                zip.putNextEntry(ZipEntry(relative))
                file.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
    }

    private fun hasBinaryByte(header: ByteArray): Boolean {
        if (header.isEmpty()) return false
        for (byte in header) {
            val value = byte.toInt() and 0xff
            if (value == 0) return true
            if (value < 0x20 && value != 0x09 && value != 0x0a && value != 0x0d) return true
            if (value == 0x7f) return true
        }
        return false
    }

    private fun readHeader(file: File, count: Int): ByteArray {
        if (!file.isFile) return ByteArray(0)
        FileInputStream(file).use { input ->
            val buffer = ByteArray(count)
            val read = input.read(buffer)
            return if (read <= 0) ByteArray(0) else buffer.copyOf(read)
        }
    }

    private fun indexOf(haystack: ByteArray, needle: ByteArray): Int {
        if (needle.isEmpty() || haystack.size < needle.size) return -1
        outer@ for (i in 0..haystack.size - needle.size) {
            for (j in needle.indices) {
                if (haystack[i + j] != needle[j]) continue@outer
            }
            return i
        }
        return -1
    }

    private fun isTar(header: ByteArray): Boolean =
        header.size >= 262 && header.copyOfRange(257, 262).toString(Charsets.ISO_8859_1) == "ustar"

    private fun looksLikeInugram(header: ByteArray): Boolean {
        val text = header.toString(Charsets.UTF_8)
        return text.contains("==InuPlugin==") || text.contains("inu.") ||
            text.contains("inu.xposed") || text.contains("@grant")
    }

    private fun ByteArray.startsWithAscii(value: String): Boolean {
        val prefix = value.toByteArray(Charsets.ISO_8859_1)
        if (size < prefix.size) return false
        for (i in prefix.indices) if (this[i] != prefix[i]) return false
        return true
    }

    private fun copyLimited(input: InputStream, output: java.io.OutputStream, limit: Long): Long {
        val buffer = ByteArray(16384)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            total += read
            if (total > limit) throw IOException("Decompressed plugin is too large")
            output.write(buffer, 0, read)
        }
        return total
    }

    private fun skipFully(input: InputStream, count: Long) {
        var left = count
        while (left > 0) {
            val skipped = input.skip(left)
            if (skipped <= 0) {
                if (input.read() < 0) throw IOException("Unexpected end of archive")
                left--
            } else {
                left -= skipped
            }
        }
    }

    private fun readFully(input: InputStream, buffer: ByteArray, length: Int): Boolean {
        var offset = 0
        while (offset < length) {
            val read = input.read(buffer, offset, length - offset)
            if (read <= 0) return false
            offset += read
        }
        return true
    }

    private fun readString(header: ByteArray, offset: Int, length: Int): String {
        var end = offset
        val limit = minOf(offset + length, header.size)
        while (end < limit && header[end].toInt() != 0) end++
        return String(header, offset, end - offset, Charsets.UTF_8).trim()
    }

    private fun readOctal(header: ByteArray, offset: Int, length: Int): Long {
        val raw = readString(header, offset, length).trim()
        if (raw.isEmpty()) return 0
        return raw.toLongOrNull(8) ?: 0
    }

    private val ZIP_MAGIC = byteArrayOf(0x50, 0x4b, 0x03, 0x04)
    private val GZIP_MAGIC = byteArrayOf(0x1f, 0x8b.toByte())

    private val METADATA_KEYS = setOf(
        "id", "name", "description", "author", "version", "icon",
        "app_version", "sdk_version", "min_version", "requirements", "category",
    )
}
