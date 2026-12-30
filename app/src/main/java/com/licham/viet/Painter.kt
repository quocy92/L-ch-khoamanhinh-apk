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
val ZODIAC = "Tý Sửu Dần Mão Thìn Tỵ Ngọ Mùi Thân Dậu Tuất Hợi".split(" ")
val ZODIAC_ART = intArrayOf(R.drawable.giap_0, R.drawable.giap_1, R.drawable.giap_2, R.drawable.giap_3,
    R.drawable.giap_4, R.drawable.giap_5, R.drawable.giap_6, R.drawable.giap_7, R.drawable.giap_8,
    R.drawable.giap_9, R.drawable.giap_10, R.drawable.giap_11)

private val QUOTES = listOf("Thất bại là mẹ thành công.", "Chị ngã em nâng.", "Có công mài sắt, có ngày nên kim.",
    "Ăn quả nhớ kẻ trồng cây.", "Một cây làm chẳng nên non.", "Đi một ngày đàng, học một sàng khôn.",
    "Lá lành đùm lá rách.", "Uống nước nhớ nguồn.", "Kiến tha lâu cũng đầy tổ.", "Học thầy không tày học bạn.")
private const val GOLD = 0xFFE9C46A.toInt()
private const val INK = 0xFF111827.toInt()
private const val MUTED = 0xFF6B7280.toInt()
private const val BORDER_GRAY = 0xFFE5E7EB.toInt()

fun weekday(d: LocalDate) = if (d.dayOfWeek.value == 7) "CHỦ NHẬT"
else listOf("HAI", "BA", "TƯ", "NĂM", "SÁU", "BẢY")[d.dayOfWeek.value - 1].let { "THỨ $it" }

/** Vẽ tờ lịch phong cách hiện đại phẳng. */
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
        r: RectF, clear: Boolean = false, fullBottom: Float = r.bottom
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
            c.drawRoundRect(r, round, round, paint(0x26000000))
            c.drawRoundRect(r, round, round, paint(0x99FFFFFF.toInt()).apply {
                style = Paint.Style.STROKE
                strokeWidth = w * 0.004f
            })
        } else {
            // Tờ lịch trắng phẳng đồng nhất, bỏ mảng tiêu đề đỏ đậm
            c.drawRoundRect(fullRect, round, round, paint(pal.paper))
            c.drawRoundRect(fullRect, round, round, paint(BORDER_GRAY).apply {
                style = Paint.Style.STROKE
                strokeWidth = w * 0.003f
            })
        }

        // Tiêu đề tháng in hoa giãn chữ tinh tế
        t("THÁNG ${d.monthValue}  •  ${d.year}", x, y(0.085f), w * 0.036f, pal.head, bold = true, spacing = 0.14f)

        val l = LunarCalendar.toLunar(d)
        val lunarBig = store.template == 1
        val full = LunarCalendar.toLunar(d.plusDays((30 - l.day).toLong())).day == 30
        val mainNumColor = if (!clear && d.dayOfWeek.value == 7) 0xFFB91C1C.toInt() else INK

        // Con số ngày cực lớn dùng Sans-Serif hiện đại
        t(if (lunarBig) "${l.day}" else "${d.dayOfMonth}", x, y(0.385f), w * 0.35f, mainNumColor, bold = true)
        t(
            if (lunarBig) "ÂM LỊCH THÁNG ${l.text.substringAfter('/')}" else weekday(d),
            x, y(0.468f), w * 0.048f, mainNumColor, w * 0.9f, bold = true, spacing = 0.08f
        )

        val note = store.events.firstOrNull { it.on(d) }?.name ?: LunarCalendar.holiday(d)
        t(
            note ?: "“${QUOTES[Math.floorMod(d.toEpochDay(), QUOTES.size.toLong()).toInt()]}”",
            x, y(0.535f), w * 0.038f, if (note != null) pal.head else MUTED, w * 0.88f
        )

        // Đường kẻ phân tách mảnh hiện đại
        c.drawLine(r.left + w * 0.07f, y(0.578f), r.right - w * 0.07f, y(0.578f), paint(BORDER_GRAY).apply {
            strokeWidth = w * 0.0025f
        })

        // Nhãn Pill Badge bo tròn bao quanh khối Âm lịch ở giữa
        if (!clear) {
            val pillW = w * 0.25f
            val pillH = h * 0.17f
            val pillRect = RectF(x - pillW / 2, y(0.602f), x + pillW / 2, y(0.602f) + pillH)
            val tintBg = (pal.head and 0x00FFFFFF) or 0x12000000
            c.drawRoundRect(pillRect, pillW * 0.22f, pillW * 0.22f, paint(tintBg))
        }

        val left = r.left + w * 0.18f
        val right = r.right - w * 0.18f
        val small = w * 0.038f
        val colW = w * 0.28f

        t("Tháng ${l.text.substringAfter('/')}", left, y(0.648f), small, MUTED, colW)
        t(if (full) "Tháng đủ" else "Tháng thiếu", left, y(0.696f), small, INK, colW, true)
        t("Năm ${LunarCalendar.canChiYear(l)}", left, y(0.744f), small, MUTED, colW)

        t(if (lunarBig) "DƯƠNG" else "ÂM LỊCH", x, y(0.644f), w * 0.030f, pal.head, bold = true, spacing = 0.08f)
        t(
            if (lunarBig) "${d.dayOfMonth}/${d.monthValue}" else "${l.day}",
            x, y(0.736f), w * 0.095f, pal.head, colW, true
        )

        t("Ngày ${LunarCalendar.canChiDay(d)}", right, y(0.648f), small, MUTED, colW)
        t("Tháng ${LunarCalendar.canChiMonth(l)}", right, y(0.696f), small, MUTED, colW)
        val isGoodDay = LunarCalendar.isGoodDay(d)
        t(
            if (isGoodDay) "Hoàng đạo" else "Hắc đạo",
            right, y(0.744f), small,
            if (!clear && isGoodDay) 0xFF15803D.toInt() else MUTED, colW, true
        )

        c.drawLine(r.left + w * 0.07f, y(0.782f), r.right - w * 0.07f, y(0.782f), paint(BORDER_GRAY).apply {
            strokeWidth = w * 0.0025f
        })

        val hours = LunarCalendar.goodHours(d).split(", ")
        t("GIỜ HOÀNG ĐẠO", x, y(0.828f), w * 0.032f, pal.head, bold = true, spacing = 0.1f)
        hours.chunked(3).forEachIndexed { i, row ->
            t(row.joinToString("  •  "), x, y(0.876f + i * 0.042f), w * 0.035f, INK, w * 0.90f)
        }
        t("Tiết ${LunarCalendar.solarTerm(d)}", x, y(0.972f), w * 0.034f, MUTED)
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
                gradient(0xFFB91C1C.toInt(), 0xFF5A0707.toInt())
                val glowY = if (store.center) h * 0.25f else h * 0.35f
                c.drawCircle(w / 2f, glowY, w * 0.42f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(w / 2f, glowY, w * 0.42f, 0x55FFD54F, 0x00FFD54F, Shader.TileMode.CLAMP)
                })
                val dot = paint(0x55FFE082)
                for (i in 0 until 35) {
                    val bx = (i * 397 % w).toFloat()
                    val by = (i * 911 % h).toFloat()
                    if (i % 4 == 0) drawBlossom(c, bx, by, w * 0.014f, 0x66FFD54F)
                    else c.drawCircle(bx, by, w * 0.005f, dot)
                }
            }
        }

        val sheetW = w * 0.76f
        val sheetH = if (store.minimal) sheetW * 0.48f else sheetW * 1.2f
        val top = if (store.center) (h - sheetH) / 2 + h * 0.06f else h * 0.9f - sheetH
        val x = w / 2f
        if (store.background == 0) {
            val chi = if (store.zodiac >= 0) store.zodiac
            else (LunarCalendar.toLunar(d).year + 8) % 12
            val side = w * 0.28f
            val art = BitmapFactory.decodeResource(context.resources, ZODIAC_ART[chi])
            val bottom = top - w * 0.02f
            c.drawBitmap(art, null, RectF(x - side / 2, bottom - side, x + side / 2, bottom),
                Paint(Paint.FILTER_BITMAP_FLAG))
        }
        val rect = RectF((w - sheetW) / 2, top, (w + sheetW) / 2, top + sheetH)
        if (!store.minimal) drawSheet(c, store, d, rect, store.clear) else {
            val l = LunarCalendar.toLunar(d)
            if (!store.clear) {
                c.drawRoundRect(rect, w * 0.045f, w * 0.045f, paint(pal.head))
                c.drawRoundRect(rect, w * 0.045f, w * 0.045f, paint(0x66E9C46A).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = w * 0.004f
                })
            } else {
                val tintColor = (pal.head and 0x00FFFFFF) or 0x4D000000
                c.drawRoundRect(rect, w * 0.045f, w * 0.045f, paint(tintColor))
                c.drawRoundRect(rect, w * 0.045f, w * 0.045f, paint(0x88FFFFFF.toInt()).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = w * 0.003f
                })
            }
            listOf(rect.left + sheetW * 0.26f, rect.right - sheetW * 0.26f).forEachIndexed { i, cx ->
                val color = if (i == 0) Color.WHITE else GOLD
                c.text(if (i == 0) "DƯƠNG LỊCH" else "ÂM LỊCH", cx, top + sheetH * 0.2f, w * 0.028f, color, shadow = true, spacing = 0.08f)
                c.text("${if (i == 0) d.dayOfMonth else l.day}", cx, top + sheetH * 0.55f, w * 0.14f, color, bold = true, shadow = true)
                c.text("Tháng ${if (i == 0) "${d.monthValue}" else l.text.substringAfter('/')}",
                    cx, top + sheetH * 0.72f, w * 0.035f, color, bold = true, shadow = true)
                c.text(if (i == 0) weekday(d) else "Năm ${LunarCalendar.canChiYear(l)}",
                    cx, top + sheetH * 0.87f, w * 0.03f, color, sheetW * 0.45f, shadow = true)
            }
            c.drawRect(x - 1, top + sheetH * 0.15f, x + 1, top + sheetH * 0.85f, paint(0x66FFFFFF))
        }
        return bmp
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
