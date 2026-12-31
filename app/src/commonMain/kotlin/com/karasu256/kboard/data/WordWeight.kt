package com.karasu256.kboard.data

data class WordWeight(
    val model: ConversionDriver,
    val id: Int,
    val reading: String,
    val text: String,
    val weight: Int,
    val tokens: List<Int>,
)
