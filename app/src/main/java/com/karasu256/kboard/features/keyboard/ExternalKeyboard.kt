package com.karasu256.kboard.features.keyboard

import android.content.res.Configuration
import android.view.KeyEvent
import com.karasu256.kboard.data.Key
import com.karasu256.kboard.data.KeyboardType

internal sealed interface ExternalAction {
    data object Toggle : ExternalAction
    data class Select(val type: KeyboardType) : ExternalAction
    data class Input(val key: Key) : ExternalAction
}

internal object ExternalKeyboard {
    private val editingKeys = setOf(
        KeyEvent.KEYCODE_SPACE,
        KeyEvent.KEYCODE_ENTER,
        KeyEvent.KEYCODE_DEL,
        KeyEvent.KEYCODE_TAB,
        KeyEvent.KEYCODE_ESCAPE,
        KeyEvent.KEYCODE_SHIFT_LEFT,
        KeyEvent.KEYCODE_SHIFT_RIGHT,
        KeyEvent.KEYCODE_CTRL_LEFT,
        KeyEvent.KEYCODE_CTRL_RIGHT,
        KeyEvent.KEYCODE_ZENKAKU_HANKAKU,
        KeyEvent.KEYCODE_HENKAN,
        KeyEvent.KEYCODE_MUHENKAN,
        KeyEvent.KEYCODE_KATAKANA_HIRAGANA,
        KeyEvent.KEYCODE_KANA,
        KeyEvent.KEYCODE_EISU,
        KeyEvent.KEYCODE_LANGUAGE_SWITCH,
    )

    fun isConnected(configuration: Configuration) =
        configuration.keyboard == Configuration.KEYBOARD_QWERTY &&
            configuration.hardKeyboardHidden == Configuration.HARDKEYBOARDHIDDEN_NO

    fun isHardwareKey(event: KeyEvent): Boolean {
        val softFlags = KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_VIRTUAL_HARD_KEY
        if (event.flags and softFlags != 0 || event.isSystem) return false
        return event.isPrintingKey || event.keyCode in editingKeys
    }

    fun translate(event: KeyEvent, converting: Boolean, composing: Boolean): ExternalAction? {
        switching(event)?.let { return it }
        if (!converting || event.isCtrlPressed || event.isAltPressed || event.isMetaPressed) return null
        val character = event.unicodeChar
        if (character in '!'.code..'~'.code) {
            return ExternalAction.Input(Key.Roman(character.toChar().toString()))
        }
        if (!composing) return null
        val key = when (event.keyCode) {
            KeyEvent.KEYCODE_SPACE -> Key.Space
            KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> Key.Enter
            KeyEvent.KEYCODE_DEL -> Key.Backspace
            KeyEvent.KEYCODE_ESCAPE -> Key.DeleteWord
            KeyEvent.KEYCODE_DPAD_LEFT -> Key.Left
            KeyEvent.KEYCODE_DPAD_RIGHT -> Key.Right
            else -> return null
        }
        return ExternalAction.Input(key)
    }

    private fun switching(event: KeyEvent): ExternalAction? = when (event.keyCode) {
        KeyEvent.KEYCODE_ZENKAKU_HANKAKU, KeyEvent.KEYCODE_LANGUAGE_SWITCH -> ExternalAction.Toggle
        KeyEvent.KEYCODE_HENKAN, KeyEvent.KEYCODE_KATAKANA_HIRAGANA, KeyEvent.KEYCODE_KANA ->
            ExternalAction.Select(KeyboardType.Japanese)
        KeyEvent.KEYCODE_MUHENKAN, KeyEvent.KEYCODE_EISU -> ExternalAction.Select(KeyboardType.UsQwerty)
        KeyEvent.KEYCODE_SPACE -> ExternalAction.Toggle.takeIf { event.isCtrlPressed || event.isMetaPressed }
        KeyEvent.KEYCODE_GRAVE -> ExternalAction.Toggle.takeIf { event.isAltPressed }
        else -> null
    }
}
