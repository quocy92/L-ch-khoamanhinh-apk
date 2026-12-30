package com.licham.viet

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.work.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import java.util.concurrent.TimeUnit

object Scheduler {
    fun canExact(context: Context) = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
        context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    fun schedule(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java)
        val now = ZonedDateTime.now(LunarCalendar.zone)

        // 1. Mốc kế tiếp: đầu giờ âm (giờ lẻ) cho widget giờ, hoặc 0h00
        var time = now.truncatedTo(ChronoUnit.HOURS).plusHours(1)
        while (time.hour != 0 && time.hour % 2 == 0) time = time.plusHours(1)
        val next = time.toInstant().toEpochMilli() + 1_000
        val type = if (time.hour == 0) AlarmManager.RTC_WAKEUP else AlarmManager.RTC
        val pi = PendingIntent.getBroadcast(
            context, 0,
            Intent(context, MidnightAlarmReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (canExact(context)) am.setExactAndAllowWhileIdle(type, next, pi)
        else am.setAndAllowWhileIdle(type, next, pi)

        // 2. Hẹn giờ cập nhật từng phút cho SmartWidget (nếu đang đặt ngoài màn hình chính)
        scheduleMinuteTick(context)

        // 3. Dự phòng mỗi 30 phút để đồng bộ thời tiết & dữ liệu mới nhất
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "refresh",
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<RefreshWorker>(30, TimeUnit.MINUTES).build()
        )
    }

    fun scheduleMinuteTick(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java)
        val now = ZonedDateTime.now(LunarCalendar.zone)
        val nextMinute = now.truncatedTo(ChronoUnit.MINUTES).plusMinutes(1).toInstant().toEpochMilli() + 250
        val pi = PendingIntent.getBroadcast(
            context, 101,
            Intent(context, MinuteTickReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (canExact(context)) am.setExactAndAllowWhileIdle(AlarmManager.RTC, nextMinute, pi)
        else am.setAndAllowWhileIdle(AlarmManager.RTC, nextMinute, pi)
    }
}

class RefreshWorker(c: Context, p: WorkerParameters) : CoroutineWorker(c, p) {
    override suspend fun doWork(): Result {
        Reminders.sync(applicationContext)
        LockWallpaper.refresh(applicationContext)
        refreshAllWidgets(applicationContext, forceWeather = true)
        return Result.success()
    }
}

class MinuteTickReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val ids = GlanceAppWidgetManager(context).getGlanceIds(SmartWidget::class.java)
                if (ids.isNotEmpty()) {
                    SmartWidget().refresh(context.applicationContext, forceWeather = false)
                    Scheduler.scheduleMinuteTick(context.applicationContext)
                }
            } finally {
                pending.finish()
            }
        }
    }
}

private fun BroadcastReceiver.refreshAndReschedule(context: Context) {
    Scheduler.schedule(context)
    val pending = goAsync()
    CoroutineScope(Dispatchers.Default).launch {
        try {
            Reminders.sync(context.applicationContext)
            LockWallpaper.refresh(context.applicationContext)
            refreshAllWidgets(context.applicationContext, forceWeather = true)
        } finally { pending.finish() }
    }
}

class MidnightAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = refreshAndReschedule(context)
}

class BootReceiver : BroadcastReceiver() {
    private val actions = setOf(
        Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED,
        Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED,
        "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"
    )

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action in actions) refreshAndReschedule(context)
    }
}
