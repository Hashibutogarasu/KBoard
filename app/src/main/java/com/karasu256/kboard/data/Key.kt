package com.karasu256.kboard.data

sealed interface Key {
    data class Text(val value: String) : Key
    data class Roman(val value: String) : Key
    data class Emoji(val glyph: String) : Key
    data class Symbol(val glyph: String) : Key
    data class Paste(val text: String) : Key
    data object Backspace : Key
    data object DeleteWord : Key
    data object Undo : Key
    data object Space : Key
    data object Enter : Key
    data object ModifyKana : Key
    data object Left : Key
    data object Right : Key
}
