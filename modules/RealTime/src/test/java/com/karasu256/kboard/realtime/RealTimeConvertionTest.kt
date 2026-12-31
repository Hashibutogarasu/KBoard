package com.karasu256.kboard.realtime

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

class RealTimeConvertionTest {
    private val driver = ZenzRealTimeConvertionDriver(
        model = ZenzModel(modelFile = { File(System.getProperty("realtime.model")!!) }),
        onError = { throw it },
        debounceMillis = 0,
    )

    private fun convert(reading: String, leftContext: String): String? {
        val results = LinkedBlockingQueue<String>()
        driver.convert(reading, leftContext, results::put)
        return results.poll(30, TimeUnit.SECONDS)
    }

    @Test
    fun convertsWithoutPrecedingText() {
        assertEquals("今日", convert("きょう", ""))
        assertEquals("今日は", convert("きょうは", ""))
        assertEquals("日本語", convert("にほんご", ""))
        assertEquals("私の名前は中野です", convert("わたしのなまえはなかのです", ""))
    }

    @Test
    fun convertsAfterPrecedingText() {
        assertEquals("今日", convert("きょう", "こんにちは。"))
    }
}
