package com.licham.viet

import android.app.*
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.time.LocalDate
import java.time.ZonedDateTime
import kotlin.concurrent.thread

object Reminders {
    private fun at(d: LocalDate, e: Event): ZonedDateTime = d.atTime(e.hour, e.minute).atZone(LunarCalendar.zone)

    /** Phát các nhắc đã đến hạn rồi hẹn báo thức cho lần kế tiếp. Gọi ngoài luồng chính. */
    @Synchronized
    fun sync(context: Context) {
        val prefs = context.getSharedPreferences("nhac", Context.MODE_PRIVATE)
        val events = Store(context).events.filter { it.remind.isNotEmpty() }
        val now = ZonedDateTime.now(LunarCalendar.zone)
        val nowMs = now.toInstant().toEpochMilli()
        val last = prefs.getLong("last", nowMs)

        // Chỉ bù cho hôm nay và hôm qua để không dội thông báo cũ
        for (date in listOf(now.toLocalDate().minusDays(1), now.toLocalDate())) {
            for (e in events) for (off in e.remind) {
                val time = at(date, e).toInstant().toEpochMilli()
                if (time <= nowMs && time > maxOf(last, e.id) && e.on(date.plusDays(off.toLong())))
                    show(context, e, date.plusDays(off.toLong()), off)
            }
        }
        prefs.edit().putLong("last", nowMs).apply()

        var next: ZonedDateTime? = null
        var date = now.toLocalDate()
        var i = 0
        while (next == null && events.isNotEmpty() && i++ < 420) {
            next = events.flatMap { e ->
                e.remind.filter { at(date, e) > now && e.on(date.plusDays(it.toLong())) }.map { at(date, e) }
            }.minOrNull()
            date = date.plusDays(1)
        }
        val am = context.getSystemService(AlarmManager::class.java)
        val pi = PendingIntent.getBroadcast(context, 1, Intent(context, ReminderReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val time = next?.toInstant()?.toEpochMilli()
        if (time == null) am.cancel(pi)
        else if (Scheduler.canExact(context)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pi)
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pi)
    }

    private fun show(context: Context, e: Event, date: LocalDate, off: Int) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel("nhac", "Nhắc sự kiện", NotificationManager.IMPORTANCE_HIGH))
        val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE)
        val text = "${EVENT_TYPES[e.type]} • ${if (off == 0) "hôm nay" else "còn $off ngày"} " +
            "(${date.dayOfMonth}/${date.monthValue})" + if (e.note.isBlank()) "" else "\n${e.note}"
        manager.notify("${e.id}-$off".hashCode(), Notification.Builder(context, "nhac")
            .setSmallIcon(R.drawable.tab_month).setContentTitle(e.name).setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setContentIntent(open).setAutoCancel(true).build())
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        thread { try { Reminders.sync(context.applicationContext) } finally { pending.finish() } }
    }
}
