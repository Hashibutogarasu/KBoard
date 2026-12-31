package com.karasu256.kboard.driver

data class Suggestion(val id: Int, val text: String)

interface SuggestionDriver {
    fun suggestions(composing: String): List<Suggestion>
    fun select(suggestion: Suggestion): Edit
}
