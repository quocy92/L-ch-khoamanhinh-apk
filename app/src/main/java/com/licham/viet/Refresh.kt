package com.licham.viet

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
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
        // Mốc kế tiếp: đầu giờ âm (giờ lẻ) cho widget giờ, hoặc 0h00
        val now = ZonedDateTime.now(LunarCalendar.zone)
        var time = now.truncatedTo(ChronoUnit.HOURS).plusHours(1)
        while (time.hour != 0 && time.hour % 2 == 0) time = time.plusHours(1)
        val next = time.toInstant().toEpochMilli() + 1_000
        val type = if (time.hour == 0) AlarmManager.RTC_WAKEUP else AlarmManager.RTC
        val pi = PendingIntent.getBroadcast(context, 0,
            Intent(context, MidnightAlarmReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        if (canExact(context)) am.setExactAndAllowWhileIdle(type, next, pi)
        else am.setAndAllowWhileIdle(type, next, pi)

        // Dự phòng khi hệ thống trì hoãn hoặc huỷ báo thức
        WorkManager.getInstance(context).enqueueUniquePeriodicWork("refresh",
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<RefreshWorker>(1, TimeUnit.HOURS).build())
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
    private val actions = setOf(Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED,
        Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED,
        "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED")

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action in actions) refreshAndReschedule(context)
    }
}
