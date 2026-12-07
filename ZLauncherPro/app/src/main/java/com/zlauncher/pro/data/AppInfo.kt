package com.zlauncher.pro.data

import androidx.compose.runtime.Immutable

/** A launchable app entry. Holds no Drawables, so it is cheap to keep in memory. */
@Immutable
data class AppInfo(
    val packageName: String,
    val activityName: String,
    val label: String,
) {
    /** Unique, stable identifier: "package/activity". */
    val key: String = "$packageName/$activityName"
}

/** Result of scanning the device: all launchable apps plus suggested default dock packages. */
@Immutable
data class AppCatalog(
    val apps: List<AppInfo>,
    val defaultDockPackages: List<String>,
)
