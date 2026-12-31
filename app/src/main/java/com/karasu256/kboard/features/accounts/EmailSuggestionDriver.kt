package com.karasu256.kboard.features.accounts

import com.karasu256.kboard.api.SuggestionDriver
import com.karasu256.kboard.data.Edit
import com.karasu256.kboard.data.Suggestion

internal class EmailSuggestionDriver(private val addresses: List<String>) : SuggestionDriver {
    private var offered = emptyList<Suggestion>()

    override fun suggestions(composing: String): List<Suggestion> {
        offered = if ('@' !in composing) emptyList()
        else addresses.mapIndexed { index, address -> Suggestion(index, address) }
        return offered
    }

    operator fun contains(suggestion: Suggestion) = offered.any { it === suggestion }

    override fun select(suggestion: Suggestion) = Edit(suggestion.text, "")
}
