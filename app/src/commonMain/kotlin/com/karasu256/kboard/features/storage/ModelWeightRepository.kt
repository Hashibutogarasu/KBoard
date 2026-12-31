package com.karasu256.kboard.features.storage

import com.karasu256.kboard.data.ConversionDriver
import com.karasu256.kboard.data.ModelWeights
import com.karasu256.kboard.data.WordWeight

class ModelWeightRepository(
    private val preferences: PreferenceRepository,
    private val key: String = "model_weights",
    private val sharedEntry: String = "shared",
) {
    fun load(): ModelWeights {
        val entries = preferences.strings(key).orEmpty()
        return ModelWeights(entries.mapNotNull(::decode).sortedBy { it.id }, shared = sharedEntry in entries)
    }

    fun save(weights: ModelWeights) {
        val flags = if (weights.shared) setOf(sharedEntry) else emptySet()
        preferences.setStrings(key, weights.words.map(::encode).toSet() + flags)
    }

    private fun encode(word: WordWeight) = listOf(
        word.model.name,
        word.id,
        word.weight,
        word.tokens.joinToString(","),
        word.reading,
        word.text,
    ).joinToString("\t")

    private fun decode(entry: String): WordWeight? {
        val fields = entry.split('\t', limit = 6)
        if (fields.size != 6) return null
        return WordWeight(
            model = ConversionDriver.entries.firstOrNull { it.name == fields[0] } ?: return null,
            id = fields[1].toIntOrNull() ?: return null,
            weight = fields[2].toIntOrNull() ?: return null,
            tokens = fields[3].split(',').mapNotNull(String::toIntOrNull),
            reading = fields[4],
            text = fields[5],
        )
    }
}
