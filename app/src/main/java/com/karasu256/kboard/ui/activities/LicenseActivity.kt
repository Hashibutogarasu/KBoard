package com.karasu256.kboard.ui.activities

import androidx.compose.runtime.Composable
import com.karasu256.kboard.ui.screens.LicenseScreen

class LicenseActivity : BaseActivity() {
    @Composable
    override fun Content() {
        LicenseScreen(intent.getStringExtra(LIBRARY_ID).orEmpty(), onBack = ::finish)
    }

    companion object {
        const val LIBRARY_ID = "library_id"
    }
}
