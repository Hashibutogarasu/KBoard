package com.karasu256.kboard.shuntiime

import com.karasu256.kboard.realtime.AIRealtimeDriver

internal class ShuntiAIRealtimeDriver(
    private val model: ShuntiModel,
    onError: (Throwable) -> Unit,
    debounceMillis: Long = 300,
) : AIRealtimeDriver(onError, debounceMillis), ShuntiIME {
    override fun candidates(leftContext: String, reading: String) = model.convert(leftContext, reading)

    override fun tokens(reading: String, text: String) = model.tokenize(reading, text)

    override fun generate(reading: String, leftContext: String) =
        candidates(leftContext, reading).firstOrNull().orEmpty()
}
