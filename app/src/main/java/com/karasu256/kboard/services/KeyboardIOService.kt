package com.karasu256.kboard.services

import android.inputmethodservice.InputMethodService
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.KeyEvent
import android.view.inputmethod.InputConnection
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.karasu256.kboard.api.IKeyboard
import com.karasu256.kboard.data.InputCapabilities
import com.karasu256.kboard.data.Key
import com.karasu256.kboard.data.KeyboardResult
import com.karasu256.kboard.data.RecentEmoji
import com.karasu256.kboard.data.Suggestion
import com.karasu256.kboard.features.emoji.EmojiHistory
import com.karasu256.kboard.features.keyboard.KeyboardSession
import java.util.concurrent.Executors

internal class KeyboardIOService(
    private val inputMethod: InputMethodService,
    private val history: EmojiHistory,
    private val symbolHistory: EmojiHistory,
) : AutoCloseable {
    private val worker = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private var session: KeyboardSession? = null
    private lateinit var keyboard: IKeyboard
    private var capabilities = InputCapabilities(allowConversion = false, allowHistory = false)
    private var deletedWord: String? = null
    private var pending = 0
    private var revision = 0
    private var precedingText = ""

    var started = false
        private set
    var converting by mutableStateOf(false)
        private set
    val busy get() = composing || pending > 0

    var generation by mutableStateOf(0)
        private set
    var composing by mutableStateOf(false)
        private set
    var suggestions by mutableStateOf(emptyList<Suggestion>())
        private set
    var prioritizable by mutableStateOf(false)
        private set
    var recent by mutableStateOf(RecentEmoji())
        private set
    var recentSymbols by mutableStateOf(RecentEmoji())
        private set

    fun start(keyboard: IKeyboard, capabilities: InputCapabilities) {
        this.capabilities = capabilities
        converting = capabilities.allowConversion
        recent = if (capabilities.allowHistory) history.recent else RecentEmoji()
        recentSymbols = if (capabilities.allowHistory) symbolHistory.recent else RecentEmoji()
        open(keyboard)
    }

    fun switchTo(keyboard: IKeyboard) {
        inputMethod.currentInputConnection?.finishComposingText()
        open(keyboard)
    }

    fun input(key: Key) = dispatch(key) { it.input(key) }

    fun select(suggestion: Suggestion) = dispatch(null) { it.select(suggestion) }

    fun prioritize(suggestion: Suggestion, delta: Int) = dispatch(null) { it.prioritize(suggestion, delta) }

    fun finish() {
        cancelRealTimeConvertion()
        generation++
        started = false
        deletedWord = null
        suggestions = emptyList()
        composing = false
        worker.execute(::closeSession)
    }

    override fun close() {
        finish()
        worker.shutdown()
    }

    private fun open(next: IKeyboard) {
        finish()
        keyboard = next
        started = true
        val field = capabilities
        worker.execute {
            try {
                next.open(field)
            } catch (error: LinkageError) {
                Log.w("KBoard", "Keyboard driver unavailable on this device", error)
            } catch (error: Exception) {
                Log.w("KBoard", "Could not open the keyboard", error)
            }
            session = KeyboardSession(next)
        }
    }

    private fun closeSession() {
        val previous = session
        session = null
        previous?.close()
    }

    private fun dispatch(fallback: Key?, operation: (KeyboardSession) -> KeyboardResult?) {
        val target = generation
        val connection = inputMethod.currentInputConnection ?: return
        cancelRealTimeConvertion()
        pending++
        worker.execute {
            var deletion: String? = null
            val result = try {
                session?.let { active ->
                    val result = operation(active)
                    if (fallback == Key.DeleteWord && result == null && connection.getSelectedText(0)
                            .isNullOrEmpty()
                    ) {
                        val before = connection.getTextBeforeCursor(256, 0)?.toString().orEmpty()
                        deletion = active.previousWord(before)
                    }
                    result
                }
            } catch (error: Exception) {
                Log.w("KBoard", "Input session failed", error)
                closeSession()
                null
            }
            main.post {
                pending--
                if (target == generation) connection.output(fallback, result, deletion)
            }
        }
    }

    private fun InputConnection.output(fallback: Key?, result: KeyboardResult?, deletion: String?) {
        if (result == null && fallback == null) return
        if (result == null && fallback == Key.Undo && composing) return
        val restore = deletedWord
        deletedWord = null
        beginBatchEdit()
        try {
            if (result != null) {
                if (!apply(result)) return
                if (fallback is Key.Text || fallback == Key.Backspace || fallback == Key.ModifyKana) {
                    requestRealTimeConvertion(result.reading)
                }
            } else if (composing) {
                finishComposingText()
                composing = false
                suggestions = emptyList()
            }
            if (fallback is Key.Emoji) {
                commitEmoji(fallback.glyph)
            } else if (fallback is Key.Symbol) {
                commitSymbol(fallback.glyph)
            } else if (fallback is Key.Paste) {
                commitText(fallback.text, 1)
            } else if (result == null || fallback == Key.Left || fallback == Key.Right) {
                sendFallback(fallback, deletion, restore)
            }
        } finally {
            endBatchEdit()
        }
    }

    private fun requestRealTimeConvertion(reading: String) {
        if (reading.isEmpty()) return
        val driver = keyboard.realTimeConvertionDriver ?: return
        val target = revision
        driver.convert(reading, precedingText) { converted ->
            main.post {
                if (target == revision) dispatchRealTimeConvertion(reading, converted)
            }
        }
    }

    private fun dispatchRealTimeConvertion(reading: String, converted: String) {
        val target = revision
        val connection = inputMethod.currentInputConnection ?: return
        worker.execute {
            val result = session?.overlay(reading, converted) ?: return@execute
            main.post {
                if (target == revision) connection.output(null, result, null)
            }
        }
    }

    private fun cancelRealTimeConvertion() {
        revision++
        if (::keyboard.isInitialized) keyboard.realTimeConvertionDriver?.cancel()
    }

    private fun InputConnection.apply(result: KeyboardResult): Boolean {
        val edit = result.edit
        if (edit.replaces.isNotEmpty() && !deleteMatchingSuffix(edit.replaces)) {
            open(keyboard)
            return false
        }
        if (!composing) precedingText = getTextBeforeCursor(40, 0)?.toString().orEmpty()
        precedingText = (precedingText + edit.committed).takeLast(40)
        keyboard.output(
            edit,
            commit = { commitText(it, 1) },
            compose = { setComposingText(it, 1) },
        )
        composing = edit.composing.isNotEmpty()
        suggestions = result.suggestions
        prioritizable = keyboard.candidatePriority != null
        return true
    }

    private fun InputConnection.commitEmoji(glyph: String) {
        if (commitText(glyph, 1) && capabilities.allowHistory) {
            history.record(glyph)
            recent = history.recent
        }
    }

    private fun InputConnection.commitSymbol(glyph: String) {
        if (commitText(glyph, 1) && capabilities.allowHistory) {
            symbolHistory.record(glyph)
            recentSymbols = symbolHistory.recent
        }
    }

    private fun InputConnection.sendFallback(key: Key?, deletion: String?, restore: String?) {
        when (key) {
            is Key.Text -> commitText(key.value, 1)
            is Key.Roman -> commitText(key.value, 1)
            Key.Backspace -> inputMethod.sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
            Key.DeleteWord -> {
                if (!getSelectedText(0).isNullOrEmpty()) {
                    commitText("", 1)
                } else if (!deletion.isNullOrEmpty() && deleteMatchingSuffix(deletion) && capabilities.allowHistory) {
                    deletedWord = deletion
                }
            }

            Key.Undo -> {
                if (restore != null) commitText(restore, 1)
                else performContextMenuAction(android.R.id.undo)
            }

            Key.Space -> inputMethod.sendKeyChar(' ')
            Key.Enter -> inputMethod.sendKeyChar('\n')
            Key.Left -> inputMethod.sendDownUpKeyEvents(KeyEvent.KEYCODE_DPAD_LEFT)
            Key.Right -> inputMethod.sendDownUpKeyEvents(KeyEvent.KEYCODE_DPAD_RIGHT)
            else -> Unit
        }
    }

    private fun InputConnection.deleteMatchingSuffix(text: String): Boolean {
        if (!getSelectedText(0).isNullOrEmpty()) return false
        if (getTextBeforeCursor(text.length, 0)?.toString() != text) return false
        return deleteSurroundingText(text.length, 0)
    }
}
