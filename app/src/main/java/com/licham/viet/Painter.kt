private fun drawEvents(
        c: Canvas,
        events: List<Pair<Event, LocalDate>>,
        weather: LockForecast?,
        d: LocalDate,
        r: RectF,
        w: Float
    ) {
        val l = LunarCalendar.toLunar(d)
        val colSplit = r.left + r.width() * 0.26f
        val leftCenter = (r.left + colSplit) / 2f
        val leftW = colSplit - r.left

        // Vạch chia nhẹ giữa cột trái và cột phải
        c.drawLine(
            colSplit,
            r.top + r.height() * 0.14f,
            colSplit,
            r.bottom - r.height() * 0.14f,
            paint(0x44FFFFFF).apply { strokeWidth = w * 0.0025f }
        )

        // Cột trái trên: Thời tiết
        if (weather != null) {
            weatherIcon(c, leftCenter - w * 0.044f, r.top + r.height() * 0.22f, w * 0.046f, weather.code)
            c.text(
                "${weather.temp}°",
                leftCenter + w * 0.028f,
                r.top + r.height() * 0.28f,
                w * 0.050f,
                Color.WHITE,
                leftW * 0.55f,
                bold = true,
                shadow = true
            )
            c.text(
                weather.desc,
                leftCenter,
                r.top + r.height() * 0.43f,
                w * 0.026f,
                Color.WHITE,
                leftW * 0.9f,
                bold = false,
                shadow = true
            )
        } else {
            c.text("—°", leftCenter, r.top + r.height() * 0.31f, w * 0.042f, Color.WHITE, shadow = true)
        }

        // Cột trái dưới: Ngày Âm lịch
        val dayStr = "${l.day}"
        val dayPaint = paint(Color.WHITE).apply {
            textSize = w * 0.074f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setShadowLayer(w * 0.01f, 0f, w * 0.003f, 0x99000000.toInt())
        }
        val dayX = leftCenter - w * 0.014f
        val dayY = r.top + r.height() * 0.75f
        c.drawText(dayStr, dayX, dayY, dayPaint)

        val alX = dayX + dayPaint.measureText(dayStr) / 2f + w * 0.015f
        c.text("ÂL", alX, dayY - w * 0.034f, w * 0.022f, GOLD, bold = true, shadow = true)
        c.text(
            "Tháng ${l.month}",
            leftCenter,
            r.top + r.height() * 0.88f,
            w * 0.027f,
            Color.WHITE,
            leftW * 0.9f,
            bold = false,
            shadow = true
        )

        // Cột phải: Tối đa 3 sự kiện gần nhất + ngày dưới tên sự kiện
        val listLeft = colSplit + w * 0.028f
        val listRight = r.right - w * 0.032f
        val rightColW = w * 0.16f
        val nameMaxW = (listRight - listLeft - rightColW - w * 0.025f).coerceAtLeast(w * 0.2f)

        val shown = events.take(3)
        if (shown.isEmpty()) {
            c.text("Chưa có sự kiện", (listLeft + listRight) / 2f, r.centerY(), w * 0.036f, Color.WHITE, shadow = true)
            return
        }

        val rowStep = r.height() / (shown.size + 0.25f)
        val firstTitleY = r.top + rowStep * 0.56f
        val textPaint = paint(Color.WHITE).apply {
            textSize = w * 0.036f
            textAlign = Paint.Align.LEFT
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setShadowLayer(w * 0.008f, 0f, w * 0.002f, 0x99000000.toInt())
        }
        val datePaint = paint(0xFFE5E7EB.toInt()).apply {
            textSize = w * 0.025f
            textAlign = Paint.Align.LEFT
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            setShadowLayer(w * 0.007f, 0f, w * 0.002f, 0x99000000.toInt())
        }
        val rightPaint = paint(GOLD).apply {
            textSize = w * 0.031f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setShadowLayer(w * 0.008f, 0f, w * 0.002f, 0x99000000.toInt())
        }

        shown.forEachIndexed { i, (e, date) ->
            val titleY = firstTitleY + rowStep * i
            val dateY = titleY + w * 0.030f
            val days = date.toEpochDay() - d.toEpochDay()
            val rightLabel = if (days == 0L) "Hôm nay" else "${days}d"
            val dateText = formatEventDate(e, date)

            c.drawCircle(listLeft, titleY - w * 0.011f, w * 0.0055f, paint(GOLD))

            var title = e.name
            while (title.length > 1 && textPaint.measureText(title) > nameMaxW) {
                title = title.dropLast(2) + "…"
            }
            c.drawText(title, listLeft + w * 0.022f, titleY, textPaint)
            c.drawText(dateText, listLeft + w * 0.022f, dateY, datePaint)
            c.drawText(rightLabel, listRight, titleY + w * 0.008f, rightPaint)
        }
    }
