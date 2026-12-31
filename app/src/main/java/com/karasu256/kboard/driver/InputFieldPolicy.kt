package com.karasu256.kboard.driver

data class InputCapabilities(
    val allowConversion: Boolean,
    val allowHistory: Boolean,
)

fun interface InputFieldPolicy<in T> {
    fun resolve(field: T): InputCapabilities
}
