package com.karasu256.kboard.features.keyboard

import android.content.Context
import com.karasu256.kboard.api.IKeyboard
import com.karasu256.kboard.features.accounts.EmailSuggestionDriver
import com.karasu256.kboard.features.accounts.emailAccounts
import com.karasu256.kboard.features.mozc.MozcDriver
import com.karasu256.kboard.features.mozc.MozcEnglishDriver
import com.karasu256.kboard.features.mozc.MozcEnglishSuggestionDriver
import com.karasu256.kboard.features.mozc.MozcSuggestionDriver
import com.karasu256.kboard.features.settings.appSettings
import com.karasu256.kboard.mozc.MozcSession

fun registeredKeyboards(context: Context): List<IKeyboard> = listOf(
    JapaneseKeyboard {
        val mozc = MozcSession(context)
        MozcDriver(mozc) to MozcSuggestionDriver(mozc)
    },
    UsQwertyKeyboard(conversionEnabled = { context.appSettings.keyboard.saved }) { capabilities ->
        val conversion = context.appSettings.conversion
        val addresses = if (capabilities.allowHistory && conversion.saved) {
            (conversion.addresses + emailAccounts(context)).distinct()
        } else emptyList()
        val mozc = MozcSession(context, alphabet = true)
        MozcEnglishDriver(mozc, capabilities.emailField) to
            MozcEnglishSuggestionDriver(mozc, MozcSuggestionDriver(mozc), EmailSuggestionDriver(addresses))
    },
)
