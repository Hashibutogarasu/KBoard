package com.karasu256.kboard.ui.activities

import android.content.Intent
import androidx.compose.runtime.Composable
import com.karasu256.kboard.ui.screens.LicensesScreen

class LicensesActivity : BaseActivity() {
    @Composable
    override fun Content() {
        LicensesScreen(
            onBack = ::finish,
            onOpen = {
                startActivity(Intent(this, LicenseActivity::class.java).putExtra(LicenseActivity.LIBRARY_ID, it))
            },
        )
    }
}
