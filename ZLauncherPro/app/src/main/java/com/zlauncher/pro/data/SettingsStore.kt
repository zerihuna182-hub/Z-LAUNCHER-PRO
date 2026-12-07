package com.zlauncher.pro.data

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "z_launcher_settings")

enum class ThemeMode { SYSTEM, LIGHT, DARK }

@Immutable
data class LauncherSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val columns: Int = 4,
    val showLabels: Boolean = true,
    /** Ordered "package/activity" keys on the home grid. null = never customised (use defaults). */
    val homeKeys: List<String>? = null,
    /** Ordered keys in the dock. null = never customised (use defaults). */
    val dockKeys: List<String>? = null,
)

class SettingsStore(context: Context) {

    private val store = context.applicationContext.dataStore

    val settings: Flow<LauncherSettings> = store.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { p ->
            LauncherSettings(
                themeMode = runCatching { ThemeMode.valueOf(p[THEME] ?: "") }.getOrDefault(ThemeMode.SYSTEM),
                columns = (p[COLUMNS] ?: 4).coerceIn(4, 5),
                showLabels = p[SHOW_LABELS] ?: true,
                homeKeys = decode(p[HOME]),
                dockKeys = decode(p[DOCK]),
            )
        }

    suspend fun setThemeMode(mode: ThemeMode) = store.edit { it[THEME] = mode.name }
    suspend fun setColumns(columns: Int) = store.edit { it[COLUMNS] = columns.coerceIn(4, 5) }
    suspend fun setShowLabels(show: Boolean) = store.edit { it[SHOW_LABELS] = show }

    suspend fun setLayout(home: List<String>, dock: List<String>) = store.edit {
        it[HOME] = home.joinToString(",")
        it[DOCK] = dock.joinToString(",")
    }

    suspend fun clearLayout() = store.edit {
        it.remove(HOME)
        it.remove(DOCK)
    }

    private fun decode(raw: String?): List<String>? = when {
        raw == null -> null
        raw.isBlank() -> emptyList()
        else -> raw.split(',')
    }

    private companion object {
        val THEME = stringPreferencesKey("theme_mode")
        val COLUMNS = intPreferencesKey("columns")
        val SHOW_LABELS = booleanPreferencesKey("show_labels")
        val HOME = stringPreferencesKey("home_keys")
        val DOCK = stringPreferencesKey("dock_keys")
    }
}
