package com.karasu256.kboard.features.keyboard

import com.karasu256.kboard.api.KeyboardDriver
import com.karasu256.kboard.data.Edit
import com.karasu256.kboard.data.Key

internal class KanaComposerDriver(private val modifiers: Map<Char, String>) : KeyboardDriver {
    private var composing = ""

    override fun input(key: Key): Edit? {
        if (key is Key.Text) return compose(composing + key.value)
        if (composing.isEmpty()) return null
        return when (key) {
            Key.Backspace -> compose(composing.dropLast(1))
            Key.DeleteWord -> compose("")
            Key.ModifyKana -> compose(composing.dropLast(1) + (modifiers[composing.last()] ?: composing.last()))
            Key.Space, Key.Enter, Key.Left, Key.Right, is Key.Emoji, is Key.Symbol, is Key.Paste -> submit()
            else -> null
        }
    }

    override fun previousWord(beforeCursor: String): String? = null

    override fun close() {
        composing = ""
    }

    private fun compose(text: String): Edit {
        composing = text
        return Edit("", text)
    }

    private fun submit(): Edit {
        val text = composing
        composing = ""
        return Edit(text, "")
    }
}
