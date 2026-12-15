/*
 * FOSSGRAM JavaScript plugin runtime.
 *
 * A QuickJS runtime is pinned to one thread with a large, known stack. QuickJS
 * measures recursion from the stack pointer it saw at creation, and a pooled
 * or reused thread makes that measurement wrong ("Maximum call stack size
 * exceeded" from a healthy script). HandlerThread has no stack-size constructor
 * and its default stack is too small, so every engine gets a plain Thread with
 * an 8 MB stack and its own Looper; QuickJS's own limit stays below it, which
 * turns an overflow into a catchable RangeError.
 */

package by.aprelteam.fossgram.plugins.js

import android.os.Handler
import android.os.Looper
import java.util.concurrent.CountDownLatch

internal class JsThread(name: String) {
    companion object {
        /** Real stack of the thread; QuickJSContext.maxStackBytes must stay below it. */
        const val STACK_SIZE = 8L shl 20

        /** Safe QuickJS limit for a context that only ever runs on this thread. */
        const val JS_STACK_LIMIT = 6L shl 20
    }

    private val ready = CountDownLatch(1)
    @Volatile
    private var handler: Handler? = null
    @Volatile
    private var stopped = false

    private val thread = Thread(null, {
        Looper.prepare()
        handler = Handler(Looper.myLooper()!!)
        ready.countDown()
        Looper.loop()
    }, name, STACK_SIZE)

    init {
        thread.isDaemon = true
        thread.start()
        ready.await()
    }

    val isCurrent: Boolean get() = Thread.currentThread() === thread

    val isAlive: Boolean get() = thread.isAlive && !stopped

    /** Runs [block] on the thread, after everything queued before it. */
    fun post(block: () -> Unit) {
        if (stopped) return
        handler?.post(block)
    }

    fun postDelayed(delayMs: Long, block: () -> Unit) {
        if (stopped) return
        handler?.postDelayed(block, maxOf(0L, delayMs))
    }

    /** Runs [block] on the thread and waits for it (inline when already there). */
    fun <T> sync(block: () -> T): T {
        if (isCurrent) return block()
        check(!stopped) { "JS thread stopped" }
        val done = CountDownLatch(1)
        var result: T? = null
        var error: Throwable? = null
        handler!!.post {
            try {
                result = block()
            } catch (t: Throwable) {
                error = t
            }
            done.countDown()
        }
        done.await()
        error?.let { throw it }
        @Suppress("UNCHECKED_CAST")
        return result as T
    }

    /** Stops the looper once queued (non-delayed) work has run; the thread then exits. */
    fun stop() {
        if (stopped) return
        stopped = true
        handler?.post { Looper.myLooper()?.quit() }
    }
}
