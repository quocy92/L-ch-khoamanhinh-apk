package com.licham.viet

import android.app.WallpaperManager
import android.content.Context
import android.os.Build
import android.view.WindowManager

object LockWallpaper {
    fun screenSize(context: Context): Pair<Int, Int> {
        val (w, h) = if (Build.VERSION.SDK_INT >= 30) {
            val b = context.getSystemService(WindowManager::class.java).maximumWindowMetrics.bounds
            b.width() to b.height()
        } else context.resources.displayMetrics.let { it.widthPixels to it.heightPixels }
        return minOf(w, h) to maxOf(w, h)
    }

    /** Đặt hình nền khoá cho hôm nay. Trả về false nếu máy không cho phép. */
    @Synchronized
    fun apply(context: Context): Boolean = runCatching {
        val manager = WallpaperManager.getInstance(context)
        if (!manager.isWallpaperSupported || !manager.isSetWallpaperAllowed) return false
        val today = LunarCalendar.today()
        val (w, h) = screenSize(context)
        val id = manager.setBitmap(Painter.wallpaper(context, today, w, h), null, true, WallpaperManager.FLAG_LOCK)
        if (id != 0) Store(context).appliedDay = today.toEpochDay()
        id != 0
    }.getOrDefault(false)

    /** Chỉ đổi khi người dùng đã đặt, đang bật tự đổi và đã sang ngày khác. */
    fun refresh(context: Context) {
        val store = Store(context)
        if (store.auto && store.appliedDay >= 0 && store.appliedDay != LunarCalendar.today().toEpochDay())
            apply(context)
    }
}
