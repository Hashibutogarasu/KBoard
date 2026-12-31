package com.karasu256.kboard.api

import com.karasu256.kboard.data.Suggestion

interface ConversionCorrectionDriver : Driver {
    fun allows(reading: String, text: String, candidates: List<Suggestion>): Boolean
}
