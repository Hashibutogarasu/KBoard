package com.karasu256.kboard.api

import com.karasu256.kboard.data.Edit
import com.karasu256.kboard.data.InputCapabilities
import com.karasu256.kboard.data.Key
import com.karasu256.kboard.realtime.IAIRealtimeDriver
import com.karasu256.kboard.data.KeyboardType

interface IKeyboard : AutoCloseable {
    val type: KeyboardType
    val driver: KeyboardDriver?
    val suggestionDriver: SuggestionDriver?
    val realTimeConvertionDriver: IAIRealtimeDriver? get() = null
    val conversionCorrectionDriver: ConversionCorrectionDriver? get() = null
    val candidatePriority: CandidatePriority? get() = null

    fun open(capabilities: InputCapabilities)
    fun input(key: Key): Edit?
    fun previousWord(beforeCursor: String): String? = driver?.previousWord(beforeCursor)
    fun output(edit: Edit, commit: (String) -> Unit, compose: (String) -> Unit)
}
