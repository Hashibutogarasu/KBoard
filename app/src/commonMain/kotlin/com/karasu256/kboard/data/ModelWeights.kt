package com.karasu256.kboard.data

data class ModelWeights(
    val words: List<WordWeight> = emptyList(),
) {
    fun of(model: ConversionDriver, reading: String) =
        words.filter { it.model == model && it.reading == reading }

    fun adjusted(
        model: ConversionDriver,
        reading: String,
        text: String,
        delta: Int,
        tokens: List<Int>,
        range: IntRange,
    ): ModelWeights {
        val current = of(model, reading).firstOrNull { it.text == text }
        val updated = current?.copy(weight = (current.weight + delta).coerceIn(range), tokens = tokens)
            ?: WordWeight(model, nextId(), reading, text, delta.coerceIn(range), tokens)
        return ModelWeights(if (current == null) words + updated else words.map { if (it == current) updated else it })
    }

    fun weighted(id: Int, weight: Int) =
        ModelWeights(words.map { if (it.id == id) it.copy(weight = weight) else it })

    fun removed(id: Int) = ModelWeights(words.filterNot { it.id == id })

    private fun nextId() = (words.maxOfOrNull { it.id } ?: 0) + 1
}
