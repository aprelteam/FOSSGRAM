/*
 * FOSSGRAM JavaScript plugin runtime.
 *
 * One InuRuntime owns exactly one QuickJS context. Every entry into the context
 * happens on the engine's JsThread: evaluation, host callbacks, timers, async
 * completions and promise-job pumping. The host bridge itself is a single
 * `__inu_host(op, json)` function returning a JSON envelope; that keeps the JNI
 * surface small and lets the prelude expose ordinary JavaScript values.
 */

package by.aprelteam.fossgram.plugins.js

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.text.InputType
import android.widget.EditText
import android.widget.Toast
import by.aprelteam.fossgram.plugins.PluginsController
import org.json.JSONArray
import org.json.JSONObject
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.FileLog
import org.telegram.messenger.LocaleController
import org.telegram.messenger.R
import org.telegram.messenger.Utilities
import org.telegram.messenger.browser.Browser
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.LaunchActivity
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.max

internal class InuRuntime(
    val pluginId: String,
    val pluginName: String,
    val pluginAuthor: String?,
    val pluginVersion: String?,
    val pluginDescription: String?,
    val fileName: String,
    private val thread: JsThread,
    private val onSettingsChanged: (String) -> Unit,
) : AutoCloseable {

    companion object {
        private const val MEMORY_LIMIT = 32L shl 20
        private const val INIT_DEADLINE_NANOS = 5_000_000_000L
        private const val MAX_RESPONSE_BYTES = 8L shl 20
        private const val FETCH_TIMEOUT_MS = 20_000
    }

    @Volatile
    var hasSettingsPage: Boolean = false
        private set

    @Volatile
    private var closed = false

    private var context: QuickJSContext? = null
    private val jobs = AtomicInteger()
    private val timerIds = AtomicInteger()
    private val timers = ConcurrentHashMap<Int, Long>()
    private val timerSeq = AtomicInteger()

    fun start(source: String) {
        thread.sync {
            val ctx = QuickJSContext(MEMORY_LIMIT, JsThread.JS_STACK_LIMIT)
            context = ctx
            try {
                ctx.registerFunction("__inu_host") { args ->
                    val op = args.getOrNull(0) ?: ""
                    val payload = args.getOrNull(1) ?: "null"
                    HostReturn.Str(handleHostCall(op, payload))
                }
                eval(ctx, InuPrelude.SOURCE, "<fossgram-inu>")
                eval(ctx, source, fileName)
                pump(ctx)
            } catch (t: Throwable) {
                context = null
                runCatching { ctx.close() }
                throw t
            }
        }
    }

    private fun eval(ctx: QuickJSContext, code: String, filename: String) {
        ctx.deadlineNanos = QuickJSContext.nativeNow() + INIT_DEADLINE_NANOS
        try {
            ctx.evaluate(code, filename)
        } finally {
            ctx.deadlineNanos = Long.MAX_VALUE
            if (ctx.interrupted) ctx.resetInterrupted()
        }
    }

    /** Reads the current settings page (or an empty page) as the renderer's JSON. */
    fun settingsSnapshot(): String {
        if (closed) return "{\"title\":\"\",\"items\":[],\"bottomText\":null}"
        return try {
            thread.sync {
                val ctx = context ?: return@sync "{\"title\":\"\",\"items\":[],\"bottomText\":null}"
                ctx.call("__inu_settings_items").string
                    ?: "{\"title\":\"\",\"items\":[],\"bottomText\":null}"
            }
        } catch (t: Throwable) {
            FileLog.e("JS plugin $pluginId failed to render settings", t)
            "{\"title\":\"\",\"items\":[],\"bottomText\":null}"
        }
    }

    /** Dispatches a native settings interaction; returns true when the item handled it. */
    fun dispatchSettingsEvent(elementId: String, event: String, valueJson: String): Boolean {
        if (closed) return false
        return try {
            thread.sync {
                val ctx = context ?: return@sync false
                val result = ctx.call("__inu_settings_event", listOf(elementId, event, valueJson))
                pump(ctx)
                result.string == "true"
            }
        } catch (t: Throwable) {
            FileLog.e("JS plugin $pluginId settings handler failed", t)
            false
        }
    }

    fun dispatchSettingsBottomButton(): Boolean {
        if (closed) return false
        return try {
            thread.sync {
                val ctx = context ?: return@sync false
                val result = ctx.call("__inu_settings_bottom")
                pump(ctx)
                result.string == "true"
            }
        } catch (t: Throwable) {
            FileLog.e("JS plugin $pluginId settings button failed", t)
            false
        }
    }

    fun dispatchAppVisibility(visible: Boolean) {
        if (closed) return
        thread.post {
            if (closed) return@post
            val ctx = context ?: return@post
            try {
                ctx.call("__inu_app_event", listOf(if (visible) "visible" else "background"))
                pump(ctx)
            } catch (t: Throwable) {
                FileLog.e("JS plugin $pluginId visibility handler failed", t)
            }
        }
    }

    private fun pump(ctx: QuickJSContext) {
        ctx.executePendingJobs { e ->
            FileLog.e("JS plugin $pluginId promise job failed: ${e.message}")
        }
    }

    private fun handleHostCall(op: String, payloadJson: String): String {
        val payload = try {
            JSONObject(payloadJson)
        } catch (_: Throwable) {
            JSONObject()
        }
        return try {
            when (op) {
                "info" -> value(JSONObject().apply {
                    put("id", pluginId)
                    put("name", pluginName)
                    put("version", pluginVersion ?: "1.0")
                    put("author", pluginAuthor ?: "")
                    put("description", pluginDescription ?: "")
                    put("appVersion", org.telegram.messenger.BuildVars.BUILD_VERSION_STRING)
                    put("sdkVersion", JavaScriptPluginsEngine.SDK_VERSION)
                    put("dataDir", JavaScriptPluginsEngine.pluginDataDir(pluginId).absolutePath)
                })

                "log" -> {
                    val level = payload.optString("level", "info")
                    val message = payload.optString("message", "")
                    when (level) {
                        "error" -> FileLog.e("JS[$pluginId] $message")
                        "warn" -> FileLog.w("JS[$pluginId] $message")
                        else -> FileLog.d("JS[$pluginId] $message")
                    }
                    value(null)
                }

                "storage.get" -> value(payload.optString("key").let { JsPluginStorage.get(pluginId, it) })
                "storage.set" -> {
                    JsPluginStorage.putAsync(pluginId, payload.optString("key"), payload.optString("value"))
                    value(null)
                }
                "storage.remove" -> {
                    JsPluginStorage.remove(pluginId, payload.optString("key"))
                    value(null)
                }
                "storage.clear" -> {
                    JsPluginStorage.clear(pluginId)
                    value(null)
                }
                "storage.key" -> {
                    val keys = JsPluginStorage.keys(pluginId)
                    val index = payload.optInt("index", -1)
                    value(keys.getOrNull(index))
                }
                "storage.length" -> value(JsPluginStorage.keys(pluginId).size)

                "settings.registered" -> {
                    hasSettingsPage = payload.optBoolean("value", false)
                    value(null)
                }
                "settings.invalidate" -> {
                    AndroidUtilities.runOnUIThread { onSettingsChanged(pluginId) }
                    value(null)
                }

                "toast" -> {
                    val text = payload.optString("text")
                    AndroidUtilities.runOnUIThread {
                        Toast.makeText(ApplicationLoader.applicationContext, text, Toast.LENGTH_SHORT).show()
                    }
                    value(null)
                }
                "bulletin" -> {
                    val text = payload.optString("text")
                    AndroidUtilities.runOnUIThread {
                        Toast.makeText(ApplicationLoader.applicationContext, text, Toast.LENGTH_LONG).show()
                    }
                    value("dismissed")
                }

                "clipboard.write" -> {
                    AndroidUtilities.addToClipboard(payload.optString("text"))
                    value(null)
                }
                "clipboard.read" -> value(readClipboard())

                "open.url" -> {
                    val url = payload.optString("url")
                    AndroidUtilities.runOnUIThread {
                        val activity = LaunchActivity.getLastFragment()?.parentActivity
                        if (activity != null) Browser.openUrl(activity, url)
                    }
                    value(null)
                }

                "random.uuid" -> value(UUID.randomUUID().toString())

                "timer.set" -> {
                    val delay = payload.optLong("delay", 0L)
                    val repeat = payload.optBoolean("repeat", false)
                    val id = timerIds.incrementAndGet()
                    timers[id] = timerSeq.incrementAndGet().toLong()
                    scheduleTimer(id, delay, repeat)
                    value(id)
                }
                "timer.clear" -> {
                    timers.remove(payload.optInt("id", -1))
                    value(null)
                }

                "ui.menu" -> asyncMenu(payload)
                "ui.dialog" -> asyncDialog(payload)
                "ui.chooser" -> asyncChooser(payload)
                "ui.prompt" -> asyncPrompt(payload)
                "ui.openPage" -> value(null)

                "fetch" -> asyncFetch(payload)

                else -> error("Unsupported host call: $op")
            }
        } catch (t: Throwable) {
            FileLog.e("JS plugin $pluginId host call '$op' failed", t)
            error(t.message ?: "Host call failed")
        }
    }

    private fun readClipboard(): String? {
        return try {
            val manager = ApplicationLoader.applicationContext
                .getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            manager?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString()
        } catch (t: Throwable) {
            FileLog.e("JS clipboard read failed", t)
            null
        }
    }

    private fun scheduleTimer(id: Int, delay: Long, repeat: Boolean) {
        val actual = max(if (repeat) 16L else 0L, delay)
        thread.postDelayed(actual) {
            if (closed || timers[id] == null) return@postDelayed
            val ctx = context ?: return@postDelayed
            try {
                ctx.call("__inu_timer", listOf(id.toString()))
                pump(ctx)
            } catch (t: Throwable) {
                FileLog.e("JS plugin $pluginId timer $id failed", t)
            }
            if (repeat && timers[id] != null) scheduleTimer(id, delay, true)
        }
    }

    // --------------------------------------------------------------- async UI

    private fun asyncMenu(payload: JSONObject): String {
        val items = payload.optJSONArray("items") ?: JSONArray()
        val labels = ArrayList<CharSequence>(items.length())
        for (i in 0 until items.length()) {
            labels.add(if (items.opt(i) is JSONObject) items.optJSONObject(i).optString("text") else items.optString(i))
        }
        return showItemsDialog(null, labels) { index -> index }
    }

    private fun asyncChooser(payload: JSONObject): String {
        val title = payload.optString("title")
        val items = payload.optJSONArray("items") ?: JSONArray()
        val labels = ArrayList<CharSequence>(items.length())
        for (i in 0 until items.length()) {
            val item = items.optJSONObject(i)
            labels.add(item?.optString("text") ?: items.optString(i))
        }
        val multiple = payload.optBoolean("multiple", false)
        if (!multiple) return showItemsDialog(title, labels) { index -> index }
        return showMultiChooser(title, labels)
    }

    private fun showItemsDialog(
        title: String?,
        labels: List<CharSequence>,
        map: (Int) -> Any?,
    ): String = beginAsync { resolve ->
        AndroidUtilities.runOnUIThread {
            val fragment = LaunchActivity.getLastFragment()
            val activity = fragment?.parentActivity
            if (activity == null) {
                resolve(false, "No active screen")
                return@runOnUIThread
            }
            val builder = AlertDialog.Builder(activity, fragment.resourceProvider)
            if (!title.isNullOrEmpty()) builder.setTitle(title)
            builder.setItems(labels.toTypedArray()) { _, which -> resolve(true, map(which)) }
            builder.setOnCancelListener { resolve(true, -1) }
            builder.show()
        }
    }

    private fun showMultiChooser(title: String?, labels: List<CharSequence>): String = beginAsync { resolve ->
        AndroidUtilities.runOnUIThread {
            val fragment = LaunchActivity.getLastFragment()
            val activity = fragment?.parentActivity
            if (activity == null) {
                resolve(false, "No active screen")
                return@runOnUIThread
            }
            val checked = BooleanArray(labels.size)
            val builder = android.app.AlertDialog.Builder(activity)
            if (!title.isNullOrEmpty()) builder.setTitle(title)
            builder.setMultiChoiceItems(labels.toTypedArray(), checked) { _, which, value ->
                checked[which] = value
            }
            builder.setPositiveButton(LocaleController.getString(R.string.Done)) { _, _ ->
                val result = JSONArray()
                checked.forEachIndexed { index, value -> if (value) result.put(index) }
                resolve(true, result)
            }
            builder.setNegativeButton(LocaleController.getString(R.string.Cancel)) { _, _ -> resolve(true, JSONArray()) }
            builder.setOnCancelListener { resolve(true, JSONArray()) }
            builder.show()
        }
    }

    private fun asyncDialog(payload: JSONObject): String {
        val title = payload.optString("title").ifBlank { pluginName }
        val message = payload.optString("message")
        val positive = payload.optString("positive").ifBlank { LocaleController.getString(R.string.OK) }
        val negative = payload.optString("negative")
        val neutral = payload.optString("neutral")
        return beginAsync { resolve ->
            AndroidUtilities.runOnUIThread {
                val fragment = LaunchActivity.getLastFragment()
                val activity = fragment?.parentActivity
                if (activity == null) {
                    resolve(false, "No active screen")
                    return@runOnUIThread
                }
                val builder = AlertDialog.Builder(activity, fragment.resourceProvider)
                builder.setTitle(title)
                if (message.isNotEmpty()) builder.setMessage(message)
                builder.setPositiveButton(positive) { _, _ -> resolve(true, "positive") }
                if (!negative.isEmpty()) builder.setNegativeButton(negative) { _, _ -> resolve(true, "negative") }
                if (!neutral.isEmpty()) builder.setNeutralButton(neutral) { _, _ -> resolve(true, "neutral") }
                builder.setOnCancelListener { resolve(true, "dismissed") }
                builder.show()
            }
        }
    }

    private fun asyncPrompt(payload: JSONObject): String {
        val title = payload.optString("title")
        val hintText = payload.optString("hint")
        val initial = payload.optString("value")
        return beginAsync { resolve ->
            AndroidUtilities.runOnUIThread {
                val fragment = LaunchActivity.getLastFragment()
                val activity = fragment?.parentActivity
                if (activity == null) {
                    resolve(false, "No active screen")
                    return@runOnUIThread
                }
                val editText = EditText(activity).apply {
                    setText(initial)
                    setSelection(text.length)
                    if (hintText.isNotEmpty()) hint = hintText
                    inputType = InputType.TYPE_CLASS_TEXT
                }
                val builder = AlertDialog.Builder(activity, fragment.resourceProvider)
                    .setTitle(title)
                    .setView(editText)
                    .setPositiveButton(LocaleController.getString(R.string.Done)) { _, _ ->
                        resolve(true, editText.text?.toString() ?: "")
                    }
                    .setNegativeButton(LocaleController.getString(R.string.Cancel)) { _, _ -> resolve(true, null) }
                builder.setOnCancelListener { resolve(true, null) }
                builder.show()
            }
        }
    }

    private fun beginAsync(block: ((Boolean, Any?) -> Unit) -> Unit): String {
        val job = jobs.incrementAndGet()
        val resolve: (Boolean, Any?) -> Unit = { ok, result ->
            thread.post {
                if (!closed) {
                    val ctx = context
                    if (ctx != null) {
                        try {
                            ctx.call("__inu_resolve", listOf(job.toString(), if (ok) "1" else "0", encode(result)))
                            pump(ctx)
                        } catch (t: Throwable) {
                            FileLog.e("JS plugin $pluginId async completion failed", t)
                        }
                    }
                }
            }
        }
        block(resolve)
        return JSONObject().put("async", true).put("job", job).toString()
    }

    // ---------------------------------------------------------------- fetch

    private fun asyncFetch(payload: JSONObject): String {
        val url = payload.optString("url")
        val method = payload.optString("method", "GET").ifBlank { "GET" }
        val body = payload.optString("body", "").takeIf { payload.has("body") && !payload.isNull("body") }
        val headers = payload.optJSONObject("headers")
        val job = jobs.incrementAndGet()

        val complete: (Boolean, Any?) -> Unit = { ok, result ->
            thread.post {
                if (!closed) {
                    context?.let { ctx ->
                        try {
                            ctx.call("__inu_resolve", listOf(job.toString(), if (ok) "1" else "0", encode(result)))
                            pump(ctx)
                        } catch (t: Throwable) {
                            FileLog.e("JS plugin $pluginId fetch completion failed", t)
                        }
                    }
                }
            }
        }

        Utilities.globalQueue.postRunnable {
            var connection: HttpURLConnection? = null
            try {
                val parsed = URL(url)
                if (parsed.protocol != "http" && parsed.protocol != "https") {
                    throw IllegalArgumentException("Only http(s) URLs are allowed")
                }
                connection = (parsed.openConnection() as HttpURLConnection).apply {
                    requestMethod = method
                    connectTimeout = FETCH_TIMEOUT_MS
                    readTimeout = FETCH_TIMEOUT_MS
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "FOSSGRAM/${org.telegram.messenger.BuildVars.BUILD_VERSION_STRING}")
                }
                if (headers != null) {
                    val keys = headers.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        connection.setRequestProperty(key, headers.optString(key))
                    }
                }
                if (body != null) {
                    connection.doOutput = true
                    connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                }
                val status = connection.responseCode
                val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                val text = stream?.use { input ->
                    val buffer = ByteArray(16 * 1024)
                    val output = java.io.ByteArrayOutputStream()
                    var total = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        total += read
                        if (total > MAX_RESPONSE_BYTES) break
                        output.write(buffer, 0, read)
                    }
                    output.toString("UTF-8")
                } ?: ""
                val responseHeaders = JSONObject()
                for ((key, values) in connection.headerFields) {
                    if (key == null) continue
                    responseHeaders.put(key, values.joinToString(", "))
                }
                complete(true, JSONObject().apply {
                    put("status", status)
                    put("statusText", connection.responseMessage ?: "")
                    put("url", connection.url.toString())
                    put("headers", responseHeaders)
                    put("text", text)
                })
            } catch (t: Throwable) {
                complete(false, t.message ?: "Network request failed")
            } finally {
                runCatching { connection?.disconnect() }
            }
        }
        return JSONObject().put("async", true).put("job", job).toString()
    }

    // -------------------------------------------------------------- shutdown

    override fun close() {
        if (closed) return
        closed = true
        timers.clear()
        try {
            thread.sync {
                val ctx = context ?: return@sync
                context = null
                try {
                    ctx.call("__inu_unload")
                    pump(ctx)
                } catch (t: Throwable) {
                    FileLog.e("JS plugin $pluginId unload handler failed", t)
                } finally {
                    runCatching { ctx.close() }.onFailure { FileLog.e(it) }
                }
            }
        } catch (t: Throwable) {
            FileLog.e("JS plugin $pluginId close failed", t)
            context = null
        }
    }

    private fun value(value: Any?): String {
        val obj = JSONObject()
        obj.put("value", value ?: JSONObject.NULL)
        return obj.toString()
    }

    private fun error(message: String): String {
        return JSONObject().put("error", message).toString()
    }

    private fun encode(value: Any?): String = when (value) {
        null -> "null"
        JSONObject.NULL -> "null"
        is String -> JSONObject.quote(value)
        is Number, is Boolean -> value.toString()
        is JSONObject, is JSONArray -> value.toString()
        else -> JSONObject.quote(value.toString())
    }

    @Suppress("unused")
    private fun activity(): Activity? = LaunchActivity.getLastFragment()?.parentActivity
}
