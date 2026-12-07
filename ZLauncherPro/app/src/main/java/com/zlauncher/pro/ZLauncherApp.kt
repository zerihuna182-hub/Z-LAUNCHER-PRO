package com.zlauncher.pro

import android.app.Application
import android.content.ComponentCallbacks2
import com.zlauncher.pro.data.AppRepository
import com.zlauncher.pro.data.IconCache
import com.zlauncher.pro.data.SettingsStore

class ZLauncherApp : Application() {

    val settingsStore: SettingsStore by lazy { SettingsStore(this) }
    val appRepository: AppRepository by lazy { AppRepository(this) }
    lateinit var iconCache: IconCache
        private set

    override fun onCreate() {
        super.onCreate()
        // 48dp icons, capped at 144px so huge-density screens don't waste RAM.
        val sizePx = (48 * resources.displayMetrics.density).toInt().coerceIn(48, 144)
        iconCache = IconCache(this, sizePx)
    }

    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        when {
            level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND -> iconCache.clear()
            level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN -> iconCache.trimHalf()
        }
    }
}
