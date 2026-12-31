package com.licham.viet

import android.graphics.Bitmap
import android.graphics.Color
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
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
    /** Tìm mã QR trong cả ảnh; mã nhỏ thì cắt từng vùng và phóng to để đọc lại. */
    fun decode(source: Bitmap): String? {
        read(source)?.let { return it }
        for (parts in 2..3) {
            val w = source.width / parts
            val h = source.height / parts
            // các vùng chồng lên nhau nửa ô để mã không bị cắt đôi
            for (row in 0 until parts * 2 - 1) for (col in 0 until parts * 2 - 1) {
                val crop = Bitmap.createBitmap(source, col * w / 2, row * h / 2, w, h)
                read(Bitmap.createScaledBitmap(crop, w * 2, h * 2, true))?.let { return it }
            }
        }
        return null
    }

    private fun read(bitmap: Bitmap): String? {
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        val light = RGBLuminanceSource(bitmap.width, bitmap.height, pixels)
        val hints = mapOf(DecodeHintType.TRY_HARDER to true, DecodeHintType.CHARACTER_SET to "UTF-8")
        return listOf(HybridBinarizer(light), GlobalHistogramBinarizer(light)).firstNotNullOfOrNull {
            runCatching { QRCodeReader().decode(BinaryBitmap(it), hints).text }.getOrNull()
        }
    }

    /** Dựng lại mã cùng nội dung: nền trắng, chỉ chừa viền nhỏ. */
    fun encode(payload: String, size: Int = 600): Bitmap {
        val hints = mapOf(EncodeHintType.MARGIN to 2, EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M)
        val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, size, size, hints)
        val pixels = IntArray(matrix.width * matrix.height) {
            if (matrix.get(it % matrix.width, it / matrix.width)) Color.BLACK else Color.WHITE
        }
        return Bitmap.createBitmap(pixels, matrix.width, matrix.height, Bitmap.Config.ARGB_8888)
    }

    /** Đọc chữ trong ảnh (trên máy) để tìm tên chủ tài khoản; không thấy thì trả chuỗi rỗng. */
    fun readHolder(bitmap: Bitmap, onDone: (String) -> Unit) {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            .process(InputImage.fromBitmap(bitmap, 0))
            .addOnSuccessListener { text ->
                onDone(VietQr.pickHolder(text.textBlocks.flatMap { it.lines }.map { it.text }))
            }
            .addOnFailureListener { onDone("") }
    }
}
