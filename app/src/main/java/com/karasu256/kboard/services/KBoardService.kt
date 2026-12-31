package com.karasu256.kboard.services

import android.content.Context
import android.inputmethodservice.InputMethodService
import android.view.View
import android.view.inputmethod.EditorInfo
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
import com.karasu256.kboard.data.KeyboardType
import com.karasu256.kboard.features.emoji.EmojiHistory
import com.karasu256.kboard.features.ime.DefaultInputFieldPolicy
import com.karasu256.kboard.features.keyboard.registeredKeyboards
import com.karasu256.kboard.ui.screens.KeyboardScreen
import com.karasu256.kboard.ui.theme.KBoardTheme

class KBoardService(
    private val fieldPolicy: InputFieldPolicy<EditorInfo> = DefaultInputFieldPolicy,
    private val keyboardProvider: (Context) -> List<IKeyboard> = ::registeredKeyboards,
) : InputMethodService(), SavedStateRegistryOwner {
    private val stateController = SavedStateRegistryController.create(this)
    override val savedStateRegistry get() = stateController.savedStateRegistry
    override val lifecycle = LifecycleRegistry(this)
    private val inputMethods by lazy { getSystemService(InputMethodManager::class.java) }
    private val keyboards by lazy { keyboardProvider(applicationContext) }
    private var type by mutableStateOf(KeyboardType.Japanese)
    private val keyboard get() = keyboards.first { it.type == type }
    private var returnType by mutableStateOf<KeyboardType?>(null)
    private val io by lazy {
        val preferences = getSharedPreferences("emoji", MODE_PRIVATE)
        KeyboardIOService(
            inputMethod = this,
            history = EmojiHistory(
                read = { preferences.getString("recent", null) },
                write = { preferences.edit().putString("recent", it).apply() },
            ),
        )
    }

    override fun onCreate() {
        super.onCreate()
        stateController.performRestore(null)
        typeOf(inputMethods.currentInputMethodSubtype)?.let { type = it }
        lifecycle.currentState = Lifecycle.State.CREATED
        window.window?.decorView?.apply {
            setViewTreeLifecycleOwner(this@KBoardService)
            setViewTreeSavedStateRegistryOwner(this@KBoardService)
        }
    }

    override fun onCreateInputView(): View = ComposeView(this).apply {
        setContent {
            key(io.generation) {
                KBoardTheme {
                    KeyboardScreen(
                        type = type,
                        onChangeLayout = ::switchToNextKeyboard,
                        onNumbers = ::openNumbers,
                        onReturn = if (returnType != null) ::returnFromNumbers else null,
                        composing = io.composing,
                        suggestions = io.suggestions,
                        recent = io.recent,
                        onKey = io::input,
                        onSelect = io::select,
                    )
                }
            }
        }
    }

    override fun onStartInputView(info: EditorInfo, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        io.start(keyboard, fieldPolicy.resolve(info))
    }

    private fun typeOf(subtype: InputMethodSubtype?): KeyboardType? =
        keyboards.firstOrNull { it.type.languageTag == subtype?.languageTag }?.type

    override fun onCurrentInputMethodSubtypeChanged(newSubtype: InputMethodSubtype?) {
        super.onCurrentInputMethodSubtypeChanged(newSubtype)
        typeOf(newSubtype)?.let(::switchKeyboard)
    }

    private fun switchToNextKeyboard() {
        val next = (keyboards.indexOf(keyboard) + 1) % keyboards.size
        switchKeyboard(keyboards[next].type)
    }

    private fun openNumbers() {
        val previous = type
        switchKeyboard(KeyboardType.UsQwerty)
        returnType = previous
    }

    private fun returnFromNumbers() {
        returnType?.let(::switchKeyboard)
    }

    private fun switchKeyboard(next: KeyboardType) {
        returnType = null
        type = next
        if (isInputViewShown) io.switchTo(keyboard)
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        io.finish()
        returnType?.let {
            type = it
            returnType = null
        }
        super.onFinishInputView(finishingInput)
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
        io.close()
        lifecycle.currentState = Lifecycle.State.DESTROYED
    }
}
