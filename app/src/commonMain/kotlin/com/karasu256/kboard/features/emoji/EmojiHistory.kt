package com.karasu256.kboard.features.emoji

import com.karasu256.kboard.data.RecentEmoji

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

    fun clear() {
        write("")
        recent = RecentEmoji()
    }
}
