package com.zlauncher.pro

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zlauncher.pro.data.AppInfo
import com.zlauncher.pro.ui.components.AppMenuBuilder
import com.zlauncher.pro.ui.drawer.AppDrawer
import com.zlauncher.pro.ui.home.HomeScreen
import com.zlauncher.pro.ui.settings.SettingsScreen
import com.zlauncher.pro.ui.theme.ZLauncherTheme
import com.zlauncher.pro.ui.theme.resolveDark
import com.zlauncher.pro.util.AppLauncher

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val transparent = android.graphics.Color.TRANSPARENT
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(transparent),
            navigationBarStyle = SystemBarStyle.dark(transparent),
        )

        val iconCache = (application as ZLauncherApp).iconCache
        val menu = AppMenuBuilder(this, viewModel)

        val launch: (AppInfo) -> Unit = { app ->
            AppLauncher.launch(this, app)
            if (viewModel.uiState.value.screen != Screen.HOME) viewModel.goHome()
        }

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val darkTheme = state.settings.themeMode.resolveDark()

            ZLauncherTheme(state.settings.themeMode) {
                // Home sits over the wallpaper (light icons). Drawer/settings use theme surfaces.
                val lightBars = state.screen != Screen.HOME && !darkTheme
                SideEffect {
                    val controller = WindowCompat.getInsetsController(window, window.decorView)
                    controller.isAppearanceLightStatusBars = lightBars
                    controller.isAppearanceLightNavigationBars = lightBars
                }

                BackHandler(enabled = state.screen != Screen.HOME) { viewModel.goHome() }

                LaunchedEffect(Unit) {
                    viewModel.messages.collect { msg ->
                        Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                    }
                }

                Box(Modifier.fillMaxSize()) {
                    HomeScreen(
                        state = state,
                        iconCache = iconCache,
                        menu = menu,
                        onLaunch = launch,
                        onOpenDrawer = viewModel::openDrawer,
                        onOpenSettings = viewModel::openSettings,
                    )

                    AnimatedVisibility(
                        visible = state.screen == Screen.DRAWER,
                        enter = slideInVertically { it } + fadeIn(),
                        exit = slideOutVertically { it } + fadeOut(),
                    ) {
                        AppDrawer(
                            state = state,
                            iconCache = iconCache,
                            menu = menu,
                            onLaunch = launch,
                            onClose = viewModel::goHome,
                        )
                    }

                    AnimatedVisibility(
                        visible = state.screen == Screen.SETTINGS,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        SettingsScreen(
                            state = state,
                            onBack = viewModel::goHome,
                            onThemeMode = { viewModel.setThemeMode(it) },
                            onColumns = { viewModel.setColumns(it) },
                            onShowLabels = { viewModel.setShowLabels(it) },
                            onResetLayout = { viewModel.resetLayout() },
                            onSetDefaultHome = { AppLauncher.openDefaultHomeSettings(this@MainActivity) },
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.setDefaultHome(AppLauncher.isDefaultHome(this))
    }

    /** Pressing the Home button while we're the launcher returns to the home screen. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) {
            viewModel.goHome()
        }
    }
}
