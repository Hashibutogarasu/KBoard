package com.karasu256.kboard.data

data class KeyboardResult(
    val edit: Edit,
    val suggestions: List<Suggestion>,
    val reading: String = edit.composing,
)
