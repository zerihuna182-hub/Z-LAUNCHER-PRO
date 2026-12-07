package com.zlauncher.pro

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.zlauncher.pro.data.AppCatalog
import com.zlauncher.pro.data.AppInfo
import com.zlauncher.pro.data.LauncherSettings
import com.zlauncher.pro.data.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class Screen { HOME, DRAWER, SETTINGS }

@Immutable
data class UiState(
    val ready: Boolean = false,
    val allApps: List<AppInfo> = emptyList(),
    val homeApps: List<AppInfo> = emptyList(),
    val dockApps: List<AppInfo> = emptyList(),
    val settings: LauncherSettings = LauncherSettings(),
    val screen: Screen = Screen.HOME,
    val isDefaultHome: Boolean = false,
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val zApp = getApplication<ZLauncherApp>()
    private val catalog = MutableStateFlow<AppCatalog?>(null)
    private val screen = MutableStateFlow(Screen.HOME)
    private val defaultHome = MutableStateFlow(false)
    private val messageChannel = Channel<String>(Channel.BUFFER)
    private var refreshJob: Job? = null

    /** One-shot messages (shown as toasts by the activity). */
    val messages: Flow<String> = messageChannel.receiveAsFlow()

    val uiState: StateFlow<UiState> = combine(
        catalog, zApp.settingsStore.settings, screen, defaultHome
    ) { cat, settings, scr, isDefault ->
        buildState(cat, settings, scr, isDefault)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, UiState())

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            refreshApps(debounceMs = 400)
        }
    }

    init {
        val packageFilter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        val localeFilter = IntentFilter(Intent.ACTION_LOCALE_CHANGED)
        // These are protected system broadcasts that only the OS can send, so RECEIVER_EXPORTED is safe.
        // (RECEIVER_NOT_EXPORTED would add a signature-permission requirement on API < 33.)
        ContextCompat.registerReceiver(zApp, packageReceiver, packageFilter, ContextCompat.RECEIVER_EXPORTED)
        ContextCompat.registerReceiver(zApp, packageReceiver, localeFilter, ContextCompat.RECEIVER_EXPORTED)
        refreshApps()
    }

    override fun onCleared() {
        zApp.unregisterReceiver(packageReceiver)
        super.onCleared()
    }

    // ----- state building -----

    private fun buildState(cat: AppCatalog?, s: LauncherSettings, scr: Screen, isDefault: Boolean): UiState {
        if (cat == null) return UiState(settings = s, screen = scr, isDefaultHome = isDefault)
        val byKey = cat.apps.associateBy { it.key }

        val dock = (s.dockKeys?.mapNotNull { byKey[it] } ?: defaultDock(cat)).take(DOCK_MAX)
        val dockKeys = dock.mapTo(HashSet()) { it.key }
        val home = (s.homeKeys?.mapNotNull { byKey[it] } ?: cat.apps.filter { it.key !in dockKeys })
            .take(homeCapacity(s.columns))

        return UiState(true, cat.apps, home, dock, s, scr, isDefault)
    }

    private fun defaultDock(cat: AppCatalog): List<AppInfo> =
        cat.defaultDockPackages.mapNotNull { pkg -> cat.apps.firstOrNull { it.packageName == pkg } }

    fun refreshApps(debounceMs: Long = 0) {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            if (debounceMs > 0) delay(debounceMs)
            catalog.value = zApp.appRepository.load()
        }
    }

    // ----- navigation -----

    fun openDrawer() { screen.value = Screen.DRAWER }
    fun openSettings() { screen.value = Screen.SETTINGS }
    fun goHome() { screen.value = Screen.HOME }
    fun setDefaultHome(value: Boolean) { defaultHome.value = value }

    // ----- settings -----

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { zApp.settingsStore.setThemeMode(mode) }
    fun setColumns(columns: Int) = viewModelScope.launch { zApp.settingsStore.setColumns(columns) }
    fun setShowLabels(show: Boolean) = viewModelScope.launch { zApp.settingsStore.setShowLabels(show) }
    fun resetLayout() = viewModelScope.launch {
        zApp.settingsStore.clearLayout()
        messageChannel.trySend("Home layout reset")
    }

    // ----- layout editing -----

    fun addToHome(app: AppInfo) {
        val st = uiState.value
        val home = st.homeApps.map { it.key }
        if (app.key in home) return
        if (home.size >= homeCapacity(st.settings.columns)) {
            messageChannel.trySend("Home screen is full")
            return
        }
        saveLayout(home + app.key, st.dockApps.map { it.key })
    }

    fun removeFromHome(app: AppInfo) {
        val st = uiState.value
        saveLayout(st.homeApps.map { it.key } - app.key, st.dockApps.map { it.key })
    }

    fun addToDock(app: AppInfo) {
        val st = uiState.value
        val dock = st.dockApps.map { it.key }
        if (app.key in dock) return
        if (dock.size >= DOCK_MAX) {
            messageChannel.trySend("Dock is full")
            return
        }
        saveLayout(st.homeApps.map { it.key }, dock + app.key)
    }

    fun removeFromDock(app: AppInfo) {
        val st = uiState.value
        saveLayout(st.homeApps.map { it.key }, st.dockApps.map { it.key } - app.key)
    }

    private fun saveLayout(home: List<String>, dock: List<String>) {
        viewModelScope.launch { zApp.settingsStore.setLayout(home, dock) }
    }

    companion object {
        const val HOME_ROWS = 4
        const val DOCK_MAX = 5
        fun homeCapacity(columns: Int) = columns * HOME_ROWS
    }
}
