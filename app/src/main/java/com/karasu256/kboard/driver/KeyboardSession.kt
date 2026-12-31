package com.karasu256.kboard.driver

class KeyboardSession(
    private val keyboardDriver: KeyboardDriver,
    private val suggestionDriver: SuggestionDriver,
) : AutoCloseable {
    data class Result(val edit: Edit, val suggestions: List<Suggestion>)

    private var suggestions = emptyList<Suggestion>()

    fun input(key: Key): Result? = keyboardDriver.input(key)?.let(::update)

    fun previousWord(beforeCursor: String): String? = keyboardDriver.previousWord(beforeCursor)

    fun select(suggestion: Suggestion): Result? {
        if (suggestions.none { it === suggestion }) return null
        return update(suggestionDriver.select(suggestion))
    }

    private fun update(edit: Edit): Result {
        suggestions = if (edit.composing.isEmpty()) emptyList()
        else suggestionDriver.suggestions(edit.composing)
        return Result(edit, suggestions)
    }

    override fun close() {
        suggestions = emptyList()
        keyboardDriver.close()
    }
}
