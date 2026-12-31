package com.karasu256.kboard.realtime

interface IAIRealtimeDriver {
    fun convert(reading: String, leftContext: String, onResult: (String) -> Unit)

    fun cancel()

    fun tokenize(reading: String, text: String): List<Int>
}
