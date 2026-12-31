package com.karasu256.kboard

import com.karasu256.kboard.driver.Edit
import com.karasu256.kboard.driver.Key
import com.karasu256.kboard.driver.KeyboardDriver
import com.karasu256.kboard.driver.Suggestion
import com.karasu256.kboard.driver.SuggestionDriver
import com.karasu256.kboard.mozc.MozcSession

internal class MozcDriver(private val session: MozcSession) : KeyboardDriver {
    override fun input(key: Key): Edit? {
        if (key !is Key.Text && key != Key.Undo && session.composing.isEmpty()) {
            if (session.committed.isNotEmpty()) session.cancel()
            return null
        }
        when (key) {
            is Key.Text -> session.type(key.value)
            is Key.Emoji -> session.submit()
            Key.Backspace -> session.backspace()
            Key.DeleteWord -> session.cancel()
            Key.Undo -> {
                val committed = session.committed
                if (!session.undo()) return null
                return Edit(session.committed, session.composing, replaces = committed)
            }
            Key.ModifyKana -> session.modifyKana()
            Key.Space -> session.convert()
            Key.Enter, Key.Left, Key.Right -> session.submit()
        }
        return Edit(session.committed, session.composing)
    }

    override fun previousWord(beforeCursor: String) = session.previousWord(beforeCursor)

    override fun close() = session.close()
}

internal class MozcSuggestionDriver(private val session: MozcSession) : SuggestionDriver {
    override fun suggestions(composing: String): List<Suggestion> =
        session.candidates.map { Suggestion(it.id, it.text) }

    override fun select(suggestion: Suggestion): Edit {
        session.select(suggestion.id)
        return Edit(session.committed, session.composing)
    }
}
