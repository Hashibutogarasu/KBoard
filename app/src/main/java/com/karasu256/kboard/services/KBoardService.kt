package com.karasu256.kboard.services

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.view.inputmethod.InputMethodSubtype
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.karasu256.kboard.R
import com.karasu256.kboard.api.IKeyboard
import com.karasu256.kboard.api.InputFieldPolicy
import com.karasu256.kboard.data.ConversionDriver
import com.karasu256.kboard.data.InputCapabilities
import com.karasu256.kboard.data.KeyboardType
import com.karasu256.kboard.features.clipboard.ClipboardHistory
import com.karasu256.kboard.features.ime.DefaultInputFieldPolicy
import com.karasu256.kboard.features.keyboard.ExternalAction
import com.karasu256.kboard.features.keyboard.ExternalKeyboard
import com.karasu256.kboard.features.keyboard.registeredKeyboards
import com.karasu256.kboard.features.settings.appSettings
import com.karasu256.kboard.ui.activities.SettingsActivity
import com.karasu256.kboard.ui.components.KeyboardNotice
import com.karasu256.kboard.ui.screens.ExternalKeyboardOverlay
import com.karasu256.kboard.ui.screens.KeyboardScreen
import com.karasu256.kboard.ui.theme.KBoardTheme
import com.karasu256.kboard.ui.util.englishConversionText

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
    private var typeBeforeEmail: KeyboardType? = null
    private var conversionNotice by mutableStateOf<Boolean?>(null)
    private var connected by mutableStateOf(false)
    private var typed by mutableStateOf(false)
    private val external get() = connected || typed
    private val consumedKeys = mutableSetOf<Int>()
    private val io by lazy {
        KeyboardIOService(
            inputMethod = this,
            history = appSettings.emojiHistory,
            symbolHistory = appSettings.symbolHistory,
        )
    }

    private val clipboard by lazy { ClipboardHistory(getSystemService(ClipboardManager::class.java)) }

    override fun onCreate() {
        super.onCreate()
        clipboard.refresh()
        stateController.performRestore(null)
        typeOf(inputMethods.currentInputMethodSubtype)?.let { type = it }
        connected = ExternalKeyboard.isConnected(resources.configuration)
        lifecycle.currentState = Lifecycle.State.CREATED
        window.window?.decorView?.apply {
            setViewTreeLifecycleOwner(this@KBoardService)
            setViewTreeSavedStateRegistryOwner(this@KBoardService)
        }
    }

    override fun onCreateInputView(): View = ComposeView(this).apply {
        setContent {
            Box(
                Modifier.pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (event.changes.any { it.changedToDownIgnoreConsumed() }) conversionNotice =
                                null
                        }
                    }
                }) {
                key(io.generation) {
                    KBoardTheme {
                        if (external) {
                            val japanese = type == KeyboardType.Japanese && io.converting
                            ExternalKeyboardOverlay(
                                stringResource(if (japanese) R.string.kana_label else R.string.latin_mode_label)
                            )
                        } else {
                            KeyboardScreen(
                                type = type,
                                onChangeLayout = ::switchToNextKeyboard,
                                onNumbers = ::openNumbers,
                                onReturn = if (returnType != null) ::returnFromNumbers else null,
                                conversion = io.converting && appSettings.keyboard.saved &&
                                    appSettings.drivers.isEnabled(ConversionDriver.Mozc),
                                onToggleConversion = ::toggleConversion,
                                composing = io.composing,
                                suggestions = io.suggestions,
                                recent = io.recent,
                                recentSymbols = io.recentSymbols,
                                clips = clipboard.entries,
                                onClearClips = clipboard::clear,
                                onDeleteClip = clipboard::remove,
                                onSettings = ::openSettings,
                                onKey = io::input,
                                onSelect = io::select,
                            )
                        }
                    }
                }
                KBoardTheme {
                    KeyboardNotice(conversionNotice?.let { englishConversionText(it) }) {
                        conversionNotice = null
                    }
                }
            }
        }
    }

    override fun onStartInput(info: EditorInfo, restarting: Boolean) {
        super.onStartInput(info, restarting)
        consumedKeys.clear()
        if (!restarting) selectKeyboardFor(fieldPolicy.resolve(info))
        if (external) io.start(keyboard, fieldPolicy.resolve(info))
    }

    private fun selectKeyboardFor(capabilities: InputCapabilities) {
        typeBeforeEmail?.let {
            type = it
            typeBeforeEmail = null
        }
        if (capabilities.emailField && type != KeyboardType.UsQwerty) {
            typeBeforeEmail = type
            returnType = null
            type = KeyboardType.UsQwerty
        }
    }

    override fun onStartInputView(info: EditorInfo, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        clipboard.refresh()
        if (!external || !io.started) io.start(keyboard, fieldPolicy.resolve(info))
    }

    override fun onFinishInput() {
        if (external) io.finish()
        typed = false
        super.onFinishInput()
    }

    override fun onViewClicked(focusChanged: Boolean) {
        super.onViewClicked(focusChanged)
        conversionNotice = null
        if (!typed) return
        typed = false
        updateKeyboardMode()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        connected = ExternalKeyboard.isConnected(newConfig)
        super.onConfigurationChanged(newConfig)
        updateKeyboardMode()
    }

    override fun onEvaluateInputViewShown(): Boolean {
        val shown = super.onEvaluateInputViewShown()
        return external || shown
    }

    override fun onShowInputRequested(flags: Int, configChange: Boolean): Boolean {
        val shown = super.onShowInputRequested(flags, configChange)
        return external || shown
    }

    override fun onEvaluateFullscreenMode(): Boolean = !external && super.onEvaluateFullscreenMode()

    override fun onComputeInsets(outInsets: Insets) {
        super.onComputeInsets(outInsets)
        if (!external) return
        val height = window.window?.decorView?.height ?: return
        outInsets.contentTopInsets = height
        outInsets.visibleTopInsets = height
        outInsets.touchableInsets = Insets.TOUCHABLE_INSETS_REGION
        outInsets.touchableRegion.setEmpty()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        conversionNotice = null
        val editing =
            currentInputStarted && currentInputEditorInfo?.inputType != InputType.TYPE_NULL
        if (!editing || !ExternalKeyboard.isHardwareKey(event)) {
            if (external && keyCode == KeyEvent.KEYCODE_BACK) return false
            return super.onKeyDown(keyCode, event)
        }
        enterExternalMode()
        val action = ExternalKeyboard.translate(
            event,
            converting = type == KeyboardType.Japanese && io.converting &&
                appSettings.drivers.isEnabled(ConversionDriver.Mozc),
            composing = io.busy,
        ) ?: return super.onKeyDown(keyCode, event)
        when (action) {
            ExternalAction.Toggle -> if (event.repeatCount == 0) switchToNextKeyboard()
            is ExternalAction.Select -> if (type != action.type) switchKeyboard(action.type)
            is ExternalAction.Input -> io.input(action.key)
        }
        consumedKeys += keyCode
        return true
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean =
        consumedKeys.remove(keyCode) || super.onKeyUp(keyCode, event)

    private fun enterExternalMode() {
        if (!external) {
            typed = true
            returnType?.let(::switchKeyboard)
            updateKeyboardMode()
        }
        if (!io.started) currentInputEditorInfo?.let { io.start(keyboard, fieldPolicy.resolve(it)) }
        if (!isInputViewShown) showKeyboardWindow()
    }

    private fun showKeyboardWindow() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) requestShowSelf(0) else showWindow(true)
    }

    private fun updateKeyboardMode() {
        updateFullscreenMode()
        updateInputViewShown()
        window.window?.decorView?.requestLayout()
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

    private fun openSettings() {
        requestHideSelf(0)
        startActivity(
            Intent(
                this, SettingsActivity::class.java
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    private fun toggleConversion() {
        if (!io.converting || !appSettings.drivers.isEnabled(ConversionDriver.Mozc)) return
        val settings = appSettings.keyboard
        settings.draft = !settings.saved
        settings.save()
        conversionNotice = settings.saved
        io.switchTo(keyboard)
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
        typeBeforeEmail = null
        type = next
        if (isInputViewShown || io.started) io.switchTo(keyboard)
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        io.finish()
        conversionNotice = null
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
        clipboard.close()
        lifecycle.currentState = Lifecycle.State.DESTROYED
    }
}
