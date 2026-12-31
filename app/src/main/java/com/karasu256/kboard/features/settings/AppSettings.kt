package com.karasu256.kboard.features.settings

import android.content.Context
import com.karasu256.kboard.KBoardApplication

internal class AppSettings(context: Context) {
    val theme = ThemeSettingsRepository(context.getSharedPreferences("theme", Context.MODE_PRIVATE))

    private val repositories: List<SettingsRepository> = listOf(theme)

    fun reset() = repositories.forEach(SettingsRepository::reset)
}

internal val Context.appSettings get() = (applicationContext as KBoardApplication).settings
