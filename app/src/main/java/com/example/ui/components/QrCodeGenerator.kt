package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

fun buildUpiPaymentUri(
    upiId: String,
    merchantName: String,
    amountInr: Long,
    orderCode: String,
    note: String = "",
): String {
    val cleanUpi = upiId.trim().ifBlank { "devsamacademy@upi" }
    val cleanName = merchantName.trim().ifBlank { "DevSam Academy" }
    val cleanAmount = amountInr.coerceAtLeast(1L)
    val cleanNote = listOf(orderCode, note).filter { it.isNotBlank() }.joinToString(" ").take(50)
    return Uri.Builder()
        .scheme("upi")
        .authority("pay")
        .appendQueryParameter("pa", cleanUpi)
        .appendQueryParameter("pn", cleanName)
        .appendQueryParameter("tr", orderCode.take(32))
        .appendQueryParameter("tn", cleanNote)
        .appendQueryParameter("am", "$cleanAmount.00")
        .appendQueryParameter("cu", "INR")
        .build()
        .toString()
}

fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap? {
    if (content.isBlank() || sizePx <= 0) return null
    return runCatching {
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 1,
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val pixels = IntArray(sizePx * sizePx)
        for (y in 0 until sizePx) {
            val offset = y * sizePx
            for (x in 0 until sizePx) {
                pixels[offset + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
            }
        }
        Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
        }
    }.getOrNull()
}
