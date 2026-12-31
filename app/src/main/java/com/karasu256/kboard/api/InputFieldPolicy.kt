package com.karasu256.kboard.api

import com.karasu256.kboard.data.InputCapabilities

fun interface InputFieldPolicy<in T> {
    fun resolve(field: T): InputCapabilities
}
