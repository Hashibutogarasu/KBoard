package com.karasu256.kboard.realtime

import java.io.File

fun RealTimeConvertionDriver(
    modelFile: () -> File,
    onError: (Throwable) -> Unit,
    debounceMillis: Long = 300,
): RealTimeConvertionDriver =
    ZenzRealTimeConvertionDriver(ZenzModel(modelFile), onError, debounceMillis)

interface RealTimeConvertionDriver {
    fun convert(reading: String, leftContext: String, onResult: (String) -> Unit)

    fun cancel()
}
