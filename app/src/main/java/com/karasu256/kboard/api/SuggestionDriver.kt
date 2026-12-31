package com.karasu256.kboard.api

import com.karasu256.kboard.data.Suggestion
import com.karasu256.kboard.data.Edit

interface SuggestionDriver {
    fun suggestions(composing: String): List<Suggestion>
    fun select(suggestion: Suggestion): Edit
}
