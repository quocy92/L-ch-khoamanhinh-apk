package com.licham.viet

import java.text.Normalizer
import java.time.LocalDate

/** Các phép tính theo quan niệm dân gian cho tab Tiện ích. Chỉ mang tính tham khảo. */

val CAN_NAMES = "Giáp Ất Bính Đinh Mậu Kỷ Canh Tân Nhâm Quý".split(" ")
val CHI_NAMES = "Tý Sửu Dần Mão Thìn Tỵ Ngọ Mùi Thân Dậu Tuất Hợi".split(" ")

fun chiOf(year: Int) = Math.floorMod(year - 4, 12)
fun canOf(year: Int) = Math.floorMod(year - 4, 10)
fun canChiOf(year: Int) = "${CAN_NAMES[canOf(year)]} ${CHI_NAMES[chiOf(year)]}"

private val NAP_AM = ("Hải Trung Kim,Lư Trung Hỏa,Đại Lâm Mộc,Lộ Bàng Thổ,Kiếm Phong Kim,Sơn Đầu Hỏa," +
    "Giản Hạ Thủy,Thành Đầu Thổ,Bạch Lạp Kim,Dương Liễu Mộc,Tuyền Trung Thủy,Ốc Thượng Thổ,Tích Lịch Hỏa," +
    "Tùng Bách Mộc,Trường Lưu Thủy,Sa Trung Kim,Sơn Hạ Hỏa,Bình Địa Mộc,Bích Thượng Thổ,Kim Bạch Kim," +
    "Phú Đăng Hỏa,Thiên Hà Thủy,Đại Trạch Thổ,Thoa Xuyến Kim,Tang Đố Mộc,Đại Khê Thủy,Sa Trung Thổ," +
    "Thiên Thượng Hỏa,Thạch Lựu Mộc,Đại Hải Thủy").split(",")

fun napAm(year: Int) = NAP_AM[Math.floorMod(year - 4, 60) / 2]
fun element(year: Int) = napAm(year).substringAfterLast(' ')

/** Vòng tương sinh: mỗi hành sinh ra hành đứng sau. */
private val SINH = listOf("Mộc", "Hỏa", "Thổ", "Kim", "Thủy")
/** 2 = tương sinh, 1 = bình hòa, 0 = tương khắc. */
fun elementScore(a: String, b: String): Int {
    val step = Math.floorMod(SINH.indexOf(b) - SINH.indexOf(a), 5)
    return when (step) { 0 -> 1; 1, 4 -> 2; else -> 0 }
}

fun isXung(a: Int, b: Int) = Math.floorMod(a - b, 12) == 6
fun isTamHop(a: Int, b: Int) = a != b && Math.floorMod(a - b, 4) == 0
fun isLucHop(a: Int, b: Int) = Math.floorMod(a + b, 12) == 1
fun isLucHai(a: Int, b: Int) = Math.floorMod(a + b, 12) == 7

/* ---------- Hạn tuổi ---------- */

fun ageMu(birth: Int, year: Int) = year - birth + 1

fun tamTai(birth: Int, year: Int): Boolean {
    // Nhóm Thân-Tý-Thìn hạn Dần Mão Thìn; Tỵ-Dậu-Sửu hạn Hợi Tý Sửu; Dần-Ngọ-Tuất hạn Thân Dậu Tuất; Hợi-Mão-Mùi hạn Tỵ Ngọ Mùi
    val start = when (chiOf(birth) % 4) { 0 -> 2; 1 -> 11; 2 -> 8; else -> 5 }
    return Math.floorMod(chiOf(year) - start, 12) < 3
}

fun kimLau(age: Int): String? = when (age % 9) {
    1 -> "Kim Lâu Thân"; 3 -> "Kim Lâu Thê"; 6 -> "Kim Lâu Tử"; 8 -> "Kim Lâu Lục Súc"; else -> null
}

private val HOANG_OC = listOf("Nhất Cát" to true, "Nhì Nghi" to true, "Tam Địa Sát" to false,
    "Tứ Tấn Tài" to true, "Ngũ Thọ Tử" to false, "Lục Hoang Ốc" to false)

fun hoangOc(age: Int): Pair<String, Boolean> = HOANG_OC[Math.floorMod(age / 10 - 1 + age % 10, 6)]

/* ---------- Ngày tốt xấu theo tuổi và mục đích ---------- */

/** good/bad là chỉ số Trực. */
data class Purpose(val name: String, val good: Set<Int>, val bad: Set<Int>, val house: Boolean = false)

val PURPOSES = listOf(
    Purpose("Cắt tóc", setOf(1, 4, 8, 10), setOf(6, 7)),
    Purpose("Mua xe", setOf(2, 4, 8, 9, 10), setOf(6, 7, 11)),
    Purpose("Xây nhà, động thổ", setOf(2, 4, 8, 10), setOf(0, 6, 11), house = true),
    Purpose("Nhập trạch", setOf(2, 4, 8, 10), setOf(6, 7, 11), house = true),
    Purpose("Cưới hỏi", setOf(4, 8, 10), setOf(6, 7, 11)),
    Purpose("Khai trương", setOf(2, 8, 10), setOf(6, 7, 11)),
    Purpose("Xuất hành", setOf(0, 2, 8, 10), setOf(6, 11)),
    Purpose("Ký hợp đồng", setOf(4, 5, 8), setOf(6, 7)),
    Purpose("Cúng lễ, cầu an", setOf(2, 4, 8, 10), setOf(6)),
    Purpose("An táng", setOf(1, 3, 4, 5), setOf(0, 6, 10)),
)

data class DayScore(val date: LocalDate, val score: Int, val blocked: Boolean, val reasons: List<String>) {
    val verdict get() = when {
        blocked || score < 0 -> "Nên tránh"
        score >= 4 -> "Rất tốt"
        score >= 2 -> "Tốt"
        else -> "Bình thường"
    }
    val isGood get() = !blocked && score >= 2
}

fun scoreDay(d: LocalDate, birth: Int, p: Purpose): DayScore {
    val l = LunarCalendar.toLunar(d)
    val chi = LunarCalendar.dayChi(d)
    val truc = LunarCalendar.truc(d)
    val reasons = mutableListOf<String>()
    var score = 0
    var blocked = false
    if (LunarCalendar.isGoodDay(d)) { score += 2; reasons += "Ngày Hoàng đạo (${LunarCalendar.dayStar(d)})" }
    else { score -= 1; reasons += "Ngày Hắc đạo (${LunarCalendar.dayStar(d)})" }
    val t = LunarCalendar.trucName(d)
    if (truc in p.good) { score += 2; reasons += "Trực $t hợp việc này" }
    if (truc in p.bad) { score -= 3; reasons += "Trực $t kỵ việc này" }
    if (l.day in setOf(3, 7, 13, 18, 22, 27)) { score -= 3; reasons += "Phạm Tam Nương" }
    if (l.day in setOf(5, 14, 23)) { score -= 3; reasons += "Phạm Nguyệt Kỵ" }
    if (LunarCalendar.duongCongKy(l)) { score -= 3; reasons += "Phạm Dương Công Kỵ" }
    val mine = chiOf(birth)
    if (isXung(mine, chi)) { blocked = true; reasons += "Ngày ${CHI_NAMES[chi]} xung tuổi ${CHI_NAMES[mine]}" }
    else if (isTamHop(mine, chi) || isLucHop(mine, chi)) { score += 1; reasons += "Ngày ${CHI_NAMES[chi]} hợp tuổi" }
    else if (isLucHai(mine, chi)) { score -= 1; reasons += "Ngày ${CHI_NAMES[chi]} hại tuổi" }
    return DayScore(d, score, blocked, reasons)
}

/** Hạn làm nhà của gia chủ trong năm. Danh sách rỗng là không phạm. */
fun houseLimits(birth: Int, year: Int): List<String> {
    val age = ageMu(birth, year)
    return listOfNotNull(
        kimLau(age),
        hoangOc(age).takeIf { !it.second }?.let { "Hoang Ốc (${it.first})" },
        "Tam Tai".takeIf { tamTai(birth, year) },
    )
}

/* ---------- Tử vi theo tuổi ---------- */

private val STAR_MALE = "La Hầu,Thổ Tú,Thủy Diệu,Thái Bạch,Thái Dương,Vân Hớn,Kế Đô,Thái Âm,Mộc Đức".split(",")
private val STAR_FEMALE = "Kế Đô,Vân Hớn,Mộc Đức,Thái Âm,Thổ Tú,La Hầu,Thái Dương,Thái Bạch,Thủy Diệu".split(",")
private val STAR_NOTE = mapOf(
    "La Hầu" to "Hung tinh: giữ lời ăn tiếng nói, tránh thị phi, chú ý sức khỏe.",
    "Thổ Tú" to "Sao trung bình, dễ gặp trắc trở nhỏ: nên kiên nhẫn, cẩn thận giấy tờ.",
    "Thủy Diệu" to "Sao khá lành: thuận đi xa, giao tiếp; cẩn thận sông nước.",
    "Thái Bạch" to "Hung tinh về tiền bạc: quản chi tiêu, thận trọng đầu tư.",
    "Thái Dương" to "Cát tinh: công việc hanh thông, dễ có quý nhân.",
    "Vân Hớn" to "Sao trung bình: giữ bình tĩnh, tránh tranh cãi, kiện tụng.",
    "Kế Đô" to "Hung tinh: giữ tinh thần ổn định, tránh quyết định vội.",
    "Thái Âm" to "Cát tinh: thuận tài lộc, gia đạo êm ấm.",
    "Mộc Đức" to "Cát tinh: hợp phát triển, cưới hỏi, học hành.",
)
private val CHI_TRAIT = listOf(
    "Nhanh nhạy, khéo xoay xở, biết tích lũy.", "Chăm chỉ, bền bỉ, đáng tin cậy.",
    "Mạnh mẽ, tự tin, thích dẫn dắt.", "Ôn hòa, tinh tế, khéo giao tiếp.",
    "Nhiều hoài bão, quyết đoán, giàu năng lượng.", "Sâu sắc, trực giác tốt, kín đáo.",
    "Năng động, phóng khoáng, yêu tự do.", "Nhân hậu, giàu tình cảm, có khiếu thẩm mỹ.",
    "Thông minh, linh hoạt, sáng tạo.", "Ngăn nắp, thẳng thắn, cầu toàn.",
    "Trung thành, chính trực, có trách nhiệm.", "Hiền hòa, rộng lượng, lạc quan.",
)

fun horoscope(birth: Int, year: Int, male: Boolean): List<Pair<String, String>> {
    val age = ageMu(birth, year)
    val mine = chiOf(birth)
    val now = chiOf(year)
    val star = if (age >= 10) (if (male) STAR_MALE else STAR_FEMALE)[(age - 10) % 9] else null
    val relation = when {
        mine == now -> "Năm tuổi (trực Thái Tuế): nên thận trọng, tránh thay đổi lớn khi chưa chuẩn bị kỹ."
        isXung(mine, now) -> "Xung Thái Tuế: dễ biến động, ưu tiên giữ ổn định và sức khỏe."
        isTamHop(mine, now) -> "Tam hợp với năm: thuận hợp tác, mở rộng công việc."
        isLucHop(mine, now) -> "Lục hợp với năm: dễ có người giúp đỡ, thuận tình cảm."
        isLucHai(mine, now) -> "Lục hại với năm: đề phòng hiểu lầm, xem kỹ cam kết."
        else -> "Năm bình hòa: kết quả phụ thuộc nhiều vào sự chuẩn bị của bạn."
    }
    val limits = houseLimits(birth, year)
    return listOfNotNull(
        "Tuổi" to "${canChiOf(birth)}, $age tuổi mụ trong năm ${canChiOf(year)}",
        "Mệnh" to "${napAm(birth)} (hành ${element(birth)})",
        "Tính cách" to CHI_TRAIT[mine],
        "Vận năm $year" to relation,
        star?.let { "Sao chiếu mệnh: $it" to STAR_NOTE.getValue(it) },
        "Hạn cần lưu ý" to if (limits.isEmpty()) "Không phạm Kim Lâu, Hoang Ốc, Tam Tai." else limits.joinToString(),
    )
}

/* ---------- Phong thủy ---------- */

private val CUNG = mapOf(1 to "Khảm", 2 to "Khôn", 3 to "Chấn", 4 to "Tốn", 6 to "Càn", 7 to "Đoài", 8 to "Cấn", 9 to "Ly")
private val DIR = mapOf("B" to "Bắc", "N" to "Nam", "Đ" to "Đông", "T" to "Tây", "ĐB" to "Đông Bắc",
    "ĐN" to "Đông Nam", "TB" to "Tây Bắc", "TN" to "Tây Nam")
val HUONG = listOf("Sinh Khí" to "tài lộc, phát triển", "Thiên Y" to "sức khỏe, quý nhân",
    "Diên Niên" to "hòa thuận, bền vững", "Phục Vị" to "bình yên, học hành",
    "Tuyệt Mệnh" to "xấu nhất, nên tránh", "Ngũ Quỷ" to "thị phi, hao tốn",
    "Lục Sát" to "trục trặc quan hệ", "Họa Hại" to "phiền toái nhỏ")
/** Theo đúng thứ tự của HUONG. */
private val BAT_TRACH = mapOf(
    1 to "ĐN Đ N B TN ĐB TB T", 2 to "ĐB T TB TN B ĐN N Đ", 3 to "N B ĐN Đ T TB ĐB TN",
    4 to "B N Đ ĐN ĐB TN T TB", 6 to "T ĐB TN TB N Đ B ĐN", 7 to "TB TN ĐB T Đ N ĐN B",
    8 to "TN TB T ĐB ĐN B Đ N", 9 to "Đ ĐN B N TB T TN ĐB",
)

fun cungPhi(year: Int, male: Boolean): Int {
    var s = year
    while (s > 9) s = s.toString().sumOf { it.digitToInt() }
    val k = Math.floorMod((if (male) 11 - s else s + 4) - 1, 9) + 1
    return if (k == 5) (if (male) 2 else 8) else k
}

fun cungName(k: Int) = CUNG.getValue(k)
fun eastGroup(k: Int) = k in setOf(1, 3, 4, 9)
fun directions(k: Int): List<String> = BAT_TRACH.getValue(k).split(" ").map { DIR.getValue(it) }

/** Xem tuổi hai người: từng tiêu chí và điểm trên 10. */
fun compare(y1: Int, male1: Boolean, y2: Int, male2: Boolean): Pair<Int, List<Pair<String, String>>> {
    val e = elementScore(element(y1), element(y2))
    val a = chiOf(y1)
    val b = chiOf(y2)
    val chi = when {
        isTamHop(a, b) -> 3 to "Tam hợp"
        isLucHop(a, b) -> 3 to "Lục hợp"
        isXung(a, b) -> 0 to "Lục xung"
        isLucHai(a, b) -> 0 to "Lục hại"
        else -> 2 to "Bình hòa"
    }
    val gap = Math.floorMod(canOf(y1) - canOf(y2), 10)
    val pair = setOf(canOf(y1), canOf(y2))
    val can = when {
        gap == 5 -> 2 to "Tương hợp"
        pair in listOf(setOf(0, 6), setOf(1, 7), setOf(2, 8), setOf(3, 9)) -> 0 to "Tương xung"
        else -> 1 to "Bình hòa"
    }
    val same = eastGroup(cungPhi(y1, male1)) == eastGroup(cungPhi(y2, male2))
    val total = e * 3 / 2 + chi.first + can.first + if (same) 2 else 0
    return total to listOf(
        "Ngũ hành nạp âm" to "${element(y1)} và ${element(y2)}: " + listOf("Tương khắc", "Bình hòa", "Tương sinh")[e],
        "Địa chi" to "${CHI_NAMES[a]} và ${CHI_NAMES[b]}: ${chi.second}",
        "Thiên can" to "${CAN_NAMES[canOf(y1)]} và ${CAN_NAMES[canOf(y2)]}: ${can.second}",
        "Cung phi" to "${cungName(cungPhi(y1, male1))} và ${cungName(cungPhi(y2, male2))}: " +
            if (same) "cùng nhóm trạch" else "khác nhóm trạch",
    )
}

/* ---------- Thần số học (Pythagoras) ---------- */

private val MEANING = mapOf(
    1 to "Độc lập, tiên phong, quyết đoán. Cần học cách lắng nghe.",
    2 to "Hợp tác, nhạy cảm, khéo hòa giải. Cần tin vào bản thân hơn.",
    3 to "Sáng tạo, vui vẻ, giỏi diễn đạt. Cần tập trung đến cùng.",
    4 to "Thực tế, kỷ luật, đáng tin. Cần linh hoạt hơn.",
    5 to "Yêu tự do, thích nghi nhanh, ham trải nghiệm. Cần bền chí.",
    6 to "Trách nhiệm, yêu thương, hướng về gia đình. Tránh ôm đồm.",
    7 to "Suy tư, ham hiểu biết, sâu sắc. Nên cởi mở hơn.",
    8 to "Bản lĩnh, giỏi tổ chức và tài chính. Cần cân bằng nghỉ ngơi.",
    9 to "Vị tha, lý tưởng, giàu trắc ẩn. Cần biết buông.",
    11 to "Số bậc thầy: trực giác mạnh, truyền cảm hứng. Dễ căng thẳng.",
    22 to "Số bậc thầy: biến ý tưởng lớn thành hiện thực. Áp lực cao.",
    33 to "Số bậc thầy: chữa lành, dìu dắt người khác. Đừng quên bản thân.",
)

private fun reduce(n: Int, master: Boolean = true): Int {
    var v = n
    while (v > 9 && !(master && v in setOf(11, 22, 33))) v = v.toString().sumOf { it.digitToInt() }
    return v
}

fun numerology(name: String, birth: LocalDate, currentYear: Int): List<Pair<String, String>> {
    val words = Normalizer.normalize(name.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")
        .replace('đ', 'd').split(Regex("[^a-z]+")).filter { it.isNotEmpty() }
    var vowels = 0
    var consonants = 0
    words.forEach { w ->
        w.forEachIndexed { i, c ->
            val value = (c - 'a') % 9 + 1
            // Y là nguyên âm khi không đứng cạnh nguyên âm khác (Ly, Mỹ)
            val vowel = c in "aeiou" || (c == 'y' && w.getOrNull(i - 1)?.let { it in "aeiou" } != true &&
                w.getOrNull(i + 1)?.let { it in "aeiou" } != true)
            if (vowel) vowels += value else consonants += value
        }
    }
    val path = reduce(reduce(birth.dayOfMonth) + reduce(birth.monthValue) + reduce(birth.year))
    val personal = reduce(reduce(birth.dayOfMonth) + reduce(birth.monthValue) + reduce(currentYear), false)
    val list = mutableListOf("Số chủ đạo" to path, "Số ngày sinh" to reduce(birth.dayOfMonth))
    if (words.isNotEmpty()) {
        list += "Số sứ mệnh (cả tên)" to reduce(vowels + consonants)
        list += "Số linh hồn (nguyên âm)" to reduce(vowels)
        list += "Số nhân cách (phụ âm)" to reduce(consonants)
    }
    list += "Năm cá nhân $currentYear" to personal
    return list.filter { it.second > 0 }.map { (label, n) -> "$label: $n" to MEANING.getValue(n) }
}

/* ---------- 12 cung Hoàng đạo ---------- */

data class Zodiac(val symbol: String, val name: String, val month: Int, val day: Int, val element: String,
                  val planet: String, val traits: String, val strong: String, val weak: String, val match: String)

/** month/day là ngày bắt đầu cung. */
val ZODIACS = listOf(
    Zodiac("♑", "Ma Kết", 12, 22, "Đất", "Sao Thổ", "Kiên định, thực tế, nhiều tham vọng.", "Kỷ luật, trách nhiệm", "Cứng nhắc, hay lo", "Kim Ngưu, Xử Nữ"),
    Zodiac("♒", "Bảo Bình", 1, 20, "Khí", "Sao Thiên Vương", "Độc đáo, cấp tiến, yêu tự do.", "Sáng tạo, nhân ái", "Xa cách, bướng", "Song Tử, Thiên Bình"),
    Zodiac("♓", "Song Ngư", 2, 19, "Nước", "Sao Hải Vương", "Mơ mộng, đồng cảm, giàu cảm xúc.", "Nhân hậu, nghệ sĩ", "Dễ tổn thương, trốn tránh", "Cự Giải, Bọ Cạp"),
    Zodiac("♈", "Bạch Dương", 3, 21, "Lửa", "Sao Hỏa", "Nhiệt huyết, thẳng thắn, thích tiên phong.", "Can đảm, năng động", "Nóng vội", "Sư Tử, Nhân Mã"),
    Zodiac("♉", "Kim Ngưu", 4, 20, "Đất", "Sao Kim", "Điềm đạm, yêu sự ổn định và cái đẹp.", "Bền bỉ, đáng tin", "Bảo thủ", "Xử Nữ, Ma Kết"),
    Zodiac("♊", "Song Tử", 5, 21, "Khí", "Sao Thủy", "Lanh lợi, ham hỏi, giỏi giao tiếp.", "Linh hoạt, dí dỏm", "Hay thay đổi", "Thiên Bình, Bảo Bình"),
    Zodiac("♋", "Cự Giải", 6, 22, "Nước", "Mặt Trăng", "Tình cảm, gắn bó gia đình.", "Chu đáo, trực giác tốt", "Nhạy cảm quá mức", "Bọ Cạp, Song Ngư"),
    Zodiac("♌", "Sư Tử", 7, 23, "Lửa", "Mặt Trời", "Tự tin, hào phóng, thích tỏa sáng.", "Lãnh đạo, ấm áp", "Tự ái cao", "Bạch Dương, Nhân Mã"),
    Zodiac("♍", "Xử Nữ", 8, 23, "Đất", "Sao Thủy", "Tỉ mỉ, logic, thích giúp đỡ.", "Cẩn thận, chăm chỉ", "Cầu toàn, khắt khe", "Kim Ngưu, Ma Kết"),
    Zodiac("♎", "Thiên Bình", 9, 23, "Khí", "Sao Kim", "Hòa nhã, công bằng, yêu thẩm mỹ.", "Khéo léo, hợp tác", "Do dự", "Song Tử, Bảo Bình"),
    Zodiac("♏", "Bọ Cạp", 10, 24, "Nước", "Sao Diêm Vương", "Sâu sắc, mãnh liệt, quyết tâm.", "Tập trung, trung thành", "Hay nghi ngờ", "Cự Giải, Song Ngư"),
    Zodiac("♐", "Nhân Mã", 11, 23, "Lửa", "Sao Mộc", "Lạc quan, phóng khoáng, ham khám phá.", "Trung thực, vui vẻ", "Bộc trực, thiếu kiên nhẫn", "Bạch Dương, Sư Tử"),
)

fun zodiacOf(d: LocalDate): Zodiac {
    val key = d.monthValue * 100 + d.dayOfMonth
    return ZODIACS.drop(1).lastOrNull { it.month * 100 + it.day <= key }
        ?.takeIf { key < 1222 } ?: ZODIACS[0]
}
