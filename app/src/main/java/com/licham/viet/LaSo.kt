package com.licham.viet

import java.time.LocalDate

enum class StarBrightness(val code: String, val label: String) {
    M("M", "Miếu"),
    V("V", "Vượng"),
    D("Đ", "Đắc"),
    B("B", "Bình"),
    H("H", "Hãm")
}

data class StarEntry(
    val name: String,
    val brightness: StarBrightness? = null,
    val isMajor: Boolean = false,
    val isLeftColumn: Boolean = true,
    val isTransform: Boolean = false
)

data class Palace(
    val chi: Int,
    val can: Int,
    val name: String,
    val major: List<String>,
    val minor: List<String>,
    val majorEntries: List<StarEntry>,
    val leftMinor: List<StarEntry>,
    val rightMinor: List<StarEntry>,
    val trangSinh: String,
    val age: Int,
    val daiVanRange: String,
    val tieuHanChi: Int,
    val than: Boolean,
    val tuan: Boolean,
    val triet: Boolean
)

data class LaSo(
    val lunar: LunarDate,
    val menh: Int,
    val than: Int,
    val cucName: String,
    val cuc: Int,
    val yinYangNote: String,
    val cucRelation: String,
    val chuMenh: String,
    val chuThan: String,
    val viewYear: Int,
    val palaces: List<Palace>
)

val PALACE_NAMES = listOf(
    "Mệnh", "Phụ Mẫu", "Phúc Đức", "Điền Trạch", "Quan Lộc", "Nô Bộc",
    "Thiên Di", "Tật Ách", "Tài Bạch", "Tử Tức", "Phu Thê", "Huynh Đệ"
)

private val LOC_TON = intArrayOf(2, 3, 5, 6, 5, 6, 8, 9, 11, 0)
private val KHOI = intArrayOf(1, 0, 11, 11, 1, 0, 6, 6, 3, 3)
private val VIET = intArrayOf(7, 8, 9, 9, 7, 8, 2, 2, 5, 5)
private val TRANG_SINH_NAMES = listOf(
    "Tràng Sinh", "Mộc Dục", "Quan Đới", "Lâm Quan", "Đế Vượng", "Suy",
    "Bệnh", " Tử", "Mộ", "Tuyệt", "Thai", "Dưỡng"
).map { it.trim() }

private val CHU_MENH_BY_CHI = listOf(
    "Tham Lang", "Cự Môn", "Lộc Tồn", "Văn Khúc", "Liêm Trinh", "Vũ Khúc",
    "Phá Quân", "Vũ Khúc", "Liêm Trinh", "Văn Khúc", "Lộc Tồn", "Cự Môn"
)
private val CHU_THAN_BY_CHI = listOf(
    "Linh Tinh", "Thiên tướng", "Thiên Lương", "Thiên Đồng", "Văn Xương", "Thiên Cơ",
    "Hỏa Tinh", "Thiên Tướng", "Thiên Lương", "Thiên Đồng", " Văn Xương", "Thiên Cơ"
).map { it.trim() }

/** Hóa Lộc, Quyền, Khoa, Kỵ theo can năm. */
private val TU_HOA = listOf(
    "Liêm Trinh,Phá Quân,Vũ Khúc,Thái Dương",
    "Thiên Cơ,Thiên Lương,Tử Vi,Thái Âm",
    "Thiên Đồng,Thiên Cơ,Văn Xương,Liêm Trinh",
    "Thái Âm,Thiên Đồng,Thiên Cơ,Cự Môn",
    "Tham Lang,Thái Âm,Hữu Bật,Thiên Cơ",
    "Vũ Khúc,Tham Lang,Thiên Lương,Văn Khúc",
    "Thái Dương,Vũ Khúc,Thái Âm,Thiên Đồng",
    "Cự Môn,Thái Dương,Văn Xương,Văn Xương",
    "Thiên Lương,Tử Vi,Tả Phù,Vũ Khúc",
    "Phá Quân,Cự Môn,Thái Âm,Tham Lang",
)

/** Bảng miếu/vượng/đắc/hãm rút gọn theo địa chi (0=Tý .. 11=Hợi). */
private val BRIGHTNESS_TABLE: Map<String, List<StarBrightness>> = mapOf(
    "Tử Vi" to listOf(B, D, M, V, V, M, M, D, M, V, V, B).let {
        listOf(
            StarBrightness.B, StarBrightness.D, StarBrightness.M, StarBrightness.V,
            StarBrightness.V, StarBrightness.M, StarBrightness.M, StarBrightness.D,
            StarBrightness.M, StarBrightness.V, StarBrightness.V, StarBrightness.B
        )
    },
    "Thiên Cơ" to listOf(
        StarBrightness.M, StarBrightness.H, StarBrightness.V, StarBrightness.V,
        StarBrightness.D, StarBrightness.H, StarBrightness.M, StarBrightness.H,
        StarBrightness.V, StarBrightness.V, StarBrightness.D, StarBrightness.H
    ),
    "Thái Dương" to listOf(
        StarBrightness.H, StarBrightness.D, StarBrightness.V, StarBrightness.V,
        StarBrightness.V, StarBrightness.M, StarBrightness.M, StarBrightness.D,
        StarBrightness.H, StarBrightness.H, StarBrightness.H, StarBrightness.H
    ),
    "Vũ Khúc" to listOf(
        StarBrightness.V, StarBrightness.M, StarBrightness.V, StarBrightness.D,
        StarBrightness.M, StarBrightness.H, StarBrightness.V, StarBrightness.M,
        StarBrightness.V, StarBrightness.D, StarBrightness.M, StarBrightness.H
    ),
    "Thiên Đồng" to listOf(
        StarBrightness.V, StarBrightness.H, StarBrightness.M, StarBrightness.D,
        StarBrightness.H, StarBrightness.H, StarBrightness.H, StarBrightness.D,
        StarBrightness.H, StarBrightness.B, StarBrightness.B, StarBrightness.V
    ),
    "Liêm Trinh" to listOf(
        StarBrightness.H, StarBrightness.D, StarBrightness.V, StarBrightness.H,
        StarBrightness.M, StarBrightness.H, StarBrightness.H, StarBrightness.D,
        StarBrightness.V, StarBrightness.H, StarBrightness.M, StarBrightness.H
    ),
    "Thiên Phủ" to listOf(
        StarBrightness.M, StarBrightness.B, StarBrightness.M, StarBrightness.D,
        StarBrightness.V, StarBrightness.D, StarBrightness.M, StarBrightness.B,
        StarBrightness.M, StarBrightness.D, StarBrightness.B, StarBrightness.D
    ),
    "Thái Âm" to listOf(
        StarBrightness.M, StarBrightness.V, StarBrightness.H, StarBrightness.H,
        StarBrightness.H, StarBrightness.H, StarBrightness.H, StarBrightness.D,
        StarBrightness.V, StarBrightness.M, StarBrightness.M, StarBrightness.M
    ).let {
        listOf(
            StarBrightness.M, StarBrightness.V, StarBrightness.H, StarBrightness.H,
            StarBrightness.H, StarBrightness.H, StarBrightness.H, StarBrightness.D,
            StarBrightness.V, StarBrightness.M, StarBrightness.M, StarBrightness.M
        )
    },
    "Tham Lang" to listOf(
        StarBrightness.H, StarBrightness.M, StarBrightness.D, StarBrightness.H,
        StarBrightness.V, StarBrightness.H, StarBrightness.H, StarBrightness.M,
        StarBrightness.D, StarBrightness.H, StarBrightness.V, StarBrightness.H
    ),
    "Cự Môn" to listOf(
        StarBrightness.V, StarBrightness.H, StarBrightness.M, StarBrightness.M,
        StarBrightness.H, StarBrightness.D, StarBrightness.V, StarBrightness.H,
        StarBrightness.M, StarBrightness.M, StarBrightness.H, StarBrightness.D
    ),
    "Thiên Tướng" to listOf(
        StarBrightness.M, StarBrightness.D, StarBrightness.M, StarBrightness.H,
        StarBrightness.V, StarBrightness.D, StarBrightness.M, StarBrightness.H,
        StarBrightness.V, StarBrightness.D, StarBrightness.M, StarBrightness.H
    ),
    "Thiên Lương" to listOf(
        StarBrightness.V, StarBrightness.M, StarBrightness.M, StarBrightness.V,
        StarBrightness.M, StarBrightness.H, StarBrightness.M, StarBrightness.M,
        StarBrightness.D, StarBrightness.V, StarBrightness.H, StarBrightness.H
    ),
    "Thất Sát" to listOf(
        StarBrightness.M, StarBrightness.V, StarBrightness.D, StarBrightness.H,
        StarBrightness.M, StarBrightness.V, StarBrightness.M, StarBrightness.H,
        StarBrightness.M, StarBrightness.V, StarBrightness.D, StarBrightness.H
    ),
    "Phá Quân" to listOf(
        StarBrightness.D, StarBrightness.H, StarBrightness.H, StarBrightness.H,
        StarBrightness.V, StarBrightness.H, StarBrightness.D, StarBrightness.H,
        StarBrightness.H, StarBrightness.H, StarBrightness.V, StarBrightness.H
    )
)

fun starBrightnessAt(star: String, chi: Int): StarBrightness? =
    BRIGHTNESS_TABLE[star]?.getOrNull(Math.floorMod(chi, 12))

fun formatStarWithBrightness(star: String, chi: Int): String {
    val b = starBrightnessAt(star, chi) ?: return star
    return "$star(${b.code})"
}

private fun m(x: Int) = Math.floorMod(x, 12)

private fun cucElementRelation(hanhMenh: String, hanhCuc: String): String {
    val sinh = listOf("Mộc", "Hỏa", "Thổ", "Kim", "Thủy")
    val iM = sinh.indexOf(hanhMenh)
    val iC = sinh.indexOf(hanhCuc)
    if (iM < 0 || iC < 0) return "Trung bình"
    return when {
        iM == iC -> "Đồng hành"
        Math.floorMod(iC - iM, 5) == 1 -> "Cục sinh Mệnh (Thuận)"
        Math.floorMod(iM - iC, 5) == 1 -> "Mệnh sinh Cục (Tiêu hao)"
        Math.floorMod(iC - iM, 5) == 2 -> "Cục khắc Mệnh (Nghịch)"
        else -> "Mệnh khắc Cục (Chế ngự)"
    }
}

/** hour: chỉ số giờ sinh, 0 = Tý (23h-1h). */
fun lapLaSo(
    birth: LocalDate,
    hour: Int,
    male: Boolean,
    viewYear: Int = LunarCalendar.toLunar(LunarCalendar.today()).year
): LaSo {
    val l = LunarCalendar.toLunar(birth)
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

    val major = listOf(
        "Tử Vi" to tuVi, "Thiên Cơ" to tuVi - 1, "Thái Dương" to tuVi - 3,
        "Vũ Khúc" to tuVi - 4, "Thiên Đồng" to tuVi - 5, "Liêm Trinh" to tuVi - 8,
        "Thiên Phủ" to phu, "Thái Âm" to phu + 1, "Tham Lang" to phu + 2, "Cự Môn" to phu + 3,
        "Thiên Tướng" to phu + 4, "Thiên Lương" to phu + 5, "Thất Sát" to phu + 6, "Phá Quân" to phu + 10
    )
    val loc = LOC_TON[can]
    val group = chi % 4
    val minorSpecs = listOf(
        Triple("Lộc Tồn", loc, true),
        Triple("Kình Dương", loc + 1, false),
        Triple("Đà La", loc - 1, false),
        Triple("Tả Phù", 4 + month - 1, true),
        Triple("Hữu Bật", 10 - (month - 1), true),
        Triple("Văn Xương", 10 - hour, true),
        Triple("Văn Khúc", 4 + hour, true),
        Triple("Thiên Khôi", KHOI[can], true),
        Triple("Thiên Việt", VIET[can], true),
        Triple("Địa Không", 11 - hour, false),
        Triple("Địa Kiếp", 11 + hour, false),
        Triple("Thiên Mã", intArrayOf(2, 11, 8, 5)[group], true),
        Triple("Đào Hoa", intArrayOf(9, 6, 3, 0)[group], true),
        Triple("Hồng Loan", 3 - chi, true),
        Triple("Thiên Hỷ", 9 - chi, true)
    )
    val hoa = TU_HOA[can].split(",").zip(listOf("Hóa Lộc", "Hóa Quyền", "Hóa Khoa", "Hóa Kỵ"))
    val hoaAt = hoa.map { (star, name) ->
        val pos = (major + minorSpecs.map { it.first to it.second }).first { it.first == star }.second
        Triple(name, pos, name != "Hóa Kỵ")
    }

    val tuan = m(chi - can + 10)
    val triet = intArrayOf(8, 6, 4, 2, 0)[can % 5]
    val isYangYear = can % 2 == 0
    val forward = isYangYear == male
    val trangSinhStart = when (cuc) {
        2 -> 8   // Thân
        3 -> 11  // Hợi
        4 -> 5   // Tỵ
        5 -> 8   // Thân
        else -> 2 // Dần
    }
    val viewChi = chiOf(viewYear)
    val tieuHanStart = when (chi % 4) {
        0 -> 4   // Thìn
        1 -> 10  // Tuất
        2 -> 7   // Mùi
        else -> 1 // Sửu
    }
    val tieuHanPalace = if (forward) m(tieuHanStart + (viewChi - chi)) else m(tieuHanStart - (viewChi - chi))

    val palaces = (0..11).map { c ->
        val order = m(c - menh)
        val majorNames = major.filter { m(it.second) == c }.map { it.first }
        val majorEntries = majorNames.map { star ->
            StarEntry(star, starBrightnessAt(star, c), isMajor = true, isLeftColumn = true)
        }
        val leftMinor = minorSpecs.filter { it.third && m(it.second) == c }.map {
            StarEntry(it.first, starBrightnessAt(it.first, c), isMajor = false, isLeftColumn = true)
        } + hoaAt.filter { it.third && m(it.second) == c }.map {
            StarEntry(it.first, null, isMajor = false, isLeftColumn = true, isTransform = true)
        }
        val rightMinor = minorSpecs.filter { !it.third && m(it.second) == c }.map {
            StarEntry(it.first, starBrightnessAt(it.first, c), isMajor = false, isLeftColumn = false)
        } + hoaAt.filter { !it.third && m(it.second) == c }.map {
            StarEntry(it.first, null, isMajor = false, isLeftColumn = false, isTransform = true)
        }
        val step = if (forward) order else m(-order)
        val startAge = cuc + 10 * step
        val tsIndex = if (forward) m(c - trangSinhStart) else m(trangSinhStart - c)

        Palace(
            chi = c,
            can = canAt(c),
            name = PALACE_NAMES[order],
            major = majorNames,
            minor = (leftMinor + rightMinor).map { it.name },
            majorEntries = majorEntries,
            leftMinor = leftMinor,
            rightMinor = rightMinor,
            trangSinh = TRANG_SINH_NAMES[tsIndex],
            age = startAge,
            daiVanRange = "$startAge–${startAge + 9}",
            tieuHanChi = m(tieuHanPalace + (c - menh)),
            than = c == than,
            tuan = c == tuan || c == m(tuan + 1),
            triet = c == triet || c == m(triet + 1)
        )
    }

    val yinYangNote = (if (isYangYear) "Dương " else "Âm ") + if (male) "Nam" else "Nữ"
    val hanhMenh = element(l.year)
    return LaSo(
        lunar = l,
        menh = menh,
        than = than,
        cucName = "$hanh ${listOf("Nhị", "Tam", "Tứ", "Ngũ", "Lục")[cuc - 2]} Cục",
        cuc = cuc,
        yinYangNote = yinYangNote,
        cucRelation = cucElementRelation(hanhMenh, hanh),
        chuMenh = CHU_MENH_BY_CHI[chi],
        chuThan = CHU_THAN_BY_CHI[chi],
        viewYear = viewYear,
        palaces = palaces
    )
}

val STAR_MEANING = mapOf(
    "Tử Vi" to "Đế tinh chủ về lãnh đạo, bản lĩnh, trọng danh dự và khả năng quy tụ nguồn lực.",
    "Thiên Cơ" to "Trí tinh chủ về mưu lược, linh hoạt, thích nghi nhanh, hay suy tư nhiều tầng.",
    "Thái Dương" to "Quang minh tinh chủ về công danh, uy tín, hào sảng, hợp vai trò dẫn dắt.",
    "Vũ Khúc" to "Tài tinh chủ về quyết đoán, thực tế, kỷ luật cao, giỏi quản trị tiền bạc.",
    "Thiên Đồng" to "Phúc tinh chủ về ôn hòa, dễ gần, ưa sự cân bằng và hưởng thụ tinh thần.",
    "Liêm Trinh" to "Thứ đào hoa tinh chủ về nguyên tắc, cá tính mạnh, sắc sảo trong giao tiếp.",
    "Thiên Phủ" to "Kho tinh chủ về tích lũy, bao dung, chắc chắn, giữ nền tảng vững vàng.",
    "Thái Âm" to "Phú tinh chủ về tinh tế, nội tâm sâu, giàu duyên tích sản và bất động sản.",
    "Tham Lang" to "Đào hoa tinh chủ về đa tài, nhạy bén cơ hội, mạnh ngoại giao và trải nghiệm.",
    "Cự Môn" to "Ám tinh chủ về lập luận, phản biện, giỏi nghề nói nhưng dễ vướng thị phi.",
    "Thiên Tướng" to "Ấn tinh chủ về công tâm, trợ lực, giữ chữ tín và làm cầu nối tốt.",
    "Thiên Lương" to "Thọ tinh chủ về che chở, cố vấn, đạo đức nghề nghiệp và hóa giải rủi ro.",
    "Thất Sát" to "Quyền tinh chủ về tiên phong, độc lập, dám bứt phá trong môi trường cạnh tranh.",
    "Phá Quân" to "Hao tinh chủ về cải cách, đổi mới cấu trúc, đi lên qua biến động lớn."
)

val PALACE_MEANING = mapOf(
    "Mệnh" to "Bản thân, khí chất, nền tảng tư duy và cách ứng xử cốt lõi.",
    "Phụ Mẫu" to "Cha mẹ, bề trên, cấp quản lý và sự nâng đỡ ban đầu.",
    "Phúc Đức" to "Phúc phần dòng họ, đời sống tinh thần và độ bền của vận khí.",
    "Điền Trạch" to "Nhà cửa, đất đai, tài sản cố định và môi trường sống.",
    "Quan Lộc" to "Sự nghiệp, hướng đi nghề nghiệp, chức vụ và năng lực thực thi.",
    "Nô Bộc" to "Đồng nghiệp, cấp dưới, mạng lưới quan hệ và đối tác.",
    "Thiên Di" to "Xuất ngoại, đi xa, độ phủ thương hiệu và cơ hội bên ngoài.",
    "Tật Ách" to "Thể trạng, điểm yếu cần phòng ngừa và khả năng hồi phục.",
    "Tài Bạch" to "Dòng tiền, cách tạo thu nhập, đầu tư và quản lý tài chính.",
    "Tử Tức" to "Con cái, thế hệ kế cận, học trò và dự án sáng tạo.",
    "Phu Thê" to "Hôn nhân, bạn đời, sự đồng hành và cam kết dài hạn.",
    "Huynh Đệ" to "Anh chị em, bạn thân cùng chí hướng và nhóm hỗ trợ ngang cấp."
)
