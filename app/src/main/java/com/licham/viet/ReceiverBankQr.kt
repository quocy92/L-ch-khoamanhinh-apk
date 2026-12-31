package com.licham.viet

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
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
    val amount: String,
    val note: String,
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
        private const val QR_FILE = "bank_qr_saved.png"

        fun saveQrBitmap(context: Context, bitmap: Bitmap) {
            val file = File(context.filesDir, QR_FILE)
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
        }

        fun loadQrBitmap(context: Context): Bitmap? {
            val file = File(context.filesDir, QR_FILE)
            if (!file.exists()) return null
            return BitmapFactory.decodeFile(file.absolutePath)
        }

        fun clearQrBitmap(context: Context) {
            val file = File(context.filesDir, QR_FILE)
            if (file.exists()) file.delete()
        }

        fun decodeBitmapFromUri(context: Context, uri: Uri): Bitmap? {
            return try {
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            } catch (_: Exception) {
                null
            }
        }

        fun parseQrPayload(raw: String, current: BankQrConfig): BankQrConfig {
            // Basic VietQR / EMV TLV bank extraction + fallback
            var bank = current.bankCode
            var acc = current.accountNumber
            var holder = current.accountHolder
            var note = current.note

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
            if (note.isBlank() && raw.isNotBlank()) {
                note = raw.take(40)
            }
            return current.copy(
                bankCode = bank,
                accountNumber = acc,
                accountHolder = holder,
                note = note,
                rawQrValue = raw
            )
        }

        fun saveConfig(context: Context, config: BankQrConfig) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().apply {
                putString("bank_code", config.bankCode.trim())
                putString("account_number", config.accountNumber.trim())
                putString("account_holder", config.accountHolder.trim())
                putString("amount", config.amount.trim())
                putString("note", config.note.trim())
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
                amount = prefs.getString("amount", "") ?: "",
                note = prefs.getString("note", "") ?: "",
                rawQrValue = prefs.getString("raw_qr", "") ?: ""
            )
        }

        private fun generateFallbackQr(payload: String, size: Int = 256): Bitmap {
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            bitmap.eraseColor(Color.WHITE)
            val canvas = android.graphics.Canvas(bitmap)
            val paint = android.graphics.Paint().apply { color = Color.BLACK }
            val cells = 21
            val cellSize = size.toFloat() / cells
            val hash = payload.fold(0L) { acc, ch -> (acc * 31 + ch.code) and 0xFFFFFFFFL }
            for (y in 0 until cells) {
                for (x in 0 until cells) {
                    val bit = ((hash shr ((x * 7 + y * 13) % 31)) xor (x * 3L + y * 5L)) and 1L
                    if (bit == 1L) {
                        canvas.drawRect(x * cellSize, y * cellSize, (x + 1) * cellSize, (y + 1) * cellSize, paint)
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

            val savedBmp = loadQrBitmap(context)
            val qrBmp = savedBmp ?: generateFallbackQr(config.rawQrValue.ifBlank { config.accountNumber.ifBlank { "QR" } })
            views.setImageViewBitmap(R.id.iv_qr_code, qrBmp)

            views.setViewVisibility(R.id.qr_info_panel, if (showDetails) View.VISIBLE else View.GONE)
            views.setTextViewText(R.id.tv_qr_bank, config.bankCode.ifBlank { "QR Ngân hàng" })
            views.setTextViewText(R.id.tv_qr_account, config.accountNumber.ifBlank { "Chưa nhập STK" })
            views.setTextViewText(R.id.tv_qr_holder, config.accountHolder.ifBlank { "Nhấn để cấu hình" })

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
