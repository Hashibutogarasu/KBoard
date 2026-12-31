package com.karasu256.kboard.ui.activities

import androidx.compose.runtime.Composable
import com.karasu256.kboard.ui.screens.DriverRegistryScreen

class DriverRegistryActivity : BaseActivity() {
    @Composable
    override fun Content() {
        DriverRegistryScreen(onBack = ::finish)
    }
}
