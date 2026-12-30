/** Vẽ đèn lồng đỏ Tết treo ở góc trên. */
    private fun drawLantern(c: Canvas, cx: Float, topY: Float, radius: Float) {
        // Dây treo từ mép trên
        c.drawLine(cx, 0f, cx, topY, paint(0xCCE9C46A.toInt()).apply { strokeWidth = radius * 0.08f })
        val bodyTop = topY + radius * 0.15f
        val bodyBottom = bodyTop + radius * 1.45f
        val rect = RectF(cx - radius, bodyTop, cx + radius, bodyBottom)

        // Thân đèn lồng đỏ cam chuyển sắc + nan vàng
        c.drawOval(rect, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(cx, rect.centerY(), radius * 1.2f, 0xFFFF5252.toInt(), 0xFF8E0000.toInt(), Shader.TileMode.CLAMP)
        })
        val ribPaint = paint(0x88FFD54F).apply {
            style = Paint.Style.STROKE
            strokeWidth = radius * 0.05f
        }
        c.drawOval(RectF(cx - radius * 0.55f, bodyTop, cx + radius * 0.55f, bodyBottom), ribPaint)
        c.drawOval(rect, ribPaint)

        // Chụp đèn vàng trên & dưới
        val capW = radius * 0.55f
        val capH = radius * 0.18f
        c.drawRoundRect(RectF(cx - capW, bodyTop - capH * 0.5f, cx + capW, bodyTop + capH * 0.5f), 4f, 4f, paint(GOLD))
        c.drawRoundRect(RectF(cx - capW, bodyBottom - capH * 0.5f, cx + capW, bodyBottom + capH * 0.5f), 4f, 4f, paint(GOLD))

        // Tua rua vàng rủ xuống
        val tasselPaint = paint(0xCCFFD54F.toInt()).apply { strokeWidth = radius * 0.05f }
        for (i in -2..2) {
            c.drawLine(
                cx + i * radius * 0.12f,
                bodyBottom + capH * 0.5f,
                cx + i * radius * 0.16f,
                bodyBottom + radius * 0.85f,
                tasselPaint
            )
        }
    }

    /** Vẽ pháo hoa tia vàng mảnh. */
    private fun drawFirework(c: Canvas, cx: Float, cy: Float, maxR: Float, color: Int) {
        val p = paint(color).apply {
            strokeCap = Paint.Cap.ROUND
            strokeWidth = maxR * 0.035f
        }
        for (i in 0 until 16) {
            val a = Math.toRadians(i * 22.5)
            val r1 = maxR * 0.25f
            val r2 = if (i % 2 == 0) maxR else maxR * 0.72f
            c.drawLine(
                cx + (cos(a) * r1).toFloat(),
                cy + (sin(a) * r1).toFloat(),
                cx + (cos(a) * r2).toFloat(),
                cy + (sin(a) * r2).toFloat(),
                p
            )
        }
    }

    /** Vẽ mây cát tường uốn lượn nhẹ hai bên linh vật. */
    private fun drawLuckyCloud(c: Canvas, cx: Float, cy: Float, scale: Float, flip: Boolean) {
        val dir = if (flip) -1f else 1f
        val p = paint(0x33FFD54F)
        c.drawCircle(cx, cy, scale * 0.35f, p)
        c.drawCircle(cx + dir * scale * 0.28f, cy + scale * 0.06f, scale * 0.26f, p)
        c.drawCircle(cx - dir * scale * 0.25f, cy + scale * 0.08f, scale * 0.22f, p)
        c.drawRoundRect(
            RectF(cx - scale * 0.55f, cy + scale * 0.08f, cx + scale * 0.55f, cy + scale * 0.26f),
            scale * 0.1f, scale * 0.1f, p
        )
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
                // 1. Nền đỏ nhung lễ hội chuyển sắc sâu
                gradient(0xFFB71C1C.toInt(), 0xFF3E0404.toInt())

                // 2. Pháo hoa kim tuyến tỏa nhẹ ở tầng nền
                drawFirework(c, w * 0.22f, h * 0.20f, w * 0.11f, 0x28FFD54F)
                drawFirework(c, w * 0.80f, h * 0.24f, w * 0.09f, 0x24FFE082)
                drawFirework(c, w * 0.16f, h * 0.52f, w * 0.08f, 0x1EFFD54F)

                // 3. Đèn lồng đỏ treo cân đối hai bên góc trên
                drawLantern(c, w * 0.13f, h * 0.045f, w * 0.048f)
                drawLantern(c, w * 0.87f, h * 0.065f, w * 0.042f)

                // 4. Hoa mai vàng, hoa đào hồng & cánh hoa bay theo gió tạo chiều sâu
                val dot = paint(0x55FFE082)
                for (i in 0 until 42) {
                    val bx = ((i * 397 + 73) % w).toFloat()
                    val by = ((i * 911 + 131) % h).toFloat()
                    when {
                        i % 7 == 0 -> drawBlossom(c, bx, by, w * 0.017f, 0x77FFD54F) // Hoa mai vàng
                        i % 9 == 0 -> drawBlossom(c, bx, by, w * 0.015f, 0x66F48FB1) // Hoa đào hồng
                        i % 3 == 0 -> {
                            // Cánh hoa bay nghiêng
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

        val sheetW = w * 0.76f
        val sheetH = if (store.minimal) sheetW * 0.48f else sheetW * 1.2f
        val top = if (store.center) (h - sheetH) / 2 + h * 0.07f else h * 0.9f - sheetH
        val x = w / 2f
        if (store.background == 0) {
            val chi = if (store.zodiac >= 0) store.zodiac
            else (LunarCalendar.toLunar(d).year + 8) % 12
            val side = w * 0.34f
            val bottom = top - w * 0.015f
            val mascotCenterY = bottom - side * 0.5f

            // Hào quang vàng kim & vòng tròn hoa văn cổ điển sau lưng linh vật
            c.drawCircle(x, mascotCenterY, side * 0.85f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(x, mascotCenterY, side * 0.85f, 0x66FFD54F, 0x00FFD54F, Shader.TileMode.CLAMP)
            })
            val auraRing = paint(0x33FFD54F).apply {
                style = Paint.Style.STROKE
                strokeWidth = w * 0.004f
            }
            c.drawCircle(x, mascotCenterY, side * 0.56f, auraRing)
            c.drawCircle(x, mascotCenterY, side * 0.63f, auraRing.apply { strokeWidth = w * 0.002f })

            // Mây cát tường uốn lượn hai bên linh vật
            drawLuckyCloud(c, x - side * 0.62f, bottom - side * 0.22f, side * 0.36f, flip = false)
            drawLuckyCloud(c, x + side * 0.62f, bottom - side * 0.26f, side * 0.34f, flip = true)

            // Vẽ linh vật Con giáp
            val art = BitmapFactory.decodeResource(context.resources, ZODIAC_ART[chi])
            c.drawBitmap(
                art, null,
                RectF(x - side / 2, bottom - side, x + side / 2, bottom),
                Paint(Paint.FILTER_BITMAP_FLAG)
            )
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
