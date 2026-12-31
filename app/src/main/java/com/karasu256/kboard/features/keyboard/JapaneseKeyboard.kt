package com.karasu256.kboard.features.keyboard

import com.karasu256.kboard.api.IKeyboard
import com.karasu256.kboard.api.KeyboardDriver
import com.karasu256.kboard.api.SuggestionDriver
import com.karasu256.kboard.data.Edit
import com.karasu256.kboard.data.Key

class JapaneseKeyboard : IKeyboard {
    override var driver: KeyboardDriver? = null
        private set
    override var suggestionDriver: SuggestionDriver? = null
        private set

    fun connect(driver: KeyboardDriver, suggestions: SuggestionDriver) {
        check(this.driver == null)
        this.driver = driver
        suggestionDriver = suggestions
    }

    override fun input(key: Key): Edit? {
        val active = driver
        if (active != null) return active.input(key)
        return if (key is Key.Text) Edit(key.value, "") else null
    }

    override fun output(edit: Edit, commit: (String) -> Unit, compose: (String) -> Unit) {
        if (edit.committed.isNotEmpty()) commit(edit.committed)
        if (edit.composing.isNotEmpty() || edit.committed.isEmpty()) compose(edit.composing)
    }
}
