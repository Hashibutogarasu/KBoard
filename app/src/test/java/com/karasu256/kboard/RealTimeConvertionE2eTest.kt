package com.karasu256.kboard

import com.karasu256.kboard.data.InputCapabilities
import com.karasu256.kboard.data.Key
import com.karasu256.kboard.features.correction.ReadingCorrectionDriver
import com.karasu256.kboard.features.keyboard.JapaneseKeyboard
import com.karasu256.kboard.features.keyboard.KeyboardSession
import com.karasu256.kboard.features.mozc.MozcDriver
import com.karasu256.kboard.features.mozc.MozcSuggestionDriver
import com.karasu256.kboard.mozc.MozcFiles
import com.karasu256.kboard.mozc.MozcSession
import com.karasu256.kboard.mozc.readKanaModifiers
import com.karasu256.kboard.realtime.RealTimeConvertionDriver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

class RealTimeConvertionE2eTest {
    private val driver = RealTimeConvertionDriver(
        modelFile = { File(System.getProperty("realtime.model")!!) },
        onError = { throw it },
        debounceMillis = 0,
    )

    private fun session(): KeyboardSession {
        val files = MozcFiles(
            profile = Files.createTempDirectory("mozc").toFile(),
            dictionary = File(System.getProperty("mozc.dictionary")!!),
            kanaModifiers = readKanaModifiers(File(System.getProperty("mozc.table")!!).inputStream()),
        )
        val keyboard = JapaneseKeyboard(
            spaceReplacement = { null },
            realTime = { driver },
            correction = { ReadingCorrectionDriver() },
        ) {
            val mozc = MozcSession(files)
            MozcDriver(mozc) to MozcSuggestionDriver(mozc)
        }
        keyboard.open(InputCapabilities(allowConversion = true, allowHistory = true))
        return KeyboardSession(keyboard)
    }

    private fun type(text: String, precedingText: String): List<Pair<String, String>> {
        val session = session()
        val shown = text.map { character ->
            val typed = session.input(Key.Text(character.toString()))!!
            val converted = LinkedBlockingQueue<String>()
            driver.convert(typed.reading, precedingText, converted::put)
            val model = if (typed.reading.length > 1) converted.poll(30, TimeUnit.SECONDS) else null
            val overlaid = model?.let { session.overlay(typed.reading, it) }
            typed.reading to (overlaid ?: typed).edit.composing
        }
        session.close()
        return shown
    }

    private fun assertStaysWithinReading(text: String, precedingText: String) {
        for ((reading, shown) in type(text, precedingText)) {
            assertTrue("$precedingText|$reading -> $shown", shown.length <= reading.length)
        }
    }

    @Test
    fun convertsTheTypedWord() {
        assertEquals("はま寿司", type("はまずし", "").last().second)
        assertEquals("はま寿司店", type("はまずしてん", "").last().second)
    }

    @Test
    fun doesNotDivergeFromTheReading() {
        assertStaysWithinReading("はまずしてん", "")
        assertStaysWithinReading("はまずしてん", "はま寿司")
        assertStaysWithinReading("てん", "はま寿司店")
        assertStaysWithinReading("はまずしのてん", "今日は")
    }
}
