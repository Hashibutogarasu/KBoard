package com.karasu256.kboard.data

data class Suggestion(
    val id: Int,
    val text: String,
    val exact: Boolean = true,
    val direct: Boolean = false,
)
