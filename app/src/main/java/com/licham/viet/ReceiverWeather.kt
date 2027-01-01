package com.licham.viet

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.graphics.Color
import android.widget.RemoteViews

class ReceiverWeather : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { id ->
            updateAppWidget(context, appWidgetManager, id)
        }
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        Scheduler.schedule(context.applicationContext)
    }

    companion object {
        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, ReceiverWeather::class.java))
            ids.forEach { id -> updateAppWidget(context, manager, id) }
        }

        fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_weather)
            val isGlass = runCatching { Store(context).widgetStyle == 1 }.getOrDefault(false)

            if (isGlass) {
                views.setInt(R.id.weather_widget_root, "setBackgroundResource", R.drawable.bg_widget_glass)
            } else {
                views.setInt(R.id.weather_widget_root, "setBackgroundColor", Color.WHITE)
            }

            val transparentTargets = intArrayOf(
                R.id.weather_header_row,
                R.id.weather_forecast_row,
                R.id.weather_day_0,
                R.id.weather_day_1,
                R.id.weather_day_2
            )
            transparentTargets.forEach { viewId ->
                runCatching {
                    views.setInt(viewId, "setBackgroundColor", Color.TRANSPARENT)
                }
            }

            val forecast = LockWeather.cached(context)
            if (forecast != null) {
                views.setTextViewText(R.id.weather_temp, "${forecast.temp}°")
                views.setTextViewText(R.id.weather_desc, forecast.desc)
                views.setTextViewText(R.id.weather_minmax, "C:${forecast.max}° T:${forecast.min}°")
            } else {
                views.setTextViewText(R.id.weather_temp, "—°")
                views.setTextViewText(R.id.weather_desc, "Đang cập nhật")
            }

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
