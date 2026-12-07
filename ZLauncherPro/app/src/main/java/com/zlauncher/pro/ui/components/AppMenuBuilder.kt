package com.zlauncher.pro.ui.components

import android.content.Context
import com.zlauncher.pro.LauncherViewModel
import com.zlauncher.pro.data.AppInfo
import com.zlauncher.pro.util.AppLauncher

/** Builds the long-press menu for an app, using the layout at the moment the menu opens. */
class AppMenuBuilder(
    private val context: Context,
    private val viewModel: LauncherViewModel,
) {
    fun build(app: AppInfo): List<AppAction> {
        val st = viewModel.uiState.value
        val inHome = st.homeApps.any { it.key == app.key }
        val inDock = st.dockApps.any { it.key == app.key }
        return buildList {
            add(
                if (inHome) AppAction("Remove from home") { viewModel.removeFromHome(app) }
                else AppAction("Add to home") { viewModel.addToHome(app) }
            )
            add(
                if (inDock) AppAction("Remove from dock") { viewModel.removeFromDock(app) }
                else AppAction("Add to dock") { viewModel.addToDock(app) }
            )
            add(AppAction("App info") { AppLauncher.openAppInfo(context, app) })
            add(AppAction("Uninstall") { AppLauncher.uninstall(context, app) })
        }
    }
}
