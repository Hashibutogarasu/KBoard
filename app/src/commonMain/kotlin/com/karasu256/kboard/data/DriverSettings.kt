package com.karasu256.kboard.data

data class DriverSettings(
    val states: Map<ConversionDriver, Boolean> = emptyMap(),
)
