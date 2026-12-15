/*

  This is the source code of FOSSGRAM for Android.

  Receives plugin files opened from a file manager or shared into FOSSGRAM.
  Every URI is copied to a private temp file first; extension checks alone are
  not trusted because content providers often hide the real file name.

*/

package by.aprelteam.fossgram.plugins.ui

import android.app.Activity
import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import by.aprelteam.fossgram.plugins.PluginFormat
import by.aprelteam.fossgram.plugins.PluginPackage
import by.aprelteam.fossgram.plugins.PluginsBackup
import by.aprelteam.fossgram.plugins.PluginsBuildConfig
import by.aprelteam.fossgram.plugins.PluginsController
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.FileLog
import org.telegram.messenger.LocaleController
import org.telegram.messenger.R
import org.telegram.ui.Components.BulletinFactory
import org.telegram.ui.LaunchActivity
import java.io.File
import java.util.Locale

object PluginIntentHandler {

    private const val MAX_FRAGMENT_RETRIES = 40
    private const val RETRY_DELAY_MS = 250L

    /**
     * @return true when the intent was a plugin file and has been consumed.
     */
    @JvmStatic
    fun handleIntent(activity: Activity, intent: Intent?): Boolean {
        if (intent == null || !PluginsBuildConfig.enabled) {
            return false
        }
        val uris = resolveUris(intent)
        if (uris.isEmpty()) {
            return false
        }
        var consumed = false
        for (uri in uris) {
            if (AndroidUtilities.isInternalUri(uri)) {
                continue
            }
            val name = displayName(uri) ?: uri.lastPathSegment ?: "plugin"
            if (name.lowercase(Locale.ROOT).endsWith(PluginsBackup.EXTENSION)) {
                restoreBackup(uri)
                consumed = true
                continue
            }
            if (install(uri, name, 0)) {
                consumed = true
            }
        }
        return consumed
    }

    private fun resolveUris(intent: Intent): List<Uri> {
        when (intent.action) {
            Intent.ACTION_VIEW -> return listOfNotNull(intent.data)
            Intent.ACTION_SEND -> {
                val stream = intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
                if (stream is Uri) return listOf(stream)
                val clip = intent.clipData
                if (clip != null && clip.itemCount > 0) {
                    return (0 until clip.itemCount).mapNotNull { clip.getItemAt(it).uri }
                }
                return emptyList()
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                val list = ArrayList<Uri>()
                intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)?.let { list.addAll(it) }
                val clip = intent.clipData
                if (clip != null) {
                    for (i in 0 until clip.itemCount) {
                        clip.getItemAt(i).uri?.let { list.add(it) }
                    }
                }
                return list
            }
            else -> return emptyList()
        }
    }

    private fun displayName(uri: Uri): String? {
        return try {
            ApplicationLoader.applicationContext.contentResolver
                .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
        } catch (e: Exception) {
            FileLog.e(e)
            null
        }
    }

    private fun install(uri: Uri, displayName: String, attempt: Int): Boolean {
        // Names outside the plugin registry are not ours: let the caller keep
        // handling the intent instead of swallowing it and showing an empty UI.
        if (!PluginFormat.isPluginName(displayName)) {
            return false
        }
        val tempDir = File(ApplicationLoader.getFilesDirFixed(), "temp").apply { mkdirs() }
        val safeName = displayName.substringAfterLast('/').substringAfterLast('\\').ifBlank { "plugin" }
        val originalFile = File(tempDir, "incoming_${System.currentTimeMillis()}_$safeName")
        // Copying and sniffing can take a while for archives, so never do it on
        // the UI thread (a blocking copy here showed up as a black launch).
        PluginsController.runOnPluginsQueue(Runnable {
            try {
                copyUriToFile(uri, originalFile)
            } catch (e: Exception) {
                FileLog.e("Cannot read plugin from $uri", e)
                originalFile.delete()
                AndroidUtilities.runOnUIThread {
                    val fragment = LaunchActivity.getSafeLastFragment()
                    if (fragment != null && AndroidUtilities.isActivityRunning(fragment.parentActivity)) {
                        BulletinFactory.of(fragment)
                            .createSimpleBulletin(R.raw.error, LocaleController.getString(R.string.ErrorOccurred))
                            .show()
                    }
                }
                return@Runnable
            }
            val detected = try {
                PluginPackage.detectKind(originalFile)
            } catch (t: Throwable) {
                FileLog.e("Cannot inspect plugin from $uri", t)
                PluginPackage.Kind.UNKNOWN
            }
            if (detected == PluginPackage.Kind.UNKNOWN) {
                originalFile.delete()
                return@Runnable
            }
            AndroidUtilities.runOnUIThread {
                presentInstallDialog(originalFile, attempt)
            }
        })
        return true
    }

    /**
     * Waits for a resumed fragment before opening the sheet. The old code
     * reported the intent as handled while still retrying and could present the
     * dialog into a paused activity, which produced a blank screen.
     */
    private fun presentInstallDialog(file: File, attempt: Int) {
        val fragment = LaunchActivity.getSafeLastFragment()
        val usable = fragment != null &&
                !fragment.isFinished &&
                !fragment.isPaused &&
                AndroidUtilities.isActivityRunning(fragment.parentActivity)
        if (!usable) {
            if (attempt < MAX_FRAGMENT_RETRIES) {
                AndroidUtilities.runOnUIThread({ presentInstallDialog(file, attempt + 1) }, RETRY_DELAY_MS)
            } else {
                file.delete()
            }
            return
        }
        PluginsController.getInstance().showInstallDialog(fragment, file.absolutePath, false)
    }

    private fun restoreBackup(uri: Uri) {
        val tempDir = File(ApplicationLoader.getFilesDirFixed(), "temp")
        if (!tempDir.exists()) tempDir.mkdirs()
        val tempFile = File(tempDir, "plugins_restore_${System.currentTimeMillis()}${PluginsBackup.EXTENSION}")
        PluginsController.runOnPluginsQueue(Runnable {
            var restored = false
            try {
                copyUriToFile(uri, tempFile)
                restored = PluginsBackup.restore(tempFile)
            } catch (e: Exception) {
                FileLog.e(e)
            } finally {
                tempFile.delete()
            }
            AndroidUtilities.runOnUIThread {
                val fragment = LaunchActivity.getSafeLastFragment()
                if (fragment != null && AndroidUtilities.isActivityRunning(fragment.parentActivity)) {
                    BulletinFactory.of(fragment)
                        .createSimpleBulletin(
                            if (restored) R.raw.info else R.raw.error,
                            LocaleController.getString(if (restored) R.string.PluginRestoreDone else R.string.ErrorOccurred),
                        )
                        .show()
                }
            }
        })
    }

    private fun copyUriToFile(uri: Uri, target: File) {
        if ("file".equals(uri.scheme, true)) {
            val direct = uri.path?.let { File(it) }
            if (direct != null && direct.canRead()) {
                direct.inputStream().use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
                return
            }
        }
        val input = ApplicationLoader.applicationContext.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Unable to open plugin stream")
        input.use { source ->
            target.outputStream().use { output -> source.copyTo(output) }
        }
    }
}
