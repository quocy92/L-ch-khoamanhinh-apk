package com.licham.viet

import java.time.LocalDate

/* ---------- Tử vi theo ngày ---------- */

data class DayLuck(val scores: List<Pair<String, Int>>, val lines: List<Pair<String, String>>) {
    val average get() = scores.sumOf { it.second } / scores.size
}

private val ADVICE = mapOf(
    "Công việc" to listOf("Nên làm việc quen tay, hoãn quyết định lớn.", "Tiến độ đều, rà kỹ chi tiết trước khi gửi.", "Thuận để trình bày ý tưởng, chốt việc còn dở."),
    "Tài lộc" to listOf("Hạn chế chi lớn, không cho vay vội.", "Thu chi cân bằng, nên ghi chép lại.", "Dễ có tin vui về tiền, hợp thương lượng giá."),
    "Tình cảm" to listOf("Dễ hiểu lầm: nghe nhiều hơn nói.", "Êm ả, một lời hỏi han là đủ ấm lòng.", "Hợp gặp gỡ, bày tỏ điều muốn nói."),
    "Sức khỏe" to listOf("Ngủ sớm, đi lại cẩn thận.", "Ổn, nhớ uống đủ nước và vận động nhẹ.", "Nhiều năng lượng, hợp tập luyện."),
)
private val LUCKY = mapOf("Kim" to ("trắng, bạc" to "6, 7"), "Mộc" to ("xanh lá" to "3, 4"),
    "Thủy" to ("đen, xanh dương" to "1"), "Hỏa" to ("đỏ, tím" to "9"), "Thổ" to ("vàng, nâu" to "2, 5, 8"))

/** Tính theo quan hệ giữa ngày xem và tuổi, không phải lấy ngẫu nhiên. */
fun dayLuck(d: LocalDate, birth: Int): DayLuck {
    val mine = chiOf(birth)
    val chi = LunarCalendar.dayChi(d)
    val dayElement = listOf("Mộc", "Hỏa", "Thổ", "Kim", "Thủy")[CAN_NAMES.indexOf(LunarCalendar.canChiDay(d).substringBefore(' ')) / 2]
    val (relation, bonus) = when {
        isXung(mine, chi) -> "xung" to -2
        isTamHop(mine, chi) -> "tam hợp" to 2
        isLucHop(mine, chi) -> "lục hợp" to 2
        isLucHai(mine, chi) -> "lục hại" to -1
        else -> "bình hòa" to 0
    }
    val base = 3 + bonus + (elementScore(element(birth), dayElement) - 1) + if (LunarCalendar.isGoodDay(d)) 1 else -1
    val truc = LunarCalendar.truc(d)
    fun area(name: String, good: Set<Int>) =
        name to (base + (if (truc in good) 1 else 0) - (if (truc == 6 || truc == 7) 1 else 0)).coerceIn(1, 5)
    val scores = listOf(area("Công việc", setOf(4, 8, 10)), area("Tài lộc", setOf(2, 8, 9)),
        area("Tình cảm", setOf(3, 4, 8)), area("Sức khỏe", setOf(1, 2, 10)))
    val lucky = LUCKY.getValue(element(birth))
    return DayLuck(scores, listOf(
        "Ngày ${LunarCalendar.canChiDay(d)}" to "Chi ngày $relation với tuổi ${CHI_NAMES[mine]}, hành ngày là $dayElement, " +
            "Trực ${LunarCalendar.trucName(d)}.",
    ) + scores.map { (n, s) -> n to ADVICE.getValue(n)[if (s <= 2) 0 else if (s == 3) 1 else 2] } +
        listOf("Màu hợp mệnh" to lucky.first, "Số hợp mệnh" to lucky.second, "Giờ tốt" to LunarCalendar.goodHours(d)))
}

/* ---------- Hướng theo việc và Bát trạch ---------- */

val HUONG_DETAIL = listOf(
    "Hợp làm cửa chính, bàn làm việc; chủ về tài lộc và thăng tiến.",
    "Hợp giường ngủ, hướng bếp; chủ về sức khỏe và quý nhân.",
    "Hợp giường vợ chồng, phòng khách; chủ về hòa thuận.",
    "Hợp bàn học, bàn thờ; chủ về bình ổn, tĩnh tâm.",
    "Tránh làm cửa, giường; có thể đặt nhà vệ sinh, kho.",
    "Dễ thị phi, hao tài; có thể đặt bếp (tọa) để trấn.",
    "Dễ trục trặc quan hệ; hợp đặt nhà tắm, kho.",
    "Phiền toái nhỏ; hợp đặt kho, khu phụ.",
)

/** order: chỉ số hướng trong HUONG theo thứ tự ưu tiên cho việc đó. */
data class Placement(val name: String, val order: List<Int>, val tip: String)

val PLACEMENTS = listOf(
    Placement("Hướng nhà, cửa chính", listOf(0, 2, 1, 3), "Tính từ trong nhà nhìn ra. Tránh cửa thẳng cửa sau hoặc đâm thẳng ngõ."),
    Placement("Bàn làm việc", listOf(0, 3, 2, 1), "Là hướng mặt bạn nhìn khi ngồi. Lưng nên tựa tường, không quay ra cửa."),
    Placement("Giường ngủ", listOf(1, 2, 3, 0), "Là hướng đầu giường chỉ tới. Đầu giường có tường, chân không đạp thẳng cửa."),
    Placement("Bếp", listOf(1, 0, 2, 3), "Là hướng cửa bếp, núm bếp. Dân gian còn đặt bếp ở cung xấu, quay về hướng tốt."),
    Placement("Bàn thờ", listOf(0, 3, 2, 1), "Là hướng mặt bàn thờ nhìn ra. Đặt nơi trang nghiêm, yên tĩnh."),
    Placement("Bàn thu ngân, két", listOf(0, 2, 1, 3), "Mặt người thu ngân hoặc cửa két quay về hướng tốt, không đối diện thẳng cửa."),
)

/* ---------- Thước Lỗ Ban ---------- */

/** Độ dài một chu kỳ tính bằng cm; cung theo thứ tự, true là tốt. */
data class Ruler(val name: String, val use: String, val cycle: Double, val parts: List<Pair<String, Boolean>>) {
    fun part(cm: Double) = parts[((cm % cycle) / (cycle / parts.size)).toInt().coerceIn(parts.indices)]
}

val RULERS = listOf(
    Ruler("52,2 cm", "Thông thủy: cửa, cửa sổ, ô trống", 52.2, listOf("Quý Nhân" to true, "Hiểm Họa" to false,
        "Thiên Tai" to false, "Thiên Tài" to true, "Nhân Lộc" to true, "Cô Độc" to false, "Thiên Tặc" to false, "Tể Tướng" to true)),
    Ruler("42,9 cm", "Khối đặc: bệ bếp, bậc, giường, tủ", 42.9, listOf("Tài" to true, "Bệnh" to false, "Ly" to false,
        "Nghĩa" to true, "Quan" to true, "Kiếp" to false, "Hại" to false, "Bản" to true)),
    Ruler("38,8 cm", "Âm phần: bàn thờ, tủ thờ, mộ", 38.8, listOf("Đinh" to true, "Hại" to false, "Vượng" to true,
        "Khổ" to false, "Nghĩa" to true, "Quan" to true, "Tử" to false, "Hưng" to true, "Thất" to false, "Tài" to true)),
)

/* ---------- Xem tuổi ---------- */

val AGE_PURPOSES = listOf("Hợp tác làm ăn", "Vợ chồng", "Sinh con", "Xông đất", "Làm nhà", "Kết hôn")

/** Các năm sinh hợp nhất với một hoặc hai người. */
fun bestYears(years: IntRange, with: List<Pair<Int, Boolean>>): List<Pair<Int, Int>> =
    years.map { y -> y to with.sumOf { compare(it.first, it.second, y, true).first } / with.size }
        .sortedByDescending { it.second }.take(8)
