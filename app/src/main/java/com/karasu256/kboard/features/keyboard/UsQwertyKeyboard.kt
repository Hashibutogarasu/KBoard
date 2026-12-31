package com.karasu256.kboard.features.keyboard

import com.karasu256.kboard.api.IKeyboard
import com.karasu256.kboard.api.KeyboardDriver
import com.karasu256.kboard.api.SuggestionDriver
import com.karasu256.kboard.data.Edit
import com.karasu256.kboard.data.Key
import com.karasu256.kboard.data.KeyboardType

class UsQwertyKeyboard : IKeyboard {
    override val type = KeyboardType.UsQwerty
    override val driver: KeyboardDriver? = null
    override val suggestionDriver: SuggestionDriver? = null

    override fun open(allowConversion: Boolean) = Unit
    override fun input(key: Key): Edit? = null

    override fun previousWord(beforeCursor: String): String? {
        val trimmed = beforeCursor.trimEnd()
        if (trimmed.isEmpty()) return beforeCursor.ifEmpty { null }
        return trimmed.takeLastWhile { !it.isWhitespace() } + beforeCursor.substring(trimmed.length)
    }

    override fun output(edit: Edit, commit: (String) -> Unit, compose: (String) -> Unit) = Unit
    override fun close() = Unit
}
