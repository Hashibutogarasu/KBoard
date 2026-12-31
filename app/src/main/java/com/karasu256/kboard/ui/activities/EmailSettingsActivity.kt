package com.karasu256.kboard.ui.activities

import android.accounts.AccountManager
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import com.karasu256.kboard.features.settings.appSettings
import com.karasu256.kboard.ui.screens.EmailSettingsScreen

class EmailSettingsActivity : BaseActivity() {
    private val accountChooser = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        val address = it.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME) ?: return@registerForActivityResult
        val repository = appSettings.email
        repository.draft = repository.draft.copy(
            enabled = true,
            addresses = repository.draft.addresses + address,
        )
    }

    @Composable
    override fun Content() {
        EmailSettingsScreen(
            onBack = ::finish,
            onAddAccount = {
                accountChooser.launch(AccountManager.newChooseAccountIntent(null, null, null, null, null, null, null))
            },
        )
    }
}
