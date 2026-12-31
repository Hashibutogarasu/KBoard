package com.karasu256.kboard.features.keyboard

import android.content.Context
import com.karasu256.kboard.KBoardApplication
import com.karasu256.kboard.R
import com.karasu256.kboard.api.IKeyboard
import com.karasu256.kboard.data.ConversionDriver
import com.karasu256.kboard.features.accounts.EmailSuggestionDriver
import com.karasu256.kboard.features.correction.ReadingCorrectionDriver
import com.karasu256.kboard.features.mozc.MozcDriver
import com.karasu256.kboard.features.mozc.MozcEnglishDriver
import com.karasu256.kboard.features.mozc.MozcEnglishSuggestionDriver
import com.karasu256.kboard.features.mozc.MozcSuggestionDriver
import com.karasu256.kboard.features.settings.appSettings
import com.karasu256.kboard.features.weights.ModelCandidatePriority
import com.karasu256.kboard.mozc.MozcSession

fun registeredKeyboards(context: Context): List<IKeyboard> {
    val model = {
        val application = context.applicationContext as KBoardApplication
        val drivers = context.appSettings.drivers
        when {
            drivers.isEnabled(ConversionDriver.ShuntiIME) ->
                ConversionDriver.ShuntiIME to application.shuntiIMEDriver
            drivers.isEnabled(ConversionDriver.RealTime) ->
                ConversionDriver.RealTime to application.zenzDriver
            else -> null
        }
    }
    return listOf(
        JapaneseKeyboard(
            spaceReplacement = {
                if (context.appSettings.conversion.saved) null else context.getString(R.string.full_width_space)
            },
            realTime = { model()?.second },
            correction = {
                if (context.appSettings.drivers.isEnabled(ConversionDriver.Correction)) {
                    ReadingCorrectionDriver()
                } else null
            },
            priority = {
                model()?.let { (name, driver) ->
                    ModelCandidatePriority(name, driver, context.appSettings.weights)
                }
            },
        ) {
            val core = MozcDriver(MozcSession(context))
            core to core
        },
        UsQwertyKeyboard(conversionEnabled = { context.appSettings.keyboard.saved }) { capabilities ->
            val email = context.appSettings.email.saved
            val addresses = if (capabilities.allowHistory && email.enabled) email.addresses.sorted() else emptyList()
            val mozc = MozcSession(context, alphabet = true)
            val suggestions =
                MozcEnglishSuggestionDriver(mozc, MozcSuggestionDriver(mozc), EmailSuggestionDriver(addresses))
            val core = MozcEnglishDriver(mozc, capabilities.emailField, suggestions)
            core to core
        },
    )
}
