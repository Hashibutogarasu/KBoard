package com.karasu256.kboard.features.keyboard

import android.content.Context
import com.karasu256.kboard.api.IKeyboard
import com.karasu256.kboard.features.mozc.MozcDriver
import com.karasu256.kboard.features.mozc.MozcSuggestionDriver
import com.karasu256.kboard.mozc.MozcSession

fun registeredKeyboards(context: Context): List<IKeyboard> = listOf(
    JapaneseKeyboard {
        val mozc = MozcSession(context)
        MozcDriver(mozc) to MozcSuggestionDriver(mozc)
    },
    UsQwertyKeyboard(),
)
