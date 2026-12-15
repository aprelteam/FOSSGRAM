/*

 This is the source code of FOSSGRAM for Android.

 Subset of exteraGram's ChatUtils used by the plugin engine.

*/

package by.aprelteam.fossgram.plugins.utils.chats

import org.telegram.messenger.FileLoader
import org.telegram.messenger.MessageObject
import java.io.File

object ChatUtils {

    @JvmStatic
    fun getInstance(): ChatUtils = this

    fun getPathToMessage(messageObject: MessageObject?): String? {
        if (messageObject == null) {
            return null
        }

        val fileLoader = FileLoader.getInstance(messageObject.currentAccount)
        var path: String?

        val owner = messageObject.messageOwner
        if (owner != null && !owner.attachPath.isNullOrEmpty()) {
            path = owner.attachPath
            if (File(path).exists()) {
                return path
            }
        }

        if (owner != null) {
            path = fileLoader.getPathToMessage(owner).toString()
            if (File(path).exists()) {
                return path
            }
        }

        val document = messageObject.document
        if (document != null) {
            path = fileLoader.getPathToAttach(document, false).toString()
            if (File(path).exists()) {
                return path
            }

            path = fileLoader.getPathToAttach(document, true).toString()
            if (File(path).exists()) {
                return path
            }
        }

        return null
    }
}
