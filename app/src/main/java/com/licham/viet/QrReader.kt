package com.licham.viet

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

object QrReader {
    fun decode(source: Bitmap): String? {
        read(source)?.let { return it }

        // Thử 1 lần thu nhỏ vừa phải nếu ảnh quá lớn, tránh OOM & tốn CPU
        val maxDim = maxOf(source.width, source.height)
        if (maxDim > 1600) {
            val scale = 1600f / maxDim
            val scaled = Bitmap.createScaledBitmap(
                source,
                (source.width * scale).toInt().coerceAtLeast(1),
                (source.height * scale).toInt().coerceAtLeast(1),
                true
            )
            val result = read(scaled)
            if (scaled != source) scaled.recycle()
            if (result != null) return result
        }

        // Dự phòng: cắt 2x2 vùng trung tâm/góc (không scale nhân đôi tràn bộ nhớ)
        val w = source.width / 2
        val h = source.height / 2
        if (w <= 0 || h <= 0) return null
        for (row in 0..1) {
            for (col in 0..1) {
                val crop = Bitmap.createBitmap(source, col * w, row * h, w, h)
                val text = read(crop)
                if (crop != source) crop.recycle()
                if (text != null) return text
            }
        }
        return null
    }

    private fun read(bitmap: Bitmap): String? {
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        val source = RGBLuminanceSource(bitmap.width, bitmap.height, pixels)
        val hints = mapOf(
            DecodeHintType.TRY_HARDER to true,
            DecodeHintType.CHARACTER_SET to "UTF-8"
        )
        return listOf(HybridBinarizer(source), GlobalHistogramBinarizer(source)).firstNotNullOfOrNull {
            runCatching { QRCodeReader().decode(BinaryBitmap(it), hints).text }.getOrNull()
        }
    }

    fun encode(payload: String, size: Int = 600): Bitmap {
        val hints = mapOf(
            EncodeHintType.MARGIN to 2,
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M
        )
        val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, size, size, hints)
        val pixels = IntArray(matrix.width * matrix.height) {
            if (matrix.get(it % matrix.width, it / matrix.width)) Color.BLACK else Color.WHITE
        }
        return Bitmap.createBitmap(pixels, matrix.width, matrix.height, Bitmap.Config.ARGB_8888)
    }

    // Giữ stub để không vỡ chỗ gọi cũ nếu chưa gỡ UI OCR
    fun readHolder(bitmap: Bitmap, onDone: (String) -> Unit) {
        onDone("")
    }
}
