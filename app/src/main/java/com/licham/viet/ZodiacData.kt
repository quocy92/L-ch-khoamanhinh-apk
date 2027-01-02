package com.licham.viet

/** Chi tiết 12 cung, cùng thứ tự với ZODIACS (bắt đầu từ Ma Kết). Mỗi mục: tổng quan, tình yêu,
 *  công việc, tiền bạc, sức khỏe, màu và số, cung cần dung hòa, lời khuyên. */
val ZODIAC_LABELS = listOf("Tổng quan", "Tình yêu", "Công việc", "Tiền bạc", "Sức khỏe",
    "Màu và số may mắn", "Cung cần dung hòa", "Lời khuyên")

val ZODIAC_DETAIL: List<List<String>> = """
Ma Kết đi chậm mà chắc, đặt mục tiêu dài hạn và âm thầm theo đến cùng.|Dè dặt lúc đầu, đã yêu thì chung thủy và thể hiện bằng việc làm.|Hợp quản lý, tài chính, xây dựng, hành chính.|Biết tiết kiệm, ưa đầu tư an toàn.|Chú ý xương khớp, đầu gối và căng thẳng kéo dài.|Nâu, xám đậm; số 4, 8.|Bạch Dương, Thiên Bình.|Cho phép mình nghỉ ngơi và nói ra cảm xúc.
Bảo Bình nghĩ khác số đông, quan tâm cộng đồng và tương lai.|Cần tri kỷ hơn lời đường mật, ghét bị kiểm soát.|Hợp công nghệ, nghiên cứu, truyền thông, hoạt động xã hội.|Chi theo hứng thú, nên đặt ngân sách cố định.|Chú ý tuần hoàn, cổ chân và giấc ngủ.|Xanh dương, bạc; số 4, 11.|Kim Ngưu, Bọ Cạp.|Lắng nghe người thân bằng trái tim, không chỉ lý lẽ.
Song Ngư giàu tưởng tượng, dễ đồng cảm và sống theo trực giác.|Lãng mạn, hy sinh nhiều, cần người cho cảm giác an toàn.|Hợp nghệ thuật, y tế, giáo dục, tư vấn.|Dễ mềm lòng cho vay, nên giữ quỹ riêng.|Chú ý bàn chân, miễn dịch và tâm trạng.|Xanh biển, tím nhạt; số 3, 7.|Song Tử, Nhân Mã.|Đặt ranh giới rõ và biến ý tưởng thành kế hoạch.
Bạch Dương hăng hái, dám làm trước, thích thử thách.|Theo đuổi nhiệt tình, cần người giữ được sự mới mẻ.|Hợp kinh doanh, thể thao, khởi nghiệp, bán hàng.|Kiếm nhanh tiêu nhanh, nên chờ một ngày trước khi mua lớn.|Chú ý đầu, mắt và chấn thương do vội.|Đỏ; số 1, 9.|Cự Giải, Ma Kết.|Làm xong việc cũ rồi hãy mở việc mới.
Kim Ngưu điềm tĩnh, trọng chất lượng và sự ổn định.|Chậm rãi, sâu đậm, thích được chăm sóc thiết thực.|Hợp tài chính, ẩm thực, làm đẹp, bất động sản.|Giỏi tích lũy, thích tài sản nhìn thấy được.|Chú ý cổ họng, vai gáy và cân nặng.|Xanh lá, hồng; số 2, 6.|Sư Tử, Bảo Bình.|Cởi mở hơn với thay đổi.
Song Tử nhanh nhạy, tò mò, nói chuyện có duyên.|Yêu bằng trò chuyện, sợ sự nhàm chán.|Hợp báo chí, marketing, ngoại ngữ, giảng dạy.|Nhiều nguồn thu nhỏ, cần theo dõi chi tiêu.|Chú ý phổi, vai tay và mệt thần kinh.|Vàng; số 5, 14.|Xử Nữ, Song Ngư.|Chọn một việc chính và theo đủ lâu.
Cự Giải sống tình cảm, che chở người thân, nhớ lâu.|Tận tụy, cần được trấn an, coi trọng gia đình.|Hợp chăm sóc, giáo dục, nhà hàng, địa ốc.|Dành dụm cho gia đình, khá cẩn thận.|Chú ý dạ dày và ăn uống theo cảm xúc.|Trắng, bạc; số 2, 7.|Bạch Dương, Thiên Bình.|Nói thẳng điều mình cần thay vì chờ người khác đoán.
Sư Tử ấm áp, tự tin, thích được ghi nhận.|Nồng nhiệt, rộng lượng, cần được trân trọng.|Hợp lãnh đạo, biểu diễn, tổ chức sự kiện.|Hào phóng, nên để dành trước khi tiêu.|Chú ý tim, lưng và làm việc quá sức.|Vàng cam; số 1, 5.|Kim Ngưu, Bọ Cạp.|Chia sẻ lời khen cho người cùng làm.
Xử Nữ tỉ mỉ, thực tế, thích mọi thứ đâu ra đó.|Quan tâm qua việc nhỏ, chọn người kỹ.|Hợp kế toán, y dược, biên tập, phân tích.|Chi tiêu có tính toán, hiếm khi liều.|Chú ý tiêu hóa và lo âu.|Be, xanh rêu; số 5, 6.|Song Tử, Nhân Mã.|Xong đủ tốt còn hơn hoàn hảo mà trễ.
Thiên Bình yêu công bằng, cái đẹp và sự hòa hợp.|Lãng mạn, coi trọng sự ngang hàng.|Hợp luật, thiết kế, ngoại giao, nhân sự.|Thích đồ đẹp, cần hạn mức rõ.|Chú ý thận, thắt lưng và da.|Hồng, xanh nhạt; số 6, 15.|Cự Giải, Ma Kết.|Quyết định theo điều mình thật sự muốn.
Bọ Cạp sâu sắc, kín đáo, ý chí mạnh.|Yêu hết mình, đòi hỏi chân thành tuyệt đối.|Hợp điều tra, y khoa, tâm lý, đầu tư.|Giỏi giữ kín và tính đường dài.|Chú ý bài tiết, nội tiết và dồn nén.|Đỏ sẫm, đen; số 8, 11.|Sư Tử, Bảo Bình.|Tin người thêm một chút và học buông.
Nhân Mã lạc quan, mê đi và học hỏi, nói thẳng.|Cần tự do, thích người cùng khám phá.|Hợp du lịch, giáo dục, xuất bản, ngoại thương.|Tin vào vận may, nên có quỹ dự phòng.|Chú ý gan, hông và đùi.|Tím, xanh đậm; số 3, 9.|Xử Nữ, Song Ngư.|Cân nhắc lời nói và giữ trọn cam kết.
""".trim().lines().map { it.split("|") }
