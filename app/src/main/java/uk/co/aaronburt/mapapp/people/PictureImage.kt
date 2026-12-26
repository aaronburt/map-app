package uk.co.aaronburt.mapapp.people

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.core.graphics.scale
import java.io.ByteArrayOutputStream

private const val SIDE = 192

fun squarePicture(bytes: ByteArray): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    var sample = 1
    while (minOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= SIDE) sample *= 2
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    val full = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options) ?: return null
    val side = minOf(full.width, full.height)
    return Bitmap.createBitmap(full, (full.width - side) / 2, (full.height - side) / 2, side, side).scale(SIDE, SIDE)
}

fun Bitmap.toPng(): ByteArray = ByteArrayOutputStream().also { compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
