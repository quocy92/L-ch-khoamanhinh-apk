package com.licham.viet

import java.time.LocalDate

/** An sao Tử Vi (14 chính tinh và các phụ tinh chính). Vị trí cung tính theo chi, 0 = Tý. */
data class Palace(val chi: Int, val can: Int, val name: String, val major: List<String>,
                  val minor: List<String>, val age: Int, val than: Boolean, val tuan: Boolean, val triet: Boolean)

data class LaSo(val lunar: LunarDate, val menh: Int, val than: Int, val cucName: String, val cuc: Int,
                val palaces: List<Palace>)

val PALACE_NAMES = listOf("Mệnh", "Phụ Mẫu", "Phúc Đức", "Điền Trạch", "Quan Lộc", "Nô Bộc",
    "Thiên Di", "Tật Ách", "Tài Bạch", "Tử Tức", "Phu Thê", "Huynh Đệ")

private val LOC_TON = intArrayOf(2, 3, 5, 6, 5, 6, 8, 9, 11, 0)
private val KHOI = intArrayOf(1, 0, 11, 11, 1, 0, 6, 6, 3, 3)
private val VIET = intArrayOf(7, 8, 9, 9, 7, 8, 2, 2, 5, 5)
/** Hóa Lộc, Quyền, Khoa, Kỵ theo can năm. */
private val TU_HOA = listOf(
    "Liêm Trinh,Phá Quân,Vũ Khúc,Thái Dương", "Thiên Cơ,Thiên Lương,Tử Vi,Thái Âm",
    "Thiên Đồng,Thiên Cơ,Văn Xương,Liêm Trinh", "Thái Âm,Thiên Đồng,Thiên Cơ,Cự Môn",
    "Tham Lang,Thái Âm,Hữu Bật,Thiên Cơ", "Vũ Khúc,Tham Lang,Thiên Lương,Văn Khúc",
    "Thái Dương,Vũ Khúc,Thái Âm,Thiên Đồng", "Cự Môn,Thái Dương,Văn Khúc,Văn Xương",
    "Thiên Lương,Tử Vi,Tả Phù,Vũ Khúc", "Phá Quân,Cự Môn,Thái Âm,Tham Lang",
)

private fun m(x: Int) = Math.floorMod(x, 12)

/** hour: chỉ số giờ sinh, 0 = Tý (23h-1h). */
fun lapLaSo(birth: LocalDate, hour: Int, male: Boolean): LaSo {
    val l = LunarCalendar.toLunar(birth)
    // Tháng nhuận: nửa đầu tính tháng đó, nửa sau tính tháng kế
    val month = if (l.leap && l.day > 15) l.month % 12 + 1 else l.month
    val can = canOf(l.year)
    val chi = chiOf(l.year)
    val menh = m(2 + month - 1 - hour)
    val than = m(2 + month - 1 + hour)
    fun canAt(c: Int) = ((can % 5) * 2 + 2 + m(c - 2)) % 10
    val cycle = (0 until 60).first { it % 10 == canAt(menh) && it % 12 == menh }
    val hanh = element(4 + cycle)
    val cuc = mapOf("Thủy" to 2, "Mộc" to 3, "Kim" to 4, "Thổ" to 5, "Hỏa" to 6).getValue(hanh)
    val q = (l.day + cuc - 1) / cuc
    val x = q * cuc - l.day
    val tuVi = m(2 + q - 1 + if (x % 2 == 0) x else -x)
    val phu = m(4 - tuVi)

    val major = listOf("Tử Vi" to tuVi, "Thiên Cơ" to tuVi - 1, "Thái Dương" to tuVi - 3,
        "Vũ Khúc" to tuVi - 4, "Thiên Đồng" to tuVi - 5, "Liêm Trinh" to tuVi - 8,
        "Thiên Phủ" to phu, "Thái Âm" to phu + 1, "Tham Lang" to phu + 2, "Cự Môn" to phu + 3,
        "Thiên Tướng" to phu + 4, "Thiên Lương" to phu + 5, "Thất Sát" to phu + 6, "Phá Quân" to phu + 10)
    val loc = LOC_TON[can]
    val group = chi % 4
    val minor = listOf("Lộc Tồn" to loc, "Kình Dương" to loc + 1, "Đà La" to loc - 1,
        "Tả Phù" to 4 + month - 1, "Hữu Bật" to 10 - (month - 1), "Văn Xương" to 10 - hour,
        "Văn Khúc" to 4 + hour, "Thiên Khôi" to KHOI[can], "Thiên Việt" to VIET[can],
        "Địa Không" to 11 - hour, "Địa Kiếp" to 11 + hour,
        "Thiên Mã" to intArrayOf(2, 11, 8, 5)[group], "Đào Hoa" to intArrayOf(9, 6, 3, 0)[group],
        "Hồng Loan" to 3 - chi, "Thiên Hỷ" to 9 - chi)
    val hoa = TU_HOA[can].split(",").zip(listOf("Hóa Lộc", "Hóa Quyền", "Hóa Khoa", "Hóa Kỵ"))
    val hoaAt = hoa.map { (star, name) -> name to (major + minor).first { it.first == star }.second }

    val tuan = m(chi - can + 10)
    val triet = intArrayOf(8, 6, 4, 2, 0)[can % 5]
    val forward = (can % 2 == 0) == male
    val palaces = (0..11).map { c ->
        val order = m(c - menh)
        Palace(c, canAt(c), PALACE_NAMES[order], major.filter { m(it.second) == c }.map { it.first },
            (minor + hoaAt).filter { m(it.second) == c }.map { it.first },
            cuc + 10 * if (forward) order else m(-order), c == than,
            c == tuan || c == m(tuan + 1), c == triet || c == triet + 1)
    }
    return LaSo(l, menh, than, "$hanh ${listOf("Nhị", "Tam", "Tứ", "Ngũ", "Lục")[cuc - 2]} Cục", cuc, palaces)
}

val STAR_MEANING = mapOf(
    "Tử Vi" to "đĩnh đạc, có tố chất đứng đầu, trọng thể diện",
    "Thiên Cơ" to "nhanh trí, giỏi tính toán, hay suy nghĩ",
    "Thái Dương" to "quang minh, hào phóng, thích gánh vác",
    "Vũ Khúc" to "cương quyết, thực tế, có duyên quản lý tiền bạc",
    "Thiên Đồng" to "ôn hòa, vui vẻ, thích an nhàn",
    "Liêm Trinh" to "nguyên tắc, cá tính mạnh, giỏi giao thiệp",
    "Thiên Phủ" to "cẩn trọng, bao dung, biết giữ gìn",
    "Thái Âm" to "tinh tế, giàu tình cảm, thiên về tích lũy",
    "Tham Lang" to "đa tài, nhiều ham muốn, khéo ngoại giao",
    "Cự Môn" to "sắc sảo lời nói, hay phân tích, dễ gặp thị phi",
    "Thiên Tướng" to "công tâm, chu đáo, thích giúp người",
    "Thiên Lương" to "nhân hậu, chín chắn, hay che chở người khác",
    "Thất Sát" to "quả cảm, độc lập, dám đương đầu",
    "Phá Quân" to "thích đổi mới, dám phá cái cũ, nhiều biến động",
)

val PALACE_MEANING = mapOf(
    "Mệnh" to "Bản thân, khí chất", "Phụ Mẫu" to "Cha mẹ, bề trên", "Phúc Đức" to "Phúc phần, họ hàng",
    "Điền Trạch" to "Nhà cửa, đất đai", "Quan Lộc" to "Công danh, nghề nghiệp", "Nô Bộc" to "Bạn bè, cộng sự",
    "Thiên Di" to "Ra ngoài, đi xa", "Tật Ách" to "Sức khỏe, tai ách", "Tài Bạch" to "Tiền bạc",
    "Tử Tức" to "Con cái", "Phu Thê" to "Hôn nhân", "Huynh Đệ" to "Anh chị em",
)
