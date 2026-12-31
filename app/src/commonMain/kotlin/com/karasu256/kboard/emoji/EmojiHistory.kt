package com.karasu256.kboard.emoji

data class RecentEmoji(val values: List<String> = emptyList()) {
    fun used(emoji: String): RecentEmoji {
        if (emoji.isBlank()) return this
        return RecentEmoji((listOf(emoji) + values.filterNot { it == emoji }).take(LIMIT))
    }

    companion object {
        const val LIMIT = 18
    }
}

class EmojiHistory(
    read: () -> String?,
    private val write: (String) -> Unit,
) {
    var recent = RecentEmoji(
        read().orEmpty().lineSequence().filter(String::isNotBlank).distinct().take(RecentEmoji.LIMIT).toList()
    )
        private set

    fun record(emoji: String) {
        val updated = recent.used(emoji)
        if (updated == recent) return
        write(updated.values.joinToString("\n"))
        recent = updated
    }
}
