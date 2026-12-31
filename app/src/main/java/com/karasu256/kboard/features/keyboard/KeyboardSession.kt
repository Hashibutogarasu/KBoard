package com.karasu256.kboard.features.keyboard

import com.karasu256.kboard.api.IKeyboard
import com.karasu256.kboard.data.Edit
import com.karasu256.kboard.data.Key
import com.karasu256.kboard.data.KeyboardResult
import com.karasu256.kboard.data.Suggestion

class KeyboardSession(private val keyboard: IKeyboard) : AutoCloseable {
    private var candidates = emptyList<Suggestion>()
    private var suggestions = emptyList<Suggestion>()
    private var reading = ""
    private var typed = ""
    private var composing = ""
    private var shown: String? = null

    fun input(key: Key): KeyboardResult? {
        val text = shown
        shown = null
        if (text != null && key.commitsComposition()) return commit(text)
        return keyboard.input(key)?.let { update(it, live = key.edits(), converting = key == Key.Space) }
    }

    fun previousWord(beforeCursor: String): String? = keyboard.previousWord(beforeCursor)

    fun select(suggestion: Suggestion): KeyboardResult? {
        if (suggestions.none { it === suggestion }) return null
        if (suggestion.direct) return commit(suggestion.text)
        shown = null
        return keyboard.suggestionDriver?.select(suggestion)?.let { update(it) }
    }

    fun prioritize(suggestion: Suggestion, delta: Int): KeyboardResult? {
        val priority = keyboard.candidatePriority ?: return null
        if (typed.isEmpty() || suggestions.none { it === suggestion }) return null
        priority.adjust(typed, suggestion.text, delta)
        suggestions = ranked()
        if (shown != null) show(liveText())
        return KeyboardResult(Edit("", composing), suggestions, reading)
    }

    fun overlay(source: String, text: String): KeyboardResult? {
        if (source != reading) return null
        if (keyboard.conversionCorrectionDriver?.allows(reading, text, suggestions) == false) return null
        val priority = keyboard.candidatePriority
        if (priority != null) {
            val weight = priority.weight(typed, text)
            if (weight < 0 || suggestions.any { priority.weight(typed, it.text) > weight }) return null
        }
        val suggestion = Suggestion(-1, text, direct = true)
        shown = text
        composing = text
        candidates = listOf(suggestion) + candidates.filterNot { it.text == text }
        suggestions = listOf(suggestion) + suggestions.filterNot { it.text == text }
        return KeyboardResult(Edit("", text), suggestions, reading)
    }

    private fun Key.edits() = this is Key.Text || this == Key.Backspace || this == Key.ModifyKana

    private fun Key.commitsComposition() = this == Key.Enter || this == Key.Left || this == Key.Right ||
        this is Key.Emoji || this is Key.Symbol || this is Key.Paste

    private fun commit(text: String): KeyboardResult {
        shown = null
        keyboard.input(Key.DeleteWord)
        return update(Edit(text, ""))
    }

    private fun ranked() = keyboard.candidatePriority?.rank(typed, candidates) ?: candidates

    private fun liveText(): String {
        val correction = keyboard.conversionCorrectionDriver
        val priority = keyboard.candidatePriority
        return suggestions.firstOrNull {
            val weight = priority?.weight(typed, it.text) ?: 0
            (it.exact || it.text == reading) && weight >= 0 &&
                (weight > 0 || correction?.allows(reading, it.text, emptyList()) != false)
        }?.text ?: reading
    }

    private fun show(text: String) {
        shown = text
        composing = text
        suggestions = suggestions.sortedByDescending { it.text == text }
    }

    private fun update(edit: Edit, live: Boolean = false, converting: Boolean = false): KeyboardResult {
        reading = edit.composing
        composing = reading
        if (!converting || reading.isEmpty()) typed = reading
        candidates = if (reading.isEmpty()) emptyList()
        else keyboard.suggestionDriver?.suggestions(reading).orEmpty()
        suggestions = if (reading.isEmpty()) candidates else ranked()
        if (!live || reading.isEmpty() || keyboard.realTimeConvertionDriver == null) {
            return KeyboardResult(edit, suggestions)
        }
        show(liveText())
        return KeyboardResult(edit.copy(composing = composing), suggestions, reading)
    }

    override fun close() {
        candidates = emptyList()
        suggestions = emptyList()
        keyboard.close()
    }
}
