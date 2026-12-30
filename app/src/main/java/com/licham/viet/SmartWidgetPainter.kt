package com.licham.viet

import android.content.Context
import android.graphics.*
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.cos
import kotlin.math.sin

object SmartWidgetPainter {
    private const val GOLD = 0xFFFFD54F.toInt()
    private const val GOLD_DEEP = 0xFFD48806.toInt()
    private const val GOLD_LIGHT = 0xFFFFF59D.toInt()
    private const val CREAM = 0xFFFFF8E7.toInt()

    private fun paint(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

    private fun Canvas.drawTextAlign(
        text: String, x: Float, y: Float, size: Float, color: Int,
        align: Paint.Align = Paint.Align.LEFT, bold: Boolean = false,
        italic: Boolean = false, shadow: Boolean = false
    ) {
        val style = when {
            bold && italic -> Typeface.BOLD_ITALIC
            bold -> Typeface.BOLD
            italic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        val p = paint(color).apply {
            textSize = size
            textAlign = align
            typeface = Typeface.create("sans-serif", style)
        }
        if (shadow) p.setShadowLayer(size * 0.10f, 0f, size * 0.04f, 0x99000000.toInt())
        drawText(text, x, y, p)
    }

    /** Đường phân tách vàng mảnh có họa tiết hoa văn mây cuốn ở giữa */
    private fun drawOrnamentDivider(c: Canvas, left: Float, right: Float, y: Float) {
        val cx = (left + right) / 2f
        val lineP = paint(0x66FFD54F).apply { strokeWidth = 2f }
        c.drawLine(left, y, cx - 54f, y, lineP)
        c.drawLine(cx + 54f, y, right, y, lineP)

        val swirl = paint(GOLD).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.4f
            strokeCap = Paint.Cap.ROUND
        }
        c.drawCircle(cx, y, 5f, paint(GOLD))
        c.drawArc(RectF(cx - 26f, y - 10f, cx - 6f, y + 10f), 180f, 240f, false, swirl)
        c.drawArc(RectF(cx + 6f, y - 10f, cx + 26f, y + 10f), 120f, 240f, false, swirl)
        c.drawCircle(cx - 38f, y, 3f, paint(GOLD))
        c.drawCircle(cx + 38f, y, 3f, paint(GOLD))
    }

    /** Vẽ mây xốp 3D nhiều tầng bóng đổ chân thực */
    private fun drawWeatherIcon(c: Canvas, cx: Float, cy: Float, size: Float, code: Int) {
        fun drawSun(sx: Float, sy: Float, sr: Float) {
            c.drawCircle(sx, sy, sr * 1.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(sx, sy, sr * 1.5f, 0x88FFD54F.toInt(), 0x00FFD54F, Shader.TileMode.CLAMP)
            })
            c.drawCircle(sx, sy, sr, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(sx, sy - sr, sx, sy + sr, 0xFFFFF176.toInt(), 0xFFFF8F00.toInt(), Shader.TileMode.CLAMP)
            })
        }

        fun drawFluffyCloud(bx: Float, by: Float, cw: Float) {
            val ch = cw * 0.58f
            // Lớp mây tối phía sau tạo chiều sâu
            val backP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(bx, by - ch * 0.6f, bx, by + ch * 0.3f, 0xFFE2E8F0.toInt(), 0xFF94A3B8.toInt(), Shader.TileMode.CLAMP)
            }
            c.drawCircle(bx - cw * 0.14f, by - ch * 0.08f, ch * 0.38f, backP)
            c.drawCircle(bx + cw * 0.16f, by - ch * 0.12f, ch * 0.42f, backP)

            // Lớp mây trắng xốp phía trước
            val frontP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(bx, by - ch * 0.4f, bx, by + ch * 0.5f, 0xFFFFFFFF.toInt(), 0xFFCBD5E1.toInt(), Shader.TileMode.CLAMP)
            }
            c.drawCircle(bx - cw * 0.25f, by + ch * 0.10f, ch * 0.34f, frontP)
            c.drawCircle(bx + cw * 0.02f, by - ch * 0.04f, ch * 0.44f, frontP)
            c.drawCircle(bx + cw * 0.28f, by + ch * 0.12f, ch * 0.31f, frontP)
            c.drawRoundRect(
                RectF(bx - cw * 0.46f, by, bx + cw * 0.46f, by + ch * 0.44f),
                ch * 0.22f, ch * 0.22f, frontP
            )
        }

        when {
            code == 0 -> drawSun(cx, cy, size * 0.34f)
            code in 1..2 -> {
                drawSun(cx - size * 0.18f, cy - size * 0.15f, size * 0.23f)
                drawFluffyCloud(cx + size * 0.08f, cy + size * 0.08f, size * 0.80f)
            }
            code in 51..86 || code in 95..99 -> {
                drawFluffyCloud(cx, cy - size * 0.08f, size * 0.84f)
                val dropP = paint(if (code >= 95) GOLD else 0xFF7DD3FC.toInt()).apply {
                    strokeWidth = size * 0.055f
                    strokeCap = Paint.Cap.ROUND
                }
                for (i in -1..1) {
                    val rx = cx + i * size * 0.19f
                    val ry = cy + size * 0.24f
                    c.drawLine(rx, ry, rx - size * 0.06f, ry + size * 0.18f, dropP)
                }
            }
            else -> drawFluffyCloud(cx, cy + size * 0.04f, size * 0.88f)
        }
    }

    /** Vẽ hoa đào 5 cánh chuyển sắc hồng phấn + nhụy vàng/đỏ */
    private fun drawPeachFlower(c: Canvas, cx: Float, cy: Float, r: Float, isYellowApricot: Boolean = false) {
        val c1 = if (isYellowApricot) 0xFFFFF59D.toInt() else 0xFFFCE7F3.toInt()
        val c2 = if (isYellowApricot) 0xFFF59E0B.toInt() else 0xFFF472B6.toInt()
        for (i in 0 until 5) {
            val a = Math.toRadians((i * 72 - 90).toDouble())
            val px = cx + (cos(a) * r * 0.82).toFloat()
            val py = cy + (sin(a) * r * 0.82).toFloat()
            c.drawCircle(px, py, r * 0.56f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(cx, cy, r * 1.4f, c2, c1, Shader.TileMode.CLAMP)
            })
        }
        c.drawCircle(cx, cy, r * 0.26f, paint(if (isYellowApricot) 0xFFB91C1C.toInt() else 0xFF9D174D.toInt()))
        c.drawCircle(cx, cy, r * 0.12f, paint(GOLD))
    }

    /** Cành đào góc phải trên vươn mềm mại */
    private fun drawTopRightBranch(c: Canvas, w: Float) {
        val branch = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xDD3E1F1D.toInt()
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = 6f
        }
        val path = Path().apply {
            moveTo(w + 10f, 18f)
            quadTo(w * 0.85f, 82f, w * 0.68f, 56f)
        }
        c.drawPath(path, branch)
        c.drawLine(w * 0.86f, 64f, w * 0.78f, 108f, branch.apply { strokeWidth = 4f })
        listOf(
            Triple(0.71f, 54f, 16f),
            Triple(0.78f, 70f, 22f),
            Triple(0.84f, 44f, 18f),
            Triple(0.91f, 62f, 23f),
            Triple(0.79f, 106f, 15f),
            Triple(0.96f, 38f, 17f)
        ).forEach { (fx, fy, fr) -> drawPeachFlower(c, w * fx, fy, fr) }
    }

    /** Đèn lồng đỏ phát sáng + tua rua vàng */
    private fun drawLantern(c: Canvas, cx: Float, topY: Float, r: Float) {
        c.drawCircle(cx, topY + r * 0.8f, r * 2.4f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(cx, topY + r * 0.8f, r * 2.4f, 0x55FFAB40, 0x00FFAB40, Shader.TileMode.CLAMP)
        })
        c.drawLine(cx, 0f, cx, topY, paint(GOLD).apply { strokeWidth = r * 0.08f })
        val rect = RectF(cx - r, topY, cx + r, topY + r * 1.55f)
        c.drawOval(rect, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(cx, rect.centerY(), r * 1.2f, 0xFFFF7043.toInt(), 0xFF8E0000.toInt(), Shader.TileMode.CLAMP)
        })
        val rib = paint(0x77FFD54F).apply { style = Paint.Style.STROKE; strokeWidth = 1.8f }
        c.drawOval(RectF(cx - r * 0.52f, topY, cx + r * 0.52f, rect.bottom), rib)
        c.drawRoundRect(RectF(cx - r * 0.52f, topY - r * 0.1f, cx + r * 0.52f, topY + r * 0.12f), 4f, 4f, paint(GOLD))
        c.drawRoundRect(RectF(cx - r * 0.52f, rect.bottom - r * 0.12f, cx + r * 0.52f, rect.bottom + r * 0.1f), 4f, 4f, paint(GOLD))
        val tassel = paint(GOLD).apply { strokeWidth = r * 0.05f }
        for (i in -2..2) {
            c.drawLine(cx + i * r * 0.12f, rect.bottom + r * 0.1f, cx + i * r * 0.15f, rect.bottom + r * 0.85f, tassel)
        }
    }

    /** Pháo hoa tia vàng kim */
    private fun drawFirework(c: Canvas, cx: Float, cy: Float, maxR: Float) {
        val p = paint(0x66FFD54F).apply { strokeCap = Paint.Cap.ROUND; strokeWidth = 3f }
        for (i in 0 until 18) {
            val a = Math.toRadians(i * 20.0)
            val r1 = maxR * 0.22f
            val r2 = if (i % 2 == 0) maxR else maxR * 0.72f
            c.drawLine(cx + (cos(a) * r1).toFloat(), cy + (sin(a) * r1).toFloat(),
                cx + (cos(a) * r2).toFloat(), cy + (sin(a) * r2).toFloat(), p)
        }
    }

    /** Banner trung tâm 2027 chữ vàng khối 3D + Đồng hồ đỏ ở số 0 + Cuộn thư Chúc Mừng Năm Mới */
    private fun drawHero2027(c: Canvas, w: Float, top: Float, year: Int) {
        val cx = w / 2f
        val numY = top + 205f
        val textSize = 235f

        drawFirework(c, 125f, top + 125f, 82f)
        drawFirework(c, w - 120f, top + 85f, 65f)

        // Đèn lồng nhỏ treo bên phải số 7
        c.drawLine(w - 135f, top + 170f, w - 135f, top + 215f, paint(GOLD).apply { strokeWidth = 3f })
        val lr = 22f
        val lRect = RectF(w - 135f - lr, top + 215f, w - 135f + lr, top + 250f)
        c.drawOval(lRect, paint(0xFFD32F2F.toInt()))
        c.drawOval(lRect, paint(GOLD).apply { style = Paint.Style.STROKE; strokeWidth = 2f })

        val digits = year.toString()
        val positions = listOf(cx - 255f, cx - 85f, cx + 85f, cx + 255f)

        digits.forEachIndexed { idx, ch ->
            val dx = positions[idx]
            if (ch == '0') {
                // Mặt đồng hồ đỏ viền vàng chạm khắc ở vị trí số 0
                val clockR = 86f
                val clockCy = numY - 82f
                c.drawCircle(dx, clockCy, clockR + 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(dx, clockCy - clockR, dx, clockCy + clockR, GOLD_LIGHT, GOLD_DEEP, Shader.TileMode.CLAMP)
                })
                c.drawCircle(dx, clockCy, clockR - 4f, paint(0xFFB71C1C.toInt()))
                c.drawCircle(dx, clockCy, clockR - 14f, paint(0x66FFD54F).apply { style = Paint.Style.STROKE; strokeWidth = 2f })
                for (t in 0 until 12) {
                    val a = Math.toRadians(t * 30.0)
                    c.drawCircle(dx + (cos(a) * (clockR - 22f)).toFloat(), clockCy + (sin(a) * (clockR - 22f)).toFloat(), 3f, paint(GOLD))
                }
                val hand = paint(GOLD_LIGHT).apply { strokeWidth = 7f; strokeCap = Paint.Cap.ROUND }
                c.drawLine(dx, clockCy, dx - 36f, clockCy - 26f, hand)
                c.drawLine(dx, clockCy, dx + 44f, clockCy - 22f, hand)
                c.drawCircle(dx, clockCy, 8f, paint(GOLD))
            } else {
                // Bóng 3D sẫm phía dưới chữ số vàng
                val shadowP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.textSize = textSize
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create("sans-serif", Typeface.BOLD)
                    color = 0x994A0404.toInt()
                }
                c.drawText(ch.toString(), dx, numY + 8f, shadowP)

                // Thân chữ số đúc vàng kim chuyển sắc
                val goldFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.textSize = textSize
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create("sans-serif", Typeface.BOLD)
                    shader = LinearGradient(dx, numY - textSize, dx, numY, GOLD_LIGHT, GOLD_DEEP, Shader.TileMode.CLAMP)
                }
                val goldRim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.textSize = textSize
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create("sans-serif", Typeface.BOLD)
                    style = Paint.Style.STROKE
                    strokeWidth = 5f
                    color = 0xFFFFFDE7.toInt()
                }
                c.drawText(ch.toString(), dx, numY, goldFill)
                c.drawText(ch.toString(), dx, numY, goldRim)
            }
        }

        // Hoa mai & hoa đào trang trí quanh số 2027 giống ảnh mẫu
        drawPeachFlower(c, cx - 155f, numY - 12f, 20f, isYellowApricot = false)
        drawPeachFlower(c, cx - 12f, numY - 8f, 22f, isYellowApricot = true)
        drawPeachFlower(c, cx + 145f, top + 36f, 14f, isYellowApricot = true)
        drawPeachFlower(c, w - 125f, top + 65f, 20f, isYellowApricot = false)
        drawPeachFlower(c, w - 115f, top + 125f, 25f, isYellowApricot = false)
        drawPeachFlower(c, 165f, top + 285f, 22f, isYellowApricot = true)

        // Dải băng rôn cuộn thư đỏ hai đầu trục vàng "Chúc Mừng Năm Mới"
        val scrollW = 470f
        val scrollH = 66f
        val sLeft = cx - scrollW / 2f
        val sTop = top + 252f
        val sRect = RectF(sLeft, sTop, sLeft + scrollW, sTop + scrollH)
        c.drawRoundRect(sRect, 14f, 14f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(sLeft, sTop, sLeft + scrollW, sTop, 0xFFB71C1C.toInt(), 0xFFE53935.toInt(), Shader.TileMode.CLAMP)
        })
        c.drawRoundRect(sRect, 14f, 14f, paint(GOLD).apply { style = Paint.Style.STROKE; strokeWidth = 2.5f })

        // Hai trục cuộn vàng hai đầu băng rôn
        val rodP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, sTop - 8f, 0f, sTop + scrollH + 8f, GOLD_LIGHT, GOLD_DEEP, Shader.TileMode.CLAMP)
        }
        c.drawRoundRect(RectF(sLeft - 14f, sTop - 7f, sLeft + 6f, sTop + scrollH + 7f), 8f, 8f, rodP)
        c.drawRoundRect(RectF(sLeft + scrollW - 6f, sTop - 7f, sLeft + scrollW + 14f, sTop + scrollH + 7f), 8f, 8f, rodP)

        c.drawTextAlign(
            "Chúc Mừng Năm Mới",
            cx, sTop + 44f, 34f, CREAM,
            Paint.Align.CENTER, bold = true, italic = true, shadow = true
        )
    }

    fun render(
        context: Context,
        now: LocalDateTime,
        weather: WeatherInfo,
        events: List<WidgetEventItem>,
        tier: Int
    ): Bitmap {
        val w = 960
        val h = when (tier) {
            1 -> 420
            2 -> 640
            3 -> 1140
            else -> 1440
        }
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        // 1. Nền đỏ nhung chuyển sắc + Quầng sáng vàng ấm góc phải trên giống ảnh mẫu
        c.drawPaint(Paint().apply {
            shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), 0xFF9C2C22.toInt(), 0xFF6B1813.toInt(), Shader.TileMode.CLAMP)
        })
        c.drawCircle(w * 0.84f, 110f, 320f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(w * 0.84f, 110f, 320f, 0x66FFD54F, 0x00FFD54F, Shader.TileMode.CLAMP)
        })

        drawTopRightBranch(c, w.toFloat())
        drawLantern(c, w - 76f, 52f, 22f)

        val spark = paint(0x44FFD54F)
        for (i in 0 until 26) {
            c.drawCircle(((i * 317 + 45) % w).toFloat(), ((i * 593 + 60) % h).toFloat(), (i % 3 + 2).toFloat(), spark)
        }

        val d = now.toLocalDate()
        val l = LunarCalendar.toLunar(d)
        val timeStr = now.format(DateTimeFormatter.ofPattern("HH:mm"))
        val pad = 46f

        // --- TẦNG 1 (4x2): Địa điểm, Giờ, Ngày Dương/Âm & Thời tiết ---
        c.drawTextAlign("📍 ${weather.city}", pad, 76f, 27f, CREAM, bold = true)
        c.drawTextAlign(timeStr, pad, 198f, 124f, CREAM, bold = true, shadow = true)
        c.drawTextAlign("T${d.dayOfWeek.value + 1}, ${d.dayOfMonth} tháng ${d.monthValue}".replace("T8", "CN"),
            pad, 254f, 32f, CREAM, bold = true)

        val lunarTag = "${l.day}/${l.month} ÂL"
        val tagRect = RectF(pad, 274f, pad + 188f, 322f)
        c.drawRoundRect(tagRect, 24f, 24f, paint(0x33FFD54F))
        c.drawRoundRect(tagRect, 24f, 24f, paint(GOLD).apply { style = Paint.Style.STROKE; strokeWidth = 2.2f })
        c.drawTextAlign(lunarTag, tagRect.centerX(), 307f, 26f, GOLD_LIGHT, Paint.Align.CENTER, bold = true)

        // Cụm thời tiết bên phải
        val textRightX = w - pad - 155f
        c.drawTextAlign("${weather.temp}°C", textRightX, 225f, 62f, Color.WHITE, Paint.Align.RIGHT, bold = true, shadow = true)
        drawWeatherIcon(c, w - pad - 96f, 204f, 86f, weather.weatherCode)
        c.drawTextAlign(weather.desc, textRightX, 268f, 30f, CREAM, Paint.Align.RIGHT, bold = true)
        c.drawTextAlign("Thấp ${weather.minTemp}° · Cao ${weather.maxTemp}°", w - pad - 42f, 312f, 25f, CREAM, Paint.Align.RIGHT)

        // --- TẦNG 2 (4x3): Dải lịch 7 ngày trong tuần ---
        if (tier >= 2) {
            drawOrnamentDivider(c, pad, w - pad, 362f)
            val weekTop = 392f
            val weekBottom = 562f
            val weekRect = RectF(pad, weekTop, w - pad, weekBottom)
            c.drawRoundRect(weekRect, 26f, 26f, paint(0x28FFFFFF))
            c.drawRoundRect(weekRect, 26f, 26f, paint(0x44FFFFFF).apply { style = Paint.Style.STROKE; strokeWidth = 2f })

            val startWeek = d.minusDays(d.dayOfWeek.value - 1L)
            val cellW = (weekRect.width() - 24f) / 7f
            repeat(7) { idx ->
                val cd = startWeek.plusDays(idx.toLong())
                val cl = LunarCalendar.toLunar(cd)
                val isToday = cd == d
                val cx = weekRect.left + 12f + cellW * (idx + 0.5f)
                if (isToday) {
                    val hiRect = RectF(cx - cellW * 0.44f, weekTop + 12f, cx + cellW * 0.44f, weekBottom - 12f)
                    c.drawRoundRect(hiRect, 18f, 18f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(cx, hiRect.top, cx, hiRect.bottom, 0xCCFFE082.toInt(), 0xAAE0A84B.toInt(), Shader.TileMode.CLAMP)
                    })
                }
                val dn = if (idx == 6) "CN" else "T${idx + 2}"
                val cTop = if (isToday) 0xFF4A1811.toInt() else CREAM
                val cMain = if (isToday) 0xFF3E100A.toInt() else Color.WHITE
                val cSub = if (isToday) 0xFF5D2118.toInt() else GOLD_LIGHT
                c.drawTextAlign(dn, cx, weekTop + 46f, 24f, cTop, Paint.Align.CENTER, bold = true)
                c.drawTextAlign("${cd.dayOfMonth}", cx, weekTop + 102f, 40f, cMain, Paint.Align.CENTER, bold = true)
                c.drawTextAlign(if (cl.day == 1) "1/${cl.month}" else "${cl.day}", cx, weekTop + 144f, 22f, cSub, Paint.Align.CENTER, bold = isToday)
            }
        }

        // --- TẦNG 3 (4x4): Banner 2027 & Bảng sự kiện 2 cột ---
        if (tier >= 3) {
            val tet = LunarCalendar.nextTet(d)
            drawHero2027(c, w.toFloat(), 580f, tet.year)

            val evTop = 928f
            val evBottom = 1135f
            val evRect = RectF(pad, evTop, w - pad, evBottom)
            c.drawRoundRect(evRect, 26f, 26f, paint(0x28000000))
            c.drawRoundRect(evRect, 26f, 26f, paint(0x44FFD54F).apply { style = Paint.Style.STROKE; strokeWidth = 2f })

            val divX = w * 0.65f
            c.drawLine(divX, evTop + 22f, divX, evBottom - 22f, paint(0x33FFD54F).apply { strokeWidth = 2f })

            if (events.isEmpty()) {
                c.drawTextAlign("Chưa có sự kiện nào", evRect.centerX(), evRect.centerY() + 10f, 28f, CREAM, Paint.Align.CENTER)
            } else {
                val rowH = (evRect.height() - 24f) / events.size
                events.forEachIndexed { i, ev ->
                    val ry = evTop + 52f + i * rowH
                    c.drawCircle(evRect.left + 26f, ry - 9f, 5f, paint(GOLD))
                    c.drawTextAlign(ev.name, evRect.left + 44f, ry, 28f, CREAM, bold = true)

                    c.drawCircle(divX + 20f, ry - 9f, 5f, paint(GOLD))
                    val rightLabel = when {
                        ev.daysLeft == 0L -> "hôm nay"
                        ev.daysLeft > 15L -> "còn ${ev.daysLeft} ngày"
                        else -> {
                            val dn = if (ev.date.dayOfWeek.value == 7) "CN" else "T${ev.date.dayOfWeek.value + 1}"
                            "$dn ${ev.date.dayOfMonth}/${ev.date.monthValue}"
                        }
                    }
                    c.drawTextAlign(rightLabel, divX + 36f, ry, 26f, CREAM, bold = true)
                }
            }
        }

        // --- TẦNG 4 (4x5): Dự báo thời tiết 4 ngày tới giống ảnh mẫu ---
        if (tier >= 4) {
            drawOrnamentDivider(c, pad, w - pad, 1168f)
            val fTop = 1200f
            val fBottom = 1404f
            val gap = 18f
            val cardW = (w - pad * 2 - gap * 3) / 4f

            weather.forecast.take(4).forEachIndexed { idx, f ->
                val leftX = pad + idx * (cardW + gap)
                val fRect = RectF(leftX, fTop, leftX + cardW, fBottom)
                c.drawRoundRect(fRect, 26f, 26f, paint(if (idx == 0) 0x38FFFFFF else 0x22FFFFFF))
                c.drawRoundRect(fRect, 26f, 26f, paint(0x44FFFFFF).apply { style = Paint.Style.STROKE; strokeWidth = 2f })

                val cx = fRect.centerX()
                c.drawTextAlign(f.dayLabel, cx, fTop + 44f, 26f, CREAM, Paint.Align.CENTER, bold = true)
                drawWeatherIcon(c, cx, fTop + 92f, 54f, f.weatherCode)
                c.drawTextAlign("${f.minTemp}°–${f.maxTemp}°", cx, fTop + 148f, 25f, CREAM, Paint.Align.CENTER, bold = true)
                c.drawTextAlign("☂ ${f.rainProb}%", cx, fTop + 182f, 22f, GOLD_LIGHT, Paint.Align.CENTER, bold = true)
            }
        }

        // Viền vàng kim mảnh bao quanh toàn khung widget giống ảnh mẫu
        c.drawRoundRect(RectF(3f, 3f, w - 3f, h - 3f), 44f, 44f, paint(0xAAFFD54F.toInt()).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
        })
        return bmp
    }
}
