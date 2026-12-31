package com.karasu256.kboard

import com.karasu256.kboard.features.ime.DefaultInputFieldPolicy
import com.karasu256.kboard.features.ime.KeyboardInputService
import com.karasu256.kboard.features.keyboard.JapaneseKeyboard
import com.karasu256.kboard.features.mozc.MozcDriver
import com.karasu256.kboard.features.mozc.MozcSuggestionDriver
import com.karasu256.kboard.mozc.MozcSession

class KBoardService : KeyboardInputService(DefaultInputFieldPolicy) {
    override fun connectJapanese(keyboard: JapaneseKeyboard) {
        val mozc = MozcSession(applicationContext)
        keyboard.connect(MozcDriver(mozc), MozcSuggestionDriver(mozc))
    }
}
