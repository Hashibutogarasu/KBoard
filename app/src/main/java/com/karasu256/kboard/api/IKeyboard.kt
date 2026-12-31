package com.karasu256.kboard.api

import com.karasu256.kboard.data.Edit
import com.karasu256.kboard.data.Key

interface IKeyboard {
    val driver: KeyboardDriver?
    val suggestionDriver: SuggestionDriver?

    fun input(key: Key): Edit?
    fun output(edit: Edit, commit: (String) -> Unit, compose: (String) -> Unit)
}
