package com.licham.viet

/** Các bài khấn soạn theo bố cục dân gian. Chỗ trong ngoặc là phần người đọc tự điền. */
data class Prayer(val title: String, val body: String)

private const val OPEN = "Nam mô A Di Đà Phật! (3 lần)\n\n" +
    "Con lạy chín phương Trời, mười phương Chư Phật.\n" +
    "Con kính lạy Hoàng Thiên Hậu Thổ, chư vị Tôn thần."
private const val ME = "Tín chủ con là (họ và tên), ngụ tại (địa chỉ)."
private const val CLOSE = "Chúng con lễ bạc tâm thành, cúi xin được phù hộ độ trì.\n\nNam mô A Di Đà Phật! (3 lần)"

private fun prayer(title: String, invoke: String, occasion: String, wish: String) = Prayer(title,
    "$OPEN\n$invoke\n\n$ME\n\n$occasion, tín chủ con sửa soạn hương hoa, lễ vật, thắp nén tâm hương dâng trước án." +
        "\n\n$wish\n\n$CLOSE")

val PRAYERS = listOf(
    prayer("Gia tiên mùng 1, ngày rằm",
        "Con kính lạy Tổ tiên, Cao Tằng Tổ khảo, Cao Tằng Tổ tỷ họ (họ của gia đình).",
        "Hôm nay là ngày (ngày âm lịch)",
        "Kính mời các cụ về thụ hưởng, phù hộ cho con cháu mạnh khỏe, gia đạo thuận hòa, công việc hanh thông."),
    prayer("Thần linh, Thổ công mùng 1, rằm",
        "Con kính lạy Thành Hoàng bản thổ, Thổ địa, Táo quân cùng chư vị Tôn thần cai quản nơi đây.",
        "Hôm nay là ngày (ngày âm lịch)",
        "Cúi xin chư vị chứng giám, ban cho toàn gia bình an, tai qua nạn khỏi, làm ăn thuận lợi."),
    prayer("Cúng ông Công ông Táo",
        "Con kính lạy ngài Đông Trù Tư Mệnh Táo Phủ Thần Quân.",
        "Hôm nay ngày 23 tháng Chạp",
        "Kính tiễn ngài về chầu Trời. Xin ngài tâu những điều lành, lượng thứ điều thiếu sót, " +
            "để năm mới gia đình được ấm no, yên vui."),
    prayer("Giao thừa",
        "Con kính lạy ngài Đương niên Hành khiển cùng chư vị Thần linh.",
        "Nay là phút giao thừa, tiễn năm cũ, đón năm (tên năm mới)",
        "Xin cho năm mới mưa thuận gió hòa, người người khỏe mạnh, nhà nhà an khang, vạn sự cát tường."),
    prayer("Nhập trạch về nhà mới",
        "Con kính lạy các ngài Thần linh bản xứ cai quản khu vực này.",
        "Hôm nay là ngày (ngày tháng), gia đình con dọn về nhà mới",
        "Xin được phép an cư, lập bát hương thờ phụng. Cúi mong nhà cửa yên ổn, người người hòa thuận."),
    prayer("Khai trương",
        "Con kính lạy Thần Tài, Thổ Địa cùng chư vị Tôn thần.",
        "Hôm nay là ngày (ngày tháng), con mở hàng tại (địa chỉ cửa hàng)",
        "Xin cho việc buôn bán hanh thông, khách đến đông vui, làm ăn ngay thẳng và phát đạt."),
    prayer("Ngày giỗ",
        "Con kính lạy Tổ tiên nội ngoại họ (họ của gia đình).",
        "Hôm nay là ngày giỗ của (danh xưng và tên người mất)",
        "Kính mời hương linh cùng các cụ về hưởng lễ, phù hộ cho con cháu bình an, biết thương yêu đùm bọc nhau."),
)
