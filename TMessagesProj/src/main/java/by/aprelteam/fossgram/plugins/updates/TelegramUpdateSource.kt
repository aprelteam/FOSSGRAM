/*

 This is the source code of FOSSGRAM for Android.

 Adapted from exteraGram (plugins/updates). The SDK auto-update search uses a
 FOSSGRAM-local search helper, so only the download plumbing is kept.

*/

package by.aprelteam.fossgram.plugins.updates

import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.DownloadController
import org.telegram.messenger.FileLoader
import org.telegram.messenger.FileLog
import org.telegram.messenger.MessageObject
import org.telegram.tgnet.TLRPC
import org.telegram.tlgen.*
import java.io.File

object TelegramUpdateSource {

    @JvmStatic
    fun search(
        account: Int,
        query: String,
        callback: (TLGen_messages_Messages_channelMessages?, TLRPC.TL_error?) -> Unit,
    ) {
        // Remote SDK updates are not published for FOSSGRAM yet.
        AndroidUtilities.runOnUIThread { callback(null, null) }
    }

    class Download {
        private var listener: DownloadController.FileDownloadProgressListener? = null

        fun start(account: Int, message: TLRPC.Message, document: TLRPC.Document, callback: (File?) -> Unit) {
            if (listener != null) return
            val loader = FileLoader.getInstance(account)
            val file = loader.getPathToAttach(document, true)
            if (file.isFile) {
                callback(file)
                return
            }

            val controller = DownloadController.getInstance(account)
            val messageObject = MessageObject(account, message, false, true)
            val tag = controller.generateObserverTag()
            val observer = object : DownloadController.FileDownloadProgressListener {
                private val stalled = Runnable {
                    if (listener !== this) return@Runnable
                    FileLog.e("Update download stalled: ${FileLoader.getAttachFileName(document)}")
                    finish(null)
                    loader.cancelLoadFile(document)
                }

                fun resetStallTimer() {
                    AndroidUtilities.cancelRunOnUIThread(stalled)
                    AndroidUtilities.runOnUIThread(stalled, STALL_TIMEOUT_MS)
                }

                fun finish(downloaded: File?) {
                    if (listener !== this) return
                    listener = null
                    AndroidUtilities.cancelRunOnUIThread(stalled)
                    controller.removeLoadingFileObserver(this)
                    callback(downloaded)
                }

                override fun onFailedDownload(fileName: String, canceled: Boolean) = finish(null)
                override fun onSuccessDownload(fileName: String) = finish(loader.getPathToAttach(document, true))
                override fun onProgressDownload(fileName: String, downloadSize: Long, totalSize: Long) {
                    if (listener === this) resetStallTimer()
                }

                override fun onProgressUpload(fileName: String, uploadedSize: Long, totalSize: Long, isEncrypted: Boolean) = Unit
                override fun getObserverTag(): Int = tag
            }
            listener = observer
            try {
                observer.resetStallTimer()
                controller.addLoadingFileObserver(FileLoader.getAttachFileName(document), messageObject, observer)
                loader.loadFile(document, messageObject, FileLoader.PRIORITY_NORMAL, 0)
            } catch (e: Exception) {
                FileLog.e(e)
                observer.finish(null)
            }
        }

        private companion object {
            const val STALL_TIMEOUT_MS = 90_000L
        }
    }
}
