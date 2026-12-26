package uk.co.aaronburt.mapapp.people

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import androidx.annotation.ColorInt
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.toColorInt
import kotlin.math.roundToInt
import uk.co.aaronburt.mapapp.R

class MarkerIcons(private val context: Context) {
    private val density = context.resources.displayMetrics.density

    fun person(
        initial: String,
        color: String,
        offline: Boolean,
        @ColorInt ring: Int?,
        picture: Bitmap? = null,
    ): Bitmap = draw(PERSON_SIZE) { center ->
        val radius = PERSON_RADIUS.px
        val edge = EDGE.px
        val background = color.toColorInt()
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { setColor(background) }
        if (ring == null) {
            fill.setShadowLayer(3.px, 0f, 1.px, SHADOW)
        } else {
            drawCircle(center, center, radius + edge, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = ring })
        }
        drawCircle(center, center, radius, fill)
        picture?.let { drawCircle(center, center, radius, photo(it, center - radius, radius * 2)) }
        if (offline) {
            drawCircle(
                center,
                center,
                radius - edge / 2,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = Color.WHITE
                    style = Paint.Style.STROKE
                    strokeWidth = edge
                    pathEffect = DashPathEffect(floatArrayOf(8.px, 5.px), 0f)
                },
            )
        }
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = Color.WHITE
            textSize = 19.px
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }
        if (picture == null) drawText(initial, center, center - (text.ascent() + text.descent()) / 2, text)
    }

    private fun photo(picture: Bitmap, start: Float, size: Float) = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        shader = BitmapShader(picture, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
            setLocalMatrix(
                Matrix().apply {
                    setScale(size / picture.width, size / picture.height)
                    postTranslate(start, start)
                },
            )
        }
    }

    fun home(@ColorInt background: Int, @ColorInt foreground: Int): Bitmap = draw(HOME_SIZE) { center ->
        val size = center * 2
        drawRoundRect(0f, 0f, size, size, 10.px, 10.px, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = background })
        ContextCompat.getDrawable(context, R.drawable.ic_home)?.mutate()?.let {
            val inset = 7.px.roundToInt()
            it.setTint(foreground)
            it.setBounds(inset, inset, size.roundToInt() - inset, size.roundToInt() - inset)
            it.draw(this)
        }
    }

    private fun draw(size: Int, block: Canvas.(Float) -> Unit): Bitmap {
        val pixels = size.px.roundToInt()
        return createBitmap(pixels, pixels).also { Canvas(it).block(pixels / 2f) }
    }

    private val Int.px: Float get() = this * density

    private companion object {
        const val PERSON_SIZE = 60
        const val PERSON_RADIUS = 24
        const val HOME_SIZE = 34
        const val EDGE = 4
        const val SHADOW = 0x59000000
    }
}
