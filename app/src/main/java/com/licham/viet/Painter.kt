package com.licham.viet

import android.content.Context
import android.graphics.*
import java.time.LocalDate
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

class Palette(val name: String, val head: Int, val deep: Int, val paper: Int)

val PALETTES = listOf(
    Palette("Đỏ son", 0xFFB91C1C.toInt(), 0xFF7F1D1D.toInt(), 0xFFFFFFFF.toInt()),
    Palette("Ngọc lục bảo", 0xFF15803D.toInt(), 0xFF14532D.toInt(), 0xFFFFFFFF.toInt()),
    Palette("Than chì", 0xFF1F2937.toInt(), 0xFF111827.toInt(), 0xFFFFFFFF.toInt()),
    Palette("Nâu trầm", 0xFF78350F.toInt(), 0xFF451A03.toInt(), 0xFFFAF8F5.toInt()),
    Palette("Xanh chàm", 0xFF1E3A8A.toInt(), 0xFF172554.toInt(), 0xFFFFFFFF.toInt()),
    Palette("Hồng đào", 0xFFBE185D.toInt(), 0xFF831843.toInt(), 0xFFFFFFFF.toInt()),
)
val TEMPLATES = listOf("Cổ điển", "Âm lịch lớn")

private val QUOTES = listOf(
    "Thất bại là mẹ thành công.", "Chị ngã em nâng.", "Có công mài sắt, có ngày nên kim.",
    "Ăn quả nhớ kẻ trồng cây.", "Một cây làm chẳng nên non.", "Đi một ngày đàng, học một sàng khôn.",
    "Lá lành đùm lá rách.", "Uống nước nhớ nguồn.", "Kiến tha lâu cũng đầy tổ.", "Học thầy không tày học bạn."
)
private const val GOLD = 0xFFE9C46A.toInt()
private const val INK = 0xFF111827.toInt()
private const val MUTED = 0xFF6B7280.toInt()
private const val BORDER_GRAY = 0xFFE5E7EB.toInt()

fun weekday(d: LocalDate) = if (d.dayOfWeek.value == 7) "CHỦ NHẬT"
else listOf("HAI", "BA", "TƯ", "NĂM", "SÁU", "BẢY")[d.dayOfWeek.value - 1].let { "THỨ $it" }

/** Vẽ tờ lịch phong cách hiện đại phẳng & hình nền khoá. */
object Painter {
    private fun paint(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

    private fun Canvas.text(
        s: String, x: Float, y: Float, size: Float, color: Int,
        maxW: Float = 10000f, bold: Boolean = false, shadow: Boolean = false,
        spacing: Float = 0f
    ) {
        val p = paint(color).apply {
            textSize = size
            textAlign = Paint.Align.CENTER
            letterSpacing = spacing
            typeface = Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
        }
        if (shadow) p.setShadowLayer(size * 0.12f, 0f, size * 0.04f, 0xCC000000.toInt())
        val width = p.measureText(s)
        if (width > maxW) p.textSize = size * maxW / width
        drawText(s, x, y, p)
    }

    private fun drawBlossom(c: Canvas, cx: Float, cy: Float, radius: Float, petalColor: Int) {
        val p = paint(petalColor)
        for (i in 0 until 5) {
            val angle = Math.toRadians((i * 72 - 90).toDouble())
            val px = cx + (cos(angle) * radius * 0.85).toFloat()
            val py = cy + (sin(angle) * radius * 0.85).toFloat()
            c.drawCircle(px, py, radius * 0.55f, p)
        }
        c.drawCircle(cx, cy, radius * 0.32f, paint(0xCCB71C1C.toInt()))
    }

    /** Sự kiện của người dùng sắp tới; chưa có thì hiện ngày lễ (tối đa 3 mục). */
    private fun upcoming(store: Store, d: LocalDate): List<Pair<Event, LocalDate>> {
        fun next(list: List<Event>) = list.mapNotNull { e ->
            (0L..400L).asSequence().map { d.plusDays(it) }.firstOrNull { e.on(it) }?.let { e to it }
        }.sortedBy { it.second }
        return next(store.events).ifEmpty { next(HOLIDAYS) }.take(3)
    }

    /** Một tờ lịch đơn lẻ, tỉ lệ rộng:cao = 5:6 (hoặc mở rộng đáy cho nút Xem chi tiết). */
    fun sheet(context: Context, d: LocalDate, width: Int, includeButtonArea: Boolean = false): Bitmap {
        val store = Store(context)
        val baseH = width * 6 / 5
        val totalH = if (includeButtonArea) (baseH * 1.13f).toInt() else baseH
        val bmp = Bitmap.createBitmap(width, totalH, Bitmap.Config.ARGB_8888)
        drawSheet(
            Canvas(bmp), store, d,
            r = RectF(0f, 0f, width.toFloat(), baseH.toFloat()),
            fullBottom = totalH.toFloat()
        )
        return bmp
    }

    private fun drawSheet(
        c: Canvas, store: Store, d: LocalDate,
        r: RectF, clear: Boolean = false, fullBottom: Float = r.bottom, outline: Boolean = true
    ) {
        val pal = PALETTES[store.theme.coerceIn(PALETTES.indices)]
        val w = r.width()
        val h = r.height()
        val x = r.centerX()
        fun y(f: Float) = r.top + h * f
        fun t(
            s: String, tx: Float, ty: Float, size: Float, color: Int,
            maxW: Float = 10000f, bold: Boolean = false, spacing: Float = 0f
        ) = c.text(
            s, tx, ty, size,
            if (!clear) color else if (color == pal.head) GOLD else Color.WHITE,
            maxW, bold, clear, spacing
        )

        val round = w * 0.055f
        val fullRect = RectF(r.left, r.top, r.right, fullBottom)
        if (clear) {
            if (outline) {
                c.drawRoundRect(r, round, round, paint(0x99FFFFFF.toInt()).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = w * 0.004f
                })
            }
        } else {
            c.drawRoundRect(fullRect, round, round, paint(pal.paper))
            c.drawRoundRect(fullRect, round, round, paint(BORDER_GRAY).apply {
                style = Paint.Style.STROKE
                strokeWidth = w * 0.003f
            })
        }

        t("THÁNG ${d.monthValue}  •  ${d.year}", x, y(0.085f), w * 0.036f, pal.head, bold = true, spacing = 0.14f)

        val l = LunarCalendar.toLunar(d)
        val lunarBig = store.template == 1
        val full = LunarCalendar.toLunar(d.plusDays((30 - l.day).toLong())).day == 30
        val mainNumColor = if (clear) Color.WHITE else if (d.dayOfWeek.value == 7) 0xFFB91C1C.toInt() else INK

        t(if (lunarBig) "${l.day}" else "${d.dayOfMonth}", x, y(0.385f), w * 0.35f, mainNumColor, bold = true)
        t(
            if (lunarBig) "ÂM LỊCH THÁNG ${l.text.substringAfter('/')}" else weekday(d),
            x, y(0.468f), w * 0.048f, mainNumColor, w * 0.9f, bold = true, spacing = 0.08f
        )

        val note = store.events.firstOrNull { it.on(d) }?.name ?: LunarCalendar.holiday(d)
        t(
            note ?: "“${QUOTES[Math.floorMod(d.toEpochDay(), QUOTES.size.toLong()).toInt()]}”",
            x, y(0.535f), w * 0.038f,
            if (note != null) pal.head else if (clear) Color.WHITE else MUTED,
            w * 0.88f
        )

        if (!clear) {
            c.drawLine(r.left + w * 0.07f, y(0.578f), r.right - w * 0.07f, y(0.578f), paint(BORDER_GRAY).apply {
                strokeWidth = w * 0.0025f
            })
            if (!lunarBig) {
                val pillW = w * 0.25f
                val pillH = h * 0.17f
                val pillRect = RectF(x - pillW / 2, y(0.602f), x + pillW / 2, y(0.602f) + pillH)
                val tintBg = (pal.head and 0x00FFFFFF) or 0x12000000
                c.drawRoundRect(pillRect, pillW * 0.22f, pillW * 0.22f, paint(tintBg))
            }
        }

        val left = r.left + w * 0.18f
        val right = r.right - w * 0.18f
        val small = w * 0.038f
        val colW = w * 0.28f
        val subColor = if (clear) Color.WHITE else MUTED
        val valColor = if (clear) Color.WHITE else INK

        t("Tháng ${l.text.substringAfter('/')}", left, y(0.648f), small, subColor, colW)
        t(if (full) "Tháng đủ" else "Tháng thiếu", left, y(0.696f), small, valColor, colW, true)
        t("Năm ${LunarCalendar.canChiYear(l)}", left, y(0.744f), small, subColor, colW)

        if (lunarBig) {
            t("DƯƠNG LỊCH", x, y(0.644f), w * 0.028f, MUTED, colW, bold = true, spacing = 0.06f)
            t("${d.dayOfMonth}/${d.monthValue}", x, y(0.736f), w * 0.072f, pal.head, colW, bold = true)
        } else {
            t("ÂM LỊCH", x, y(0.644f), w * 0.030f, pal.head, colW, bold = true, spacing = 0.08f)
            t("${l.day}", x, y(0.736f), w * 0.095f, pal.head, colW, true)
        }

        t("Ngày ${LunarCalendar.canChiDay(d)}", right, y(0.648f), small, subColor, colW)
        t("Tháng ${LunarCalendar.canChiMonth(l)}", right, y(0.696f), small, subColor, colW)
        val isGoodDay = LunarCalendar.isGoodDay(d)
        t(
            if (isGoodDay) "Hoàng đạo" else "Hắc đạo",
            right, y(0.744f), small,
            if (clear) GOLD else if (isGoodDay) 0xFF15803D.toInt() else MUTED, colW, true
        )

        if (!clear) {
            c.drawLine(r.left + w * 0.07f, y(0.782f), r.right - w * 0.07f, y(0.782f), paint(BORDER_GRAY).apply {
                strokeWidth = w * 0.0025f
            })
        }

        val hours = LunarCalendar.goodHours(d).split(", ")
        t("GIỜ HOÀNG ĐẠO", x, y(0.828f), w * 0.032f, pal.head, bold = true, spacing = 0.1f)
        hours.chunked(3).forEachIndexed { i, row ->
            t(row.joinToString("  •  "), x, y(0.876f + i * 0.042f), w * 0.035f, valColor, w * 0.90f)
        }
        t("Tiết ${LunarCalendar.solarTerm(d)}", x, y(0.972f), w * 0.034f, subColor)
    }

    /** Toàn bộ hình nền màn hình khoá. */
    fun wallpaper(context: Context, d: LocalDate, w: Int, h: Int): Bitmap {
        val store = Store(context)
        val pal = PALETTES[store.theme.coerceIn(PALETTES.indices)]
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        fun gradient(top: Int, bottom: Int) = c.drawPaint(Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, h.toFloat(), top, bottom, Shader.TileMode.CLAMP)
        })
        val photo = if (store.background == 3) decodePhoto(store, max(w, h)) else null
        when {
            photo != null -> {
                val s = max(w.toFloat() / photo.width, h.toFloat() / photo.height)
                val dx = (w - photo.width * s) / 2
                val dy = (h - photo.height * s) / 2
                c.drawBitmap(photo, null, RectF(dx, dy, w - dx, h - dy), Paint(Paint.FILTER_BITMAP_FLAG))
            }
            store.background == 2 -> c.drawColor(store.color)
            store.background == 1 -> gradient(pal.head, pal.deep)
            else -> {
                gradient(0xFFB71C1C.toInt(), 0xFF3E0404.toInt())

                val dot = paint(0x55FFE082)
                for (i in 0 until 42) {
                    val bx = ((i * 397 + 73) % w).toFloat()
                    val by = ((i * 911 + 131) % h).toFloat()
                    when {
                        i % 7 == 0 -> drawBlossom(c, bx, by, w * 0.017f, 0x77FFD54F)
                        i % 9 == 0 -> drawBlossom(c, bx, by, w * 0.015f, 0x66F48FB1)
                        i % 3 == 0 -> {
                            c.save()
                            c.rotate((i * 37 % 360).toFloat(), bx, by)
                            c.drawOval(RectF(bx - w * 0.009f, by - w * 0.004f, bx + w * 0.009f, by + w * 0.004f), paint(0x55FFE082))
                            c.restore()
                        }
                        else -> c.drawCircle(bx, by, w * 0.004f, dot)
                    }
                }
            }
        }

        val kind = store.style
        val paper = store.paper
        val events = if (kind == 3) upcoming(store, d) else emptyList()
        val sheetW = w * when (kind) { 2 -> 0.92f; 3 -> 0.92f; else -> 0.76f }
        val sheetH = when (kind) {
            1 -> sheetW * 0.48f
            2 -> w * 0.25f
            3 -> w * 0.22f
            else -> sheetW * 1.2f
        }
        val bottomEdge = if (kind >= 2) 0.86f else 0.9f
        val top = if (store.center) (h - sheetH) / 2 + h * 0.07f else h * bottomEdge - sheetH
        val x = w / 2f
        if (store.background == 0 && kind < 2) {
            val side = w * 0.34f
            val bottom = top - w * 0.015f
            val mascotCenterY = bottom - side * 0.5f

            c.drawCircle(x, mascotCenterY, side * 0.85f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(x, mascotCenterY, side * 0.85f, 0x66FFD54F, 0x00FFD54F, Shader.TileMode.CLAMP)
            })
            val auraRing = paint(0x33FFD54F).apply {
                style = Paint.Style.STROKE
                strokeWidth = w * 0.004f
            }
            c.drawCircle(x, mascotCenterY, side * 0.56f, auraRing)
            c.drawCircle(x, mascotCenterY, side * 0.63f, auraRing.apply { strokeWidth = w * 0.002f })
        }
        val rect = RectF((w - sheetW) / 2, top, (w + sheetW) / 2, top + sheetH)
        val round = w * 0.045f
        val liquidRadius = if (kind == 0) sheetW * 0.055f else round * 1.4f
        if (paper == 2) glass(c, bmp, rect, liquidRadius)
        if (paper == 0 && kind != 0 && kind != 3) {
            c.drawRoundRect(rect, liquidRadius, liquidRadius, paint(pal.head))
            c.drawRoundRect(rect, liquidRadius, liquidRadius, paint(0x66E9C46A).apply {
                style = Paint.Style.STROKE
                strokeWidth = w * 0.004f
            })
        }
        when (kind) {
            0 -> drawSheet(c, store, d, rect, clear = paper != 0, outline = paper == 1)
            2 -> drawWeather(c, LockWeather.cached(context), d, rect, w.toFloat())
            3 -> drawEvents(c, events, d, rect, w.toFloat(), bgMode = paper, cornerRadius = liquidRadius)
            else -> drawMinimal(c, d, rect)
        }
        return bmp
    }

    private fun drawMinimal(c: Canvas, d: LocalDate, rect: RectF) {
        val l = LunarCalendar.toLunar(d)
        val sheetW = rect.width()
        val sheetH = rect.height()
        val top = rect.top
        val w = sheetW / 0.76f
        listOf(rect.left + sheetW * 0.26f, rect.right - sheetW * 0.26f).forEachIndexed { i, cx ->
            val color = if (i == 0) Color.WHITE else GOLD
            c.text(if (i == 0) "DƯƠNG LỊCH" else "ÂM LỊCH", cx, top + sheetH * 0.2f, w * 0.028f, color,
                shadow = true, spacing = 0.08f)
            c.text("${if (i == 0) d.dayOfMonth else l.day}", cx, top + sheetH * 0.55f, w * 0.14f, color,
                bold = true, shadow = true)
            c.text("Tháng ${if (i == 0) "${d.monthValue}" else l.text.substringAfter('/')}",
                cx, top + sheetH * 0.72f, w * 0.035f, color, bold = true, shadow = true)
            c.text(if (i == 0) weekday(d) else "Năm ${LunarCalendar.canChiYear(l)}",
                cx, top + sheetH * 0.87f, w * 0.03f, color, sheetW * 0.45f, shadow = true)
        }
        c.drawRect(rect.centerX() - 1, top + sheetH * 0.15f, rect.centerX() + 1, top + sheetH * 0.85f,
            paint(0x66FFFFFF))
    }

    /** Lịch 7 ngày bên trái (bắt đầu từ hôm qua), thời tiết bên phải. */
    private fun drawWeather(c: Canvas, weather: LockForecast?, d: LocalDate, r: RectF, w: Float) {
        val cell = r.width() * 0.62f / 7f
        val left = r.left + w * 0.015f
        val size = w * 0.033f
        repeat(7) { i ->
            val day = d.plusDays(i - 1L)
            val x = left + cell * (i + 0.5f)
            if (day == d) c.drawRoundRect(RectF(x - cell / 2, r.top + r.height() * 0.08f, x + cell / 2,
                r.bottom - r.height() * 0.08f), w * 0.022f, w * 0.022f, paint(0x55FFFFFF))
            val name = if (day.dayOfWeek.value == 7) "CN" else "T${day.dayOfWeek.value + 1}"
            c.text(name, x, r.top + r.height() * 0.3f, size * 0.9f, Color.WHITE, cell, true, true)
            c.text("${day.dayOfMonth}", x, r.top + r.height() * 0.56f, size * 1.25f, Color.WHITE, cell, true, true)
            c.text("${LunarCalendar.toLunar(day).day}", x, r.top + r.height() * 0.82f, size, GOLD, cell, true, true)
        }
        val mid = left + cell * 7 + (r.right - left - cell * 7) / 2
        val room = r.right - left - cell * 7 - w * 0.02f
        if (weather == null) {
            c.text("Chưa có thời tiết", mid, r.centerY(), size, Color.WHITE, room, shadow = true)
            return
        }
        weatherIcon(c, mid - w * 0.065f, r.top + r.height() * 0.24f, w * 0.075f, weather.code)
        c.text("${weather.temp}°", mid + w * 0.045f, r.top + r.height() * 0.35f, w * 0.065f, Color.WHITE,
            room / 2, true, true)
        c.text(weather.desc, mid, r.top + r.height() * 0.62f, w * 0.038f, Color.WHITE, room, shadow = true)
        c.text("C:${weather.max}° T:${weather.min}°", mid, r.top + r.height() * 0.85f, w * 0.036f, Color.WHITE,
            room, shadow = true)
    }

    private fun weatherIcon(c: Canvas, x: Float, y: Float, s: Float, code: Int) {
        val white = paint(Color.WHITE)
        if (code <= 2) {
            val sx = if (code == 0) x else x - s * 0.18f
            c.drawCircle(sx, y - s * 0.08f, s * 0.26f, paint(0xFFFFC107.toInt()))
            if (code == 0) return
        }
        c.drawCircle(x - s * 0.18f, y + s * 0.04f, s * 0.2f, white)
        c.drawCircle(x + s * 0.08f, y - s * 0.06f, s * 0.27f, white)
        c.drawRoundRect(RectF(x - s * 0.42f, y + s * 0.02f, x + s * 0.45f, y + s * 0.28f), s * 0.13f, s * 0.13f, white)
        if (code in 51..99) {
            val rain = paint(0xFF81D4FA.toInt()).apply { strokeWidth = s * 0.07f }
            for (i in -1..1) c.drawLine(x + i * s * 0.22f, y + s * 0.34f, x + i * s * 0.22f - s * 0.06f,
                y + s * 0.5f, rain)
        }
    }

    /** Sự kiện sắp tới gần nhất ở màn hình khóa (1 hộp gọn, không viền ở Đặc & Trong suốt, bo góc khớp Kính lỏng). */
    private fun drawEvents(
        c: Canvas,
        events: List<Pair<Event, LocalDate>>,
        d: LocalDate,
        r: RectF,
        w: Float,
        bgMode: Int = 0, // 0: Đặc, 1: Trong suốt, 2: Kính lỏng
        cornerRadius: Float = w * 0.045f * 1.4f
    ) {
        val isSolid = bgMode == 0
        val useShadow = !isSolid

        val cardRect = RectF(r)
        val cardH = cardRect.height().coerceAtLeast(56f)
        val radius = cornerRadius

        if (isSolid) {
            c.drawRoundRect(cardRect, radius, radius, paint(0xFFF8FAFC.toInt()))
        } else if (bgMode == 2) {
            c.drawRoundRect(cardRect, radius, radius, paint(0x26FFFFFF.toInt()))
            c.drawRoundRect(
                cardRect, radius, radius,
                paint(0x80FFFFFF.toInt()).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (w * 0.0024f).coerceAtLeast(1.5f)
                }
            )
        }

        val primaryTextColor = if (isSolid) 0xFF0F172A.toInt() else Color.WHITE
        val secondaryTextColor = if (isSolid) 0xFF64748B.toInt() else 0xE6FFFFFF.toInt()
        val dividerColor = if (isSolid) 0xFFCBD5E1.toInt() else 0xB3FFFFFF.toInt()

        val nextEvent = events.firstOrNull()
        if (nextEvent == null) {
            c.text("Chưa có sự kiện", cardRect.centerX(), cardRect.centerY(), w * 0.036f, primaryTextColor, shadow = useShadow)
            return
        }

        val (e, date) = nextEvent
        val days = (date.toEpochDay() - d.toEpochDay()).coerceAtLeast(0L)
        val evLunar = LunarCalendar.toLunar(date)

        fun makeTextPaint(size: Float, color: Int, align: Paint.Align, bold: Boolean): Paint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color
                textSize = size
                textAlign = align
                typeface = Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
                if (useShadow) setShadowLayer(w * 0.008f, 0f, w * 0.002f, 0x88000000.toInt())
            }

        val daySize = (cardH * 0.40f).coerceAtMost(w * 0.054f)
        val alSize = (cardH * 0.18f).coerceAtMost(w * 0.024f)

        val evDayPaint = makeTextPaint(daySize, primaryTextColor, Paint.Align.LEFT, bold = true)
        val evAlPaint = makeTextPaint(alSize, secondaryTextColor, Paint.Align.LEFT, bold = false)
        val evMonthPaint = makeTextPaint((cardH * 0.21f).coerceAtMost(w * 0.028f), secondaryTextColor, Paint.Align.LEFT, bold = false)
        val evTitlePaint = makeTextPaint((cardH * 0.31f).coerceAtMost(w * 0.041f), primaryTextColor, Paint.Align.LEFT, bold = false)
        val evDatePaint = makeTextPaint((cardH * 0.22f).coerceAtMost(w * 0.029f), secondaryTextColor, Paint.Align.LEFT, bold = false)
        val evCountLabelPaint = makeTextPaint((cardH * 0.22f).coerceAtMost(w * 0.029f), secondaryTextColor, Paint.Align.RIGHT, bold = false)
        val evCountValuePaint = makeTextPaint((cardH * 0.29f).coerceAtMost(w * 0.037f), primaryTextColor, Paint.Align.RIGHT, bold = false)

        val padX = w * 0.036f
        val gap = w * 0.022f

        // 1. Cột trái: đúng 2 hàng -> Hàng 1: "24 ÂL" (cùng baseline), Hàng 2: "Tháng 11"
        val dayStr = "${evLunar.day}"
        val alStr = "ÂL"
        val monthStr = "Tháng ${evLunar.month}"
        val alGap = w * 0.008f

        val dayW = evDayPaint.measureText(dayStr)
        val alW = evAlPaint.measureText(alStr)
        val row1W = dayW + alGap + alW
        val monthW = evMonthPaint.measureText(monthStr)
        val leftW = maxOf(row1W, monthW).coerceAtLeast(w * 0.135f)

        val leftStart = cardRect.left + padX
        val leftEnd = leftStart + leftW

        val row1Y = cardRect.top + cardH * 0.50f
        val row2Y = cardRect.bottom - cardH * 0.17f

        val row1X = leftStart + (leftW - row1W) * 0.5f
        c.drawText(dayStr, row1X, row1Y, evDayPaint)
        c.drawText(alStr, row1X + dayW + alGap, row1Y, evAlPaint)

        val monthX = leftStart + (leftW - monthW) * 0.5f
        c.drawText(monthStr, monthX, row2Y, evMonthPaint)

        // 2. Gạch dọc cân đối giữa cột trái và cột sự kiện
        val divX = leftEnd + gap * 0.65f
        val divHalf = cardH * 0.24f
        c.drawLine(
            divX, cardRect.centerY() - divHalf, divX, cardRect.centerY() + divHalf,
            paint(dividerColor).apply {
                strokeWidth = (w * 0.0028f).coerceAtLeast(2f)
                strokeCap = Paint.Cap.ROUND
            }
        )

        // 3. Cột phải: đếm ngược (cách mép phải đều với padX)
        val countX = cardRect.right - padX
        val valueStr = if (days == 0L) "Hôm nay" else "$days Ngày"
        val rightW = maxOf(
            if (days == 0L) 0f else evCountLabelPaint.measureText("Còn"),
            evCountValuePaint.measureText(valueStr)
        )
        if (days == 0L) {
            evCountValuePaint.color = if (isSolid) 0xFFDC2626.toInt() else GOLD
            c.drawText("Hôm nay", countX, cardRect.centerY() + evCountValuePaint.textSize * 0.34f, evCountValuePaint)
        } else {
            evCountValuePaint.color = primaryTextColor
            c.drawText("Còn", countX, cardRect.top + cardH * 0.44f, evCountLabelPaint)
            c.drawText(valueStr, countX, cardRect.bottom - cardH * 0.17f, evCountValuePaint)
        }

        // 4. Cột giữa: tên sự kiện + ngày dương (cách đều gạch dọc và cột phải)
        val titleX = divX + gap
        val maxTitleW = (countX - rightW - gap - titleX).coerceAtLeast(w * 0.12f)
        var title = e.name
        while (title.length > 1 && evTitlePaint.measureText(title) > maxTitleW) {
            title = title.dropLast(2) + "…"
        }
        val subDate = "${date.dayOfMonth}/${date.monthValue}"
        c.drawText(title, titleX, cardRect.top + cardH * 0.52f, evTitlePaint)
        c.drawText(subDate, titleX, cardRect.bottom - cardH * 0.17f, evDatePaint)
    }

    /** Kính lỏng: làm mờ mịn và phóng nhẹ phần nền phía sau, phủ ánh sáng và viền bắt sáng. */
    private fun glass(c: Canvas, source: Bitmap, r: RectF, radius: Float) {
        val left = r.left.toInt().coerceIn(0, source.width - 1)
        val top = r.top.toInt().coerceIn(0, source.height - 1)
        val cw = r.width().toInt().coerceIn(1, source.width - left)
        val ch = r.height().toInt().coerceIn(1, source.height - top)
        val crop = Bitmap.createBitmap(source, left, top, cw, ch)
        val unit = max(1, source.width / 100)
        val tiny = Bitmap.createScaledBitmap(crop, max(4, cw / unit), max(4, ch / unit), true)
        val soft = Bitmap.createScaledBitmap(tiny, max(8, cw / 10), max(8, ch / 10), true)
        val shape = Path().apply { addRoundRect(r, radius, radius, Path.Direction.CW) }
        c.save()
        c.clipPath(shape)
        val grow = r.width() * 0.03f
        c.drawBitmap(soft, null, RectF(r.left - grow, r.top - grow, r.right + grow, r.bottom + grow),
            Paint(Paint.FILTER_BITMAP_FLAG))
        c.drawRect(r, paint(0x30000000))
        c.drawRect(r, paint(Color.WHITE).apply {
            shader = LinearGradient(r.left, r.top, r.left, r.bottom, intArrayOf(0x4DFFFFFF, 0x0DFFFFFF, 0x26FFFFFF),
                null, Shader.TileMode.CLAMP)
        })
        c.drawRoundRect(r, radius, radius, paint(0x18FFFFFF).apply {
            style = Paint.Style.STROKE
            strokeWidth = source.width * 0.018f
        })
        c.restore()
        c.drawRoundRect(r, radius, radius, paint(Color.WHITE).apply {
            style = Paint.Style.STROKE
            strokeWidth = source.width * 0.005f
            shader = LinearGradient(r.left, r.top, r.right, r.bottom,
                intArrayOf(0xF2FFFFFF.toInt(), 0x26FFFFFF, 0x26FFFFFF, 0xB3FFFFFF.toInt()), null,
                Shader.TileMode.CLAMP)
        })
        crop.recycle()
        tiny.recycle()
        soft.recycle()
    }

    private fun decodePhoto(store: Store, target: Int): Bitmap? {
        if (!store.photo.exists()) return null
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(store.photo.path, o)
        var sample = 1
        while (max(o.outWidth, o.outHeight) / (sample * 2) >= target) sample *= 2
        return BitmapFactory.decodeFile(store.photo.path, BitmapFactory.Options().apply { inSampleSize = sample })
    }
}
