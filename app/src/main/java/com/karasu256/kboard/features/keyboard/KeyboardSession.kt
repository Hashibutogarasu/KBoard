package com.karasu256.kboard.features.keyboard

import com.karasu256.kboard.api.IKeyboard
import com.karasu256.kboard.data.Edit
import com.karasu256.kboard.data.Key
import com.karasu256.kboard.data.Suggestion
import com.karasu256.kboard.data.KeyboardResult

class KeyboardSession(private val keyboard: IKeyboard) : AutoCloseable {
    private var suggestions = emptyList<Suggestion>()

    fun input(key: Key): KeyboardResult? = keyboard.input(key)?.let(::update)

    fun previousWord(beforeCursor: String): String? = keyboard.driver?.previousWord(beforeCursor)

    fun select(suggestion: Suggestion): KeyboardResult? {
        if (suggestions.none { it === suggestion }) return null
        return keyboard.suggestionDriver?.select(suggestion)?.let(::update)
    }

    private fun update(edit: Edit): KeyboardResult {
        suggestions = if (edit.composing.isEmpty()) emptyList()
        else keyboard.suggestionDriver?.suggestions(edit.composing).orEmpty()
        return KeyboardResult(edit, suggestions)
    }

    override fun close() {
        suggestions = emptyList()
        keyboard.driver?.close()
    }
}
