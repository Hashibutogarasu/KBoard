package com.karasu256.kboard.features.keyboard

import com.karasu256.kboard.api.CandidatePriority
import com.karasu256.kboard.api.ConversionCorrectionDriver
import com.karasu256.kboard.api.IKeyboard
import com.karasu256.kboard.api.KeyboardDriver
import com.karasu256.kboard.realtime.IAIRealtimeDriver
import com.karasu256.kboard.api.SuggestionDriver
import com.karasu256.kboard.data.Edit
import com.karasu256.kboard.data.InputCapabilities
import com.karasu256.kboard.data.Key
import com.karasu256.kboard.data.KeyboardType

class JapaneseKeyboard(
    private val spaceReplacement: () -> String?,
    private val realTime: () -> IAIRealtimeDriver?,
    private val correction: () -> ConversionCorrectionDriver?,
    private val priority: () -> CandidatePriority? = { null },
    private val connect: () -> Pair<KeyboardDriver, SuggestionDriver>,
) : IKeyboard {
    override val type = KeyboardType.Japanese
    override var driver: KeyboardDriver? = null
        private set
    override var suggestionDriver: SuggestionDriver? = null
        private set

    override val realTimeConvertionDriver get() = if (driver != null) realTime() else null
    override val conversionCorrectionDriver get() = if (driver != null) correction() else null
    override val candidatePriority get() = if (driver != null) priority() else null

    override fun open(capabilities: InputCapabilities) {
        if (!capabilities.allowConversion) return
        check(driver == null)
        val (keyboard, suggestions) = connect()
        driver = keyboard
        suggestionDriver = suggestions
    }

    override fun input(key: Key): Edit? {
        val active = driver
        if (active != null) {
            return active.input(key)
                ?: if (key == Key.Space) spaceReplacement()?.let { Edit(it, "") } else null
        }
        return if (key is Key.Text) Edit(key.value, "") else null
    }

    override fun output(edit: Edit, commit: (String) -> Unit, compose: (String) -> Unit) {
        if (edit.committed.isNotEmpty()) commit(edit.committed)
        if (edit.composing.isNotEmpty() || edit.committed.isEmpty()) compose(edit.composing)
    }

    override fun close() {
        val active = driver
        driver = null
        suggestionDriver = null
        realTime()?.cancel()
        active?.close()
    }
}
