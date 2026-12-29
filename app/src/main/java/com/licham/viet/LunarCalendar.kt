    data class DaySummary(
        val ratingTitle: String,
        val ratingPercent: Float,
        val ratingColor: Long,
        val subtitle: String,
        val adviceNote: String,
        val shouldDo: String,
        val avoidMain: String,
        val avoidNote: String,
        val badDays: List<Pair<String, String>>, // Tên ngày kỵ -> Ý nghĩa
        val goodHoursHighlight: Pair<String, String>, // (Giờ hiện tại / đầu tiên, Giờ kế tiếp)
        val allGoodHours: String,
        val goodDirections: Pair<String, String>, // (Hỷ Thần, Tài Thần)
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

        // Kiểm tra các ngày kỵ dân gian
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

        // Giờ tốt hiện tại & kế tiếp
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

        // Hướng tốt
        val joy = listOf("Đông Bắc", "Tây Bắc", "Tây Nam", "Chính Nam", "Đông Nam")[can % 5]
        val wealth = listOf("Đông Nam", "Đông Nam", "Chính Đông", "Chính Đông", "Chính Bắc", "Chính Nam", "Tây Nam", "Tây Nam",
            "Chính Tây", "Tây Bắc")[can]

        // Tuổi xung ngày & tháng
        val xungChi = (chi + 6) % 12
        val xungDay = "${CAN[(can + 4) % 10]} ${CHI[xungChi]}, ${CAN[(can + 6) % 10]} ${CHI[xungChi]}"

        val mCan = (l.year * 12 + l.month + 3) % 10
        val mChi = (l.month + 1) % 12
        val xungMChi = (mChi + 6) % 12
        val xungMonth = "${CAN[(mCan + 6) % 10]} ${CHI[mChi]}, ${CAN[(mCan + 2) % 10]} ${CHI[mChi]}, " +
            "${CAN[(mCan + 4) % 10]} ${CHI[xungMChi]}, ${CAN[(mCan + 8) % 10]} ${CHI[xungMChi]}"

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
