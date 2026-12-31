package com.karasu256.kboard.data

data class InputCapabilities(
    val allowConversion: Boolean,
    val allowHistory: Boolean,
    val emailField: Boolean = false,
)
