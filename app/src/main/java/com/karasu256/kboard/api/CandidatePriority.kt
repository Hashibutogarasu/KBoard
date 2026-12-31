package com.karasu256.kboard.api

import com.karasu256.kboard.data.Suggestion

interface CandidatePriority {
    fun weight(reading: String, text: String): Int
    fun rank(reading: String, suggestions: List<Suggestion>): List<Suggestion>
    fun adjust(reading: String, text: String, delta: Int)
}
