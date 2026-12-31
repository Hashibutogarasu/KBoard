package com.karasu256.kboard.data

data class EmailSettings(
    val enabled: Boolean = false,
    val addresses: Set<String> = emptySet(),
)
