/*

 This is the source code of FOSSGRAM for Android.

 Subset of exteraGram's AppUtils used by the plugin engine: logging, version
 comparison and stack-trace formatting.

*/

package by.aprelteam.fossgram.plugins.utils

import android.util.Log
import org.telegram.messenger.FileLog
import java.io.PrintWriter
import java.io.StringWriter

object AppUtils {

    @JvmStatic
    fun log(message: String?) {
        logInternal(message ?: "", null)
    }

    @JvmStatic
    fun log(throwable: Throwable?) {
        logInternal("", throwable)
    }

    @JvmStatic
    fun log(message: String?, throwable: Throwable?) {
        logInternal(message ?: "", throwable)
    }

    private fun logInternal(message: String, throwable: Throwable?) {
        try {
            val stack = Thread.currentThread().stackTrace
            var index = Math.min(5, stack.size - 1)
            index = Math.max(3, index)
            val element = stack[index]
            val className = element.className.substringAfterLast('.').substringAfterLast('$')
            val tag = "[$className]"
            val logMessage = "[${element.methodName}] $message"
            if (throwable != null) {
                Log.e(tag, logMessage, throwable)
                FileLog.e(tag + " " + logMessage, throwable)
            } else {
                Log.d(tag, logMessage)
                FileLog.d(tag + " " + logMessage)
            }
        } catch (_: Throwable) {
            if (throwable != null) {
                Log.e("Plugins", message, throwable)
                FileLog.e("Plugins: " + message, throwable)
            } else {
                Log.d("Plugins", message)
                FileLog.d("Plugins: " + message)
            }
        }
    }

    @JvmStatic
    fun stackTraceToString(throwable: Throwable): String {
        val writer = StringWriter()
        throwable.printStackTrace(PrintWriter(writer))
        return writer.toString()
    }

    @JvmStatic
    fun compareVersions(operator: String, version1: String?, version2: String?): Boolean {
        val cmp = compareVersionValues(version1 ?: "0", version2 ?: "0")
        return when (operator) {
            "==" -> cmp == 0
            ">" -> cmp > 0
            "<" -> cmp < 0
            ">=" -> cmp >= 0
            "<=" -> cmp <= 0
            else -> throw IllegalArgumentException("Unsupported operator: $operator")
        }
    }

    @JvmStatic
    fun compareVersions(operator: String, version1: Int, version2: Int): Boolean {
        val cmp = version1.compareTo(version2)
        return when (operator) {
            "==" -> cmp == 0
            ">" -> cmp > 0
            "<" -> cmp < 0
            ">=" -> cmp >= 0
            "<=" -> cmp <= 0
            else -> throw IllegalArgumentException("Unsupported operator: $operator")
        }
    }

    @JvmStatic
    fun compareVersionValues(version1: String, version2: String): Int {
        val parts1 = version1.split(".")
        val parts2 = version2.split(".")
        val maxLength = Math.max(parts1.size, parts2.size)
        for (i in 0 until maxLength) {
            val v1 = if (i < parts1.size) parts1[i].toInt() else 0
            val v2 = if (i < parts2.size) parts2[i].toInt() else 0
            if (v1 != v2) {
                return v1.compareTo(v2)
            }
        }
        return 0
    }
}
