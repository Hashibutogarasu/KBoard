package com.karasu256.kboard

import com.karasu256.kboard.data.ConversionDriver.RealTime
import com.karasu256.kboard.data.ConversionDriver.ShuntiIME
import com.karasu256.kboard.data.ModelWeights
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelWeightsTest {
    private val range = -5..5
    private val weights = ModelWeights().adjusted(RealTime, "きょう", "今日", 1, listOf(1), range)

    @Test
    fun keepsWeightsPerModel() {
        assertTrue(weights.of(ShuntiIME, "きょう").isEmpty())
    }

    @Test
    fun usesTheSameWeightForAllModelsWhenShared() {
        val shared = weights.copy(shared = true)
        assertEquals(1, shared.of(ShuntiIME, "きょう").single().weight)

        val raised = shared.adjusted(ShuntiIME, "きょう", "今日", 1, listOf(2), range)
        assertEquals(2, raised.of(RealTime, "きょう").single().weight)
        assertEquals(listOf(listOf(1), listOf(2)), raised.entries().single().map { it.tokens })
        assertTrue(raised.removed(raised.words.first().id).words.isEmpty())
    }
}
