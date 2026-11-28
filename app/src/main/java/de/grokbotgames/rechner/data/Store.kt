package de.grokbotgames.rechner.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

private val Context.ds: DataStore<Preferences> by preferencesDataStore(name = "verlaufsrechner")

/** Lokale Speicherung (DataStore im App-Verzeichnis). Nichts verlässt das Gerät. */
class Store(context: Context) {
    private val ds = context.applicationContext.ds
    private val json = Json { ignoreUnknownKeys = true }
    private val serializer = ListSerializer(HistoryEntry.serializer())

    private val kHistory = stringPreferencesKey("history_json")
    private val kModes = stringSetPreferencesKey("enabled_modes")
    private val kSci = booleanPreferencesKey("scientific")
    private val kPrev = booleanPreferencesKey("live_preview")
    private val kThou = booleanPreferencesKey("thousands")
    private val kHaptic = booleanPreferencesKey("haptic")
    private val kTheme = stringPreferencesKey("theme")

    val history: Flow<List<HistoryEntry>> = ds.data.map { p ->
        val raw = p[kHistory]
        if (raw.isNullOrEmpty()) emptyList() else try { json.decodeFromString(serializer, raw) } catch (_: Exception) { emptyList() }
    }

    val settings: Flow<AppSettings> = ds.data.map { p ->
        val valid = Mode.entries.map { it.id }.toSet()
        val modes = p[kModes]?.filter { it in valid }?.toSet()?.takeIf { it.isNotEmpty() } ?: valid
        AppSettings(
            enabledModes = modes,
            scientific = p[kSci] ?: false,
            livePreview = p[kPrev] ?: true,
            thousands = p[kThou] ?: true,
            haptic = p[kHaptic] ?: true,
            theme = ThemeChoice.entries.firstOrNull { it.id == p[kTheme] } ?: ThemeChoice.SYSTEM,
        )
    }

    suspend fun saveHistory(list: List<HistoryEntry>) {
        ds.edit { it[kHistory] = json.encodeToString(serializer, list) }
    }

    suspend fun saveSettings(s: AppSettings) {
        ds.edit {
            it[kModes] = s.enabledModes
            it[kSci] = s.scientific
            it[kPrev] = s.livePreview
            it[kThou] = s.thousands
            it[kHaptic] = s.haptic
            it[kTheme] = s.theme.id
        }
    }
}
