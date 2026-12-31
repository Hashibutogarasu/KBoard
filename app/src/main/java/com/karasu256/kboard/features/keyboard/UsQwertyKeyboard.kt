package com.karasu256.kboard.features.keyboard

import com.karasu256.kboard.api.IKeyboard
import com.karasu256.kboard.api.KeyboardDriver
import com.karasu256.kboard.api.SuggestionDriver
import com.karasu256.kboard.data.Edit
import com.karasu256.kboard.data.InputCapabilities
import com.karasu256.kboard.data.Key
import com.karasu256.kboard.data.KeyboardType

class UsQwertyKeyboard(
    private val conversionEnabled: () -> Boolean,
    private val connect: (InputCapabilities) -> Pair<KeyboardDriver, SuggestionDriver>,
) : IKeyboard {
    override val type = KeyboardType.UsQwerty
    override var driver: KeyboardDriver? = null
        private set
    override var suggestionDriver: SuggestionDriver? = null
        private set

    override fun open(capabilities: InputCapabilities) {
        if (!capabilities.allowConversion || !conversionEnabled()) return
        check(driver == null)
        val (keyboard, suggestions) = connect(capabilities)
        driver = keyboard
        suggestionDriver = suggestions
    }

    override fun input(key: Key): Edit? = driver?.input(key)

    override fun previousWord(beforeCursor: String): String? {
        val trimmed = beforeCursor.trimEnd()
        if (trimmed.isEmpty()) return beforeCursor.ifEmpty { null }
        return trimmed.takeLastWhile { !it.isWhitespace() } + beforeCursor.substring(trimmed.length)
    }

    override fun output(edit: Edit, commit: (String) -> Unit, compose: (String) -> Unit) {
        if (edit.committed.isNotEmpty()) commit(edit.committed)
        if (edit.composing.isNotEmpty() || edit.committed.isEmpty()) compose(edit.composing)
    }

    override fun close() {
        val active = driver
        driver = null
        suggestionDriver = null
        active?.close()
    }
}
