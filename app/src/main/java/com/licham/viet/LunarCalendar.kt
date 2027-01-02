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

    /** Chi của ngày (0 = Tý). */
    fun dayChi(d: LocalDate) = (jdn(d) + 1) % 12

    /** Trực của ngày: 0 Kiến, 1 Trừ ... 11 Bế. */
    fun truc(d: LocalDate): Int {
        val monthChi = (((sunLongitude(jdn(d) + 1) + 45) % 360 / 30).toInt() + 2) % 12
        return (dayChi(d) - monthChi + 12) % 12
    }

    fun trucName(d: LocalDate) = TRUC[truc(d)].first
    fun duongCongKy(l: LunarDate) = (l.month to l.day) in DUONG_CONG_KY

    /** Lời dặn theo Trực: chi ngày so với chi tháng tiết khí. */
    fun advice(d: LocalDate): String {
        val monthChi = (((sunLongitude(jdn(d) + 1) + 45) % 360 / 30).toInt() + 2) % 12
        val t = TRUC[((jdn(d) + 1) % 12 - monthChi + 12) % 12]
        return "Trực ${t.first}: hợp ${t.second}."
    }

    /** Ví dụ "Giờ Kỷ Hợi · hắc đạo" cho giờ đồng hồ hour (0-23). */
    fun hourText(d: LocalDate, hour: Int): String {
        val chi = (hour + 1) / 2 % 12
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

    data class DaySummary(
        val ratingTitle: String,
        val ratingPercent: Float,
        val ratingColor: Long,
        val subtitle: String,
        val adviceNote: String,
        val shouldDo: String,
        val avoidMain: String,
        val avoidNote: String,
        val badDays: List<Pair<String, String>>,
        val goodHoursHighlight: Pair<String, String>,
        val allGoodHours: String,
        val goodDirections: Pair<String, String>,
        val conflictDayAges: String,
        val conflictMonthAges: String
    )

    private val DUONG_CONG_KY = setOf(
        1 to 13, 2 to 11, 3 to 9, 4 to 7, 5 to 5, 6 to 3,
        7 to 1, 7 to 29, 8 to 27, 9 to 25, 10 to 23, 11 to 21, 12 to 19
    )

    fun daySummary(d: LocalDate): DaySummary {
        val chi = (jdn(d) + 1) % 12
        val can = (jdn(d) + 9) % 10
        val monthChi = (((sunLongitude(jdn(d) + 1) + 45) % 360 / 30).toInt() + 2) % 12
        val truc = (chi - monthChi + 12) % 12
        val l = toLunar(d)
        val isGood = isGoodDay(d)
        val star = dayStar(d)

        val badList = mutableListOf<Pair<String, String>>()
        if ((l.month to l.day) in DUONG_CONG_KY) {
            badList.add("Dương Công Kỵ Nhật" to "Ngày xấu theo lịch cổ truyền, kỵ khởi công, động thổ, cưới hỏi, khai trương hoặc xuất hành đi xa.")
        }
        if (l.day in setOf(3, 7, 13, 18, 22, 27)) {
            badList.add("Ngày Tam Nương" to "Theo quan niệm dân gian, nên tránh tiến hành các việc trọng đại như cưới hỏi, động thổ, mua xe.")
        }
        if (l.day in setOf(5, 14, 23)) {
            badList.add("Ngày Nguyệt Kỵ" to "Mùng năm, mười bốn, hai ba – đi chơi còn lỗ nữa là đi buôn. Hạn chế xuất hành, khai trương.")
        }

        val hasMajorBad = badList.isNotEmpty()
        val ratingTitle: String
        val ratingPercent: Float
        val ratingColor: Long
        val subtitle: String
        val adviceNote: String

        when {
            isGood && !hasMajorBad -> {
                ratingTitle = "Ngày tốt"
                ratingPercent = 0.85f
                ratingColor = 0xFF2E7D32
                subtitle = "Hoàng đạo $star, Trực ${TRUC[truc].first}"
                adviceNote = "Rất thuận lợi để tiến hành các việc quan trọng."
            }
            isGood && hasMajorBad -> {
                ratingTitle = "Ngày bình thường"
                ratingPercent = 0.65f
                ratingColor = 0xFFC0CA33
                subtitle = "Hoàng đạo $star, nhưng gặp ${badList.first().first}"
                adviceNote = "Việc thường ngày cứ làm, việc lớn nên xem thêm."
            }
            !isGood && !hasMajorBad -> {
                ratingTitle = "Ngày bình thường"
                ratingPercent = 0.45f
                ratingColor = 0xFFFFA000
                subtitle = "Hắc đạo $star, Trực ${TRUC[truc].first}"
                adviceNote = "Nên ưu tiên các công việc nhỏ, tránh mạo hiểm."
            }
            else -> {
                ratingTitle = "Ngày xấu"
                ratingPercent = 0.25f
                ratingColor = 0xFFC62828
                subtitle = "Hắc đạo $star, lại phạm ${badList.first().first}"
                adviceNote = "Hạn chế làm việc trọng đại, nên giữ tâm bình an."
            }
        }

        val row = HOANG_DAO[chi % 6]
        val goodIndices = (0..11).filter { row[it] == '1' }
        val nowHour = java.time.LocalTime.now(zone).hour
        val currentChiIdx = (nowHour + 1) / 2 % 12
        val currentGoodPos = goodIndices.indexOf(currentChiIdx)

        val highlightPair = if (d == today() && currentGoodPos != -1) {
            val nextIdx = goodIndices[(currentGoodPos + 1) % goodIndices.size]
            "${CHI[currentChiIdx]} (hiện tại)" to "${CHI[nextIdx]} (kế tiếp)"
        } else if (d == today()) {
            val nextIdx = goodIndices.firstOrNull { it > currentChiIdx } ?: goodIndices.first()
            val afterIdx = goodIndices[(goodIndices.indexOf(nextIdx) + 1) % goodIndices.size]
            "${CHI[nextIdx]} (kế tiếp)" to CHI[afterIdx]
        } else {
            CHI[goodIndices[0]] to CHI[goodIndices[1]]
        }

        val joy = listOf("Đông Bắc", "Tây Bắc", "Tây Nam", "Chính Nam", "Đông Nam")[can % 5]
        val wealth = listOf("Đông Nam", "Đông Nam", "Chính Đông", "Chính Đông", "Chính Bắc", "Chính Nam", "Tây Nam", "Tây Nam",
            "Chính Tây", "Tây Bắc")[can]

        // Tra bảng Lịch Vạn Niên theo can chi của ngày và của tháng
        val xungDay = tuoiXung(can, chi)
        val xungMonth = tuoiXung((l.year * 12 + l.month + 3) % 10, (l.month + 1) % 12)

        return DaySummary(
            ratingTitle = ratingTitle,
            ratingPercent = ratingPercent,
            ratingColor = ratingColor,
            subtitle = subtitle,
            adviceNote = adviceNote,
            shouldDo = if (hasMajorBad) "Cúng sao giải hạn · Cầu an · ${TRUC[truc].second}" else TRUC[truc].second,
            avoidMain = if (hasMajorBad) "Hầu hết các việc lớn" else AVOID[truc].replaceFirstChar { it.uppercase() },
            avoidNote = if (hasMajorBad) "(vì gặp ${badList.first().first})" else "(theo Trực ${TRUC[truc].first})",
            badDays = badList,
            goodHoursHighlight = highlightPair,
            allGoodHours = goodHours(d),
            goodDirections = joy to wealth,
            conflictDayAges = xungDay,
            conflictMonthAges = xungMonth
        )
    }
}
