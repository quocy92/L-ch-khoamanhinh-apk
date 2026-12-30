package com.licham.viet

import android.content.Context
import android.graphics.*
import java.time.LocalDate
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

class Palette(val name: String, val head: Int, val deep: Int, val paper: Int)

val PALETTES = listOf(
    Palette("Đỏ son", 0xFFC62828.toInt(), 0xFF5D0B0B.toInt(), 0xFFFFFCF5.toInt()),
    Palette("Đỏ Tết", 0xFFB71C1C.toInt(), 0xFF7F1010.toInt(), 0xFFFFE9A8.toInt()),
    Palette("Đêm", 0xFF2B2F36.toInt(), 0xFF0E1013.toInt(), 0xFFF2F2F2.toInt()),
    Palette("Giấy dó", 0xFF5D4037.toInt(), 0xFF2E1C16.toInt(), 0xFFF3E8D3.toInt()),
    Palette("Ngọc bích", 0xFF1B5E46.toInt(), 0xFF082A20.toInt(), 0xFFF0F8F4.toInt()),
    Palette("Biển", 0xFF1C3664.toInt(), 0xFF07142B.toInt(), 0xFFF0F5FC.toInt()),
    Palette("Hoa đào", 0xFFD4607A.toInt(), 0xFF7A2A41.toInt(), 0xFFFFF3F6.toInt()),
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
private const val INK = 0xFF1E1E1E.toInt()

fun weekday(d: LocalDate) = if (d.dayOfWeek.value == 7) "CHỦ NHẬT"
else listOf("HAI", "BA", "TƯ", "NĂM", "SÁU", "BẢY")[d.dayOfWeek.value - 1].let { "THỨ $it" }

/** Vẽ tờ lịch: dùng chung cho xem trước và hình nền khoá để hai nơi giống nhau. */
object Painter {
    private fun paint(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

    private fun Canvas.text(s: String, x: Float, y: Float, size: Float, color: Int,
                            maxW: Float = 10000f, bold: Boolean = false, shadow: Boolean = false) {
        val p = paint(color).apply {
            textSize = size
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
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

    /** Một tờ lịch đơn lẻ, tỉ lệ rộng:cao = 5:6. */
    fun sheet(context: Context, d: LocalDate, width: Int, flatBottom: Boolean = false): Bitmap {
        val store = Store(context)
        val bmp = Bitmap.createBitmap(width, width * 6 / 5, Bitmap.Config.ARGB_8888)
        drawSheet(Canvas(bmp), store, d, RectF(0f, 0f, width.toFloat(), bmp.height.toFloat()), flatBottom = flatBottom)
        return bmp
    }

    private fun drawSheet(c: Canvas, store: Store, d: LocalDate, r: RectF, clear: Boolean = false, flatBottom: Boolean = false) {
        val pal = PALETTES[store.theme.coerceIn(PALETTES.indices)]
        val w = r.width()
        val h = r.height()
        val x = r.centerX()
        fun y(f: Float) = r.top + h * f
        // Kiểu trong suốt: chữ trắng/vàng có bóng để đọc được trên mọi ảnh nền
        fun t(s: String, tx: Float, ty: Float, size: Float, color: Int, maxW: Float = 10000f, bold: Boolean = false) =
            c.text(s, tx, ty, size, if (!clear) color else if (color == pal.head) GOLD else Color.WHITE,
                maxW, bold, clear)
        val round = w * 0.045f
        if (clear) {
            c.drawRoundRect(r, round, round, paint(0x26000000))
            c.drawRoundRect(r, round, round, paint(0x99FFFFFF.toInt()).apply {
                style = Paint.Style.STROKE
                strokeWidth = w * 0.004f
            })
        } else {
            if (flatBottom) {
                c.drawRect(r.left, y(0.05f), r.right, r.bottom, paint(pal.paper))
                c.drawRoundRect(RectF(r.left, r.top, r.right, y(0.14f)), round, round, paint(pal.head))
                c.drawRect(r.left, y(0.1f), r.right, y(0.14f), paint(pal.paper))
            } else {
                c.drawRoundRect(r, round, round, paint(pal.head))
                c.drawRoundRect(RectF(r.left, y(0.1f), r.right, r.bottom), round, round, paint(pal.paper))
                c.drawRect(r.left, y(0.1f), r.right, y(0.14f), paint(pal.paper))
            }

            // Chỉ vàng kim & hoa văn Tết chìm nhẹ trên tờ lịch
            val goldLine = paint(0x66D4AF37).apply {
                style = Paint.Style.STROKE
                strokeWidth = w * 0.005f
            }
            c.drawLine(r.left + w * 0.03f, y(0.102f), r.right - w * 0.03f, y(0.102f), goldLine)

            val watermark = paint(0x14D4AF37).apply {
                style = Paint.Style.STROKE
                strokeWidth = w * 0.012f
            }
            c.drawCircle(x, y(0.32f), w * 0.23f, watermark)
            c.drawCircle(x, y(0.32f), w * 0.19f, watermark.apply { strokeWidth = w * 0.004f })

            drawBlossom(c, r.left + w * 0.08f, y(0.155f), w * 0.018f, 0x99FBC02D.toInt())
            drawBlossom(c, r.right - w * 0.08f, y(0.155f), w * 0.018f, 0x99FBC02D.toInt())
        }
        t("THÁNG ${d.monthValue}  •  ${d.year}", x, y(0.068f), w * 0.05f, Color.WHITE, bold = true)

        val l = LunarCalendar.toLunar(d)
        val lunarBig = store.template == 1
        val full = LunarCalendar.toLunar(d.plusDays((30 - l.day).toLong())).day == 30
        t(if (lunarBig) "${l.day}" else "${d.dayOfMonth}", x, y(0.39f), w * 0.34f, INK, bold = true)
        t(if (lunarBig) "Âm lịch tháng ${l.text.substringAfter('/')}" else weekday(d),
            x, y(0.475f), w * 0.065f, INK, w * 0.9f, true)
        val note = store.events.firstOrNull { it.on(d) }?.name ?: LunarCalendar.holiday(d)
        t(note ?: "“${QUOTES[Math.floorMod(d.toEpochDay(), QUOTES.size.toLong()).toInt()]}”",
            x, y(0.545f), w * 0.044f, if (note != null) pal.head else Color.GRAY, w * 0.9f)
        c.drawRect(r.left + w * 0.04f, y(0.58f), r.right - w * 0.04f, y(0.582f), paint(Color.LTGRAY))

        val left = r.left + w * 0.17f
        val right = r.right - w * 0.17f
        val small = w * 0.042f
        val colW = w * 0.3f
        t("Tháng ${l.text.substringAfter('/')}", left, y(0.645f), small, Color.DKGRAY, colW)
        t(if (full) "Đủ" else "Thiếu", left, y(0.695f), small, INK, colW, true)
        t("Năm ${LunarCalendar.canChiYear(l)}", left, y(0.745f), small, Color.DKGRAY, colW)
        t(if (lunarBig) "DƯƠNG LỊCH" else "ÂM LỊCH", x, y(0.645f), w * 0.036f, Color.GRAY)
        t(if (lunarBig) "${d.dayOfMonth}/${d.monthValue}" else "${l.day}", x, y(0.74f),
            w * 0.11f, pal.head, colW, true)
        t("Ngày ${LunarCalendar.canChiDay(d)}", right, y(0.645f), small, Color.DKGRAY, colW)
        t("Tháng ${LunarCalendar.canChiMonth(l)}", right, y(0.695f), small, Color.DKGRAY, colW)
        t(weekday(d), right, y(0.745f), small, INK, colW, true)

        val hours = LunarCalendar.goodHours(d).split(", ")
        t("Giờ hoàng đạo", x, y(0.825f), small, pal.head, bold = true)
        hours.chunked(3).forEachIndexed { i, row ->
            t(row.joinToString("  •  "), x, y(0.875f + i * 0.042f), w * 0.037f, Color.DKGRAY, w * 0.92f)
        }
        t("Tiết ${LunarCalendar.solarTerm(d)}", x, y(0.975f), w * 0.037f, Color.GRAY)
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
                gradient(0xFFC62828.toInt(), 0xFF5A0707.toInt())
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
            if (!store.clear) c.drawRoundRect(rect, w * 0.04f, w * 0.04f, paint(0x88000000.toInt()))
            listOf(rect.left + sheetW * 0.26f, rect.right - sheetW * 0.26f).forEachIndexed { i, cx ->
                val color = if (i == 0) Color.WHITE else GOLD
                c.text(if (i == 0) "DƯƠNG LỊCH" else "ÂM LỊCH", cx, top + sheetH * 0.2f, w * 0.028f, color, shadow = store.clear)
                c.text("${if (i == 0) d.dayOfMonth else l.day}", cx, top + sheetH * 0.55f, w * 0.14f, color, bold = true, shadow = store.clear)
                c.text("Tháng ${if (i == 0) "${d.monthValue}" else l.text.substringAfter('/')}",
                    cx, top + sheetH * 0.72f, w * 0.035f, color, bold = true, shadow = store.clear)
                c.text(if (i == 0) weekday(d) else "Năm ${LunarCalendar.canChiYear(l)}",
                    cx, top + sheetH * 0.87f, w * 0.03f, color, sheetW * 0.45f, shadow = store.clear)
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
