package com.karasu256.kboard.ui.activities

import android.Manifest
import android.accounts.AccountManager
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import com.karasu256.kboard.features.settings.appSettings
import com.karasu256.kboard.ui.screens.ConversionSettingsScreen

class ConversionSettingsActivity : BaseActivity() {
    private val accountChooser = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        it.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)?.let(appSettings.conversion::addAddress)
    }
    private val accountPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        accountChooser.launch(AccountManager.newChooseAccountIntent(null, null, null, null, null, null, null))
    }

    @Composable
    override fun Content() {
        ConversionSettingsScreen(
            onBack = ::finish,
            onEnableEmail = { accountPermission.launch(Manifest.permission.GET_ACCOUNTS) },
        )
    }
}
