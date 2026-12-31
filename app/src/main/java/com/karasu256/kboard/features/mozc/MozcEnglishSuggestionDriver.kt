package com.karasu256.kboard.features.mozc

import com.karasu256.kboard.api.SuggestionDriver
import com.karasu256.kboard.data.Edit
import com.karasu256.kboard.data.Suggestion
import com.karasu256.kboard.features.accounts.EmailSuggestionDriver
import com.karasu256.kboard.mozc.MozcSession

internal class MozcEnglishSuggestionDriver(
    private val session: MozcSession,
    private val mozc: SuggestionDriver,
    private val emails: EmailSuggestionDriver,
) : SuggestionDriver {
    override fun suggestions(composing: String): List<Suggestion> =
        emails.suggestions(composing) + mozc.suggestions(composing)

    override fun select(suggestion: Suggestion): Edit {
        if (suggestion !in emails) return mozc.select(suggestion)
        session.cancel()
        return emails.select(suggestion)
    }
}
