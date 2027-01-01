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

        fun decodeBitmapFromUri(context: Context, uri: Uri): Bitmap? = try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 2400) sample *= 2
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            }
        } catch (_: Exception) {
            null
        }

        fun saveQrBitmap(context: Context, bitmap: Bitmap) {
            FileOutputStream(File(context.filesDir, QR_FRAME_FILE)).use {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
        }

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

        fun saveConfig(context: Context, config: BankQrConfig) {
            val cleanBank = config.bankCode.trim()
            val cleanAcc = config.accountNumber.trim()
            val parsedHolder = config.rawQrValue.takeIf { it.isNotBlank() }
                ?.let { VietQr.parse(it)?.holder }
                .orEmpty()
            val resolvedHolder = config.accountHolder.trim().uppercase()
                .ifBlank { parsedHolder }
                .ifBlank { VietQr.HolderStore.lookup(context, cleanBank, cleanAcc) }

            if (cleanAcc.isNotBlank() && resolvedHolder.isNotBlank()) {
                VietQr.HolderStore.save(context, cleanBank, cleanAcc, resolvedHolder)
            }

            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().apply {
                putString("bank_code", cleanBank)
                putString("account_number", cleanAcc)
                putString("account_holder", resolvedHolder)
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

        private fun placeholder(size: Int = 320): Bitmap {
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            bitmap.eraseColor(Color.WHITE)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.GRAY
                textSize = size * 0.11f
                textAlign = Paint.Align.CENTER
            }
            Canvas(bitmap).drawText("Chưa có ảnh QR", size / 2f, size / 2f, paint)
            return bitmap
        }

        fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
            val minWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 180)
            val showDetails = minWidth >= 110
            val isGlass = runCatching { Store(context).widgetStyle == 1 }.getOrDefault(false)

            val config = loadConfig(context)
            val views = RemoteViews(context.packageName, R.layout.widget_bank_qr)

            val qrBmp = loadFramedQrBitmap(context) ?: placeholder()
            views.setImageViewBitmap(R.id.iv_qr_code, qrBmp)

            if (isGlass) {
                views.setInt(R.id.qr_widget_root, "setBackgroundColor", Color.parseColor("#99FFFFFF"))
                views.setInt(R.id.qr_info_panel, "setBackgroundColor", Color.parseColor("#88FFFFFF"))
            } else {
                views.setInt(R.id.qr_widget_root, "setBackgroundColor", Color.WHITE)
                views.setInt(R.id.qr_info_panel, "setBackgroundColor", Color.WHITE)
            }

            views.setViewVisibility(R.id.qr_info_panel, if (showDetails) View.VISIBLE else View.GONE)
            views.setTextViewText(R.id.tv_qr_bank, config.bankCode.ifBlank { "QR Ngân hàng" })
            views.setTextViewText(R.id.tv_qr_account, config.accountNumber.ifBlank { "Chưa nhập STK" })
            views.setTextViewText(R.id.tv_qr_holder, config.accountHolder.ifBlank { "Chưa có tên chủ TK" })

            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("open_tab", 2)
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