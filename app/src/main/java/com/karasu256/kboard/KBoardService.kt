package com.karasu256.kboard

import android.inputmethodservice.InputMethodService
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.karasu256.kboard.driver.InputFieldPolicy
import com.karasu256.kboard.driver.Key
import com.karasu256.kboard.driver.KeyboardSession
import com.karasu256.kboard.driver.Suggestion
import com.karasu256.kboard.emoji.EmojiHistory
import com.karasu256.kboard.emoji.RecentEmoji
import com.karasu256.kboard.mozc.MozcSession
import java.util.concurrent.Executors

class KBoardService(
    private val fieldPolicy: InputFieldPolicy<EditorInfo> = DefaultInputFieldPolicy,
) : InputMethodService(), SavedStateRegistryOwner {
    private val stateController = SavedStateRegistryController.create(this)
    override val savedStateRegistry get() = stateController.savedStateRegistry
    override val lifecycle = LifecycleRegistry(this)
    private val worker = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private var session: KeyboardSession? = null
    private var generation by mutableStateOf(0)
    private var allowHistory = false
    private var deletedWord: String? = null
    private val history by lazy {
        val preferences = getSharedPreferences("emoji", MODE_PRIVATE)
        EmojiHistory(
            read = { preferences.getString("recent", null) },
            write = { preferences.edit().putString("recent", it).apply() },
        )
    }
    private var recent by mutableStateOf(RecentEmoji())
    private var composing by mutableStateOf(false)
    private var suggestions by mutableStateOf(emptyList<Suggestion>())

    override fun onCreate() {
        super.onCreate()
        stateController.performRestore(null)
        lifecycle.currentState = Lifecycle.State.CREATED
        window.window?.decorView?.apply {
            setViewTreeLifecycleOwner(this@KBoardService)
            setViewTreeSavedStateRegistryOwner(this@KBoardService)
        }
    }

    override fun onCreateInputView(): View = ComposeView(this).apply {
        setContent {
            key(generation) {
                KBoardTheme {
                    Keyboard(
                        composing = composing,
                        suggestions = suggestions,
                        recent = recent,
                        onKey = { key -> dispatch(key) { it.input(key) } },
                        onSelect = { candidate -> dispatch(null) { it.select(candidate) } },
                        onSwitch = { getSystemService(InputMethodManager::class.java).showInputMethodPicker() },
                    )
                }
            }
        }
    }

    override fun onStartInputView(info: EditorInfo, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        resetSession()
        val capabilities = fieldPolicy.resolve(info)
        allowHistory = capabilities.allowHistory
        recent = if (allowHistory) history.recent else RecentEmoji()
        if (capabilities.allowConversion) startConversion()
    }

    private fun startConversion() {
        worker.execute {
            try {
                val mozc = MozcSession(applicationContext)
                session = KeyboardSession(MozcDriver(mozc), MozcSuggestionDriver(mozc))
            } catch (error: LinkageError) {
                Log.w("KBoard", "Mozc unavailable on this device", error)
            } catch (error: Exception) {
                Log.w("KBoard", "Could not start Mozc", error)
            }
        }
    }

    private fun dispatch(fallback: Key?, operation: (KeyboardSession) -> KeyboardSession.Result?) {
        val target = generation
        val connection = currentInputConnection ?: return
        worker.execute {
            var deletion: String? = null
            val result = try {
                session?.let { active ->
                    val result = operation(active)
                    if (fallback == Key.DeleteWord && result == null && connection.getSelectedText(0).isNullOrEmpty()) {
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
                if (target != generation) return@post
                if (result == null && fallback == null) return@post
                if (result == null && fallback == Key.Undo && composing) return@post
                val restore = deletedWord
                deletedWord = null
                connection.beginBatchEdit()
                try {
                    if (result != null) {
                        val edit = result.edit
                        if (edit.replaces.isNotEmpty() && !connection.deleteMatchingSuffix(edit.replaces)) {
                            resetSession()
                            startConversion()
                            return@post
                        }
                        if (edit.committed.isNotEmpty()) connection.commitText(edit.committed, 1)
                        if (edit.composing.isNotEmpty() || edit.committed.isEmpty()) {
                            connection.setComposingText(edit.composing, 1)
                        }
                        composing = edit.composing.isNotEmpty()
                        suggestions = result.suggestions
                    } else if (composing) {
                        connection.finishComposingText()
                        composing = false
                        suggestions = emptyList()
                    }
                    if (fallback is Key.Emoji) {
                        if (connection.commitText(fallback.glyph, 1) && allowHistory) {
                            history.record(fallback.glyph)
                            recent = history.recent
                        }
                    } else if (result == null || fallback == Key.Left || fallback == Key.Right) {
                        when (fallback) {
                            is Key.Text -> connection.commitText(fallback.value, 1)
                            Key.Backspace -> sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
                            Key.DeleteWord -> {
                                val word = deletion
                                if (!connection.getSelectedText(0).isNullOrEmpty()) {
                                    connection.commitText("", 1)
                                } else if (!word.isNullOrEmpty() && connection.deleteMatchingSuffix(word) && allowHistory) {
                                    deletedWord = word
                                }
                            }
                            Key.Undo -> {
                                if (restore != null) connection.commitText(restore, 1)
                                else connection.performContextMenuAction(android.R.id.undo)
                            }
                            Key.Space -> sendKeyChar(' ')
                            Key.Enter -> sendKeyChar('\n')
                            Key.Left -> sendDownUpKeyEvents(KeyEvent.KEYCODE_DPAD_LEFT)
                            Key.Right -> sendDownUpKeyEvents(KeyEvent.KEYCODE_DPAD_RIGHT)
                            else -> Unit
                        }
                    }
                } finally {
                    connection.endBatchEdit()
                }
            }
        }
    }

    private fun InputConnection.deleteMatchingSuffix(text: String): Boolean {
        if (!getSelectedText(0).isNullOrEmpty()) return false
        if (getTextBeforeCursor(text.length, 0)?.toString() != text) return false
        return deleteSurroundingText(text.length, 0)
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        resetSession()
        super.onFinishInputView(finishingInput)
    }

    private fun resetSession() {
        generation++
        deletedWord = null
        suggestions = emptyList()
        composing = false
        worker.execute(::closeSession)
    }

    private fun closeSession() {
        val previous = session
        session = null
        previous?.close()
    }

    override fun onWindowShown() {
        super.onWindowShown()
        lifecycle.currentState = Lifecycle.State.RESUMED
    }

    override fun onWindowHidden() {
        lifecycle.currentState = Lifecycle.State.CREATED
        super.onWindowHidden()
    }

    override fun onDestroy() {
        super.onDestroy()
        resetSession()
        worker.shutdown()
        lifecycle.currentState = Lifecycle.State.DESTROYED
    }
}
