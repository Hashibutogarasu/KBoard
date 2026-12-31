package com.karasu256.kboard.driver

sealed interface Key {
    data class Text(val value: String) : Key
    data class Emoji(val glyph: String) : Key
    data object Backspace : Key
    data object DeleteWord : Key
    data object Undo : Key
    data object Space : Key
    data object Enter : Key
    data object ModifyKana : Key
    data object Left : Key
    data object Right : Key
}

data class Edit(val committed: String, val composing: String, val replaces: String = "")

interface KeyboardDriver : AutoCloseable {
    fun input(key: Key): Edit?
    fun previousWord(beforeCursor: String): String?
}
