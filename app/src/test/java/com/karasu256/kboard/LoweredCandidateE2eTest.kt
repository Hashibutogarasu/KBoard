package com.karasu256.kboard

import com.karasu256.kboard.data.ConversionDriver
import com.karasu256.kboard.data.InputCapabilities
import com.karasu256.kboard.data.Key
import com.karasu256.kboard.data.KeyboardResult
import com.karasu256.kboard.features.correction.ReadingCorrectionDriver
import com.karasu256.kboard.features.keyboard.JapaneseKeyboard
import com.karasu256.kboard.features.keyboard.KeyboardSession
import com.karasu256.kboard.features.mozc.MozcDriver
import com.karasu256.kboard.features.settings.ModelWeightSettingsRepository
import com.karasu256.kboard.features.storage.ModelWeightRepository
import com.karasu256.kboard.features.storage.PreferenceRepository
import com.karasu256.kboard.features.weights.ModelCandidatePriority
import com.karasu256.kboard.mozc.MozcFiles
import com.karasu256.kboard.mozc.MozcSession
import com.karasu256.kboard.mozc.readKanaModifiers
import com.karasu256.kboard.realtime.IAIRealtimeDriver
import com.karasu256.kboard.realtime.ZenzRealtimeDriver
import com.karasu256.kboard.shuntiime.ShuntiIME
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

class LoweredCandidateE2eTest {
    private val values = mutableMapOf<String, Set<String>>()
    private val preferences = object : PreferenceRepository {
        override fun boolean(key: String): Boolean? = null
        override fun int(key: String): Int? = null
        override fun string(key: String): String? = null
        override fun strings(key: String) = values[key]
        override fun setBoolean(key: String, value: Boolean?) = Unit
        override fun setInt(key: String, value: Int?) = Unit
        override fun setString(key: String, value: String?) = Unit
        override fun setStrings(key: String, value: Set<String>?) {
            values[key] = value.orEmpty()
        }
    }
    private val weights = ModelWeightSettingsRepository(ModelWeightRepository(preferences))

    private fun session(model: ConversionDriver, driver: IAIRealtimeDriver): KeyboardSession {
        val files = MozcFiles(
            profile = Files.createTempDirectory("mozc").toFile(),
            dictionary = File(System.getProperty("mozc.dictionary")!!),
            kanaModifiers = readKanaModifiers(File(System.getProperty("mozc.table")!!).inputStream()),
        )
        val keyboard = JapaneseKeyboard(
            spaceReplacement = { null },
            realTime = { driver },
            correction = { ReadingCorrectionDriver() },
            priority = { ModelCandidatePriority(model, driver, weights) },
        ) {
            val core = MozcDriver(MozcSession(files))
            core to core
        }
        keyboard.open(InputCapabilities(allowConversion = true, allowHistory = true))
        return KeyboardSession(keyboard)
    }

    private fun KeyboardSession.type(driver: IAIRealtimeDriver, text: String): KeyboardResult {
        val typed = text.map { input(Key.Text(it.toString()))!! }.last()
        val converted = LinkedBlockingQueue<String>()
        driver.convert(typed.reading, "", converted::put)
        val model = converted.poll(30, TimeUnit.SECONDS)
        return model?.let { overlay(typed.reading, it) } ?: typed
    }

    private fun assertShowsFirstCandidate(model: ConversionDriver, driver: IAIRealtimeDriver) {
        val session = session(model, driver)
        val typed = session.type(driver, "きょうは")
        assertEquals("今日は", typed.edit.composing)
        val lowered = session.prioritize(typed.suggestions.first(), -1)!!
        println(lowered.suggestions.take(8).map { "${it.text}:${it.exact}" })
        assertEquals(lowered.suggestions.first().text, lowered.edit.composing)
        session.close()

        val next = session(model, driver)
        val retyped = next.type(driver, "きょうは")
        println(retyped.suggestions.take(8).map { "${it.text}:${it.exact}" })
        assertEquals(retyped.suggestions.first().text, retyped.edit.composing)
        next.close()
    }

    @Test
    fun zenzShowsTheFirstCandidateAfterLowering() {
        assertShowsFirstCandidate(
            ConversionDriver.RealTime,
            ZenzRealtimeDriver(
                modelFile = { File(System.getProperty("realtime.model")!!) },
                onError = { throw it },
                debounceMillis = 0,
            ),
        )
    }

    @Test
    fun shuntiShowsTheFirstCandidateAfterLowering() {
        assertShowsFirstCandidate(
            ConversionDriver.ShuntiIME,
            ShuntiIME(
                lexFile = { File(System.getProperty("shunti.lex")!!) },
                modelFile = { File(System.getProperty("shunti.model")!!) },
                onError = { throw it },
                debounceMillis = 0,
            ),
        )
    }
}
