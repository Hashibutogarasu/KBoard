package com.karasu256.kboard.features.ime

import android.text.InputType
import android.view.inputmethod.EditorInfo
import com.karasu256.kboard.data.InputCapabilities
import com.karasu256.kboard.api.InputFieldPolicy

object DefaultInputFieldPolicy : InputFieldPolicy<EditorInfo> {
    override fun resolve(field: EditorInfo): InputCapabilities {
        val isText = field.inputType and InputType.TYPE_MASK_CLASS == InputType.TYPE_CLASS_TEXT
        val password = when (field.inputType and InputType.TYPE_MASK_VARIATION) {
            InputType.TYPE_TEXT_VARIATION_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD -> true
            else -> false
        }
        val allowLearning = field.imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING == 0
        return InputCapabilities(
            allowConversion = isText && !password,
            allowHistory = isText && !password && allowLearning,
            emailField = isText && when (field.inputType and InputType.TYPE_MASK_VARIATION) {
                InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
                InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS -> true
                else -> false
            },
        )
    }
}
