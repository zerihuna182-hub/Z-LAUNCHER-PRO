package com.zlauncher.pro.data

import android.app.ActivityManager
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.util.LruCache
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Size-limited in-memory icon cache. Icons are rendered at the exact display size
 * (not the app's full-resolution icon), and the cache is capped by bytes, with a
 * smaller cap on low-RAM devices.
 */
class IconCache(private val context: Context, val sizePx: Int) {

    private val cache: LruCache<String, Bitmap>

    init {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val divisor = if (am.isLowRamDevice) 24 else 12
        val maxBytes = (Runtime.getRuntime().maxMemory() / divisor)
            .toInt()
            .coerceIn(2 * 1024 * 1024, 12 * 1024 * 1024)
        cache = object : LruCache<String, Bitmap>(maxBytes) {
            override fun sizeOf(key: String, value: Bitmap): Int = value.allocationByteCount
        }
    }

    fun getCached(key: String): Bitmap? = cache.get(key)

    suspend fun load(app: AppInfo): Bitmap? {
        cache.get(app.key)?.let { return it }
        return withContext(Dispatchers.IO) {
            try {
                val drawable = context.packageManager
                    .getActivityIcon(ComponentName(app.packageName, app.activityName))
                drawable.toBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
                    .also { cache.put(app.key, it) }
            } catch (e: Exception) {
                null
            }
        }
    }

    fun trimHalf() = cache.trimToSize(cache.maxSize() / 2)

    fun clear() = cache.evictAll()
}
