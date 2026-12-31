package com.karasu256.kboard.api

import com.karasu256.kboard.data.Edit
import com.karasu256.kboard.data.Suggestion

interface SuggestionDriver {
    fun suggestions(composing: String): List<Suggestion>
    fun select(suggestion: Suggestion): Edit
}
