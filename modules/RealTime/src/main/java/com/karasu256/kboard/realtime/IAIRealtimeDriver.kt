package com.karasu256.kboard.realtime

interface IAIRealtimeDriver {
    fun convert(reading: String, leftContext: String, onResult: (String) -> Unit)

    fun cancel()
}
