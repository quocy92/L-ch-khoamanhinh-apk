package com.licham.viet

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** Ngày lễ, ngày kỷ niệm để xem theo ngày. Không đưa vào widget và nhắc nhở. */
data class Observance(val name: String, val vietnam: Boolean)

// Mỗi dòng: ngày/tháng|tên. Có năm trong ngoặc là mốc lịch sử.
private val VN = """
2/1|Chiến thắng Ấp Bắc (1963)
6/1|Tổng tuyển cử Quốc hội đầu tiên (1946)
9/1|Ngày Học sinh, Sinh viên Việt Nam
3/2|Thành lập Đảng Cộng sản Việt Nam (1930)
27/2|Ngày Thầy thuốc Việt Nam
3/3|Ngày truyền thống Bộ đội Biên phòng
26/3|Thành lập Đoàn TNCS Hồ Chí Minh (1931)
27/3|Ngày Thể thao Việt Nam
21/4|Ngày Sách và Văn hóa đọc Việt Nam
30/4|Ngày Giải phóng miền Nam, thống nhất đất nước (1975)
7/5|Chiến thắng Điện Biên Phủ (1954)
15/5|Thành lập Đội Thiếu niên Tiền phong Hồ Chí Minh (1941)
19/5|Ngày sinh Chủ tịch Hồ Chí Minh (1890)
5/6|Bác Hồ ra đi tìm đường cứu nước (1911)
21/6|Ngày Báo chí Cách mạng Việt Nam
28/6|Ngày Gia đình Việt Nam
27/7|Ngày Thương binh Liệt sĩ
28/7|Thành lập Công đoàn Việt Nam (1929)
10/8|Ngày Vì nạn nhân chất độc da cam
19/8|Cách mạng Tháng Tám thành công (1945)
2/9|Quốc khánh (1945)
10/10|Ngày Giải phóng Thủ đô (1954)
13/10|Ngày Doanh nhân Việt Nam
14/10|Thành lập Hội Nông dân Việt Nam
15/10|Thành lập Hội Liên hiệp Thanh niên Việt Nam
20/10|Ngày Phụ nữ Việt Nam
9/11|Ngày Pháp luật Việt Nam
20/11|Ngày Nhà giáo Việt Nam
23/11|Ngày Di sản Văn hóa Việt Nam
19/12|Ngày Toàn quốc kháng chiến (1946)
22/12|Thành lập Quân đội Nhân dân Việt Nam (1944)
"""

private val WORLD = """
1/1|Tết Dương lịch, Ngày Hòa bình Thế giới
2/1|Ngày Khoa học Viễn tưởng (không chính thức)
2/1|Ngày Thế giới của người hướng nội (không chính thức)
2/1|Liên Xô phóng tàu Luna 1 lên Mặt Trăng (1959)
4/1|Ngày Chữ nổi Braille Thế giới
24/1|Ngày Quốc tế Giáo dục
27/1|Ngày Tưởng niệm nạn nhân Holocaust
2/2|Ngày Đất ngập nước Thế giới
4/2|Ngày Thế giới phòng chống Ung thư
13/2|Ngày Phát thanh Thế giới
14/2|Lễ Tình nhân (Valentine)
21/2|Ngày Tiếng mẹ đẻ Quốc tế
8/3|Ngày Quốc tế Phụ nữ
14/3|Ngày số Pi
20/3|Ngày Quốc tế Hạnh phúc
21/3|Ngày Quốc tế về Rừng
22/3|Ngày Nước Thế giới
23/3|Ngày Khí tượng Thế giới
1/4|Ngày Cá tháng Tư
7/4|Ngày Sức khỏe Thế giới
22/4|Ngày Trái Đất
23/4|Ngày Sách và Bản quyền Thế giới
1/5|Ngày Quốc tế Lao động
3/5|Ngày Tự do Báo chí Thế giới
8/5|Ngày Chữ thập đỏ, Trăng lưỡi liềm đỏ Quốc tế
15/5|Ngày Quốc tế Gia đình
31/5|Ngày Thế giới không thuốc lá
1/6|Ngày Quốc tế Thiếu nhi
5/6|Ngày Môi trường Thế giới
8/6|Ngày Đại dương Thế giới
14/6|Ngày Người hiến máu Thế giới
21/6|Ngày Quốc tế Yoga
11/7|Ngày Dân số Thế giới
30/7|Ngày Quốc tế Hữu nghị
12/8|Ngày Quốc tế Thanh niên
19/8|Ngày Nhân đạo Thế giới
8/9|Ngày Quốc tế Xóa mù chữ
16/9|Ngày Quốc tế Bảo vệ tầng Ozone
21/9|Ngày Quốc tế Hòa bình
27/9|Ngày Du lịch Thế giới
1/10|Ngày Quốc tế Người cao tuổi
5/10|Ngày Nhà giáo Thế giới
10/10|Ngày Sức khỏe Tâm thần Thế giới
16/10|Ngày Lương thực Thế giới
24/10|Ngày Liên Hợp Quốc
31/10|Lễ Halloween
14/11|Ngày Thế giới phòng chống Đái tháo đường
19/11|Ngày Quốc tế Nam giới
20/11|Ngày Trẻ em Thế giới
1/12|Ngày Thế giới phòng chống AIDS
3/12|Ngày Quốc tế Người khuyết tật
10/12|Ngày Nhân quyền Quốc tế
24/12|Đêm Giáng sinh
25/12|Lễ Giáng sinh
31/12|Đêm Giao thừa Dương lịch
"""

private fun parse(text: String, vietnam: Boolean) = text.trim().lines().map { line ->
    val (date, name) = line.split("|")
    val (d, m) = date.split("/").map(String::toInt)
    (m * 100 + d) to Observance(name, vietnam)
}

private val FIXED by lazy { (parse(VN, true) + parse(WORLD, false)).groupBy({ it.first }, { it.second }) }

private val LUNAR = mapOf(
    101 to "Tết Nguyên Đán", 102 to "Mùng 2 Tết", 103 to "Mùng 3 Tết", 115 to "Rằm tháng Giêng",
    303 to "Tết Hàn Thực", 310 to "Giỗ Tổ Hùng Vương", 415 to "Lễ Phật Đản", 505 to "Tết Đoan Ngọ",
    715 to "Lễ Vu Lan", 815 to "Tết Trung Thu", 1010 to "Tết Trùng Thập", 1223 to "Ông Công Ông Táo",
)

private fun nthSunday(d: LocalDate, month: Int, n: Int) =
    d.monthValue == month && d == d.withDayOfMonth(1).with(TemporalAdjusters.dayOfWeekInMonth(n, DayOfWeek.SUNDAY))

fun observancesOn(d: LocalDate): List<Observance> {
    val list = FIXED[d.monthValue * 100 + d.dayOfMonth].orEmpty().toMutableList()
    val l = LunarCalendar.toLunar(d)
    if (!l.leap) LUNAR[l.month * 100 + l.day]?.let { list += Observance(it, true) }
    val next = LunarCalendar.toLunar(d.plusDays(1))
    if (next.day == 1 && next.month == 1 && !next.leap) list += Observance("Giao thừa Âm lịch", true)
    if (l.day == 1 && !(l.month == 1)) list += Observance("Mùng 1 âm lịch", true)
    if (l.day == 15 && l.month !in setOf(1, 4, 7, 8)) list += Observance("Ngày Rằm", true)
    if (nthSunday(d, 5, 2)) list += Observance("Ngày của Mẹ", false)
    if (nthSunday(d, 6, 3)) list += Observance("Ngày của Cha", false)
    return list
}
