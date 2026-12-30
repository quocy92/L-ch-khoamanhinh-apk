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
    private const val CREAM = 0xFFFFF8E7.toInt()
    private const val RED_PILL = 0xFFD32F2F.toInt()

    private fun paint(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

    private fun Canvas.drawTextAlign(
        text: String, x: Float, y: Float, size: Float, color: Int,
        align: Paint.Align = Paint.Align.LEFT, bold: Boolean = false, shadow: Boolean = false
    ) {
        val p = paint(color).apply {
            textSize = size
            textAlign = align
            typeface = Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
        }
        if (shadow) p.setShadowLayer(size * 0.1f, 0f, size * 0.04f, 0x88000000.toInt())
        drawText(text, x, y, p)
    }

    /** Vẽ hoa đào 5 cánh hồng phấn + nhụy đỏ */
    private fun drawPeachFlower(c: Canvas, cx: Float, cy: Float, r: Float) {
        val petal = paint(0xF0F48FB1.toInt())
        for (i in 0 until 5) {
            val a = Math.toRadians((i * 72 - 90).toDouble())
            c.drawCircle(cx + (cos(a) * r * 0.85).toFloat(), cy + (sin(a) * r * 0.85).toFloat(), r * 0.56f, petal)
        }
        c.drawCircle(cx, cy, r * 0.30f, paint(0xFFAD1457.toInt()))
    }

    /** Vẽ cành đào góc phải trên giống video */
    private fun drawTopRightBranch(c: Canvas, w: Float, h: Float) {
        val branch = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xCC3E1F1D.toInt()
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = w * 0.008f
        }
        val path = Path().apply {
            moveTo(w * 1.02f, h * 0.02f)
            quadTo(w * 0.88f, h * 0.06f, w * 0.72f, h * 0.045f)
        }
        c.drawPath(path, branch)
        val flowers = listOf(
            Triple(0.75f, 0.045f, 0.016f),
            Triple(0.81f, 0.062f, 0.020f),
            Triple(0.87f, 0.040f, 0.018f),
            Triple(0.94f, 0.055f, 0.022f),
            Triple(0.90f, 0.085f, 0.015f)
        )
        flowers.forEach { (fx, fy, fr) -> drawPeachFlower(c, w * fx, h * fy, w * fr) }
    }

    /** Vẽ đèn lồng đỏ tua rua vàng */
    private fun drawLantern(c: Canvas, cx: Float, topY: Float, r: Float) {
        c.drawLine(cx, 0f, cx, topY, paint(GOLD).apply { strokeWidth = r * 0.08f })
        val rect = RectF(cx - r, topY, cx + r, topY + r * 1.5f)
        c.drawOval(rect, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(cx, rect.centerY(), r * 1.2f, 0xFFFF6E40.toInt(), 0xFF9A0007.toInt(), Shader.TileMode.CLAMP)
        })
        c.drawRoundRect(RectF(cx - r * 0.5f, topY - r * 0.1f, cx + r * 0.5f, topY + r * 0.12f), 4f, 4f, paint(GOLD))
        c.drawRoundRect(RectF(cx - r * 0.5f, rect.bottom - r * 0.12f, cx + r * 0.5f, rect.bottom + r * 0.1f), 4f, 4f, paint(GOLD))
        val tassel = paint(GOLD).apply { strokeWidth = r * 0.05f }
        for (i in -2..2) {
            c.drawLine(cx + i * r * 0.12f, rect.bottom + r * 0.1f, cx + i * r * 0.15f, rect.bottom + r * 0.8f, tassel)
        }
    }

    /** Vẽ số năm 2027 với chiếc đồng hồ đỏ lồng bên trong số 0 */
    private fun drawTet2027Logo(c: Canvas, left: Float, top: Float, width: Float, height: Float, year: Int, d: LocalDate) {
        val yStr = year.toString()
        val cy = top + height * 0.56f
        val textSize = height * 0.78f

        // Vẽ 4 chữ số năm với viền vàng kim nổi bật
        val strokeP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.textSize = textSize
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            style = Paint.Style.STROKE
            strokeWidth = textSize * 0.07f
            color = GOLD
        }
        val fillP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.textSize = textSize
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            color = 0xFFD32F2F.toInt()
        }

        val step = width * 0.23f
        val startX = left + width * 0.15f
        yStr.forEachIndexed { idx, ch ->
            val cx = startX + idx * step
            if (ch == '0') {
                // Vẽ mặt đồng hồ đỏ viền vàng thay cho số 0 giống video
                val clockR = textSize * 0.36f
                val clockCy = cy - textSize * 0.27f
                c.drawCircle(cx, clockCy, clockR, paint(GOLD))
                c.drawCircle(cx, clockCy, clockR * 0.86f, paint(0xFFB71C1C.toInt()))
                // Kim đồng hồ chỉ 10:10
                val handP = paint(GOLD).apply { strokeWidth = clockR * 0.12f; strokeCap = Paint.Cap.ROUND }
                c.drawLine(cx, clockCy, cx - clockR * 0.45f, clockCy - clockR * 0.35f, handP)
                c.drawLine(cx, clockCy, cx + clockR * 0.52f, clockCy - clockR * 0.28f, handP)
                c.drawCircle(cx, clockCy, clockR * 0.12f, paint(Color.WHITE))
            } else {
                c.drawText(ch.toString(), cx, cy, strokeP)
                c.drawText(ch.toString(), cx, cy, fillP)
            }
        }

        // Nhãn đỏ bo tròn "Chúc Mừng Năm Mới" phía dưới số 2027
        val pillW = width * 0.84f
        val pillH = height * 0.23f
        val pillLeft = left + (width - pillW) / 2f
        val pillTop = top + height * 0.68f
        c.drawRoundRect(RectF(pillLeft, pillTop, pillLeft + pillW, pillTop + pillH), pillH / 2f, pillH / 2f, paint(RED_PILL))
        c.drawRoundRect(RectF(pillLeft, pillTop, pillLeft + pillW, pillTop + pillH), pillH / 2f, pillH / 2f, paint(GOLD).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
        })
        c.drawTextAlign(
            "Chúc Mừng Năm Mới",
            left + width / 2f, pillTop + pillH * 0.72f,
            pillH * 0.56f, Color.WHITE, Paint.Align.CENTER, bold = true
        )
    }

    /** Vẽ toàn bộ Bitmap Widget theo đúng chiều cao đang kéo giãn (tier 1..4) */
    fun render(
        context: Context,
        now: LocalDateTime,
        weather: WeatherInfo,
        events: List<WidgetEventItem>,
        tier: Int // 1: 4x2 | 2: 4x3 | 3: 4x4 | 4: 4x5
    ): Bitmap {
        val w = 960
        val h = when (tier) {
            1 -> 400
            2 -> 560
            3 -> 780
            else -> 980
        }
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        // 1. Nền đỏ chuyển sắc ấm áp + khung viền kính mờ bao quanh
        c.drawPaint(Paint().apply {
            shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), 0xFF9E2B25.toInt(), 0xFF6E1915.toInt(), Shader.TileMode.CLAMP)
        })
        drawTopRightBranch(c, w.toFloat(), 400f)
        drawLantern(c, w * 0.91f, 36f, 24f)

        // Kim tuyến vàng lấp lánh nhẹ
        val spark = paint(0x44FFD54F)
        for (i in 0 until 24) {
            c.drawCircle(((i * 313 + 50) % w).toFloat(), ((i * 577 + 40) % h).toFloat(), (i % 3 + 2).toFloat(), spark)
        }

        val d = now.toLocalDate()
        val l = LunarCalendar.toLunar(d)
        val timeStr = now.format(DateTimeFormatter.ofPattern("HH:mm"))
        val pad = 42f

        // --- TẦNG 1 (LUÔN HIỂN THỊ): Giờ, Ngày Dương/Âm & Thời tiết ---
        c.drawTextAlign("📍 ${weather.city}", pad, 68f, 28f, CREAM)
        c.drawTextAlign(timeStr, pad, 185f, 118f, Color.WHITE, bold = true, shadow = true)
        c.drawTextAlign("${titleDay(d)}, ${d.dayOfMonth} tháng ${d.monthValue}", pad, 238f, 31f, CREAM, bold = true)

        // Nhãn viền vàng ngày Âm lịch
        val lunarTag = "${l.day}/${l.month} ÂL"
        val tagRect = RectF(pad, 258f, pad + 185f, 304f)
        c.drawRoundRect(tagRect, 23f, 23f, paint(0x33FFD54F))
        c.drawRoundRect(tagRect, 23f, 23f, paint(GOLD).apply { style = Paint.Style.STROKE; strokeWidth = 2.5f })
        c.drawTextAlign(lunarTag, tagRect.centerX(), 290f, 26f, GOLD, Paint.Align.CENTER, bold = true)

        // Cụm thời tiết bên phải
        val rightX = w - pad - 56f
        c.drawTextAlign("${weather.temp}°C ${weather.icon}", rightX, 152f, 64f, Color.WHITE, Paint.Align.RIGHT, bold = true, shadow = true)
        c.drawTextAlign(weather.desc, rightX, 196f, 30f, CREAM, Paint.Align.RIGHT, bold = true)
        c.drawTextAlign("Thấp ${weather.minTemp}° · Cao ${weather.maxTemp}°", rightX, 238f, 25f, CREAM, Paint.Align.RIGHT)
        c.drawTextAlign("💧 ${weather.rainProb}%", rightX, 276f, 25f, GOLD, Paint.Align.RIGHT, bold = true)

        // --- TẦNG 2 (tier >= 2 ~ 4x3): Dải lịch 7 ngày trong tuần ---
        if (tier >= 2) {
            val weekTop = 335f
            val weekBottom = 495f
            val weekRect = RectF(pad, weekTop, w - pad, weekBottom)
            c.drawRoundRect(weekRect, 28f, 28f, paint(0x28FFFFFF))
            c.drawRoundRect(weekRect, 28f, 28f, paint(0x44FFFFFF).apply { style = Paint.Style.STROKE; strokeWidth = 2f })

            val startWeek = d.minusDays(d.dayOfWeek.value - 1L)
            val cellW = (weekRect.width() - 24f) / 7f
            repeat(7) { idx ->
                val cd = startWeek.plusDays(idx.toLong())
                val cl = LunarCalendar.toLunar(cd)
                val isToday = cd == d
                val cx = weekRect.left + 12f + cellW * (idx + 0.5f)
                if (isToday) {
                    val hiRect = RectF(cx - cellW * 0.44f, weekTop + 12f, cx + cellW * 0.44f, weekBottom - 12f)
                    c.drawRoundRect(hiRect, 20f, 20f, paint(0x44FFFFFF))
                    c.drawRoundRect(hiRect, 20f, 20f, paint(GOLD).apply { style = Paint.Style.STROKE; strokeWidth = 2.5f })
                }
                val dn = if (idx == 6) "CN" else "T${idx + 2}"
                c.drawTextAlign(dn, cx, weekTop + 46f, 24f, if (isToday) GOLD else CREAM, Paint.Align.CENTER, bold = true)
                c.drawTextAlign("${cd.dayOfMonth}", cx, weekTop + 98f, 38f, Color.WHITE, Paint.Align.CENTER, bold = true)
                c.drawTextAlign(if (cl.day == 1) "1/${cl.month}" else "${cl.day}", cx, weekTop + 136f, 22f, GOLD, Paint.Align.CENTER)
            }
        }

        // --- TẦNG 3 (tier >= 3 ~ 4x4): Logo Tết 2027 & Danh sách sự kiện ---
        if (tier >= 3) {
            val secTop = 520f
            val secBottom = 735f
            val tet = LunarCalendar.nextTet(d)
            drawTet2027Logo(c, pad, secTop + 10f, 380f, 205f, tet.year, d)

            // Khung danh sách sự kiện bên phải
            val evRect = RectF(pad + 400f, secTop, w - pad, secBottom)
            c.drawRoundRect(evRect, 28f, 28f, paint(0x26FFFFFF))
            c.drawRoundRect(evRect, 28f, 28f, paint(0x44FFFFFF).apply { style = Paint.Style.STROKE; strokeWidth = 2f })

            if (events.isEmpty()) {
                c.drawTextAlign("Chưa có sự kiện", evRect.centerX(), evRect.centerY() + 10f, 28f, CREAM, Paint.Align.CENTER)
            } else {
                val rowH = (evRect.height() - 28f) / events.size
                events.forEachIndexed { i, ev ->
                    val ry = evRect.top + 48f + i * rowH
                    val el = LunarCalendar.toLunar(ev.date)
                    c.drawCircle(evRect.left + 26f, ry - 9f, 6f, paint(GOLD))
                    c.drawTextAlign(ev.name, evRect.left + 44f, ry, 28f, Color.WHITE, bold = true)
                    val sub = if (ev.daysLeft == 0L) "Hôm nay · ${el.day}/${el.month}" else "Còn ${ev.daysLeft} ngày · ${el.day}/${el.month}"
                    c.drawTextAlign(sub, evRect.left + 44f, ry + 32f, 22f, GOLD)
                }
            }
        }

        // --- TẦNG 4 (tier >= 4 ~ 4x5): Dự báo thời tiết 5 ngày tới ---
        if (tier >= 4) {
            val fTop = 760f
            val fBottom = 945f
            val fRect = RectF(pad, fTop, w - pad, fBottom)
            c.drawRoundRect(fRect, 28f, 28f, paint(0x28FFFFFF))
            c.drawRoundRect(fRect, 28f, 28f, paint(0x44FFFFFF).apply { style = Paint.Style.STROKE; strokeWidth = 2f })

            val colW = (fRect.width() - 24f) / 5f
            weather.forecast.take(5).forEachIndexed { idx, f ->
                val cx = fRect.left + 12f + colW * (idx + 0.5f)
                if (idx == 0) {
                    c.drawRoundRect(
                        RectF(cx - colW * 0.44f, fTop + 12f, cx + colW * 0.44f, fBottom - 12f),
                        20f, 20f, paint(0x33FFFFFF)
                    )
                }
                c.drawTextAlign(f.dayLabel, cx, fTop + 46f, 25f, Color.WHITE, Paint.Align.CENTER, bold = true)
                c.drawTextAlign(f.icon, cx, fTop + 96f, 38f, Color.WHITE, Paint.Align.CENTER)
                c.drawTextAlign("${f.minTemp}°–${f.maxTemp}°", cx, fTop + 136f, 23f, CREAM, Paint.Align.CENTER, bold = true)
                c.drawTextAlign("💧 ${f.rainProb}%", cx, fTop + 168f, 20f, GOLD, Paint.Align.CENTER)
            }
        }

        // Viền sáng mảnh bao quanh toàn widget giống video
        c.drawRoundRect(RectF(2f, 2f, w - 2f, h - 2f), 44f, 44f, paint(0x66FFFFFF).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
        })
        return bmp
    }
}
