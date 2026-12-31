package com.karasu256.kboard.data

data class Emoji(
    val glyph: String,
    val name: String,
    val keywords: String,
    val variants: List<String>,
)
