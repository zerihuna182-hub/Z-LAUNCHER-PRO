package com.zlauncher.pro.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AppRepository(private val context: Context) {

    /** Scans launchable apps off the main thread. Only labels are loaded here; icons are lazy. */
    suspend fun load(): AppCatalog = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)

        val apps = pm.queryIntentActivities(query, 0)
            .asSequence()
            .mapNotNull { ri ->
                val ai = ri.activityInfo ?: return@mapNotNull null
                if (ai.packageName == context.packageName) {
                    null
                } else {
                    AppInfo(ai.packageName, ai.name, ri.loadLabel(pm).toString())
                }
            }
            .distinctBy { it.key }
            .sortedWith(Comparator { a, b -> a.label.compareTo(b.label, ignoreCase = true) })
            .toList()

        AppCatalog(apps = apps, defaultDockPackages = resolveDefaultDockPackages(pm))
    }

    /** Finds the device's default phone, messaging, browser and camera apps (if any). */
    private fun resolveDefaultDockPackages(pm: PackageManager): List<String> {
        val intents = listOf(
            Intent(Intent.ACTION_DIAL),
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MESSAGING),
            Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com"))
                .addCategory(Intent.CATEGORY_BROWSABLE),
            Intent(MediaStore.ACTION_IMAGE_CAPTURE),
        )
        return intents
            .mapNotNull { pm.resolveActivity(it, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName }
            .filter { it != "android" } // "android" = system chooser, i.e. no default set
            .distinct()
    }
}
