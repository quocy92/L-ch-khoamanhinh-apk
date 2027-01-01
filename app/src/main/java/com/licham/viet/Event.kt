package com.licham.viet

import java.time.LocalDate

val EVENT_TYPES = listOf("Ngày giỗ", "Sinh nhật", "Kỷ niệm", "Ngày lễ", "Khác",
    "Gia đình", "Công việc", "Cá nhân")
/** Thứ tự hiển thị danh mục (số là vị trí trong EVENT_TYPES, không đổi để giữ dữ liệu cũ). */
val TYPE_ORDER = listOf(0, 1, 3, 5, 6, 2, 7, 4)
val REPEATS = listOf("Không lặp lại", "Hằng ngày", "Hằng tuần", "Hằng tháng", "Hằng năm")
/** Số ngày nhắc trước; 30 = một tháng. */
val REMIND_OPTIONS = listOf(0, 1, 3, 7, 30)

fun remindLabel(days: Int) = when (days) { 0 -> "Đúng ngày"; 30 -> "Trước 1 tháng"; else -> "Trước $days ngày" }

data class Event(
    val name: String, val day: Int, val month: Int, val lunar: Boolean,
    val year: Int = 2026, val type: Int = 4, val repeat: Boolean = true,
    val remind: Set<Int> = emptySet(), val hour: Int = 8, val minute: Int = 0,
    val note: String = "", val id: Long = 0, val every: Int = 4,
) {
    /** Ngày dương của lần đầu. */
    private fun first(): LocalDate? = if (lunar) LunarCalendar.toSolar(day, month, year, false)
        ?: LunarCalendar.toSolar(29, month, year, false)
    else LocalDate.of(year, month, 1).let { it.withDayOfMonth(minOf(day, it.lengthOfMonth())) }

    fun on(d: LocalDate): Boolean {
        if (repeat && every < 4) {
            val start = first() ?: return false
            if (d < start) return false
            return when (every) {
                1 -> true
                2 -> (d.toEpochDay() - start.toEpochDay()) % 7 == 0L
                else -> if (lunar) {
                    val l = LunarCalendar.toLunar(d)
                    l.day == day || (day == 30 && l.day == 29 && LunarCalendar.toLunar(d.plusDays(1)).day == 1)
                } else d.dayOfMonth == minOf(day, d.lengthOfMonth())
            }
        }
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

private fun holiday(name: String, day: Int, month: Int, lunar: Boolean = false) =
    Event(name, day, month, lunar, type = 3)

val HOLIDAYS = listOf(
    holiday("Tết Nguyên Đán", 1, 1, true), holiday("Rằm tháng Giêng", 15, 1, true),
    holiday("Giỗ Tổ Hùng Vương", 10, 3, true), holiday("Lễ Phật Đản", 15, 4, true),
    holiday("Tết Đoan Ngọ", 5, 5, true), holiday("Lễ Vu Lan", 15, 7, true),
    holiday("Tết Trung Thu", 15, 8, true), holiday("Ông Công Ông Táo", 23, 12, true),
    holiday("Tết Dương lịch", 1, 1), holiday("Valentine", 14, 2), holiday("Quốc tế Phụ nữ", 8, 3),
    holiday("Giải phóng miền Nam", 30, 4), holiday("Quốc tế Lao động", 1, 5), holiday("Quốc tế Thiếu nhi", 1, 6),
    holiday("Ngày Gia đình Việt Nam", 28, 6), holiday("Ngày Thương binh Liệt sĩ", 27, 7),
    holiday("Quốc khánh", 2, 9), holiday("Ngày Phụ nữ Việt Nam", 20, 10), holiday("Ngày Nhà giáo Việt Nam", 20, 11),
    holiday("Lễ Giáng sinh", 25, 12),
)
