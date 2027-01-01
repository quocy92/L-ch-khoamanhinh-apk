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
        if (Store(context).style in 2..3) LockWeather.fetch(context)
        val id = manager.setBitmap(Painter.wallpaper(context, today, w, h), null, true, WallpaperManager.FLAG_LOCK)
        if (id != 0) Store(context).apply {
            appliedDay = today.toEpochDay()
            appliedAt = System.currentTimeMillis()
        }
        id != 0
    }.getOrDefault(false)

    /** Chỉ đổi khi người dùng đã đặt và đang bật tự đổi, trừ khi ép cập nhật. */
    fun refresh(context: Context, force: Boolean = false) {
        val store = Store(context)
        // Kiểu Thời tiết vẽ lại khoảng mỗi giờ, các kiểu khác mỗi ngày một lần
        val stale = force ||
            store.appliedDay != LunarCalendar.today().toEpochDay() ||
            (store.style in 2..3 && System.currentTimeMillis() - store.appliedAt > 55 * 60_000L)
        if (store.auto && store.appliedDay >= 0 && stale) apply(context)
    }
}