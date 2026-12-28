package com.licham.viet

import android.content.Context
import java.io.File
import java.time.LocalDate

data class Event(val name: String, val day: Int, val month: Int, val lunar: Boolean) {
    fun on(d: LocalDate): Boolean = if (lunar) {
        val l = LunarCalendar.toLunar(d)
        !l.leap && l.day == day && l.month == month
    } else d.dayOfMonth == day && d.monthValue == month
}

class Store(context: Context) {
    private val p = context.getSharedPreferences("lich", Context.MODE_PRIVATE)
    val photo = File(context.filesDir, "lock_photo")

    private fun int(key: String, def: Int) = p.getInt(key, def)
    private fun put(key: String, v: Int) = p.edit().putInt(key, v).apply()

    var theme: Int get() = int("theme", 0); set(v) = put("theme", v)
    var template: Int get() = int("template", 0); set(v) = put("template", v)
    var minimal: Boolean get() = p.getBoolean("minimal", false); set(v) = p.edit().putBoolean("minimal", v).apply()
    /** 0 = con giáp, 1 = màu theo mẫu, 2 = màu đơn, 3 = ảnh của bạn */
    var background: Int get() = int("bg", 0); set(v) = put("bg", v)
    var zodiac: Int get() = int("zodiac", -1); set(v) = put("zodiac", v)
    var color: Int get() = int("color", 0xFF263238.toInt()); set(v) = put("color", v)
    var center: Boolean get() = p.getBoolean("center", false); set(v) = p.edit().putBoolean("center", v).apply()
    var clear: Boolean get() = p.getBoolean("clear", false); set(v) = p.edit().putBoolean("clear", v).apply()
    var auto: Boolean get() = p.getBoolean("auto", true); set(v) = p.edit().putBoolean("auto", v).apply()
    var appliedDay: Long get() = p.getLong("applied", -1); set(v) = p.edit().putLong("applied", v).apply()

    var events: List<Event>
        get() = p.getString("events", "")!!.lines().mapNotNull { line ->
            val a = line.split("\t")
            if (a.size == 4) Event(a[0], a[1].toInt(), a[2].toInt(), a[3].toBoolean()) else null
        }
        set(v) = p.edit().putString("events",
            v.joinToString("\n") { "${it.name}\t${it.day}\t${it.month}\t${it.lunar}" }).apply()
}
