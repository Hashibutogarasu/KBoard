package com.karasu256.kboard.realtime

import java.io.File

fun ZenzRealtimeDriver(
    modelFile: () -> File,
    onError: (Throwable) -> Unit,
    debounceMillis: Long = 300,
): IAIRealtimeDriver =
    ZenzAIRealtimeDriver(ZenzModel(modelFile), onError, debounceMillis)
