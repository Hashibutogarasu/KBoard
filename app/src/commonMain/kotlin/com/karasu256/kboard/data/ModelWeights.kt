package com.karasu256.kboard.data

data class ModelWeights(
    val words: List<WordWeight> = emptyList(),
    val shared: Boolean = false,
) {
    fun of(model: ConversionDriver, reading: String) =
        entries().mapNotNull { entry ->
            val word = entry.last()
            word.takeIf { it.reading == reading && (shared || it.model == model) }
        }

    fun entries(): List<List<WordWeight>> =
        if (shared) words.sortedBy { it.id }.groupBy { it.reading to it.text }.values.toList()
        else words.map(::listOf)

    fun adjusted(
        model: ConversionDriver,
        reading: String,
        text: String,
        delta: Int,
        tokens: List<Int>,
        range: IntRange,
    ): ModelWeights {
        val weight = ((of(model, reading).firstOrNull { it.text == text }?.weight ?: 0) + delta).coerceIn(range)
        val own = words.firstOrNull { it.model == model && it.reading == reading && it.text == text }
        val updated = words.map {
            when {
                it.id == own?.id -> it.copy(weight = weight, tokens = tokens)
                shared && it.reading == reading && it.text == text -> it.copy(weight = weight)
                else -> it
            }
        }
        return copy(
            words = if (own != null) updated
            else updated + WordWeight(model, nextId(), reading, text, weight, tokens)
        )
    }

    fun weighted(id: Int, weight: Int): ModelWeights {
        val ids = entryIds(id)
        return copy(words = words.map { if (it.id in ids) it.copy(weight = weight) else it })
    }

    fun removed(id: Int): ModelWeights {
        val ids = entryIds(id)
        return copy(words = words.filterNot { it.id in ids })
    }

    private fun entryIds(id: Int) =
        entries().firstOrNull { entry -> entry.any { it.id == id } }.orEmpty().map { it.id }.toSet()

    private fun nextId() = (words.maxOfOrNull { it.id } ?: 0) + 1
}
