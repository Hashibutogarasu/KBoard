package com.karasu256.kboard.features.weights

import com.karasu256.kboard.api.CandidatePriority
import com.karasu256.kboard.data.ConversionDriver
import com.karasu256.kboard.data.Suggestion
import com.karasu256.kboard.features.settings.ModelWeightSettingsRepository
import com.karasu256.kboard.realtime.IAIRealtimeDriver

internal class ModelCandidatePriority(
    private val model: ConversionDriver,
    private val driver: IAIRealtimeDriver,
    private val weights: ModelWeightSettingsRepository,
) : CandidatePriority {
    override fun weight(reading: String, text: String) =
        weights.saved.of(model, reading).firstOrNull { it.text == text }?.weight ?: 0

    override fun rank(reading: String, suggestions: List<Suggestion>): List<Suggestion> {
        val words = weights.saved.of(model, reading).associate { it.text to it.weight }
        if (words.isEmpty()) return suggestions
        val missing = words.filter { (text, weight) -> weight > 0 && suggestions.none { it.text == text } }
            .keys.map { Suggestion(-1, it, direct = true) }
        return (missing + suggestions).sortedByDescending { words[it.text] ?: 0 }
    }

    override fun adjust(reading: String, text: String, delta: Int) {
        weights.adjust(model, reading, text, delta, driver.tokenize(reading, text))
    }
}
