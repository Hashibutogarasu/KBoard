package com.karasu256.kboard.services

import android.inputmethodservice.InputMethodService
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager
import android.view.inputmethod.InputMethodSubtype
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
import com.karasu256.kboard.api.IKeyboard
import com.karasu256.kboard.api.InputFieldPolicy
import com.karasu256.kboard.data.Key
import com.karasu256.kboard.data.KeyboardResult
import com.karasu256.kboard.data.RecentEmoji
import com.karasu256.kboard.data.Suggestion
import com.karasu256.kboard.features.emoji.EmojiHistory
import com.karasu256.kboard.features.ime.DefaultInputFieldPolicy
import com.karasu256.kboard.features.keyboard.JapaneseKeyboard
import com.karasu256.kboard.features.keyboard.KeyboardSession
import com.karasu256.kboard.features.keyboard.UsQwertyKeyboard
import com.karasu256.kboard.features.mozc.MozcDriver
import com.karasu256.kboard.features.mozc.MozcSuggestionDriver
import com.karasu256.kboard.mozc.MozcSession
import com.karasu256.kboard.ui.screens.KeyboardScreen
import com.karasu256.kboard.ui.theme.KBoardTheme
import java.util.Locale
import java.util.concurrent.Executors

class KBoardService(
    private val fieldPolicy: InputFieldPolicy<EditorInfo> = DefaultInputFieldPolicy,
) : InputMethodService(), SavedStateRegistryOwner {
    private val stateController = SavedStateRegistryController.create(this)
    override val savedStateRegistry get() = stateController.savedStateRegistry
    override val lifecycle = LifecycleRegistry(this)
    private val worker = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private val inputMethods by lazy { getSystemService(InputMethodManager::class.java) }
    private var session: KeyboardSession? = null
    private var keyboard by mutableStateOf<IKeyboard>(JapaneseKeyboard())
    private var allowConversion = false
    private var english = false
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
        english = inputMethods.currentInputMethodSubtype.isEnglish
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
                    KeyboardScreen(
                        usQwerty = keyboard === UsQwertyKeyboard,
                        onChangeLayout = { changeLanguage(!english) },
                        composing = composing,
                        suggestions = suggestions,
                        recent = recent,
                        onKey = { key -> dispatch(key) { it.input(key) } },
                        onSelect = { candidate -> dispatch(null) { it.select(candidate) } },
                    )
                }
            }
        }
    }

    override fun onStartInputView(info: EditorInfo, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        val capabilities = fieldPolicy.resolve(info)
        allowConversion = capabilities.allowConversion
        allowHistory = capabilities.allowHistory
        recent = if (allowHistory) history.recent else RecentEmoji()
        startKeyboard()
    }

    private val InputMethodSubtype?.isEnglish get() = this?.languageTag == Locale.US.toLanguageTag()

    override fun onCurrentInputMethodSubtypeChanged(newSubtype: InputMethodSubtype?) {
        super.onCurrentInputMethodSubtypeChanged(newSubtype)
        changeLanguage(newSubtype.isEnglish)
    }

    // Kept in the service because the system ignores switching to a subtype the user has not enabled.
    private fun changeLanguage(english: Boolean) {
        this.english = english
        if (!isInputViewShown) return
        currentInputConnection?.finishComposingText()
        startKeyboard()
    }

    private fun connectJapanese(keyboard: JapaneseKeyboard) {
        val mozc = MozcSession(applicationContext)
        keyboard.connect(MozcDriver(mozc), MozcSuggestionDriver(mozc))
    }

    private fun startKeyboard() {
        resetSession()
        val next = if (english) UsQwertyKeyboard else JapaneseKeyboard()
        keyboard = next
        if (next === UsQwertyKeyboard) return
        val convert = allowConversion
        worker.execute {
            if (convert && next is JapaneseKeyboard) {
                try {
                    connectJapanese(next)
                } catch (error: LinkageError) {
                    Log.w("KBoard", "Mozc unavailable on this device", error)
                } catch (error: Exception) {
                    Log.w("KBoard", "Could not start Mozc", error)
                }
            }
            session = KeyboardSession(next)
        }
    }

    private fun dispatch(fallback: Key?, operation: (KeyboardSession) -> KeyboardResult?) {
        if (keyboard === UsQwertyKeyboard) return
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
                            startKeyboard()
                            return@post
                        }
                        keyboard.output(
                            edit,
                            commit = { connection.commitText(it, 1) },
                            compose = { connection.setComposingText(it, 1) },
                        )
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
