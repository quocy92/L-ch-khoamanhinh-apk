package com.licham.viet

import android.graphics.*
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Vẽ widget "Lịch & Thời tiết". Mọi toạ độ tính trên khung rộng 960, cao theo tỉ lệ ô widget. */
object SmartWidgetPainter {
    private const val W = 960f
    private const val GOLD = 0xFFFFD27A.toInt()
    private const val CREAM = 0xFFFFEFD6.toInt()
    private const val WHITE = 0xFFFFFFFF.toInt()
    private const val DEEP = 0xFF7A1F10.toInt()

    private fun paint(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
    private fun stroke(color: Int, width: Float) = paint(color).apply {
        style = Paint.Style.STROKE
        strokeWidth = width
        strokeCap = Paint.Cap.ROUND
    }
    private fun vertical(top: Float, bottom: Float, a: Int, b: Int) = paint(WHITE).apply {
        shader = LinearGradient(0f, top, 0f, bottom, a, b, Shader.TileMode.CLAMP)
    }

    private fun Canvas.text(s: String, x: Float, y: Float, size: Float, color: Int = WHITE,
                            align: Paint.Align = Paint.Align.LEFT, bold: Boolean = true,
                            maxW: Float = W, gradient: Boolean = false) {
        val p = paint(color).apply {
            textSize = size
            textAlign = align
            typeface = Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
        }
        val width = p.measureText(s)
        if (width > maxW) p.textSize = size * maxW / width
        p.setShadowLayer(size * 0.08f, 0f, size * 0.04f, 0x77000000)
        if (gradient) p.shader = LinearGradient(0f, y - size * 0.8f, 0f, y, 0xFFFFF0C4.toInt(),
            0xFFF2A93B.toInt(), Shader.TileMode.CLAMP)
        drawText(s, x, y, p)
    }

    private fun Canvas.panel(r: RectF, radius: Float = 26f) {
        drawRoundRect(r, radius, radius, paint(0x24FFFFFF))
        drawRoundRect(r, radius, radius, stroke(0x40FFD9A0, 2f))
    }

    // ---------- Hoạ tiết ----------
    private fun flower(c: Canvas, x: Float, y: Float, r: Float, petal: Int, center: Int = 0xFFC2185B.toInt()) {
        for (i in 0 until 5) {
            val a = Math.toRadians(i * 72.0 - 90)
            c.drawCircle(x + (cos(a) * r * 0.62).toFloat(), y + (sin(a) * r * 0.62).toFloat(), r * 0.5f, paint(petal))
        }
        c.drawCircle(x, y, r * 0.28f, paint(center))
    }

    private fun pink(c: Canvas, x: Float, y: Float, r: Float) = flower(c, x, y, r, 0xFFF8B4C0.toInt())
    private fun yellow(c: Canvas, x: Float, y: Float, r: Float) = flower(c, x, y, r, 0xFFFFD54F.toInt(), 0xFFE65100.toInt())

    private fun branch(c: Canvas) {
        val p = Path().apply {
            moveTo(W, 30f)
            quadTo(860f, 70f, 700f, 34f)
        }
        c.drawPath(p, stroke(0xFF4A1C16.toInt(), 8f))
        c.drawLine(850f, 56f, 800f, 108f, stroke(0xFF4A1C16.toInt(), 5f))
        listOf(Triple(718f, 36f, 14f), Triple(772f, 54f, 24f), Triple(806f, 108f, 20f), Triple(842f, 34f, 26f),
            Triple(880f, 78f, 18f), Triple(918f, 42f, 28f)).forEach { (x, y, r) -> pink(c, x, y, r) }
    }

    private fun lantern(c: Canvas, x: Float, y: Float, r: Float) {
        c.drawLine(x, y - r * 1.5f, x, y - r, stroke(GOLD, 3f))
        val body = RectF(x - r, y - r, x + r, y + r)
        c.drawOval(body, paint(WHITE).apply {
            shader = RadialGradient(x, y, r * 1.1f, 0xFFFF8A3D.toInt(), 0xFFC4160C.toInt(), Shader.TileMode.CLAMP)
        })
        c.drawRoundRect(RectF(x - r * 0.5f, y - r * 1.15f, x + r * 0.5f, y - r * 0.85f), 4f, 4f, paint(GOLD))
        c.drawRoundRect(RectF(x - r * 0.5f, y + r * 0.85f, x + r * 0.5f, y + r * 1.15f), 4f, 4f, paint(GOLD))
        for (i in -2..2) c.drawLine(x + i * r * 0.12f, y + r * 1.15f, x + i * r * 0.16f, y + r * 1.9f, stroke(GOLD, 2.5f))
    }

    private fun firework(c: Canvas, x: Float, y: Float, r: Float) {
        for (i in 0 until 16) {
            val a = Math.toRadians(i * 22.5)
            val len = if (i % 2 == 0) r else r * 0.7f
            c.drawLine(x + (cos(a) * r * 0.25).toFloat(), y + (sin(a) * r * 0.25).toFloat(),
                x + (cos(a) * len).toFloat(), y + (sin(a) * len).toFloat(), stroke(0x88FFC04D.toInt(), 3f))
        }
    }

    private fun weatherIcon(c: Canvas, x: Float, y: Float, s: Float, code: Int) {
        fun sun(sx: Float, sy: Float, r: Float) {
            c.drawCircle(sx, sy, r * 1.4f, paint(0x44FFCA28))
            c.drawCircle(sx, sy, r, vertical(sy - r, sy + r, 0xFFFFF176.toInt(), 0xFFFFA000.toInt()))
        }
        fun cloud(bx: Float, by: Float, w: Float) {
            val p = vertical(by - w * 0.3f, by + w * 0.25f, WHITE, 0xFFC5CCD8.toInt())
            c.drawCircle(bx - w * 0.2f, by, w * 0.2f, p)
            c.drawCircle(bx + w * 0.04f, by - w * 0.1f, w * 0.27f, p)
            c.drawCircle(bx + w * 0.26f, by + w * 0.03f, w * 0.17f, p)
            c.drawRoundRect(RectF(bx - w * 0.42f, by, bx + w * 0.44f, by + w * 0.22f), w * 0.11f, w * 0.11f, p)
        }
        when {
            code == 0 -> sun(x, y, s * 0.3f)
            code == 1 || code == 2 -> {
                sun(x - s * 0.18f, y - s * 0.14f, s * 0.22f)
                cloud(x + s * 0.06f, y + s * 0.06f, s * 0.82f)
            }
            code in 51..99 -> {
                cloud(x, y - s * 0.08f, s * 0.9f)
                for (i in -1..1) c.drawLine(x + i * s * 0.2f, y + s * 0.24f, x + i * s * 0.2f - s * 0.06f,
                    y + s * 0.42f, stroke(0xFF81D4FA.toInt(), s * 0.06f))
            }
            else -> cloud(x, y, s)
        }
    }

    // ---------- Các khối ----------
    private fun header(c: Canvas, now: LocalDateTime, w: WeatherInfo, drawClock: Boolean) {
        val d = now.toLocalDate()
        val l = LunarCalendar.toLunar(d)
        // ghim vị trí
        c.drawCircle(52f, 52f, 11f, stroke(CREAM, 5f))
        c.drawPath(Path().apply { moveTo(43f, 60f); lineTo(52f, 76f); lineTo(61f, 60f) }, stroke(CREAM, 5f))
        c.text(w.city, 74f, 70f, 32f, CREAM, maxW = 500f)
        if (drawClock) c.text("%02d:%02d".format(now.hour, now.minute), 36f, 186f, 128f, gradient = true)
        val dow = if (d.dayOfWeek.value == 7) "CN" else "T${d.dayOfWeek.value + 1}"
        c.text("$dow, ${d.dayOfMonth} tháng ${d.monthValue}", 40f, 244f, 36f, CREAM)
        val pill = RectF(40f, 262f, 240f, 316f)
        c.drawRoundRect(pill, 27f, 27f, vertical(262f, 316f, 0xFFF5B352.toInt(), 0xFFC66A1E.toInt()))
        c.drawRoundRect(pill, 27f, 27f, stroke(GOLD, 2.5f))
        c.text("${l.day}/${l.month} ÂL", pill.centerX(), 300f, 31f, WHITE, Paint.Align.CENTER)

        c.text("${w.temp}°C", 760f, 160f, 70f, align = Paint.Align.RIGHT)
        weatherIcon(c, 850f, 138f, 108f, w.weatherCode)
        c.text(w.desc, 760f, 208f, 34f, align = Paint.Align.RIGHT, maxW = 340f)
        c.text("Thấp ${w.minTemp}° · Cao ${w.maxTemp}°", 912f, 252f, 28f, CREAM, Paint.Align.RIGHT, false)
        fun badge(r: RectF, label: String) {
            c.drawRoundRect(r, 23f, 23f, paint(0x33000000))
            c.drawRoundRect(r, 23f, 23f, stroke(0x66FFD9A0, 2f))
            c.text(label, r.centerX(), r.centerY() + 9f, 25f, CREAM, Paint.Align.CENTER, maxW = r.width() - 16f)
        }
        val aqi = w.aqi
        badge(if (aqi == null) RectF(780f, 268f, 912f, 314f) else RectF(620f, 268f, 752f, 314f), "☂ ${w.rainProb}%")
        if (aqi != null) badge(RectF(766f, 268f, 912f, 314f), "AQI $aqi")
    }

    private fun divider(c: Canvas, y: Float) {
        c.drawLine(70f, y, 430f, y, stroke(0x88FFD27A.toInt(), 2.5f))
        c.drawLine(530f, y, 890f, y, stroke(0x88FFD27A.toInt(), 2.5f))
        for (dx in intArrayOf(-18, 0, 18)) c.drawCircle(480f + dx, y, 9f, stroke(GOLD, 3f))
        c.drawCircle(480f, y - 12f, 7f, stroke(GOLD, 3f))
        c.drawCircle(480f, y + 12f, 7f, stroke(GOLD, 3f))
    }

    private fun week(c: Canvas, d: LocalDate, top: Float) {
        val r = RectF(40f, top, 920f, top + 150f)
        c.panel(r)
        val cell = r.width() / 7f
        c.drawLine(r.left, top + 56f, r.right, top + 56f, stroke(0x33FFD9A0, 2f))
        val monday = d.minusDays(d.dayOfWeek.value - 1L)
        repeat(7) { i ->
            val day = monday.plusDays(i.toLong())
            val l = LunarCalendar.toLunar(day)
            val x = r.left + cell * (i + 0.5f)
            val today = day == d
            if (i > 0) c.drawLine(r.left + cell * i, top + 8f, r.left + cell * i, top + 142f, stroke(0x33FFD9A0, 2f))
            if (today) {
                val hi = RectF(x - cell / 2 + 3f, top + 1f, x + cell / 2 - 3f, top + 149f)
                c.drawRoundRect(hi, 22f, 22f, vertical(top, top + 150f, 0xFFFFE3A8.toInt(), 0xFFE5A64B.toInt()))
            }
            val color = if (today) DEEP else WHITE
            c.text(if (i == 6) "CN" else "T${i + 2}", x, top + 39f, 26f, if (today) DEEP else CREAM,
                Paint.Align.CENTER, today)
            c.text("${day.dayOfMonth}", x, top + 101f, 40f, color, Paint.Align.CENTER)
            c.text(if (today || l.day == 1) "${l.day}/${l.month}" else "${l.day}", x, top + 135f, 23f,
                if (today) DEEP else CREAM, Paint.Align.CENTER, false)
        }
    }

    /** Số năm vàng, chữ số 0 thay bằng mặt đồng hồ đỏ. */
    private fun digits(c: Canvas, s: String, cx: Float, baseline: Float, size: Float) {
        val step = size * 0.66f
        var x = cx - step * (s.length - 1) / 2f
        for (ch in s) {
            if (ch == '0') {
                val r = size * 0.37f
                val y = baseline - size * 0.36f
                c.drawCircle(x, y, r, vertical(y - r, y + r, 0xFFFFE7A0.toInt(), 0xFFC9861D.toInt()))
                c.drawCircle(x, y, r * 0.78f, paint(0xFFC4160C.toInt()))
                for (t in 0 until 12) {
                    val a = Math.toRadians(t * 30.0)
                    c.drawCircle(x + (cos(a) * r * 0.62).toFloat(), y + (sin(a) * r * 0.62).toFloat(), r * 0.04f, paint(GOLD))
                }
                val h = Math.toRadians((10 + 10 / 60.0) * 30 - 90)
                val m = Math.toRadians(10 * 6.0 - 90)
                c.drawLine(x, y, x + (cos(h) * r * 0.36).toFloat(), y + (sin(h) * r * 0.36).toFloat(), stroke(GOLD, r * 0.09f))
                c.drawLine(x, y, x + (cos(m) * r * 0.55).toFloat(), y + (sin(m) * r * 0.55).toFloat(), stroke(GOLD, r * 0.06f))
                c.drawCircle(x, y, r * 0.08f, paint(WHITE))
            } else {
                c.drawText("$ch", x + size * 0.02f, baseline + size * 0.04f, paint(0xFF9A4A08.toInt()).apply {
                    textSize = size; textAlign = Paint.Align.CENTER
                    typeface = Typeface.create("sans-serif", Typeface.BOLD)
                })
                c.text("$ch", x, baseline, size, align = Paint.Align.CENTER, gradient = true)
            }
            x += step
        }
    }

    private fun ribbon(c: Canvas, cx: Float, y: Float, half: Float) {
        for (side in floatArrayOf(-1f, 1f)) c.drawRoundRect(
            RectF(cx + side * half - 24f, y - 30f, cx + side * half + 24f, y + 52f), 14f, 14f, paint(0xFF9E0F08.toInt()))
        val p = Path().apply {
            moveTo(cx - half, y - 24f)
            quadTo(cx, y - 54f, cx + half, y - 24f)
            lineTo(cx + half, y + 40f)
            quadTo(cx, y + 10f, cx - half, y + 40f)
            close()
        }
        c.drawPath(p, vertical(y - 40f, y + 40f, 0xFFF0442C.toInt(), 0xFFB5120A.toInt()))
        c.drawPath(p, stroke(GOLD, 3f))
        c.text("Chúc Mừng Năm Mới", cx, y + 6f, 42f, CREAM, Paint.Align.CENTER, maxW = half * 1.8f)
    }

    private fun whenText(e: WidgetEventItem): String {
        val dow = if (e.date.dayOfWeek.value == 7) "CN" else "T${e.date.dayOfWeek.value + 1}"
        return if (e.daysLeft == 0L) "Hôm nay" else if (e.daysLeft > 14) "còn ${e.daysLeft} ngày"
        else "$dow ${e.date.dayOfMonth}/${e.date.monthValue}"
    }

    /** Khối bên phải ở cỡ vừa: tên và ngày xếp hai dòng. */
    private fun eventColumn(c: Canvas, r: RectF, events: List<WidgetEventItem>) {
        c.panel(r)
        if (events.isEmpty()) c.text("Chưa có sự kiện", r.centerX(), r.centerY(), 30f, CREAM, Paint.Align.CENTER)
        val count = min(events.size, max(1, ((r.height() - 20f) / 92f).toInt()))
        val row = (r.height() - 20f) / max(count, 1)
        events.take(count).forEachIndexed { i, e ->
            val mid = r.top + 10f + row * (i + 0.5f)
            c.drawRoundRect(RectF(r.left + 22f, mid - 36f, r.left + 30f, mid + 36f), 4f, 4f, paint(GOLD))
            c.text(e.name, r.left + 48f, mid - 4f, 32f, maxW = r.width() - 68f)
            c.text(whenText(e), r.left + 48f, mid + 32f, 27f, GOLD, bold = false)
        }
    }

    /** Bảng ngang ở cỡ lớn: mỗi sự kiện một dòng. */
    private fun eventTable(c: Canvas, r: RectF, events: List<WidgetEventItem>) {
        c.panel(r)
        val count = min(events.size, max(1, ((r.height() - 24f) / 52f).toInt()))
        val row = (r.height() - 24f) / max(count, 1)
        events.take(count).forEachIndexed { i, e ->
            val y = r.top + 12f + row * (i + 0.5f) + 11f
            c.drawCircle(r.left + 26f, y - 10f, 6f, paint(GOLD))
            c.text(e.name, r.left + 46f, y, 31f, maxW = 560f)
            c.drawCircle(r.right - 232f, y - 10f, 6f, paint(GOLD))
            c.text(whenText(e), r.right - 212f, y, 29f, GOLD, bold = false, maxW = 196f)
        }
    }

    private fun forecast(c: Canvas, top: Float, height: Float, w: WeatherInfo) {
        val days = w.forecast.take(4)
        if (days.isEmpty()) return
        val gap = 20f
        val cw = (880f - gap * (days.size - 1)) / days.size
        days.forEachIndexed { i, f ->
            val r = RectF(40f + i * (cw + gap), top, 40f + i * (cw + gap) + cw, top + height)
            c.panel(r)
            val x = r.centerX()
            c.text(f.dayLabel, x, top + height * 0.19f, 31f, align = Paint.Align.CENTER)
            weatherIcon(c, x, top + height * 0.42f, min(height * 0.32f, 80f), f.weatherCode)
            c.text("${f.minTemp}°–${f.maxTemp}°", x, top + height * 0.73f, 30f, CREAM, Paint.Align.CENTER)
            c.text("☂ ${f.rainProb}%", x, top + height * 0.92f, 25f, GOLD, Paint.Align.CENTER, false)
        }
    }

    // ---------- Ghép bố cục theo chiều cao ----------
    private fun height(ratio: Float) = (W * ratio).coerceIn(380f, 1900f)

    /** Phần đầu trang dịch và thu nhỏ theo chiều cao: (lệch ngang, lệch dọc, tỉ lệ). */
    private fun headerTransform(h: Float): Triple<Float, Float, Float> = when {
        h < 600f -> min(1f, h / 390f).let { fit ->
            Triple(W * (1 - fit) / 2, max(0f, (h - 340f * fit) / 2 - 10f), fit)
        }
        h < 850f -> Triple(0f, max(0f, h - 580f) / 2, 1f)
        else -> Triple(0f, 0f, 1f)
    }

    /** Vị trí đồng hồ thật đặt chồng lên ảnh: (trái, trên, cỡ chữ) tính theo phần của chiều rộng widget. */
    fun clockSpot(ratio: Float): Triple<Float, Float, Float> {
        val (dx, dy, fit) = headerTransform(height(ratio))
        return Triple((dx + 36f * fit) / W, (dy + 68f * fit) / W, 128f * fit / W)
    }

    /** [ratio] = cao / rộng của ô widget. */
    fun render(now: LocalDateTime, weather: WeatherInfo, events: List<WidgetEventItem>, ratio: Float,
               drawClock: Boolean = true): Bitmap {
        val h = height(ratio)
        // Bitmap nhỏ hơn khung vẽ một chút để không vượt giới hạn bộ nhớ widget
        val scale = 0.9f
        val bmp = Bitmap.createBitmap((W * scale).toInt(), (h * scale).toInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.scale(scale, scale)
        val card = RectF(2f, 2f, W - 2f, h - 2f)
        c.drawRoundRect(card, 48f, 48f, paint(WHITE).apply {
            shader = LinearGradient(0f, 0f, W, h, intArrayOf(0xFFAD3B1F.toInt(), 0xFF7E1C1A.toInt(),
                0xFF5E1024.toInt(), 0xFF8C2414.toInt()), null, Shader.TileMode.CLAMP)
        })
        c.drawCircle(120f, 40f, 420f, paint(WHITE).apply {
            shader = RadialGradient(120f, 40f, 420f, 0x33FFB060, 0x00FFB060, Shader.TileMode.CLAMP)
        })
        for (i in 0 until 40) c.drawCircle((i * 313f + 50f) % W, (i * 577f + 40f) % h, i % 3 + 1.5f, paint(0x55FFD27A))
        branch(c)
        lantern(c, 926f, 124f, 21f)

        val (dx, shift, fit) = headerTransform(h)
        c.save()
        c.translate(dx, shift)
        c.scale(fit, fit)
        header(c, now, weather, drawClock)
        c.restore()

        val d = now.toLocalDate()
        val year = LunarCalendar.toLunar(LunarCalendar.nextTet(d)).year.toString()
        if (h >= 600f) {
            c.save()
            c.translate(0f, shift)
            divider(c, 356f)
            week(c, d, min(392f, h - 180f))
            c.restore()
        }
        if (h >= 850f && h < 1250f) {
            val top = 570f
            val bottom = h - 34f
            val size = min(230f, (bottom - top) / 2.05f)
            val mid = top + (bottom - top) / 2
            firework(c, 80f, top + 60f, 56f)
            firework(c, 350f, mid + 40f, 44f)
            digits(c, year.take(2), 218f, mid - 6f, size)
            digits(c, year.drop(2), 218f, mid + size * 0.82f, size)
            yellow(c, 330f, mid - 20f, 30f)
            pink(c, 60f, h - 50f, 36f); pink(c, 130f, h - 34f, 28f)
            eventColumn(c, RectF(430f, top, 920f, bottom), events)
            yellow(c, 850f, h - 40f, 28f)
        }
        if (h >= 1250f) {
            val forecastH = if (h >= 1420f) min(250f, 220f + (h - 1420f) * 0.2f) else 0f
            val bottomSpace = if (forecastH > 0f) forecastH + 34f + 60f else 34f
            val tableH = min(220f, max(150f, (h - 560f - bottomSpace) * 0.27f))
            val tableTop = h - bottomSpace - tableH
            val heroTop = 560f
            val heroH = tableTop - 24f - heroTop
            val size = min(330f, (heroH - 120f) / 0.82f)
            val base = heroTop + (heroH - size * 0.82f - 110f) / 2 + size * 0.8f
            firework(c, 110f, heroTop + 80f, 84f)
            firework(c, 860f, base - size * 0.1f, 66f)
            digits(c, year, 480f, base, size)
            yellow(c, 380f, base - 14f, 36f); pink(c, 330f, base - 4f, 30f); yellow(c, 112f, base + 50f, 28f)
            pink(c, 868f, heroTop + 50f, 34f); pink(c, 890f, heroTop + 118f, 26f); yellow(c, 800f, heroTop + 30f, 22f)
            ribbon(c, 480f, base + 78f, 290f)
            lantern(c, 858f, base + 46f, 38f)
            eventTable(c, RectF(40f, tableTop, 920f, tableTop + tableH), events)
            if (forecastH > 0f) {
                divider(c, tableTop + tableH + 30f)
                forecast(c, tableTop + tableH + 60f, forecastH, weather)
            }
        }
        c.drawRoundRect(card, 48f, 48f, stroke(0xAAF2C078.toInt(), 3f))
        return bmp
    }
}
