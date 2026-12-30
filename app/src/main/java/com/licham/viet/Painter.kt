package com.licham.viet

import android.content.Context
import android.graphics.*
import java.io.File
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
val SHEET_BGS = listOf("Mặc định", "Hoa đào", "Hoa mai", "Trống đồng", "Ảnh của bạn")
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
    fun getSheetBg(context: Context): Int =
        context.getSharedPreferences("sheet_bg_prefs", Context.MODE_PRIVATE).getInt("sheet_bg_mode", 0)

    fun setSheetBg(context: Context, mode: Int) {
        context.getSharedPreferences("sheet_bg_prefs", Context.MODE_PRIVATE)
            .edit().putInt("sheet_bg_mode", mode).apply()
    }

    fun sheetPhotoFile(context: Context): File = File(context.filesDir, "custom_sheet_bg.jpg")

    private fun paint(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

    private fun Canvas.text(s: String, x: Float, y: Float, size: Float, color: Int,
                            maxW: Float = 10000f, bold: Boolean = false, shadow: Boolean = false,
                            softHalo: Boolean = false) {
        val p = paint(color).apply {
            textSize = size
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
        }
        if (shadow) p.setShadowLayer(size * 0.12f, 0f, size * 0.04f, 0xCC000000.toInt())
        else if (softHalo) p.setShadowLayer(size * 0.08f, 0f, 0f, 0xDDFFFFFF.toInt())
        val width = p.measureText(s)
        if (width > maxW) p.textSize = size * maxW / width
        drawText(s, x, y, p)
    }

    private fun drawBlossom(c: Canvas, cx: Float, cy: Float, radius: Float, petalColor: Int, centerColor: Int = 0xCCB71C1C.toInt()) {
        val p = paint(petalColor)
        for (i in 0 until 5) {
            val angle = Math.toRadians((i * 72 - 90).toDouble())
            val px = cx + (cos(angle) * radius * 0.85).toFloat()
            val py = cy + (sin(angle) * radius * 0.85).toFloat()
            c.drawCircle(px, py, radius * 0.56f, p)
        }
        c.drawCircle(cx, cy, radius * 0.30f, paint(centerColor))
    }

    /** Vẽ cành đào nghệ thuật chi tiết + vầng mặt trời đỏ giống ảnh mẫu 3. */
    private fun drawDetailedPeachBranch(c: Canvas, r: RectF) {
        val w = r.width()
        val h = r.height()
        fun px(f: Float) = r.left + w * f
        fun py(f: Float) = r.top + h * f

        // 1. Vầng mặt trời đỏ góc phải trên
        val sunX = px(0.79f)
        val sunY = py(0.225f)
        val sunR = w * 0.052f
        c.drawCircle(sunX, sunY, sunR, paint(0xA8C64B58.toInt()))
        c.drawCircle(sunX - sunR * 0.25f, sunY + sunR * 0.2f, sunR * 0.65f, paint(0x33F8BBD0))

        // 2. Thân và cành đào uốn lượn bằng nét mực tàu
        val branchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xE61F1818.toInt()
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        // Thân chính từ mép trái vươn chéo lên
        val mainTrunk = android.graphics.Path().apply {
            moveTo(px(-0.02f), py(0.35f))
            cubicTo(px(0.08f), py(0.32f), px(0.14f), py(0.25f), px(0.22f), py(0.20f))
            quadTo(px(0.27f), py(0.17f), px(0.31f), py(0.16f))
        }
        branchPaint.strokeWidth = w * 0.015f
        c.drawPath(mainTrunk, branchPaint)

        // Nhánh phụ hướng lên trên
        val upperTwig = android.graphics.Path().apply {
            moveTo(px(0.15f), py(0.24f))
            quadTo(px(0.16f), py(0.19f), px(0.14f), py(0.155f))
        }
        branchPaint.strokeWidth = w * 0.007f
        c.drawPath(upperTwig, branchPaint)

        // Nhánh phụ rủ xuống
        val lowerTwig = android.graphics.Path().apply {
            moveTo(px(0.11f), py(0.285f))
            quadTo(px(0.17f), py(0.31f), px(0.23f), py(0.335f))
        }
        branchPaint.strokeWidth = w * 0.0065f
        c.drawPath(lowerTwig, branchPaint)

        // Nhánh nhỏ vươn sang phải (gần số ngày & mặt trời)
        val rightTwig = android.graphics.Path().apply {
            moveTo(px(0.68f), py(0.31f))
            quadTo(px(0.76f), py(0.285f), px(0.84f), py(0.275f))
        }
        branchPaint.strokeWidth = w * 0.006f
        c.drawPath(rightTwig, branchPaint)

        // 3. Các bông hoa đào hồng phấn & nhụy đỏ thẫm nở dọc cành
        val blossoms = listOf(
            Triple(0.14f, 0.16f, 0.017f),
            Triple(0.21f, 0.20f, 0.021f),
            Triple(0.26f, 0.18f, 0.015f),
            Triple(0.10f, 0.25f, 0.019f),
            Triple(0.17f, 0.26f, 0.022f),
            Triple(0.06f, 0.31f, 0.018f),
            Triple(0.14f, 0.31f, 0.016f),
            Triple(0.22f, 0.33f, 0.018f),
            Triple(0.71f, 0.31f, 0.019f),
            Triple(0.78f, 0.29f, 0.016f)
        )
        blossoms.forEach { (fx, fy, fr) ->
            drawBlossom(c, px(fx), py(fy), w * fr, 0xD9F48FB1.toInt(), 0xE6880E4F.toInt())
        }

        // 4. Các nụ hoa đào nhỏ xinh
        val buds = listOf(
            0.30f to 0.16f, 0.19f to 0.145f, 0.25f to 0.345f,
            0.83f to 0.275f, 0.75f to 0.325f, 0.67f to 0.295f
        )
        buds.forEach { (bx, by) ->
            c.drawCircle(px(bx), py(by), w * 0.007f, paint(0xD9EC407A.toInt()))
        }
    }

    private fun drawSheetPattern(c: Canvas, context: Context, r: RectF, bodyTop: Float, mode: Int) {
        val w = r.width()
        val h = r.height()
        val x = r.centerX()
        fun y(f: Float) = r.top + h * f

        c.save()
        c.clipRect(r.left, bodyTop, r.right, r.bottom)
        when (mode) {
            1 -> drawDetailedPeachBranch(c, r)
            2 -> { // Hoa mai vàng
                val spots = listOf(
                    Triple(0.12f, 0.18f, 0.026f), Triple(0.88f, 0.22f, 0.024f),
                    Triple(0.18f, 0.44f, 0.020f), Triple(0.84f, 0.48f, 0.022f),
                    Triple(0.15f, 0.80f, 0.022f), Triple(0.85f, 0.85f, 0.024f)
                )
                spots.forEach { (fx, fy, fr) ->
                    drawBlossom(c, r.left + w * fx, y(fy), w * fr, 0x88FFD54F.toInt(), 0x99E65100.toInt())
                }
            }
            3 -> { // Trống đồng chìm
                val strokePaint = paint(0x26D4AF37).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = w * 0.008f
                }
                val cy = y(0.36f)
                listOf(0.16f, 0.22f, 0.28f, 0.34f).forEach { rad ->
                    c.drawCircle(x, cy, w * rad, strokePaint)
                }
                for (i in 0 until 16) {
                    val a = Math.toRadians(i * 22.5)
                    c.drawLine(
                        x + (cos(a) * w * 0.22f).toFloat(),
                        cy + (sin(a) * w * 0.22f).toFloat(),
                        x + (cos(a) * w * 0.28f).toFloat(),
                        cy + (sin(a) * w * 0.28f).toFloat(),
                        strokePaint
                    )
                }
            }
            4 -> { // Ảnh tùy chọn của người dùng: rõ nét & phủ full tờ lịch
                val bmp = decodeFile(sheetPhotoFile(context), max(w.toInt(), h.toInt()))
                if (bmp != null) {
                    val bodyH = r.bottom - bodyTop
                    val s = max(w / bmp.width, bodyH / bmp.height)
                    val dx = (w - bmp.width * s) / 2f
                    val dy = (bodyH - bmp.height * s) / 2f
                    c.drawBitmap(
                        bmp, null,
                        RectF(r.left + dx, bodyTop + dy, r.right - dx, r.bottom - dy),
                        Paint(Paint.FILTER_BITMAP_FLAG)
                    )
                    // Lớp phủ sáng rất nhẹ (32%) để ảnh rõ nét như ảnh mẫu thứ 2 mà chữ vẫn dễ đọc
                    c.drawRect(r.left, bodyTop, r.right, r.bottom, paint(0x52FFFDF8.toInt()))
                }
            }
        }
        c.restore()
    }

    /**
     * Một tờ lịch đơn lẻ.
     * Khi includeButtonArea = true (dùng trên màn hình chính), chiều cao mở rộng thêm 13%
     * để ảnh nền/hoa văn phủ liền mạch xuống cả phần chứa nút "Xem chi tiết".
     */
    fun sheet(context: Context, d: LocalDate, width: Int, includeButtonArea: Boolean = false): Bitmap {
        val store = Store(context)
        val baseH = width * 6 / 5
        val totalH = if (includeButtonArea) (baseH * 1.13f).toInt() else baseH
        val bmp = Bitmap.createBitmap(width, totalH, Bitmap.Config.ARGB_8888)
        drawSheet(
            Canvas(bmp), context, store, d,
            r = RectF(0f, 0f, width.toFloat(), baseH.toFloat()),
            fullBottom = totalH.toFloat(),
            flatBottom = includeButtonArea
        )
        return bmp
    }

    private fun drawSheet(
        c: Canvas, context: Context, store: Store, d: LocalDate,
        r: RectF, clear: Boolean = false, flatBottom: Boolean = false,
        fullBottom: Float = r.bottom
    ) {
        val pal = PALETTES[store.theme.coerceIn(PALETTES.indices)]
        val sheetBgMode = getSheetBg(context)
        val hasCustomPhoto = sheetBgMode == 4 && sheetPhotoFile(context).exists()
        val w = r.width()
        val h = r.height()
        val x = r.centerX()
        fun y(f: Float) = r.top + h * f
        fun t(s: String, tx: Float, ty: Float, size: Float, color: Int, maxW: Float = 10000f, bold: Boolean = false) =
            c.text(
                s, tx, ty, size,
                if (!clear) color else if (color == pal.head) GOLD else Color.WHITE,
                maxW, bold, clear, softHalo = !clear && hasCustomPhoto
            )
        val round = w * 0.045f
        val fullRect = RectF(r.left, r.top, r.right, fullBottom)
        if (clear) {
            c.drawRoundRect(r, round, round, paint(0x26000000))
            c.drawRoundRect(r, round, round, paint(0x99FFFFFF.toInt()).apply {
                style = Paint.Style.STROKE
                strokeWidth = w * 0.004f
            })
        } else {
            c.drawRoundRect(fullRect, round, round, paint(pal.head))
            c.drawRoundRect(RectF(r.left, y(0.1f), r.right, fullBottom), round, round, paint(pal.paper))
            c.drawRect(r.left, y(0.1f), r.right, y(0.14f), paint(pal.paper))

            if (sheetBgMode > 0) {
                val clipPath = android.graphics.Path().apply {
                    addRoundRect(RectF(r.left, y(0.1f), r.right, fullBottom), round, round, android.graphics.Path.Direction.CW)
                }
                c.save()
                c.clipPath(clipPath)
                drawSheetPattern(c, context, fullRect, y(0.1f), sheetBgMode)
                c.restore()
            }

            val goldLine = paint(0x66D4AF37).apply {
                style = Paint.Style.STROKE
                strokeWidth = w * 0.005f
            }
            c.drawLine(r.left + w * 0.03f, y(0.102f), r.right - w * 0.03f, y(0.102f), goldLine)

            if (sheetBgMode == 0) {
                val watermark = paint(0x14D4AF37).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = w * 0.012f
                }
                c.drawCircle(x, y(0.32f), w * 0.23f, watermark)
                drawBlossom(c, r.left + w * 0.08f, y(0.155f), w * 0.018f, 0x99FBC02D.toInt())
                drawBlossom(c, r.right - w * 0.08f, y(0.155f), w * 0.018f, 0x99FBC02D.toInt())
            }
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
            x, y(0.545f), w * 0.044f, if (note != null) pal.head else Color.DKGRAY, w * 0.9f)
        c.drawRect(r.left + w * 0.04f, y(0.58f), r.right - w * 0.04f, y(0.582f), paint(0x66888888))

        val left = r.left + w * 0.17f
        val right = r.right - w * 0.17f
        val small = w * 0.042f
        val colW = w * 0.3f
        t("Tháng ${l.text.substringAfter('/')}", left, y(0.645f), small, INK, colW)
        t(if (full) "Đủ" else "Thiếu", left, y(0.695f), small, INK, colW, true)
        t("Năm ${LunarCalendar.canChiYear(l)}", left, y(0.745f), small, INK, colW)
        t(if (lunarBig) "DƯƠNG LỊCH" else "ÂM LỊCH", x, y(0.645f), w * 0.036f, Color.DKGRAY)
        t(if (lunarBig) "${d.dayOfMonth}/${d.monthValue}" else "${l.day}", x, y(0.74f),
            w * 0.11f, pal.head, colW, true)
        t("Ngày ${LunarCalendar.canChiDay(d)}", right, y(0.645f), small, INK, colW)
        t("Tháng ${LunarCalendar.canChiMonth(l)}", right, y(0.695f), small, INK, colW)
        t(weekday(d), right, y(0.745f), small, INK, colW, true)

        val hours = LunarCalendar.goodHours(d).split(", ")
        t("Giờ hoàng đạo", x, y(0.825f), small, pal.head, bold = true)
        hours.chunked(3).forEachIndexed { i, row ->
            t(row.joinToString("  •  "), x, y(0.875f + i * 0.042f), w * 0.037f, INK, w * 0.92f)
        }
        t("Tiết ${LunarCalendar.solarTerm(d)}", x, y(0.975f), w * 0.037f, Color.DKGRAY)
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
        val photo = if (store.background == 3) decodeFile(store.photo, max(w, h)) else null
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
        if (!store.minimal) drawSheet(c, context, store, d, rect, store.clear) else {
            val l = LunarCalendar.toLunar(d)
            if (!store.clear) {
                c.drawRoundRect(rect, w * 0.04f, w * 0.04f, paint(pal.head))
                c.drawRoundRect(rect, w * 0.04f, w * 0.04f, paint(0x66E9C46A).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = w * 0.004f
                })
            } else {
                val tintColor = (pal.head and 0x00FFFFFF) or 0x4D000000
                c.drawRoundRect(rect, w * 0.04f, w * 0.04f, paint(tintColor))
                c.drawRoundRect(rect, w * 0.04f, w * 0.04f, paint(0x88FFFFFF.toInt()).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = w * 0.003f
                })
            }
            listOf(rect.left + sheetW * 0.26f, rect.right - sheetW * 0.26f).forEachIndexed { i, cx ->
                val color = if (i == 0) Color.WHITE else GOLD
                c.text(if (i == 0) "DƯƠNG LỊCH" else "ÂM LỊCH", cx, top + sheetH * 0.2f, w * 0.028f, color, shadow = true)
                c.text("${if (i == 0) d.dayOfMonth else l.day}", cx, top + sheetH * 0.55f, w * 0.14f, color, bold = true, shadow = true)
                c.text("Tháng ${if (i == 0) "${d.monthValue}" else l.text.substringAfter('/')}",
                    cx, top + sheetH * 0.72f, w * 0.035f, color, bold = true, shadow = true)
                c.text(if (i == 0) weekday(d) else "Năm ${LunarCalendar.canChiYear(l)}",
                    cx, top + sheetH * 0.87f, w * 0.03f, color, sheetW * 0.45f, shadow = true)
            }
            c.drawRect(x - 1, top + sheetH * 0.15f, x + 1, top + sheetH * 0.85f, paint(0x88FFFFFF.toInt()))
        }
        return bmp
    }

    private fun decodeFile(file: File, target: Int): Bitmap? {
        if (!file.exists()) return null
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, o)
        var sample = 1
        while (max(o.outWidth, o.outHeight) / (sample * 2) >= target) sample *= 2
        return BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
    }
}
