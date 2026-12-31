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
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class CandidatePriorityE2eTest {
    private val values = mutableMapOf<String, Any?>()
    private val preferences = object : PreferenceRepository {
        override fun boolean(key: String) = values[key] as Boolean?
        override fun int(key: String) = values[key] as Int?
        override fun string(key: String) = values[key] as String?
        override fun strings(key: String) = (values[key] as Set<*>?)?.map { it as String }?.toSet()
        override fun setBoolean(key: String, value: Boolean?) = set(key, value)
        override fun setInt(key: String, value: Int?) = set(key, value)
        override fun setString(key: String, value: String?) = set(key, value)
        override fun setStrings(key: String, value: Set<String>?) = set(key, value)

        private fun set(key: String, value: Any?) {
            values[key] = value
        }
    }
    private val weights = ModelWeightSettingsRepository(ModelWeightRepository(preferences))

    private val shunti = ShuntiIME(
        lexFile = { File(System.getProperty("shunti.lex")!!) },
        modelFile = { File(System.getProperty("shunti.model")!!) },
        onError = { throw it },
    )

    private fun session(driver: IAIRealtimeDriver): KeyboardSession {
        val files = MozcFiles(
            profile = Files.createTempDirectory("mozc").toFile(),
            dictionary = File(System.getProperty("mozc.dictionary")!!),
            kanaModifiers = readKanaModifiers(File(System.getProperty("mozc.table")!!).inputStream()),
        )
        val keyboard = JapaneseKeyboard(
            spaceReplacement = { null },
            realTime = { driver },
            correction = { ReadingCorrectionDriver() },
            priority = { ModelCandidatePriority(ConversionDriver.ShuntiIME, driver, weights) },
        ) {
            val core = MozcDriver(MozcSession(files))
            core to core
        }
        keyboard.open(InputCapabilities(allowConversion = true, allowHistory = true))
        return KeyboardSession(keyboard)
    }

    private fun KeyboardSession.type(text: String): KeyboardResult =
        text.map { input(Key.Text(it.toString()))!! }.last()

    @Test
    fun raisedCandidateIsShownFirst() {
        val session = session(shunti)
        val typed = session.type("きょう")
        val target = typed.suggestions.first { it.exact && it.text != typed.edit.composing && it.text.length <= 3 }
        val raised = session.prioritize(target, 1)!!
        assertEquals(target.text, raised.suggestions.first().text)
        assertEquals(target.text, raised.edit.composing)
        assertNull(session.overlay("きょう", typed.edit.composing))
        session.close()

        val next = session(shunti)
        assertEquals(target.text, next.type("きょう").edit.composing)
        next.close()
        val word = ModelWeightRepository(preferences).load().words.single()
        assertEquals("きょう" to 1, word.reading to word.weight)
        assertTrue(word.tokens.isNotEmpty())
    }

    @Test
    fun loweredCandidateIsNotShown() {
        val session = session(shunti)
        val typed = session.type("きょう")
        val lowered = session.prioritize(typed.suggestions.first(), -1)!!
        assertNotEquals(typed.suggestions.first().text, lowered.edit.composing)
        assertEquals(typed.suggestions.first().text, lowered.suggestions.last().text)
        session.close()
    }

    @Test
    fun zenzTokenizesTheWord() {
        val zenz = ZenzRealtimeDriver(
            modelFile = { File(System.getProperty("realtime.model")!!) },
            onError = { throw it },
        )
        assertTrue(zenz.tokenize("きょう", "今日").isNotEmpty())
    }
}
