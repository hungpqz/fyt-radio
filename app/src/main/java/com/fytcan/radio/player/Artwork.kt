package com.fytcan.radio.player

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import com.fytcan.radio.core.Station
import java.io.ByteArrayOutputStream

/**
 * Ảnh bìa tự vẽ cho từng kênh (gradient theo màu kênh + chữ VOV1, 99.9…), gửi kèm phiên phát nhạc:
 * launcher, thông báo và màn khóa hiện được kênh đang nghe. Không dùng logo của đài.
 */
object Artwork {
    private val cache = HashMap<String, ByteArray>()

    fun png(s: Station): ByteArray = cache.getOrPut(s.id) {
        val size = 512
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val a = Color.HSVToColor(floatArrayOf(s.hue, 0.72f, 0.95f))
        val b = Color.HSVToColor(floatArrayOf((s.hue + 38f) % 360f, 0.85f, 0.42f))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = LinearGradient(0f, 0f, size.toFloat(), size.toFloat(), a, b, Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, size.toFloat(), size.toFloat(), p)
        p.shader = RadialGradient(size * 0.25f, size * 0.2f, size * 0.7f,
            Color.argb(90, 255, 255, 255), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, size.toFloat(), size.toFloat(), p)
        // Vòng sóng mờ.
        p.shader = null
        p.style = Paint.Style.STROKE
        p.strokeWidth = 10f
        for (i in 1..3) {
            p.color = Color.argb(40 - i * 8, 255, 255, 255)
            c.drawCircle(size * 0.82f, size * 0.85f, size * 0.18f * i, p)
        }
        p.style = Paint.Style.FILL
        p.color = Color.WHITE
        p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        p.textAlign = Paint.Align.CENTER
        p.textSize = when {
            s.short.length <= 3 -> 190f
            s.short.length == 4 -> 150f
            else -> 118f
        }
        p.setShadowLayer(18f, 0f, 6f, Color.argb(90, 0, 0, 0))
        val y = size / 2f - (p.descent() + p.ascent()) / 2f
        c.drawText(s.short, size / 2f, y, p)
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        bmp.recycle()
        out.toByteArray()
    }
}
