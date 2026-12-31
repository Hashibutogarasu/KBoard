package com.karasu256.kboard.emoji

data class Emoji(
    val glyph: String,
    val name: String,
    val keywords: String,
    val variants: List<String>,
)

class EmojiCatalog(lines: Sequence<String>) {
    val groups = lines.filter(String::isNotBlank).map { it.split('\t') }.groupBy(
        keySelector = { it[0].toInt() },
        valueTransform = { fields ->
            val variants = if (fields[4] == "-") emptyList() else fields[4].split(' ')
            Emoji(fields[1], fields[2], fields[3], variants)
        },
    )
    private val all = groups.values.flatten()
    private val byGlyph = buildMap {
        for (entry in all) {
            put(entry.glyph, entry)
            for (variant in entry.variants) put(variant, entry.copy(glyph = variant))
        }
    }

    fun recent(history: RecentEmoji) = history.values.mapNotNull(byGlyph::get)

    fun search(query: String): List<Emoji> {
        val term = query.trim()
        return all.filter {
            it.glyph == term || it.name.contains(term, ignoreCase = true) ||
                it.keywords.contains(term, ignoreCase = true)
        }
    }
}
