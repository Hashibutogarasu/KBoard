package com.karasu256.kboard

import com.karasu256.kboard.data.InputCapabilities
import com.karasu256.kboard.data.Key
import com.karasu256.kboard.features.correction.ReadingCorrectionDriver
import com.karasu256.kboard.features.keyboard.JapaneseKeyboard
import com.karasu256.kboard.features.keyboard.KeyboardSession
import com.karasu256.kboard.features.mozc.MozcDriver
import com.karasu256.kboard.mozc.MozcFiles
import com.karasu256.kboard.mozc.MozcSession
import com.karasu256.kboard.mozc.readKanaModifiers
import com.karasu256.kboard.shuntiime.ShuntiIME
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

class ShuntiIMEE2eTest {
    private val driver = ShuntiIME(
        lexFile = { File(System.getProperty("shunti.lex")!!) },
        modelFile = { File(System.getProperty("shunti.model")!!) },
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
            val core = MozcDriver(MozcSession(files))
            core to core
        }
        keyboard.open(InputCapabilities(allowConversion = true, allowHistory = true))
        return KeyboardSession(keyboard)
    }

    @Test
    fun overlaysTheModelResult() {
        val session = session()
        val typed = "きょうは".map { session.input(Key.Text(it.toString()))!! }.last()
        val converted = LinkedBlockingQueue<String>()
        driver.convert(typed.reading, "", converted::put)
        val model = converted.poll(30, TimeUnit.SECONDS)!!
        assertEquals("今日は", session.overlay(typed.reading, model)?.edit?.composing)
        session.close()
    }

    @Test
    fun listsCandidates() {
        assertEquals("日本語", driver.candidates("", "にほんご").first())
    }
}
