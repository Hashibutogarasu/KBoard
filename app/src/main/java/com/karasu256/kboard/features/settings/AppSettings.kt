package com.karasu256.kboard.features.settings

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStoreFile
import com.karasu256.kboard.KBoardApplication
import com.karasu256.kboard.features.emoji.EmojiHistory
import com.karasu256.kboard.features.storage.DataStorePreferenceRepository
import com.karasu256.kboard.features.storage.DriverSettingsRepository
import com.karasu256.kboard.features.storage.ModelWeightRepository
import com.karasu256.kboard.features.storage.PreferenceRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

internal class AppSettings(context: Context) {
    val preferences: PreferenceRepository = createPreferences(context)

    val theme = ThemeSettingsRepository(preferences)
    val keyboard = KeyboardSettingsRepository(preferences)
    val email = EmailSettingsRepository(preferences)
    val conversion = ConversionSettingsRepository(preferences)
    val drivers = DriverRegistry(DriverSettingsRepository(preferences))
    val weights = ModelWeightSettingsRepository(ModelWeightRepository(preferences))
    val emojiHistory = EmojiHistory(
        read = { preferences.string("recent") },
        write = { preferences.setString("recent", it) },
    )
    val symbolHistory = EmojiHistory(
        read = { preferences.string("recent_symbols") },
        write = { preferences.setString("recent_symbols", it) },
    )

    private val repositories: List<SettingsRepository> = listOf(theme, keyboard, email, conversion, drivers, weights)

    fun reset() = repositories.forEach(SettingsRepository::reset)

    private fun createPreferences(context: Context): PreferenceRepository {
        val store = PreferenceDataStoreFactory.create(
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
            migrations = listOf("theme", "keyboard", "conversion", "conversion_options", "emoji")
                .map { SharedPreferencesMigration(context, it) },
        ) { context.preferencesDataStoreFile("settings") }
        return DataStorePreferenceRepository(
            store = store,
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            initial = runBlocking { store.data.first() },
        )
    }
}

internal val Context.appSettings get() = (applicationContext as KBoardApplication).settings
