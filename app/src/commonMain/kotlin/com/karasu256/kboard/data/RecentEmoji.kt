package com.karasu256.kboard.data

data class RecentEmoji(val values: List<String> = emptyList()) {
    fun used(emoji: String): RecentEmoji {
        if (emoji.isBlank()) return this
        return RecentEmoji((listOf(emoji) + values.filterNot { it == emoji }).take(LIMIT))
    }

    companion object {
        const val LIMIT = 18
    }
}
