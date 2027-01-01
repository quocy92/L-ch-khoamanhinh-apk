package com.licham.viet

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object AppSync {
    fun onResume(scope: CoroutineScope, context: Context) {
        val appContext = context.applicationContext
        Scheduler.schedule(appContext)
        scope.launch(Dispatchers.IO) {
            refreshAllWidgets(appContext)
            LockWallpaper.refresh(appContext)
            Reminders.sync(appContext)
        }
    }

    fun onWidgetStyleChanged(scope: CoroutineScope, context: Context, style: Int) {
        val appContext = context.applicationContext
        Store(appContext).widgetStyle = style
        scope.launch(Dispatchers.IO) {
            refreshAllWidgets(appContext)
            val store = Store(appContext)
            if (store.auto && store.appliedDay >= 0) {
                LockWallpaper.refresh(appContext, force = true)
            }
        }
    }

    fun onWeatherChanged(scope: CoroutineScope, context: Context) {
        val appContext = context.applicationContext
        scope.launch(Dispatchers.IO) {
            ReceiverWeather.updateAllWidgets(appContext)
            val store = Store(appContext)
            if (store.style in 2..3 && store.auto && store.appliedDay >= 0) {
                LockWallpaper.refresh(appContext, force = true)
            }
        }
    }

    fun onEventsChanged(scope: CoroutineScope, context: Context) {
        val appContext = context.applicationContext
        scope.launch(Dispatchers.IO) {
            refreshAllWidgets(appContext)
            Reminders.sync(appContext)
            val store = Store(appContext)
            if (store.auto && store.appliedDay >= 0) {
                LockWallpaper.refresh(appContext, force = true)
            }
        }
    }
}