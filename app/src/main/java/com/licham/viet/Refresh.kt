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

        // 1. Báo thức ưu tiên cao nhất cho đúng 00:00:00 ngày mới (đổi ngày widget + hình nền khóa)
        val midnight = now.toLocalDate().plusDays(1).atStartOfDay(LunarCalendar.zone)
        val midnightMillis = midnight.toInstant().toEpochMilli() + 500
        val midnightPi = PendingIntent.getBroadcast(
            context, 0,
            Intent(context, MidnightAlarmReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val showIntent = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        am.setAlarmClock(AlarmManager.AlarmClockInfo(midnightMillis, showIntent), midnightPi)

        // 2. Dự phòng mỗi 1 tiếng bằng WorkManager
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "refresh",
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<RefreshWorker>(1, TimeUnit.HOURS).build()
        )
    }
    fun scheduleMinuteTick(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java)
        val now = ZonedDateTime.now(LunarCalendar.zone)
        val nextMinute = now.truncatedTo(ChronoUnit.MINUTES).plusMinutes(1).toInstant().toEpochMilli() + 200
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
        refreshAllWidgets(applicationContext)
        return Result.success()
    }
}

class MinuteTickReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val ids = GlanceAppWidgetManager(context).getGlanceIds(ThayWidget::class.java)
                if (ids.isNotEmpty()) {
                    ThayWidget().refresh(context.applicationContext)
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
            refreshAllWidgets(context.applicationContext)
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
