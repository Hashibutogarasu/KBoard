package com.karasu256.kboard.ui.activities

import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Spellcheck
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.karasu256.kboard.R
import com.karasu256.kboard.services.KBoardService
import com.karasu256.kboard.ui.screens.SettingsItem
import com.karasu256.kboard.ui.screens.SettingsScreen
import com.karasu256.kboard.ui.screens.SettingsSection

class SettingsActivity : BaseActivity() {
    @Composable
    override fun Content() {
        val sections = listOf(
            listOf(
                SettingsItem(Icons.Outlined.Keyboard, stringResource(R.string.enable_keyboard), ::openInputMethodSettings),
                SettingsItem(Icons.Outlined.SwapHoriz, stringResource(R.string.switch_keyboard), ::showInputMethodPicker),
                SettingsItem(Icons.Outlined.Language, stringResource(R.string.language), ::openLanguageSettings),
            ),
            listOf(
                SettingsItem(Icons.Outlined.Spellcheck, stringResource(R.string.conversion), {
                    open(ConversionSettingsActivity::class.java)
                }),
                SettingsItem(Icons.Outlined.AutoAwesome, stringResource(R.string.ai_conversion), {
                    open(WeightSettingsActivity::class.java)
                }),
                SettingsItem(Icons.Outlined.Extension, stringResource(R.string.driver_registry), {
                    open(DriverRegistryActivity::class.java)
                }),
                SettingsItem(Icons.Outlined.Palette, stringResource(R.string.theme), {
                    open(ThemeSettingsActivity::class.java)
                }),
                SettingsItem(Icons.Outlined.History, stringResource(R.string.history), {
                    open(HistorySettingsActivity::class.java)
                }),
            ),
            listOf(
                SettingsItem(Icons.Outlined.Tune, stringResource(R.string.advanced_settings), {
                    open(AdvancedSettingsActivity::class.java)
                }),
                SettingsItem(Icons.Outlined.Description, stringResource(R.string.open_source_licenses), {
                    open(LicensesActivity::class.java)
                }),
                SettingsItem(Icons.Outlined.Info, stringResource(R.string.app_info), ::openAppInfo),
            ),
        )
        SettingsScreen(R.string.app_name) {
            items(sections) { SettingsSection(it) }
        }
    }

    private fun open(activity: Class<out BaseActivity>) {
        startActivity(Intent(this, activity))
    }

    private fun openInputMethodSettings() {
        startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
    }

    private fun showInputMethodPicker() {
        getSystemService(InputMethodManager::class.java).showInputMethodPicker()
    }

    private fun openLanguageSettings() {
        val id = ComponentName(this, KBoardService::class.java).flattenToShortString()
        startActivity(
            Intent(Settings.ACTION_INPUT_METHOD_SUBTYPE_SETTINGS).putExtra(Settings.EXTRA_INPUT_METHOD_ID, id)
        )
    }

    private fun openAppInfo() {
        startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
        )
    }
}
