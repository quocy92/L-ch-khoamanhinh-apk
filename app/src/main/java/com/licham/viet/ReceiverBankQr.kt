package com.licham.viet

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews

data class BankQrConfig(
    val bankCode: String,
    val accountNumber: String,
    val accountHolder: String,
    val amount: String,
    val note: String
)

class ReceiverBankQr : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        updateAppWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        private const val PREFS_NAME = "lich_viet_bank_qr_prefs"

        fun saveConfig(context: Context, config: BankQrConfig) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().apply {
                putString("bank_code", config.bankCode.trim())
                putString("account_number", config.accountNumber.trim())
                putString("account_holder", config.accountHolder.trim())
                putString("amount", config.amount.trim())
                putString("note", config.note.trim())
                apply()
            }
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(android.content.ComponentName(context, ReceiverBankQr::class.java))
            ids.forEach { updateAppWidget(context, manager, it) }
        }

        fun loadConfig(context: Context): BankQrConfig {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return BankQrConfig(
                bankCode = prefs.getString("bank_code", "VCB") ?: "VCB",
                accountNumber = prefs.getString("account_number", "") ?: "",
                accountHolder = prefs.getString("account_holder", "") ?: "",
                amount = prefs.getString("amount", "") ?: "",
                note = prefs.getString("note", "") ?: ""
            )
        }

        fun buildVietQrPayload(config: BankQrConfig): String {
            return "VIETQR|BANK=${config.bankCode}|ACC=${config.accountNumber}|AMT=${config.amount}|NOTE=${config.note}"
        }

        fun generateSimpleQrBitmap(payload: String, size: Int = 256): Bitmap {
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            bitmap.eraseColor(Color.WHITE)
            val canvas = android.graphics.Canvas(bitmap)
            val paint = android.graphics.Paint().apply {
                color = Color.BLACK
                isAntiAlias = false
            }
            val cells = 21
            val cellSize = size.toFloat() / cells
            val hash = payload.fold(0L) { acc, ch -> (acc * 31 + ch.code) and 0xFFFFFFFFL }

            fun drawFinder(startX: Int, startY: Int) {
                for (y in 0 until 7) {
                    for (x in 0 until 7) {
                        val border = x == 0 || x == 6 || y == 0 || y == 6
                        val center = x in 2..4 && y in 2..4
                        if (border || center) {
                            canvas.drawRect(
                                (startX + x) * cellSize,
                                (startY + y) * cellSize,
                                (startX + x + 1) * cellSize,
                                (startY + y + 1) * cellSize,
                                paint
                            )
                        }
                    }
                }
            }

            drawFinder(0, 0)
            drawFinder(cells - 7, 0)
            drawFinder(0, cells - 7)

            for (y in 0 until cells) {
                for (x in 0 until cells) {
                    val inFinder = (x < 8 && y < 8) || (x >= cells - 8 && y < 8) || (x < 8 && y >= cells - 8)
                    if (!inFinder) {
                        val bit = ((hash shr ((x * 7 + y * 13) % 31)) xor (x * 3L + y * 5L)) and 1L
                        if (bit == 1L) {
                            canvas.drawRect(
                                x * cellSize,
                                y * cellSize,
                                (x + 1) * cellSize,
                                (y + 1) * cellSize,
                                paint
                            )
                        }
                    }
                }
            }
            return bitmap
        }

        fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
            val minWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 180)
            val showDetails = minWidth >= 190

            val config = loadConfig(context)
            val views = RemoteViews(context.packageName, R.layout.widget_bank_qr)

            val payload = if (config.accountNumber.isNotBlank()) {
                buildVietQrPayload(config)
            } else {
                "EMPTY_QR_CONFIG"
            }
            views.setImageViewBitmap(R.id.iv_qr_code, generateSimpleQrBitmap(payload))
            views.setViewVisibility(R.id.qr_info_panel, if (showDetails) View.VISIBLE else View.GONE)

            views.setTextViewText(R.id.tv_qr_bank, config.bankCode.ifBlank { "QR Ngân hàng" })
            views.setTextViewText(
                R.id.tv_qr_account,
                config.accountNumber.ifBlank { "Chưa nhập STK" }
            )
            views.setTextViewText(
                R.id.tv_qr_holder,
                config.accountHolder.ifBlank { "Nhấn để cấu hình" }
            )

            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("open_tab", "bank_qr")
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.qr_widget_root, pendingIntent)
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
