package com.karasu256.kboard.features.mozc

import com.karasu256.kboard.api.SuggestionDriver
import com.karasu256.kboard.data.Edit
import com.karasu256.kboard.data.Suggestion
import com.karasu256.kboard.mozc.MozcSession

internal class MozcSuggestionDriver(private val session: MozcSession) : SuggestionDriver {
    override fun suggestions(composing: String): List<Suggestion> =
        session.candidates.map { Suggestion(it.id, it.text, it.exact) }

    override fun select(suggestion: Suggestion): Edit {
        session.select(suggestion.id)
        return Edit(session.committed, session.composing)
    }
}
