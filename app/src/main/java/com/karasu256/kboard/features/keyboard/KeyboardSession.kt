package com.karasu256.kboard.features.keyboard

import com.karasu256.kboard.api.IKeyboard
import com.karasu256.kboard.data.Edit
import com.karasu256.kboard.data.Key
import com.karasu256.kboard.data.KeyboardResult
import com.karasu256.kboard.data.Suggestion

class KeyboardSession(private val keyboard: IKeyboard) : AutoCloseable {
    private var suggestions = emptyList<Suggestion>()
    private var reading = ""
    private var shown: String? = null
    private var overlaid: Suggestion? = null

    fun input(key: Key): KeyboardResult? {
        val text = shown
        shown = null
        overlaid = null
        if (text != null && key.commitsComposition()) return commit(text)
        return keyboard.input(key)?.let { update(it, live = key.edits()) }
    }

    fun previousWord(beforeCursor: String): String? = keyboard.previousWord(beforeCursor)

    fun select(suggestion: Suggestion): KeyboardResult? {
        if (suggestions.none { it === suggestion }) return null
        if (suggestion === overlaid) return commit(suggestion.text)
        shown = null
        overlaid = null
        return keyboard.suggestionDriver?.select(suggestion)?.let { update(it) }
    }

    fun overlay(source: String, text: String): KeyboardResult? {
        if (source != reading) return null
        if (keyboard.conversionCorrectionDriver?.allows(reading, text, suggestions) == false) return null
        val suggestion = Suggestion(-1, text)
        overlaid = suggestion
        shown = text
        suggestions = listOf(suggestion) + suggestions.filterNot { it.text == text }
        return KeyboardResult(Edit("", text), suggestions, reading)
    }

    private fun Key.edits() = this is Key.Text || this == Key.Backspace || this == Key.ModifyKana

    private fun Key.commitsComposition() = this == Key.Enter || this == Key.Left || this == Key.Right ||
        this is Key.Emoji || this is Key.Symbol || this is Key.Paste ||
        this == Key.Space && keyboard.suggestionDriver == null

    private fun commit(text: String): KeyboardResult {
        shown = null
        overlaid = null
        keyboard.input(Key.DeleteWord)
        return update(Edit(text, ""))
    }

    private fun update(edit: Edit, live: Boolean = false): KeyboardResult {
        reading = edit.composing
        suggestions = if (reading.isEmpty()) emptyList()
        else keyboard.suggestionDriver?.suggestions(reading).orEmpty()
        if (!live || reading.isEmpty() || keyboard.realTimeConvertionDriver == null) {
            return KeyboardResult(edit, suggestions)
        }
        val correction = keyboard.conversionCorrectionDriver
        val text = suggestions.firstOrNull {
            it.exact && correction?.allows(reading, it.text, emptyList()) != false
        }?.text ?: reading
        shown = text
        return KeyboardResult(edit.copy(composing = text), suggestions, reading)
    }

    override fun close() {
        suggestions = emptyList()
        keyboard.close()
    }
}
