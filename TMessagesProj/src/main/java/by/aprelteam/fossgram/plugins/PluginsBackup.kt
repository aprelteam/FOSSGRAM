package by.aprelteam.fossgram.plugins

import org.json.JSONArray
import org.json.JSONObject
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.FileLog
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

/** Plugin-only backup/restore: sources, per-plugin state, grants and trust; nothing else. */
object PluginsBackup {
    const val EXTENSION = ".plugins.zip"
    const val FORMAT = "fossgram-plugins"
    private const val MAX_ENTRY_SIZE = 32L * 1024L * 1024L
    private const val MAX_TOTAL_SIZE = 256L * 1024L * 1024L

    fun export(): File? {
        val controller = PluginsController.getInstance()
        val pluginsDir = controller.pluginsDir
        if (!pluginsDir.isDirectory) return null

        val stamp = System.currentTimeMillis()
        val output = File(AndroidUtilities.getCacheDir(), "fossgram-plugins-$stamp$EXTENSION")
        return try {
            ZipOutputStream(FileOutputStream(output)).use { zip ->
                if (pluginsDir.exists()) {
                    addDirectory(zip, pluginsDir, pluginsDir, "plugins/", 0L)
                }

                val prefs = preferences.all
                val preferenceValues = JSONObject()
                for (key in prefs.keys.sorted()) {
                    val value = prefs[key] ?: continue
                    when (value) {
                        is String -> preferenceValues.put(key, value)
                        is Boolean -> preferenceValues.put(key, value)
                        is Int -> preferenceValues.put(key, value)
                        is Long -> preferenceValues.put(key, value)
                        is Float -> preferenceValues.put(key, value)
                        is Set<*> -> preferenceValues.put(key, JSONArray(value.filterIsInstance<String>()))
                        else -> preferenceValues.put(key, value.toString())
                    }
                }

                val manifest = JSONObject()
                    .put("format", FORMAT)
                    .put("version", 1)
                    .put("plugins", JSONArray())
                    .put("preferences", preferenceValues)
                zip.putNextEntry(ZipEntry("manifest.json"))
                zip.write(manifest.toString(2).toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            output
        } catch (e: Exception) {
            FileLog.e("PluginsBackup: export failed", e)
            output.delete()
            null
        }
    }

    fun restore(archive: File): Boolean {
        if (!archive.isFile) return false
        return try {
            ZipFile(archive).use { zip ->
                val manifestEntry = zip.getEntry("manifest.json") ?: return false
                val manifestText = readLimited(zip, manifestEntry, 4L * 1024L * 1024L).toString(Charsets.UTF_8)
                val manifest = JSONObject(manifestText)
                if (manifest.optString("format") != FORMAT) return false

                val controller = PluginsController.getInstance()
                val pluginsDir = controller.pluginsDir
                pluginsDir.mkdirs()
                val canonicalRoot = pluginsDir.canonicalFile
                val enumeration = zip.entries()
                var total = 0L
                while (enumeration.hasMoreElements()) {
                    val entry = enumeration.nextElement()
                    val name = entry.name
                    if (!name.startsWith("plugins/") || name.endsWith("/")) continue
                    val relative = name.removePrefix("plugins/")
                    val target = File(canonicalRoot, relative).canonicalFile
                    if (!target.path.startsWith(canonicalRoot.path + File.separator)) {
                        throw SecurityException("Unsafe backup entry: $name")
                    }
                    target.parentFile?.mkdirs()
                    val bytes = readLimited(zip, entry, MAX_ENTRY_SIZE)
                    total += bytes.size
                    if (total > MAX_TOTAL_SIZE) throw SecurityException("Backup is too large")
                    target.outputStream().use { it.write(bytes) }
                }

                val savedPreferences = manifest.optJSONObject("preferences")
                if (savedPreferences != null) {
                    val editor = preferences.edit()
                    val keys = savedPreferences.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        when (val value = savedPreferences.opt(key)) {
                            is Boolean -> editor.putBoolean(key, value)
                            is Int -> editor.putInt(key, value)
                            is Long -> editor.putLong(key, value)
                            is Float -> editor.putFloat(key, value)
                            is String -> editor.putString(key, value)
                            is JSONArray -> editor.putStringSet(
                                key,
                                (0 until value.length()).mapNotNull { value.optString(it) }.toSet(),
                            )
                            JSONObject.NULL, null -> editor.remove(key)
                            else -> editor.putString(key, value.toString())
                        }
                    }
                    editor.apply()
                }
            }
            controllerRestart()
            true
        } catch (e: Exception) {
            FileLog.e("PluginsBackup: restore failed", e)
            false
        }
    }

    private fun controllerRestart() {
        try {
            PluginsController.getInstance().restart(pluginsSafeMode)
        } catch (t: Throwable) {
            FileLog.e("PluginsBackup: restart failed", t)
        }
    }

    private fun addDirectory(zip: ZipOutputStream, root: File, directory: File, prefix: String, totalIn: Long): Long {
        var total = totalIn
        val children = directory.listFiles().orEmpty().sortedBy { it.name }
        for (child in children) {
            if (child.name == "__pycache__" || child.name == ".git" || child.name.endsWith(".tmp") || child.name.endsWith(".bak")) {
                continue
            }
            val relative = root.toPath().relativize(child.toPath()).toString().replace(File.separatorChar, '/')
            val name = prefix + relative
            if (child.isDirectory) {
                total = addDirectory(zip, root, child, prefix, total)
            } else if (child.isFile) {
                if (child.length() > MAX_ENTRY_SIZE) continue
                if (total + child.length() > MAX_TOTAL_SIZE) throw SecurityException("Backup is too large")
                zip.putNextEntry(ZipEntry(name))
                FileInputStream(child).use { input -> total += copyLimited(input, zip, MAX_ENTRY_SIZE) }
                zip.closeEntry()
            }
        }
        return total
    }

    private fun copyLimited(input: java.io.InputStream, output: java.io.OutputStream, limit: Long): Long {
        val buffer = ByteArray(16 * 1024)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            if (total > limit) throw SecurityException("Backup entry is too large")
            output.write(buffer, 0, read)
        }
        return total
    }

    private fun readLimited(zip: ZipFile, entry: ZipEntry, limit: Long): ByteArray {
        zip.getInputStream(entry).use { input ->
            val output = java.io.ByteArrayOutputStream()
            copyLimited(input, output, limit)
            return output.toByteArray()
        }
    }
}
