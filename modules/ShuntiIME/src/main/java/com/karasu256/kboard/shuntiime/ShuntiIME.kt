package com.karasu256.kboard.shuntiime

import com.karasu256.kboard.realtime.IAIRealtimeDriver
import java.io.File

interface ShuntiIME : IAIRealtimeDriver {
    fun candidates(leftContext: String, reading: String): List<String>
}

fun ShuntiIME(
    lexFile: () -> File,
    modelFile: () -> File,
    onError: (Throwable) -> Unit,
    debounceMillis: Long = 300,
): ShuntiIME = ShuntiAIRealtimeDriver(
    ShuntiModel(lex = { ShuntiAsset(lexFile()) }, model = { ShuntiAsset(modelFile()) }),
    onError,
    debounceMillis,
)
