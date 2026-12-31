package com.licham.viet

import java.text.Normalizer
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

data class Quick(val title: String, val date: LocalDate, val hour: Int?, val minute: Int, val reminder: Boolean)

/** Hiểu câu ghi nhanh tiếng Việt, ví dụ "nhắc tôi 7h30 tối chủ nhật đi xem phim". Chạy trên máy. */
object QuickParser {
    private const val S = "(?<![\\p{L}\\d])"
    private const val E = "(?![\\p{L}\\d])"

    fun parse(input: String, today: LocalDate): Quick {
        var text = Normalizer.normalize(input, Normalizer.Form.NFC).trim()
        fun take(pattern: String): MatchResult? {
            val m = Regex("$S(?:$pattern)$E", RegexOption.IGNORE_CASE).find(text) ?: return null
            text = text.removeRange(m.range).replaceRange(m.range.first, m.range.first, " ")
            return m
        }

        val reminder = take("nhắc nhở|nhắc (?:tôi|mình|em|anh|chị)|nhắc") != null

        var hour: Int? = null
        var minute = 0
        take("(?:lúc )?(\\d{1,2}) ?(?:h|giờ|:) ?([0-5]\\d)?(?: phút)?")?.let {
            val h = it.groupValues[1].toInt()
            if (h < 24) {
                hour = h
                minute = it.groupValues[2].toIntOrNull() ?: 0
            }
        }

        var date: LocalDate? = null
        // Buổi trong ngày, kể cả "tối mai", "sáng nay"
        var part = ""
        take("(sáng|trưa|chiều|tối|đêm) (mai|nay)")?.let {
            part = it.groupValues[1].lowercase()
            date = if (it.groupValues[2].lowercase() == "mai") today.plusDays(1) else today
        }
        if (part.isEmpty()) take("(?:buổi )?(sáng|trưa|chiều|tối|đêm)(?= (?:thứ|chủ nhật|ngày|hôm|mai)|$| *$)")
            ?.let { part = it.groupValues[1].lowercase() }
        if (part.isEmpty() && hour != null) take("(sáng|trưa|chiều|tối|đêm)")?.let { part = it.groupValues[1].lowercase() }
        hour?.let { if (it < 12 && part in setOf("chiều", "tối", "đêm")) hour = it + 12 }

        val lunarWord = take("âm lịch|âm") != null
        val nextWeek = take("tuần sau|tuần tới") != null

        if (date == null) {
            if (take("hôm nay") != null) date = today
            else if (take("ngày mai") != null || Regex("^\\s*mai$E", RegexOption.IGNORE_CASE).containsMatchIn(text)
                && take("mai") != null) date = today.plusDays(1)
            else if (take("ngày mốt|ngày kia") != null) date = today.plusDays(2)
        }
        if (date == null) take("chủ nhật|cn|thứ (hai|ba|tư|năm|sáu|bảy|[2-7])")?.let {
            val w = it.groupValues[1].lowercase()
            val n = if (w.isEmpty()) 7
            else w.toIntOrNull()?.minus(1) ?: (listOf("hai", "ba", "tư", "năm", "sáu", "bảy").indexOf(w) + 1)
            val day = DayOfWeek.of(n)
            date = if (nextWeek) today.plusWeeks(1).with(DayOfWeek.MONDAY).plusDays(n - 1L)
            else today.with(TemporalAdjusters.nextOrSame(day))
        }
        if (date == null) {
            // "mùng 5", "rằm": luôn là ngày âm
            val lunarDay = take("(?:mùng|mồng) (\\d{1,2})")?.groupValues?.get(1)?.toInt()
                ?: if (take("ngày rằm|rằm") != null) 15 else null
            val full = take("(?:ngày )?(\\d{1,2})(?:/| tháng )(\\d{1,2})(?:(?:/| năm )(\\d{4}))?")
            val day = lunarDay ?: full?.groupValues?.get(1)?.toInt()
                ?: take("ngày (\\d{1,2})")?.groupValues?.get(1)?.toInt()
            if (day != null) {
                val month = full?.groupValues?.get(2)?.toInt()
                    ?: take("tháng (\\d{1,2})")?.groupValues?.get(1)?.toInt()
                val year = full?.groupValues?.get(3)?.toIntOrNull()
                date = find(day, month, year, lunarDay != null || lunarWord, today)
            }
        }
        if (date == null && nextWeek) date = today.plusWeeks(1)

        val title = text.replace(Regex("\\s+"), " ").trim(' ', ',', '.', '-')
            .replace(Regex("^(?:vào|lúc) |(?: vào| lúc)$", RegexOption.IGNORE_CASE), "")
            .replaceFirstChar { it.uppercase() }
        return Quick(title, date ?: today, hour, minute, reminder)
    }

    /** Ngày gần nhất từ hôm nay khớp với ngày (tháng, năm) đã nói. */
    private fun find(day: Int, month: Int?, year: Int?, lunar: Boolean, today: LocalDate): LocalDate? {
        val start = if (year == null) today else LocalDate.of(year, 1, 1)
        return (0L..430L).asSequence().map { start.plusDays(it) }.firstOrNull {
            if (lunar) {
                val l = LunarCalendar.toLunar(it)
                !l.leap && l.day == day && (month == null || l.month == month) && (year == null || l.year == year)
            } else it.dayOfMonth == day && (month == null || it.monthValue == month) &&
                (year == null || it.year == year)
        }
    }
}
