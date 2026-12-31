package com.karasu256.kboard.features.keyboard

import com.karasu256.kboard.api.IKeyboard
import com.karasu256.kboard.api.KeyboardDriver
import com.karasu256.kboard.api.SuggestionDriver
import com.karasu256.kboard.data.Edit
import com.karasu256.kboard.data.Key

object UsQwertyKeyboard : IKeyboard {
    override val driver: KeyboardDriver? = null
    override val suggestionDriver: SuggestionDriver? = null

    override fun input(key: Key): Edit? = null
    override fun output(edit: Edit, commit: (String) -> Unit, compose: (String) -> Unit) = Unit
}
