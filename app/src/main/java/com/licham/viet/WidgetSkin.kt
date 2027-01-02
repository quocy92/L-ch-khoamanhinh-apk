package com.licham.viet

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context

/** Kiểu nền chung cho mọi widget: kính lỏng (mờ trong, chữ trắng) hoặc đặc (trắng, chữ đen). */
object WidgetSkin {
    private fun prefs(context: Context) = context.getSharedPreferences("widget_skin", Context.MODE_PRIVATE)

    fun isGlass(context: Context) = prefs(context).getBoolean("glass", true)

    fun background(context: Context) =
        if (isGlass(context)) R.drawable.bg_widget_glass else R.drawable.bg_widget_card_flat

    suspend fun set(context: Context, glass: Boolean) {
        prefs(context).edit().putBoolean("glass", glass).apply()
        val manager = AppWidgetManager.getInstance(context)
        manager.getAppWidgetIds(ComponentName(context, ReceiverWeather::class.java))
            .forEach { ReceiverWeather.updateAppWidget(context, manager, it) }
        manager.getAppWidgetIds(ComponentName(context, ReceiverBankQr::class.java))
            .forEach { ReceiverBankQr.updateAppWidget(context, manager, it) }
        refreshAllWidgets(context)
    }
}
