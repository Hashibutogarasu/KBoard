package com.karasu256.kboard.features.ime

import android.content.ComponentName
import android.inputmethodservice.InputMethodService
import android.os.Build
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
import com.karasu256.kboard.features.keyboard.JapaneseKeyboard
import com.karasu256.kboard.features.keyboard.KeyboardSession
import com.karasu256.kboard.features.keyboard.UsQwertyKeyboard
import com.karasu256.kboard.ui.screens.KeyboardScreen
import com.karasu256.kboard.ui.theme.KBoardTheme
import java.util.Locale
import java.util.concurrent.Executors

abstract class KeyboardInputService(
    private val fieldPolicy: InputFieldPolicy<EditorInfo>,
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
            setViewTreeLifecycleOwner(this@KeyboardInputService)
            setViewTreeSavedStateRegistryOwner(this@KeyboardInputService)
        }
    }

    override fun onCreateInputView(): View = ComposeView(this).apply {
        setContent {
            key(generation) {
                KBoardTheme {
                    KeyboardScreen(
                        usQwerty = keyboard === UsQwertyKeyboard,
                        onChangeLayout = ::changeLayout,
                        composing = composing,
                        suggestions = suggestions,
                        recent = recent,
                        onKey = { key -> dispatch(key) { it.input(key) } },
                        onSelect = { candidate -> dispatch(null) { it.select(candidate) } },
                        onSwitch = { inputMethods.showInputMethodPicker() },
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
        startKeyboard(keyboardFor(inputMethods.currentInputMethodSubtype))
    }

    private fun keyboardFor(subtype: InputMethodSubtype?): IKeyboard =
        if (subtype?.languageTag == Locale.US.toLanguageTag()) UsQwertyKeyboard else JapaneseKeyboard()

    override fun onCurrentInputMethodSubtypeChanged(newSubtype: InputMethodSubtype?) {
        super.onCurrentInputMethodSubtypeChanged(newSubtype)
        if (!isInputViewShown) return
        currentInputConnection?.finishComposingText()
        startKeyboard(keyboardFor(newSubtype))
    }

    @Suppress("DEPRECATION")
    private fun changeLayout() {
        val component = ComponentName(this, javaClass)
        val method = inputMethods.enabledInputMethodList.firstOrNull { it.component == component } ?: return
        val target = if (keyboard === UsQwertyKeyboard) Locale.JAPAN else Locale.US
        val subtype = (0 until method.subtypeCount).asSequence()
            .map(method::getSubtypeAt)
            .firstOrNull { it.languageTag == target.toLanguageTag() } ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            switchInputMethod(method.id, subtype)
        } else {
            val token = window.window?.attributes?.token ?: return
            inputMethods.setInputMethodAndSubtype(token, method.id, subtype)
        }
    }

    protected abstract fun connectJapanese(keyboard: JapaneseKeyboard)

    private fun startKeyboard(next: IKeyboard) {
        resetSession()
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
                            startKeyboard(JapaneseKeyboard())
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
