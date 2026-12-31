package com.karasu256.kboard.features.mozc

import com.karasu256.kboard.api.CandidateCoreDriver
import com.karasu256.kboard.api.SuggestionDriver
import com.karasu256.kboard.data.Edit
import com.karasu256.kboard.data.Key
import com.karasu256.kboard.mozc.MozcSession

internal class MozcDriver(
    private val session: MozcSession,
    suggestions: SuggestionDriver = MozcSuggestionDriver(session),
) : CandidateCoreDriver, SuggestionDriver by suggestions {
    override fun input(key: Key): Edit? {
        if (key !is Key.Text && key !is Key.Roman && key != Key.Undo && session.composing.isEmpty()) {
            if (session.committed.isNotEmpty()) session.cancel()
            return null
        }
        when (key) {
            is Key.Text -> session.type(key.value)
            is Key.Roman -> session.typeRoman(key.value.single())
            is Key.Emoji, is Key.Symbol, is Key.Paste -> session.submit()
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
