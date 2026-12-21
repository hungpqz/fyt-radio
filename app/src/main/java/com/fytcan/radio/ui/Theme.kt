package com.fytcan.radio.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

// Bảng màu: nền đêm xanh thẫm, chữ sáng, nhấn theo màu kênh đang nghe.
val Bg = Color(0xFF070B14)
val Ink = Color(0xFFF1F5F9)
val Muted = Color(0xFF94A3B8)
val Glass = Color(0x14FFFFFF)
val GlassEdge = Color(0x22FFFFFF)
val Live = Color(0xFFFF4D6D)
val Good = Color(0xFF34D399)
val Warn = Color(0xFFFBBF24)

/** Màu theo sắc độ kênh (0–360). */
fun hueColor(h: Float, s: Float = 0.72f, v: Float = 0.95f): Color =
    Color.hsv(((h % 360f) + 360f) % 360f, s.coerceIn(0f, 1f), v.coerceIn(0f, 1f))

@Composable
fun RadioTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color(0xFF60A5FA),
            onPrimary = Color(0xFF04101F),
            background = Bg,
            surface = Color(0xFF0F172A),
            onSurface = Ink,
            onBackground = Ink,
            surfaceVariant = Color(0xFF1E293B),
            onSurfaceVariant = Muted,
        ),
        content = content,
    )
}

/** Vài biểu tượng tự vẽ (không cần thư viện biểu tượng lớn). */
object RIcons {
    val Pause = icon("pause") {
        moveTo(6.5f, 5f); lineTo(10f, 5f); lineTo(10f, 19f); lineTo(6.5f, 19f); close()
        moveTo(14f, 5f); lineTo(17.5f, 5f); lineTo(17.5f, 19f); lineTo(14f, 19f); close()
    }
    val Play = icon("play") { moveTo(7f, 4.5f); lineTo(19.5f, 12f); lineTo(7f, 19.5f); close() }
    val Next = icon("next") {
        moveTo(5.5f, 5.5f); lineTo(14.5f, 12f); lineTo(5.5f, 18.5f); close()
        moveTo(15.5f, 5.5f); lineTo(18.5f, 5.5f); lineTo(18.5f, 18.5f); lineTo(15.5f, 18.5f); close()
    }
    val Prev = icon("prev") {
        moveTo(18.5f, 5.5f); lineTo(9.5f, 12f); lineTo(18.5f, 18.5f); close()
        moveTo(5.5f, 5.5f); lineTo(8.5f, 5.5f); lineTo(8.5f, 18.5f); lineTo(5.5f, 18.5f); close()
    }
    val Heart = icon("heart") {
        moveTo(12f, 20.5f)
        cubicTo(5f, 15.5f, 2.5f, 12.2f, 2.5f, 8.6f)
        cubicTo(2.5f, 5.6f, 4.8f, 3.5f, 7.6f, 3.5f)
        cubicTo(9.4f, 3.5f, 11f, 4.5f, 12f, 6f)
        cubicTo(13f, 4.5f, 14.6f, 3.5f, 16.4f, 3.5f)
        cubicTo(19.2f, 3.5f, 21.5f, 5.6f, 21.5f, 8.6f)
        cubicTo(21.5f, 12.2f, 19f, 15.5f, 12f, 20.5f)
        close()
    }
    val HeartOutline = icon("heart_outline", stroke = true) {
        moveTo(12f, 20f)
        cubicTo(5.3f, 15.2f, 3f, 12.1f, 3f, 8.7f)
        cubicTo(3f, 6f, 5.1f, 4f, 7.6f, 4f)
        cubicTo(9.4f, 4f, 11f, 5.1f, 12f, 6.8f)
        cubicTo(13f, 5.1f, 14.6f, 4f, 16.4f, 4f)
        cubicTo(18.9f, 4f, 21f, 6f, 21f, 8.7f)
        cubicTo(21f, 12.1f, 18.7f, 15.2f, 12f, 20f)
        close()
    }
    val Search = icon("search", stroke = true) {
        moveTo(10.5f, 4f)
        arcTo(6.5f, 6.5f, 0f, true, true, 10.49f, 4f)
        moveTo(15.2f, 15.2f); lineTo(20f, 20f)
    }
    val Settings = icon("settings", stroke = true) {
        // Ba thanh trượt.
        moveTo(4f, 7f); lineTo(20f, 7f); moveTo(4f, 12f); lineTo(20f, 12f); moveTo(4f, 17f); lineTo(20f, 17f)
        moveTo(9f, 5f); lineTo(9f, 9f); moveTo(15f, 10f); lineTo(15f, 14f); moveTo(7f, 15f); lineTo(7f, 19f)
    }
    val Plus = icon("plus", stroke = true) { moveTo(12f, 5f); lineTo(12f, 19f); moveTo(5f, 12f); lineTo(19f, 12f) }
    val Check = icon("check", stroke = true) { moveTo(5f, 12.5f); lineTo(10f, 17.5f); lineTo(19.5f, 7f) }
    val Close = icon("close", stroke = true) { moveTo(6f, 6f); lineTo(18f, 18f); moveTo(18f, 6f); lineTo(6f, 18f) }
    val Waves = icon("waves", stroke = true) {
        moveTo(12f, 12f); lineTo(12.01f, 12f)
        moveTo(8.5f, 8.5f); arcTo(5f, 5f, 0f, false, false, 8.5f, 15.5f)
        moveTo(15.5f, 8.5f); arcTo(5f, 5f, 0f, false, true, 15.5f, 15.5f)
        moveTo(5.5f, 5.5f); arcTo(9.2f, 9.2f, 0f, false, false, 5.5f, 18.5f)
        moveTo(18.5f, 5.5f); arcTo(9.2f, 9.2f, 0f, false, true, 18.5f, 18.5f)
    }

    private fun icon(name: String, stroke: Boolean = false, block: PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            if (stroke) {
                path(
                    stroke = SolidColor(Color.White), strokeLineWidth = 2.2f,
                    strokeLineCap = androidx.compose.ui.graphics.StrokeCap.Round,
                    strokeLineJoin = androidx.compose.ui.graphics.StrokeJoin.Round,
                    pathBuilder = block,
                )
            } else {
                path(fill = SolidColor(Color.White), pathBuilder = block)
            }
        }.build()
}
