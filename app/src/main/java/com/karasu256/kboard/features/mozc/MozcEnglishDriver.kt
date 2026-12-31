package com.karasu256.kboard.features.mozc

import com.karasu256.kboard.api.CandidateCoreDriver
import com.karasu256.kboard.api.SuggestionDriver
import com.karasu256.kboard.data.Edit
import com.karasu256.kboard.data.Key
import com.karasu256.kboard.mozc.MozcSession

internal class MozcEnglishDriver(
    private val session: MozcSession,
    private val emailField: Boolean,
    suggestions: SuggestionDriver,
) : CandidateCoreDriver, SuggestionDriver by suggestions {
    override fun input(key: Key): Edit? {
        if (key is Key.Text) return type(key.value)
        if (session.composing.isEmpty()) {
            if (session.committed.isNotEmpty()) session.cancel()
            return null
        }
        when (key) {
            Key.Backspace -> session.backspace()
            Key.DeleteWord -> session.cancel()
            Key.Space -> {
                session.submit()
                return Edit(session.committed + " ", "")
            }

            is Key.Emoji, is Key.Symbol, is Key.Paste, Key.Enter, Key.Left, Key.Right -> session.submit()
            else -> return null
        }
        return Edit(session.committed, session.composing)
    }

    private fun type(value: String): Edit? {
        val character = value.singleOrNull()
        if (character != null && composes(character)) {
            session.typeRoman(character)
            return Edit(session.committed, session.composing)
        }
        if (session.composing.isEmpty()) {
            if (session.committed.isNotEmpty()) session.cancel()
            return null
        }
        session.submit()
        return Edit(session.committed + value, "")
    }

    private fun composes(character: Char): Boolean {
        if (character in 'a'..'z' || character in 'A'..'Z') return true
        if (character in '0'..'9' || character == '@') return true
        val composing = session.composing
        if (composing.isEmpty()) return false
        return character in "._-+" && (emailField || '@' in composing)
    }

    override fun previousWord(beforeCursor: String): String? = null

    override fun close() = session.close()
}
