package com.karasu256.kboard.features.correction

import com.karasu256.kboard.api.ConversionCorrectionDriver
import com.karasu256.kboard.data.Suggestion

internal class ReadingCorrectionDriver : ConversionCorrectionDriver {
    override fun allows(reading: String, text: String, candidates: List<Suggestion>) =
        candidates.any { it.text == text } || staysWithin(reading, text)

    private fun staysWithin(reading: String, text: String): Boolean {
        if (text.length > reading.length) return false
        var position = 0
        return toHiragana(text).filter(::isKana).all { kana ->
            position = reading.indexOf(kana, position) + 1
            position > 0
        }
    }

    private fun toHiragana(text: String) =
        text.map { if (it in '\u30A1'..'\u30F6') it - 0x60 else it }.joinToString("")

    private fun isKana(character: Char) = character in '\u3041'..'\u3096' || character == 'ー'
}
