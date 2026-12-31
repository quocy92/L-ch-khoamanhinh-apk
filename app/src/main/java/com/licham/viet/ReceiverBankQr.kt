package com.licham.viet

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import java.io.File
import java.io.FileOutputStream

data class BankQrConfig(
    val bankCode: String,
    val accountNumber: String,
    val accountHolder: String,
    val rawQrValue: String = ""
)

class ReceiverBankQr : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { updateAppWidget(context, appWidgetManager, it) }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle
    ) {
        updateAppWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        private const val PREFS_NAME = "lich_viet_bank_qr_prefs"
        private const val QR_FRAME_FILE = "bank_qr_framed.png"

        fun decodeBitmapFromUri(context: Context, uri: Uri): Bitmap? {
            return try {
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            } catch (_: Exception) {
                null
            }
        }

        /**
         * Tự cắt vùng trung tâm vuông và dựng lại ảnh QR vừa khít khung (không giữ nguyên ảnh album).
         */
        fun buildFramedQrBitmap(source: Bitmap, targetSize: Int = 320): Bitmap {
            val side = minOf(source.width, source.height)
            val left = (source.width - side) / 2
            val top = (source.height - side) / 2
            val cropped = Bitmap.createBitmap(source, left, top, side, side)

            val output = Bitmap.createBitmap(targetSize, targetSize, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(output)
            canvas.drawColor(Color.WHITE)

            val pad = (targetSize * 0.08f).toInt()
            val dst = Rect(pad, pad, targetSize - pad, targetSize - pad)
            val scaled = Bitmap.createScaledBitmap(cropped, dst.width(), dst.height(), false)
            canvas.drawBitmap(scaled, null, dst, Paint(Paint.FILTER_BITMAP_FLAG))

            val borderPaint = Paint().apply {
                color = Color.parseColor("#E5E7EB")
                style = Paint.Style.STROKE
                strokeWidth = 3f
            }
            canvas.drawRect(1.5f, 1.5f, targetSize - 1.5f, targetSize - 1.5f, borderPaint)

            if (cropped != source) cropped.recycle()
            scaled.recycle()
            return output
        }

        fun saveFramedQrBitmap(context: Context, source: Bitmap) {
            val framed = buildFramedQrBitmap(source)
            val file = File(context.filesDir, QR_FRAME_FILE)
            FileOutputStream(file).use { out ->
                framed.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
        }

        fun loadFramedQrBitmap(context: Context): Bitmap? {
            val file = File(context.filesDir, QR_FRAME_FILE)
            if (!file.exists()) return null
            return BitmapFactory.decodeFile(file.absolutePath)
        }

        fun parseQrPayload(raw: String, current: BankQrConfig): BankQrConfig {
            var bank = current.bankCode
            var acc = current.accountNumber
            var holder = current.accountHolder

            val knownBanks = listOf(
                "970436" to "VCB",
                "970415" to "ICB",
                "970418" to "BIDV",
                "970405" to "VBA",
                "970422" to "MB",
                "970407" to "TCB",
                "970432" to "VPB",
                "970423" to "TPB",
                "970416" to "ACB"
            )
            knownBanks.forEach { (bin, code) ->
                if (raw.contains(bin)) bank = code
            }

            val digitsMatch = Regex("(?:00|01)([0-9]{6,19})").find(raw)
            if (digitsMatch != null) {
                acc = digitsMatch.groupValues[1]
            }

            // Tách tên chủ tài khoản nếu có trong chuỗi QR (VD: NAME=... hoặc tag 59/holder)
            val nameRegex = Regex("(?:NAME=|HOLDER=|59[0-9]{2})([A-ZÀ-Ỹa-zà-ỹ ]{3,40})")
            val nameMatch = nameRegex.find(raw)
            if (nameMatch != null) {
                holder = nameMatch.groupValues[1].trim().uppercase()
            }

            return current.copy(
                bankCode = bank,
                accountNumber = acc,
                accountHolder = holder,
                rawQrValue = raw
            )
        }

        fun saveConfig(context: Context, config: BankQrConfig) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().apply {
                putString("bank_code", config.bankCode.trim())
                putString("account_number", config.accountNumber.trim())
                putString("account_holder", config.accountHolder.trim().uppercase())
                putString("raw_qr", config.rawQrValue.trim())
                apply()
            }
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, ReceiverBankQr::class.java))
            ids.forEach { updateAppWidget(context, manager, it) }
        }

        fun loadConfig(context: Context): BankQrConfig {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return BankQrConfig(
                bankCode = prefs.getString("bank_code", "VCB") ?: "VCB",
                accountNumber = prefs.getString("account_number", "") ?: "",
                accountHolder = prefs.getString("account_holder", "") ?: "",
                rawQrValue = prefs.getString("raw_qr", "") ?: ""
            )
        }

        private fun generateFallbackQr(payload: String, size: Int = 320): Bitmap {
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            bitmap.eraseColor(Color.WHITE)
            val canvas = Canvas(bitmap)
            val paint = Paint().apply { color = Color.BLACK }
            val cells = 21
            val pad = size * 0.08f
            val cellSize = (size - pad * 2f) / cells
            val hash = payload.fold(0L) { acc, ch -> (acc * 31 + ch.code) and 0xFFFFFFFFL }

            for (y in 0 until cells) {
                for (x in 0 until cells) {
                    val bit = ((hash shr ((x * 7 + y * 13) % 31)) xor (x * 3L + y * 5L)) and 1L
                    if (bit == 1L) {
                        canvas.drawRect(
                            pad + x * cellSize,
                            pad + y * cellSize,
                            pad + (x + 1) * cellSize,
                            pad + (y + 1) * cellSize,
                            paint
                        )
                    }
                }
            }
            return bitmap
        }

        fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
            val minWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 180)
            val showDetails = minWidth >= 190

            val config = loadConfig(context)
            val views = RemoteViews(context.packageName, R.layout.widget_bank_qr)

            val qrBmp = loadFramedQrBitmap(context)
                ?: generateFallbackQr(config.rawQrValue.ifBlank { config.accountNumber.ifBlank { "QR" } })
            views.setImageViewBitmap(R.id.iv_qr_code, qrBmp)

            views.setViewVisibility(R.id.qr_info_panel, if (showDetails) View.VISIBLE else View.GONE)
            views.setTextViewText(R.id.tv_qr_bank, config.bankCode.ifBlank { "QR Ngân hàng" })
            views.setTextViewText(R.id.tv_qr_account, config.accountNumber.ifBlank { "Chưa nhập STK" })
            views.setTextViewText(R.id.tv_qr_holder, config.accountHolder.ifBlank { "Chưa có tên chủ TK" })

            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("open_tab", "bank_qr")
            }
            val pi = PendingIntent.getActivity(
                context, appWidgetId, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.qr_widget_root, pi)
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
