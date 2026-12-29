package com.licham.viet

import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin

data class LunarDate(val day: Int, val month: Int, val year: Int, val leap: Boolean) {
    val text get() = "$day/$month${if (leap) " nhuận" else ""}"
}

/** Âm lịch Việt Nam, múi giờ UTC+7 (thuật toán Hồ Ngọc Đức). */
object LunarCalendar {
    val zone: ZoneId = ZoneId.of("Asia/Ho_Chi_Minh")
    fun today(): LocalDate = LocalDate.now(zone)

    private val CAN = "Giáp Ất Bính Đinh Mậu Kỷ Canh Tân Nhâm Quý".split(" ")
    private val CHI = "Tý Sửu Dần Mão Thìn Tỵ Ngọ Mùi Thân Dậu Tuất Hợi".split(" ")
    private val TERMS = ("Xuân phân,Thanh minh,Cốc vũ,Lập hạ,Tiểu mãn,Mang chủng,Hạ chí,Tiểu thử," +
        "Đại thử,Lập thu,Xử thử,Bạch lộ,Thu phân,Hàn lộ,Sương giáng,Lập đông,Tiểu tuyết,Đại tuyết," +
        "Đông chí,Tiểu hàn,Đại hàn,Lập xuân,Vũ thủy,Kinh trập").split(",")
    private val HOANG_DAO = listOf("110100101100", "001101001011", "110011010010",
        "101100110100", "001011001101", "010010110011")

    private fun jdn(d: LocalDate) = (d.toEpochDay() + 2440588).toInt()
    private fun rad(x: Double) = x * PI / 180

    /** Ngày Julius (địa phương) của điểm Sóc thứ k. */
    private fun newMoon(k: Int): Int {
        val t = k / 1236.85
        val t2 = t * t
        val t3 = t2 * t
        val jd1 = 2415020.75933 + 29.53058868 * k + 0.0001178 * t2 - 0.000000155 * t3 +
            0.00033 * sin(rad(166.56 + 132.87 * t - 0.009173 * t2))
        val m = rad(359.2242 + 29.10535608 * k - 0.0000333 * t2 - 0.00000347 * t3)
        val mp = rad(306.0253 + 385.81691806 * k + 0.0107306 * t2 + 0.00001236 * t3)
        val f = rad(21.2964 + 390.67050646 * k - 0.0016528 * t2 - 0.00000239 * t3)
        val c = (0.1734 - 0.000393 * t) * sin(m) + 0.0021 * sin(2 * m) - 0.4068 * sin(mp) +
            0.0161 * sin(2 * mp) - 0.0004 * sin(3 * mp) + 0.0104 * sin(2 * f) - 0.0051 * sin(m + mp) -
            0.0074 * sin(m - mp) + 0.0004 * sin(2 * f + m) - 0.0004 * sin(2 * f - m) -
            0.0006 * sin(2 * f + mp) + 0.0010 * sin(2 * f - mp) + 0.0005 * sin(2 * mp + m)
        val dt = if (t < -11) 0.001 + 0.000839 * t + 0.0002261 * t2 - 0.00000845 * t3 - 0.000000081 * t * t3
        else -0.000278 + 0.000265 * t + 0.000262 * t2
        return floor(jd1 + c - dt + 0.5 + 7.0 / 24).toInt()
    }

    /** Kinh độ Mặt Trời (độ) lúc 0h địa phương của ngày jd. */
    private fun sunLongitude(jd: Int): Double {
        val t = (jd - 0.5 - 7.0 / 24 - 2451545.0) / 36525
        val t2 = t * t
        val m = rad(357.52910 + 35999.05030 * t - 0.0001559 * t2 - 0.00000048 * t * t2)
        val l0 = 280.46645 + 36000.76983 * t + 0.0003032 * t2
        val dl = (1.914600 - 0.004817 * t - 0.000014 * t2) * sin(m) +
            (0.019993 - 0.000101 * t) * sin(2 * m) + 0.000290 * sin(3 * m)
        return ((l0 + dl) % 360 + 360) % 360
    }

    private fun month11(year: Int): Int {
        val off = jdn(LocalDate.of(year, 12, 31)) - 2415021
        val k = floor(off / 29.530588853).toInt()
        val nm = newMoon(k)
        return if ((sunLongitude(nm) / 30).toInt() >= 9) newMoon(k - 1) else nm
    }

    private fun leapOffset(a11: Int): Int {
        val k = floor((a11 - 2415021.076998695) / 29.530588853 + 0.5).toInt()
        var i = 1
        var arc = (sunLongitude(newMoon(k + i)) / 30).toInt()
        var last: Int
        do {
            last = arc
            i++
            arc = (sunLongitude(newMoon(k + i)) / 30).toInt()
        } while (arc != last && i < 14)
        return i - 1
    }

    private val cache = java.util.concurrent.ConcurrentHashMap<LocalDate, LunarDate>()
    fun toLunar(date: LocalDate): LunarDate = cache.getOrPut(date) { computeLunar(date) }

    /** Ngày hoàng đạo theo vòng Thanh Long của tháng âm. */
    fun isGoodDay(d: LocalDate): Boolean {
        val start = (toLunar(d).month - 1) % 6 * 2
        return ((jdn(d) + 1) % 12 - start + 12) % 12 in setOf(0, 1, 4, 5, 7, 10)
    }

    private fun computeLunar(date: LocalDate): LunarDate {
        val day = jdn(date)
        val k = floor((day - 2415021.076998695) / 29.530588853).toInt()
        var start = newMoon(k + 1)
        if (start > day) start = newMoon(k)
        var a11 = month11(date.year)
        var b11 = a11
        var year: Int
        if (a11 >= start) {
            year = date.year
            a11 = month11(date.year - 1)
        } else {
            year = date.year + 1
            b11 = month11(date.year + 1)
        }
        val diff = (start - a11) / 29
        var month = diff + 11
        var leap = false
        if (b11 - a11 > 365) {
            val l = leapOffset(a11)
            if (diff >= l) {
                month = diff + 10
                leap = diff == l
            }
        }
        if (month > 12) month -= 12
        if (month >= 11 && diff < 4) year--
        return LunarDate(day - start + 1, month, year, leap)
    }

    fun canChiDay(d: LocalDate) = "${CAN[(jdn(d) + 9) % 10]} ${CHI[(jdn(d) + 1) % 12]}"
    fun canChiMonth(l: LunarDate) = "${CAN[(l.year * 12 + l.month + 3) % 10]} ${CHI[(l.month + 1) % 12]}"
    fun canChiYear(l: LunarDate) = "${CAN[(l.year + 6) % 10]} ${CHI[(l.year + 8) % 12]}"

    fun goodHours(d: LocalDate): String {
        val row = HOANG_DAO[(jdn(d) + 1) % 12 % 6]
        return (0..11).filter { row[it] == '1' }
            .joinToString { "${CHI[it]} (${(it * 2 + 23) % 24}-${(it * 2 + 1) % 24}h)" }
    }

    /** Tiết khí đang diễn ra tính đến hết ngày d. */
    fun solarTerm(d: LocalDate) = TERMS[(sunLongitude(jdn(d) + 1) / 15).toInt()]

    private val TRUC = listOf("Kiến" to "Xuất hành", "Trừ" to "Dọn dẹp, chữa bệnh", "Mãn" to "Cầu tài, lễ bái",
        "Bình" to "Sửa sang nhà cửa", "Định" to "Ký kết, nhập học", "Chấp" to "Xây dựng, trồng cây",
        "Phá" to "Phá dỡ đồ cũ", "Nguy" to "Cúng lễ, cẩn thận đi xa", "Thành" to "Khai trương, cưới hỏi",
        "Thu" to "Thu hoạch, thu tiền", "Khai" to "Mở hàng, động thổ", "Bế" to "Đắp đập, cất giữ")

    private val STARS = ("Thanh Long,Minh Đường,Thiên Hình,Chu Tước,Kim Quỹ,Kim Đường,Bạch Hổ,Ngọc Đường," +
        "Thiên Lao,Huyền Vũ,Tư Mệnh,Câu Trận").split(",")
    private val AVOID = listOf("động thổ", "vay mượn", "an táng", "khởi công lớn", "đi xa", "kiện tụng",
        "cưới hỏi, khai trương", "leo cao, đi sông nước", "kiện tụng", "xuất hành", "an táng", "khai trương")

    fun dayStar(d: LocalDate): String {
        val start = (toLunar(d).month - 1) % 6 * 2
        return STARS[((jdn(d) + 1) % 12 - start + 12) % 12]
    }

    /** Các dòng tham khảo theo lịch dân gian cho mục Ngày tốt xấu. */
    fun dayDetails(d: LocalDate): List<Pair<String, String>> {
        val chi = (jdn(d) + 1) % 12
        val can = (jdn(d) + 9) % 10
        val monthChi = (((sunLongitude(jdn(d) + 1) + 45) % 360 / 30).toInt() + 2) % 12
        val truc = (chi - monthChi + 12) % 12
        val l = toLunar(d)
        val bad = listOfNotNull("Tam Nương".takeIf { l.day in setOf(3, 7, 13, 18, 22, 27) },
            "Nguyệt Kỵ".takeIf { l.day in setOf(5, 14, 23) })
        val joy = listOf("Đông Bắc", "Tây Bắc", "Tây Nam", "Nam", "Đông Nam")[can % 5]
        val wealth = listOf("Đông Nam", "Đông Nam", "Đông", "Đông", "Bắc", "Nam", "Tây Nam", "Tây Nam",
            "Tây", "Tây Bắc")[can]
        val row = HOANG_DAO[chi % 6]
        fun hours(good: Char) = (0..11).filter { row[it] == good }
            .joinToString { "${CHI[it]} (${(it * 2 + 23) % 24}-${(it * 2 + 1) % 24}h)" }
        return listOfNotNull(
            "Trực ${TRUC[truc].first}" to "Nên: ${TRUC[truc].second.lowercase()}\nKỵ: ${AVOID[truc]}",
            "Ngày cần tránh" to bad.joinToString().ifEmpty { "Không phạm Tam Nương, Nguyệt Kỵ" },
            "Tuổi xung" to CHI[(chi + 6) % 12],
            "Hướng xuất hành" to "Hỷ thần: $joy  •  Tài thần: $wealth",
            "Giờ tốt" to hours('1'),
            "Giờ xấu" to hours('0'),
        )
    }

    /** Lời dặn theo Trực: chi ngày so với chi tháng tiết khí. */
    fun advice(d: LocalDate): String {
        val monthChi = (((sunLongitude(jdn(d) + 1) + 45) % 360 / 30).toInt() + 2) % 12
        val t = TRUC[((jdn(d) + 1) % 12 - monthChi + 12) % 12]
        return "Trực ${t.first}: hợp ${t.second}."
    }

    /** Ví dụ "Giờ Kỷ Hợi · hắc đạo" cho giờ đồng hồ hour (0-23). */
    fun hourText(d: LocalDate, hour: Int): String {
        val chi = (hour + 1) / 2 % 12
        // 23h đã thuộc giờ Tý của ngày hôm sau
        val day = if (hour == 23) d.plusDays(1) else d
        val can = ((jdn(day) + 9) % 10 * 2 + chi) % 10
        val good = HOANG_DAO[(jdn(day) + 1) % 12 % 6][chi] == '1'
        return "Giờ ${CAN[can]} ${CHI[chi]} · ${if (good) "hoàng đạo" else "hắc đạo"}"
    }

    fun goodHourNames(d: LocalDate): String {
        val row = HOANG_DAO[(jdn(d) + 1) % 12 % 6]
        return (0..11).filter { row[it] == '1' }.joinToString { CHI[it] }
    }

    fun nextTet(from: LocalDate): LocalDate = generateSequence(from) { it.plusDays(1) }
        .first { val l = toLunar(it); l.day == 1 && l.month == 1 && !l.leap }

    /** Âm -> Dương. Trả về null nếu ngày âm không tồn tại. */
    fun toSolar(day: Int, month: Int, year: Int, leap: Boolean): LocalDate? {
        val want = LunarDate(day, month, year, leap)
        val start = LocalDate.of(year, 1, 1)
        return (0L..430L).asSequence().map { start.plusDays(it) }.firstOrNull { toLunar(it) == want }
    }

    fun holiday(d: LocalDate): String? = HOLIDAYS.firstOrNull { it.on(d) }?.name
}
