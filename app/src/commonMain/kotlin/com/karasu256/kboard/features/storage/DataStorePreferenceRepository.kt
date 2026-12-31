package com.karasu256.kboard.features.storage

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlin.concurrent.Volatile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

class DataStorePreferenceRepository(
    private val store: DataStore<Preferences>,
    private val scope: CoroutineScope,
    initial: Preferences,
) : PreferenceRepository {
    @Volatile
    private var cache = initial

    override fun boolean(key: String) = cache[booleanPreferencesKey(key)]
    override fun int(key: String) = cache[intPreferencesKey(key)]
    override fun string(key: String) = cache[stringPreferencesKey(key)]
    override fun strings(key: String) = cache[stringSetPreferencesKey(key)]

    override fun setBoolean(key: String, value: Boolean?) = set(booleanPreferencesKey(key), value)
    override fun setInt(key: String, value: Int?) = set(intPreferencesKey(key), value)
    override fun setString(key: String, value: String?) = set(stringPreferencesKey(key), value)
    override fun setStrings(key: String, value: Set<String>?) = set(stringSetPreferencesKey(key), value)

    private fun <T> set(key: Preferences.Key<T>, value: T?) {
        val change: (MutablePreferences) -> Unit = {
            if (value == null) it.remove(key) else it[key] = value
        }
        cache = cache.toMutablePreferences().apply(change)
        scope.launch(start = CoroutineStart.UNDISPATCHED) { store.edit { change(it) } }
    }
}
