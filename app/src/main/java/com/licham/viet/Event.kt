package com.licham.viet

import java.time.LocalDate

val EVENT_TYPES = listOf("Ngày giỗ", "Sinh nhật", "Kỷ niệm", "Ngày lễ", "Khác")
/** Số ngày nhắc trước; 30 = một tháng. */
val REMIND_OPTIONS = listOf(0, 1, 3, 7, 30)

fun remindLabel(days: Int) = when (days) { 0 -> "Đúng ngày"; 30 -> "Trước 1 tháng"; else -> "Trước $days ngày" }

data class Event(
    val name: String, val day: Int, val month: Int, val lunar: Boolean,
    val year: Int = 2026, val type: Int = 4, val repeat: Boolean = true,
    val remind: Set<Int> = emptySet(), val hour: Int = 8, val minute: Int = 0,
    val note: String = "", val id: Long = 0,
) {
    fun on(d: LocalDate): Boolean {
        if (lunar) {
            val l = LunarCalendar.toLunar(d)
            if (l.leap || l.month != month || (!repeat && l.year != year)) return false
            // Ngày 30 ở tháng thiếu tính vào ngày 29
            return l.day == day || (day == 30 && l.day == 29 && LunarCalendar.toLunar(d.plusDays(1)).day == 1)
        }
        if (!repeat && d.year != year) return false
        if (d.monthValue != month) return false
        return d.dayOfMonth == day || (day > d.lengthOfMonth() && d.dayOfMonth == d.lengthOfMonth())
    }
}
