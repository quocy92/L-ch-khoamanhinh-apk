package com.licham.viet

/** Bài khấn soạn theo bố cục dân gian. {ten}, {diachi}, {ngay} được điền tự động. */
data class Prayer(val title: String, val offerings: String, val body: String) {
    fun fill(name: String, address: String, today: String) = body
        .replace("{ten}", name.trim().ifEmpty { "(họ và tên)" })
        .replace("{diachi}", address.trim().ifEmpty { "(địa chỉ)" })
        .replace("{ngay}", today)
}

private const val DEITIES = "Con kính lạy ngài Bản cảnh Thành Hoàng, ngài Bản xứ Thổ địa, ngài Đông Trù Tư Mệnh Táo Phủ " +
    "Thần Quân cùng chư vị Tôn thần cai quản trong khu vực này."
private const val ANCESTORS = "Con kính lạy Cao Tằng Tổ khảo, Cao Tằng Tổ tỷ, Thúc Bá Đệ Huynh, Cô Di Tỷ Muội nội ngoại hai bên."

private fun prayer(title: String, offerings: String, invoke: String, occasion: String, report: String, wish: String) =
    Prayer(title, offerings, listOf(
        "Nam mô A Di Đà Phật! (3 lần)",
        "Con lạy chín phương Trời, mười phương Chư Phật, Chư Phật mười phương.\nCon kính lạy Hoàng Thiên Hậu Thổ, chư vị Tôn thần.",
        invoke,
        "Tín chủ con là {ten}, ngụ tại {diachi}.",
        "Hôm nay là {ngay}. $occasion",
        "Tín chủ con cùng toàn gia thành tâm sửa soạn hương hoa, phẩm vật, thắp nén tâm hương dâng lên trước án. $report",
        wish,
        "Chúng con người trần mắt thịt, lễ bạc tâm thành, nếu có điều gì sơ suất, cúi xin được lượng thứ. " +
            "Cúi xin chứng giám lòng thành, phù hộ độ trì cho toàn gia.",
        "Nam mô A Di Đà Phật! (3 lần)",
    ).joinToString("\n\n"))

val PRAYERS = listOf(
    prayer("Gia tiên mùng 1, ngày rằm", "Hương, hoa tươi, quả, trầu cau, nước sạch.", ANCESTORS,
        "Nhân ngày sóc vọng, con nhớ đến công đức sinh thành của tiên tổ.", "Kính mời các cụ về chứng giám và thụ hưởng.",
        "Xin phù hộ cho con cháu mạnh khỏe, gia đạo thuận hòa, trên kính dưới nhường, công việc hanh thông."),
    prayer("Thần linh, Thổ công mùng 1, rằm", "Hương, hoa, quả, trầu cau, đèn nến, nước sạch.", DEITIES,
        "Nhân ngày sóc vọng, con xin tạ ơn chư vị đã che chở bấy lâu.", "Kính mời chư vị giáng lâm thụ hưởng.",
        "Xin ban cho toàn gia bình an, tai qua nạn khỏi, làm ăn thuận lợi, bốn mùa không hạn ách."),
    prayer("Thần Tài, Thổ Địa hằng ngày và mùng 10", "Hoa tươi, quả, nước, trà; mùng 10 tháng Giêng thêm bộ tam sên.",
        "Con kính lạy ngài Thần Tài vị tiền, ngài Thổ Địa cùng các vị Thần linh cai quản nơi đây.",
        "Con xin dâng lễ cầu an, cầu tài.", "Kính mời hai ngài chứng giám.",
        "Xin cho buôn may bán đắt, khách đến đông vui, làm ăn ngay thẳng mà phát đạt."),
    prayer("Cúng ông Công ông Táo", "Mũ áo ông Táo, cá chép, xôi, gà hoặc mâm cỗ, hương hoa.",
        "Con kính lạy ngài Đông Trù Tư Mệnh Táo Phủ Thần Quân.",
        "Là ngày tiễn Táo quân về chầu Trời (23 tháng Chạp).", "Kính tiễn ngài lên đường bình an.",
        "Xin ngài tâu những điều lành, lượng thứ điều thiếu sót, để năm mới gia đình ấm no, yên vui."),
    prayer("Tất niên", "Mâm cơm cuối năm, bánh chưng, hoa quả, rượu, trà.", "$DEITIES\n$ANCESTORS",
        "Là ngày cuối năm, gia đình sum họp làm lễ Tất niên.", "Kính mời chư vị và các cụ về chung vui, chứng giám một năm đã qua.",
        "Xin tạ ơn một năm được che chở; cầu cho năm mới an khang, mọi việc như ý."),
    prayer("Giao thừa ngoài trời", "Gà, xôi, bánh chưng, hoa quả, rượu, vàng mã theo phong tục.",
        "Con kính lạy ngài Cựu niên Hành khiển, ngài Đương niên Hành khiển, chư vị Phán quan cùng Thần linh.",
        "Đang phút giao thừa, tiễn năm cũ, đón năm mới.", "Kính tiễn quan cũ, kính đón quan mới giáng lâm.",
        "Xin cho năm mới mưa thuận gió hòa, người người khỏe mạnh, nhà nhà an khang, vạn sự cát tường."),
    prayer("Xuất hành đầu năm / đi xa", "Hương, hoa, trà, quả hoặc lễ vật gọn nhẹ.", DEITIES,
        "Con chuẩn bị lên đường, xin trình báo chư vị.", "Kính xin chứng giám lòng thành.",
        "Xin cho đi đến nơi về đến chốn, gặp quý nhân trợ giúp, công việc hanh thông, bình an."),
    prayer("Hóa vàng đầu năm", "Mâm cơm, hoa quả, tiền vàng.", ANCESTORS,
        "Là ngày làm lễ tạ, tiễn đưa tiên tổ sau những ngày Tết.", "Kính xin các cụ lưu phúc lưu ân trước khi về cõi âm.",
        "Xin cho con cháu một năm mạnh khỏe, học hành tấn tới, làm ăn phát đạt."),
    prayer("Tiết Thanh minh, tảo mộ", "Hương, hoa, quả, trầu cau, nước.", ANCESTORS,
        "Nhân tiết Thanh minh, con cháu sửa sang phần mộ.", "Kính cáo Thổ thần nơi đây cho phép được dọn cỏ, đắp mộ.",
        "Xin cho vong linh được yên ổn, con cháu được bình an, đoàn kết."),
    prayer("Tết Đoan Ngọ", "Cơm rượu nếp, hoa quả đầu mùa, bánh tro.", "$DEITIES\n$ANCESTORS",
        "Nhân Tết Đoan Ngọ mùng 5 tháng 5.", "Kính dâng hoa trái đầu mùa.",
        "Xin trừ sâu bọ, bệnh tật; cho người khỏe, mùa màng tốt tươi."),
    prayer("Rằm tháng Bảy, Vu Lan", "Mâm chay hoặc mặn, hoa quả; mâm cúng chúng sinh để ngoài sân.", ANCESTORS,
        "Nhân tiết Vu Lan báo hiếu.", "Con xin tưởng nhớ công ơn cha mẹ, ông bà nhiều đời.",
        "Xin hồi hướng cho người đã khuất được siêu sinh, cha mẹ hiện tiền được mạnh khỏe sống lâu."),
    prayer("Tết Trung Thu", "Bánh nướng, bánh dẻo, trái cây, trà.", "$DEITIES\n$ANCESTORS",
        "Nhân Tết Trung Thu, trăng tròn sum họp.", "Kính mời các cụ cùng thưởng trăng.",
        "Xin cho gia đình viên mãn, trẻ nhỏ hay ăn chóng lớn, học hành sáng dạ."),
    prayer("Ngày giỗ", "Mâm cơm có món người mất ưa thích, hoa quả, rượu, trà.", ANCESTORS,
        "Là ngày giỗ của (danh xưng và tên người mất).", "Kính mời hương linh cùng các cụ về hưởng lễ.",
        "Xin phù hộ cho con cháu bình an, biết thương yêu đùm bọc nhau, giữ nếp nhà."),
    prayer("Đầy tháng, thôi nôi", "Xôi, chè, gà, trầu cau, hoa quả, lễ vật cúng Mụ.",
        "Con kính lạy mười hai Bà Mụ, ba Đức Ông cùng chư vị Tôn thần.",
        "Là ngày lễ mừng của cháu (tên bé).", "Con xin tạ ơn đã cho cháu chào đời mạnh khỏe.",
        "Xin che chở cho cháu hay ăn, chóng lớn, thông minh, hiếu thuận."),
    prayer("Động thổ, khởi công", "Gà, xôi, hoa quả, rượu, gạo muối, vàng mã.", DEITIES,
        "Con xin khởi công xây dựng tại mảnh đất này.", "Kính xin chư vị cho phép được động thổ.",
        "Xin cho công trình thuận lợi, thợ thầy bình an, hoàn thành đúng hẹn."),
    prayer("Nhập trạch về nhà mới", "Mâm ngũ quả, hoa, mâm cơm; bếp lửa, gạo, nước mang vào đầu tiên.", DEITIES,
        "Gia đình con dọn về nhà mới.", "Xin được phép an cư, lập bát hương thờ phụng.",
        "Xin cho nhà cửa yên ổn, người người hòa thuận, tài lộc dồi dào."),
    prayer("Khai trương", "Gà, xôi, hoa quả, rượu, trà, vàng mã.", DEITIES,
        "Con làm lễ khai trương, mở hàng.", "Kính xin chư vị chứng giám ngày đầu mở cửa.",
        "Xin cho buôn bán hanh thông, khách đến đông vui, làm ăn phát đạt, trong ngoài thuận hòa."),
    prayer("Cúng xe mới", "Hoa, quả, xôi, gà, gạo muối, nước.", DEITIES,
        "Con vừa rước xe mới (biển số) về.", "Xin làm lễ trình diện.",
        "Xin cho đi đến nơi về đến chốn, thượng lộ bình an."),
)
