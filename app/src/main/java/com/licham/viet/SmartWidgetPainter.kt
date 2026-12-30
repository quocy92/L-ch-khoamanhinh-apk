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

    /** Vẽ icon thời tiết 3D mịn theo mã WMO (0=Nắng, 1-2=Ít mây, 3=Nhiều mây, 51+=Mưa, 95+=Dông) */
    private fun drawWeatherIcon(c: Canvas, cx: Float, cy: Float, size: Float, code: Int) {
        val sunColor = 0xFFFFCA28.toInt()
        val cloudLight = 0xFFFFFFFF.toInt()
        val cloudDark = 0xFFDCE3EC.toInt()

        fun drawSun(sx: Float, sy: Float, sr: Float) {
            c.drawCircle(sx, sy, sr * 1.45f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(sx, sy, sr * 1.45f, 0x77FFD54F, 0x00FFD54F, Shader.TileMode.CLAMP)
            })
            c.drawCircle(sx, sy, sr, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(sx, sy - sr, sx, sy + sr, 0xFFFFEE58.toInt(), 0xFFFFA000.toInt(), Shader.TileMode.CLAMP)
            })
        }

        fun drawCloud(bx: Float, by: Float, cw: Float) {
            val ch = cw * 0.56f
            val cloudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(bx, by - ch * 0.5f, bx, by + ch * 0.5f, cloudLight, cloudDark, Shader.TileMode.CLAMP)
            }
            c.drawCircle(bx - cw * 0.22f, by + ch * 0.05f, ch * 0.36f, cloudPaint)
            c.drawCircle(bx + cw * 0.02f, by - ch * 0.12f, ch * 0.46f, cloudPaint)
            c.drawCircle(bx + cw * 0.26f, by + ch * 0.08f, ch * 0.32f, cloudPaint)
            c.drawRoundRect(
                RectF(bx - cw * 0.44f, by - ch * 0.04f, bx + cw * 0.44f, by + ch * 0.42f),
                ch * 0.22f, ch * 0.22f, cloudPaint
            )
        }

        when {
            code == 0 -> drawSun(cx, cy, size * 0.34f)
            code in 1..2 -> {
                drawSun(cx - size * 0.18f, cy - size * 0.14f, size * 0.24f)
                drawCloud(cx + size * 0.08f, cy + size * 0.10f, size * 0.78f)
            }
            code in 51..86 || code in 95..99 -> {
                drawCloud(cx, cy - size * 0.08f, size * 0.82f)
                val dropPaint = paint(if (code >= 95) 0xFFFFD54F.toInt() else 0xFF4FC3F7.toInt()).apply {
                    strokeWidth = size * 0.065f
                    strokeCap = Paint.Cap.ROUND
                }
                for (i in -1..1) {
                    val rx = cx + i * size * 0.20f
                    val ry = cy + size * 0.24f
                    c.drawLine(rx, ry, rx - size * 0.06f, ry + size * 0.18f, dropPaint)
                }
            }
            else -> drawCloud(cx, cy + size * 0.04f, size * 0.86f)
        }
    }

    /** Vẽ hoa đào 5 cánh hồng phấn + nhụy đỏ */
    private fun drawPeachFlower(c: Canvas, cx: Float, cy: Float, r: Float) {
        val petal = paint(0xF2F48FB1.toInt())
        for (i in 0 until 5) {
            val a = Math.toRadians((i * 72 - 90).toDouble())
            c.drawCircle(cx + (cos(a) * r * 0.85).toFloat(), cy + (sin(a) * r * 0.85).toFloat(), r * 0.56f, petal)
        }
        c.drawCircle(cx, cy, r * 0.30f, paint(0xFFAD1457.toInt()))
    }

    /** Vẽ cành đào góc phải trên */
    private fun drawTopRightBranch(c: Canvas, w: Float, h: Float) {
        val branch = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xCC3E1F1D.toInt()
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = w * 0.008f
        }
        val path = Path().apply {
            moveTo(w * 1.02f, h * 0.02f)
            quadTo(w * 0.86f, h * 0.07f, w * 0.70f, h * 0.045f)
        }
        c.drawPath(path, branch)
        listOf(
            Triple(0.73f, 0.045f, 0.016f),
            Triple(0.79f, 0.062f, 0.021f),
            Triple(0.85f, 0.038f, 0.018f),
            Triple(0.92f, 0.055f, 0.022f),
            Triple(0.88f, 0.088f, 0.015f)
        ).forEach { (fx, fy, fr) -> drawPeachFlower(c, w * fx, h * fy, w * fr) }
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

    /** Vẽ bao lì xì đỏ viền vàng góc dưới phải */
    private fun drawLuckyEnvelope(c: Canvas, cx: Float, cy: Float, w: Float, h: Float) {
        c.save()
        c.rotate(-12f, cx, cy)
        val rect = RectF(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f)
        c.drawRoundRect(rect, 10f, 10f, paint(0xFFD32F2F.toInt()))
        c.drawRoundRect(rect, 10f, 10f, paint(GOLD).apply { style = Paint.Style.STROKE; strokeWidth = 2.5f })
        val flap = Path().apply {
            moveTo(rect.left, rect.top)
            quadTo(cx, rect.top + h * 0.42f, rect.right, rect.top)
        }
        c.drawPath(flap, paint(GOLD).apply { style = Paint.Style.STROKE; strokeWidth = 2f })
        c.drawCircle(cx, rect.top + h * 0.34f, w * 0.18f, paint(GOLD))
        c.restore()
    }

    /** Vẽ số năm 2027 với mặt đồng hồ đỏ lồng bên trong số 0 */
    private fun drawTet2027Logo(c: Canvas, left: Float, top: Float, width: Float, height: Float, year: Int) {
        val yStr = year.toString()
        val cy = top + height * 0.56f
        val textSize = height * 0.78f

        val strokeP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.textSize = textSize
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            style = Paint.Style.STROKE
            strokeWidth = textSize * 0.075f
            color = GOLD
        }
        val fillP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.textSize = textSize
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            color = 0xFFD32F2F.toInt()
        }

        val step = width * 0.235f
        val startX = left + width * 0.14f
        yStr.forEachIndexed { idx, ch ->
            val cx = startX + idx * step
            if (ch == '0') {
                val clockR = textSize * 0.36f
                val clockCy = cy - textSize * 0.27f
                c.drawCircle(cx, clockCy, clockR, paint(GOLD))
                c.drawCircle(cx, clockCy, clockR * 0.86f, paint(0xFFB71C1C.toInt()))
                for (tick in 0 until 12) {
                    val a = Math.toRadians(tick * 30.0)
                    c.drawCircle(
                        cx + (cos(a) * clockR * 0.70f).toFloat(),
                        clockCy + (sin(a) * clockR * 0.70f).toFloat(),
                        2f, paint(GOLD)
                    )
                }
                val handP = paint(GOLD).apply { strokeWidth = clockR * 0.12f; strokeCap = Paint.Cap.ROUND }
                c.drawLine(cx, clockCy, cx - clockR * 0.42f, clockCy - clockR * 0.32f, handP)
                c.drawLine(cx, clockCy, cx + clockR * 0.50f, clockCy - clockR * 0.26f, handP)
                c.drawCircle(cx, clockCy, clockR * 0.12f, paint(Color.WHITE))
            } else {
                c.drawText(ch.toString(), cx, cy, strokeP)
                c.drawText(ch.toString(), cx, cy, fillP)
            }
        }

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

    fun render(
        context: Context,
        now: LocalDateTime,
        weather: WeatherInfo,
        events: List<WidgetEventItem>,
        tier: Int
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

        c.drawPaint(Paint().apply {
            shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), 0xFF9E2B25.toInt(), 0xFF6E1915.toInt(), Shader.TileMode.CLAMP)
        })
        drawTopRightBranch(c, w.toFloat(), 400f)
        drawLantern(c, w * 0.91f, 36f, 24f)

        val spark = paint(0x44FFD54F)
        for (i in 0 until 24) {
            c.drawCircle(((i * 313 + 50) % w).toFloat(), ((i * 577 + 40) % h).toFloat(), (i % 3 + 2).toFloat(), spark)
        }

        val d = now.toLocalDate()
        val l = LunarCalendar.toLunar(d)
        val timeStr = now.format(DateTimeFormatter.ofPattern("HH:mm"))
        val pad = 42f

        // --- TẦNG 1: Địa điểm, Giờ, Ngày Dương/Âm & Thời tiết ---
        c.drawTextAlign("⌖ ${weather.city}  ↻", pad, 68f, 27f, CREAM, bold = true)
        c.drawTextAlign(timeStr, pad, 185f, 118f, Color.WHITE, bold = true, shadow = true)
        c.drawTextAlign("${titleDay(d)}, ${d.dayOfMonth} tháng ${d.monthValue}", pad, 238f, 31f, CREAM, bold = true)

        val lunarTag = "${l.day}/${l.month} ÂL"
        val tagRect = RectF(pad, 258f, pad + 185f, 304f)
        c.drawRoundRect(tagRect, 23f, 23f, paint(0x33FFD54F))
        c.drawRoundRect(tagRect, 23f, 23f, paint(GOLD).apply { style = Paint.Style.STROKE; strokeWidth = 2.5f })
        c.drawTextAlign(lunarTag, tagRect.centerX(), 290f, 26f, GOLD, Paint.Align.CENTER, bold = true)

        // Cụm thời tiết bên phải với icon 3D vẽ bằng Canvas
        val textRightX = w - pad - 155f
        c.drawTextAlign("${weather.temp}°C", textRightX, 152f, 68f, Color.WHITE, Paint.Align.RIGHT, bold = true, shadow = true)
        drawWeatherIcon(c, w - pad - 102f, 128f, 76f, weather.weatherCode)
        c.drawTextAlign(weather.desc, w - pad - 56f, 196f, 30f, CREAM, Paint.Align.RIGHT, bold = true)
        c.drawTextAlign("Thấp ${weather.minTemp}° · Cao ${weather.maxTemp}°", w - pad - 56f, 238f, 25f, CREAM, Paint.Align.RIGHT)
        c.drawTextAlign("Mưa ${weather.rainProb}%", w - pad - 56f, 276f, 25f, GOLD, Paint.Align.RIGHT, bold = true)

        // --- TẦNG 2 (4x3): Dải lịch 7 ngày trong tuần ---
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

        // --- TẦNG 3 (4x4): Logo Tết 2027 & Danh sách sự kiện ---
        if (tier >= 3) {
            val secTop = 520f
            val secBottom = 735f
            val tet = LunarCalendar.nextTet(d)
            drawTet2027Logo(c, pad, secTop + 10f, 380f, 205f, tet.year)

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
            drawLuckyEnvelope(c, evRect.right - 26f, evRect.bottom - 26f, 44f, 62f)
        }

        // --- TẦNG 4 (4x5): Dự báo thời tiết 5 ngày tới ---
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
                c.drawTextAlign(f.dayLabel, cx, fTop + 44f, 25f, Color.WHITE, Paint.Align.CENTER, bold = true)
                drawWeatherIcon(c, cx, fTop + 84f, 46f, f.weatherCode)
                c.drawTextAlign("${f.minTemp}°–${f.maxTemp}°", cx, fTop + 136f, 23f, CREAM, Paint.Align.CENTER, bold = true)
                c.drawTextAlign("Mưa ${f.rainProb}%", cx, fTop + 168f, 20f, GOLD, Paint.Align.CENTER)
            }
        }

        c.drawRoundRect(RectF(2f, 2f, w - 2f, h - 2f), 44f, 44f, paint(0x66FFFFFF).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
        })
        return bmp
    }
}
