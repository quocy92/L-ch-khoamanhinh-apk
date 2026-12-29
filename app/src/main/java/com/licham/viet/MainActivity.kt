@Composable
fun DayCard(d: LocalDate) {
    val context = LocalContext.current
    val summary = remember(d) { LunarCalendar.daySummary(d) }
    val ratingColor = Color(summary.ratingColor)
    var showMeaning by remember(d) { mutableStateOf(false) }
    var showAllHours by remember(d) { mutableStateOf(false) }
    var showDirectionDetail by remember(d) { mutableStateOf(false) }
    var showRatingInfo by remember { mutableStateOf(false) }

    val labelColor = Color(0xFF6E756E)
    val valueColor = Color(0xFF1A1E1A)
    val greenAccent = Color(0xFF1B6B38)
    val highlightOrange = Color(0xFFB86B11)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF7F8F5))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header: Tóm tắt ngày (i)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Tóm tắt ngày",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = valueColor
                )
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showRatingInfo = !showRatingInfo },
                    contentAlignment = Alignment.Center
                ) {
                    Text("ⓘ", color = greenAccent, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (showRatingInfo) {
                Text(
                    text = "Đánh giá tổng hợp dựa trên Hoàng đạo/Hắc đạo, Nhị thập bát tú, Thập nhị kiến trừ và các ngày kỵ dân gian.",
                    color = labelColor,
                    fontSize = 12.sp
                )
            }

            // Vòng tròn đánh giá + ĐÁNH GIÁ NGÀY
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(modifier = Modifier.size(46.dp), contentAlignment = Alignment.Center) {
                    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 5.dp.toPx()
                        val segments = 8
                        val gap = 10f
                        val sweep = (360f - segments * gap) / segments
                        val activeCount = (summary.ratingPercent * segments).toInt().coerceIn(1, segments)
                        for (i in 0 until segments) {
                            drawArc(
                                color = if (i < activeCount) ratingColor else Color(0xFFE0E3DC),
                                startAngle = -90f + i * (sweep + gap),
                                sweepAngle = sweep,
                                useCenter = false,
                                style = androidx.compose.ui.graphics.drawscope.Stroke(
                                    width = stroke,
                                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                                )
                            )
                        }
                    }
                }
                Column {
                    Text(
                        text = "ĐÁNH GIÁ NGÀY",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = labelColor,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = summary.ratingTitle,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = valueColor
                    )
                }
            }

            // Mô tả ngắn & lời khuyên
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(summary.subtitle, fontSize = 14.sp, color = valueColor)
                Text(summary.adviceNote, fontSize = 14.sp, color = labelColor)
            }

            HorizontalDivider(color = Color(0xFFE5E7E1))

            // Bảng thông tin 2 cột
            val labelWidth = 96.dp

            // 1. Nên làm
            Row(Modifier.fillMaxWidth()) {
                Text("Nên làm", Modifier.width(labelWidth), color = labelColor, fontSize = 14.sp)
                Text(summary.shouldDo, Modifier.weight(1f), color = valueColor, fontSize = 14.sp)
            }

            // 2. Việc kỵ
            Row(Modifier.fillMaxWidth()) {
                Text("Việc kỵ", Modifier.width(labelWidth), color = labelColor, fontSize = 14.sp)
                Column(Modifier.weight(1f)) {
                    Text(
                        text = androidx.compose.ui.text.buildAnnotatedString {
                            pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold, color = valueColor))
                            append(summary.avoidMain)
                            pop()
                            append(" ")
                            pushStyle(androidx.compose.ui.text.SpanStyle(color = labelColor))
                            append(summary.avoidNote)
                            pop()
                        },
                        fontSize = 14.sp
                    )
                }
            }

            // 3. Ngày kỵ + Xem ý nghĩa
            Row(Modifier.fillMaxWidth()) {
                Text("Ngày kỵ", Modifier.width(labelWidth), color = labelColor, fontSize = 14.sp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (summary.badDays.isEmpty()) {
                        Text("Không phạm ngày kỵ lớn", color = valueColor, fontSize = 14.sp)
                    } else {
                        Text(
                            text = summary.badDays.joinToString(", ") { it.first },
                            fontWeight = FontWeight.Bold,
                            color = valueColor,
                            fontSize = 14.sp
                        )
                        Row(
                            modifier = Modifier.clickable { showMeaning = !showMeaning },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (showMeaning) "Ẩn ý nghĩa ⌃" else "Xem ý nghĩa ⌄",
                                color = greenAccent,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                        }
                        if (showMeaning) {
                            summary.badDays.forEach { (name, desc) ->
                                Text("• $name: $desc", color = labelColor, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = Color(0xFFE5E7E1))

            // 4. Giờ tốt
            Column(Modifier.fillMaxWidth().clickable { showAllHours = !showAllHours }) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Giờ tốt", Modifier.width(labelWidth), color = labelColor, fontSize = 14.sp)
                    Text(
                        text = androidx.compose.ui.text.buildAnnotatedString {
                            val firstParts = summary.goodHoursHighlight.first.split(" ")
                            pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold, color = highlightOrange))
                            append(firstParts.first())
                            pop()
                            if (firstParts.size > 1) {
                                pushStyle(androidx.compose.ui.text.SpanStyle(color = labelColor))
                                append(" " + firstParts.drop(1).joinToString(" "))
                                pop()
                            }
                            append(" · ")
                            val secondParts = summary.goodHoursHighlight.second.split(" ")
                            pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold, color = valueColor))
                            append(secondParts.first())
                            pop()
                            if (secondParts.size > 1) {
                                pushStyle(androidx.compose.ui.text.SpanStyle(color = labelColor))
                                append(" " + secondParts.drop(1).joinToString(" "))
                                pop()
                            }
                        },
                        modifier = Modifier.weight(1f),
                        fontSize = 14.sp
                    )
                    Text(if (showAllHours) "⌄" else "›", color = labelColor, fontSize = 18.sp)
                }
                if (showAllHours) {
                    Spacer(Modifier.height(6.dp))
                    Row {
                        Spacer(Modifier.width(labelWidth))
                        Text("Tất cả: ${summary.allGoodHours}", color = labelColor, fontSize = 13.sp)
                    }
                }
            }

            // 5. Hướng tốt
            Column(Modifier.fillMaxWidth().clickable { showDirectionDetail = !showDirectionDetail }) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Hướng tốt", Modifier.width(labelWidth), color = labelColor, fontSize = 14.sp)
                    Text(
                        text = androidx.compose.ui.text.buildAnnotatedString {
                            pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold, color = valueColor))
                            append(summary.goodDirections.first)
                            pop()
                            pushStyle(androidx.compose.ui.text.SpanStyle(color = labelColor))
                            append(" (Hỷ Thần) · ")
                            pop()
                            pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold, color = valueColor))
                            append(summary.goodDirections.second)
                            pop()
                            pushStyle(androidx.compose.ui.text.SpanStyle(color = labelColor))
                            append(" (Tài Thần)")
                            pop()
                        },
                        modifier = Modifier.weight(1f),
                        fontSize = 14.sp
                    )
                    Text(if (showDirectionDetail) "⌄" else "›", color = labelColor, fontSize = 18.sp)
                }
                if (showDirectionDetail) {
                    Spacer(Modifier.height(6.dp))
                    Row {
                        Spacer(Modifier.width(labelWidth))
                        Text("Xuất hành hướng Hỷ Thần đón may mắn, Tài Thần đón tài lộc.", color = labelColor, fontSize = 13.sp)
                    }
                }
            }

            // 6. Tuổi xung
            Row(Modifier.fillMaxWidth()) {
                Text("Tuổi xung", Modifier.width(labelWidth), color = labelColor, fontSize = 14.sp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Ngày: ${summary.conflictDayAges}", color = valueColor, fontSize = 14.sp)
                    Text("Tháng: ${summary.conflictMonthAges}", color = valueColor, fontSize = 14.sp)
                }
            }

            // Sự kiện / Ngày lễ nếu có
            val dayEvents = Store(context).events.filter { it.on(d) }
            val holidayName = LunarCalendar.holiday(d)
            if (dayEvents.isNotEmpty() || holidayName != null) {
                HorizontalDivider(color = Color(0xFFE5E7E1))
                holidayName?.let {
                    Text("Ngày lễ: $it", color = greenAccent, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }
                dayEvents.forEach {
                    Text("Sự kiện: ${it.name}", color = greenAccent, fontSize = 14.sp)
                }
            }
        }
    }
}
