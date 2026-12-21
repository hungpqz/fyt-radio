package com.fytcan.radio.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fytcan.radio.core.Station
import com.fytcan.radio.player.RadioEngine.Phase
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * Nền động: ba quầng sáng trôi chậm, ngả theo màu kênh đang nghe. Khi đang phát quầng sáng hơn.
 */
@Composable
fun Backdrop(hue: Float, playing: Boolean) {
    val c1 by animateColorAsState(hueColor(hue, 0.75f, 0.85f), tween(1400), label = "c1")
    val c2 by animateColorAsState(hueColor(hue + 55f, 0.7f, 0.7f), tween(1400), label = "c2")
    val c3 by animateColorAsState(hueColor(hue - 40f, 0.65f, 0.6f), tween(1400), label = "c3")
    val glow by animateFloatAsState(if (playing) 0.42f else 0.22f, tween(1200), label = "glow")
    val t = rememberInfiniteTransition(label = "bg")
    val p by t.animateFloat(0f, 1f, infiniteRepeatable(tween(22_000, easing = LinearEasing)), label = "p")
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Bg)
        val w = size.width
        val h = size.height
        val a = (p * 2 * PI).toFloat()
        fun blob(c: Color, x: Float, y: Float, r: Float) = drawCircle(
            Brush.radialGradient(listOf(c.copy(alpha = glow), Color.Transparent), Offset(x, y), r),
            r, Offset(x, y),
        )
        blob(c1, w * (0.22f + 0.08f * sin(a)), h * (0.30f + 0.10f * sin(a * 2)), h * 0.95f)
        blob(c2, w * (0.78f + 0.07f * sin(a + 2f)), h * (0.20f + 0.08f * sin(a + 1f)), h * 0.8f)
        blob(c3, w * (0.60f + 0.10f * sin(a + 4f)), h * (0.95f + 0.05f * sin(a * 2 + 3f)), h * 0.75f)
        // Phủ tối nhẹ để chữ luôn dễ đọc.
        drawRect(Color.Black.copy(alpha = 0.25f))
    }
}

/** Ảnh kênh: gradient theo màu kênh, vòng sóng, chữ VOV1 / 99.9… */
@Composable
fun StationArt(s: Station?, size: Dp, modifier: Modifier = Modifier, corner: Dp = size * 0.22f) {
    val hue = s?.hue ?: 220f
    val short = s?.short ?: "FM"
    val density = LocalDensity.current
    val f = when {
        short.length <= 3 -> 0.36f
        short.length == 4 -> 0.29f
        else -> 0.22f
    }
    val fontSize = with(density) { (size * f).toSp() }
    Box(
        modifier.size(size).clip(RoundedCornerShape(corner))
            .background(Brush.linearGradient(listOf(hueColor(hue), hueColor(hue + 38f, 0.85f, 0.42f))))
            .drawBehind {
                drawCircle(
                    Brush.radialGradient(listOf(Color.White.copy(alpha = 0.35f), Color.Transparent),
                        Offset(this.size.width * 0.25f, this.size.height * 0.2f), this.size.width * 0.7f),
                    this.size.width * 0.7f, Offset(this.size.width * 0.25f, this.size.height * 0.2f),
                )
                for (i in 1..3) {
                    drawCircle(Color.White.copy(alpha = 0.16f - i * 0.03f), this.size.width * 0.18f * i,
                        Offset(this.size.width * 0.82f, this.size.height * 0.85f), style = Stroke(this.size.width * 0.02f))
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(short, color = Color.White, fontSize = fontSize, fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center, maxLines = 1, softWrap = false)
    }
}

/** Ảnh kênh lớn có quầng sáng và "thở" nhẹ khi đang phát. */
@Composable
fun GlowArt(s: Station?, size: Dp, playing: Boolean) {
    val t = rememberInfiniteTransition(label = "art")
    val breath by t.animateFloat(0f, 1f, infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "b")
    val on by animateFloatAsState(if (playing) 1f else 0f, tween(800), label = "on")
    val hue = s?.hue ?: 220f
    Box(contentAlignment = Alignment.Center, modifier = Modifier.drawBehind {
        val r = this.size.minDimension * (0.62f + 0.06f * breath * on)
        drawCircle(Brush.radialGradient(listOf(hueColor(hue).copy(alpha = 0.25f + 0.35f * on), Color.Transparent),
            center, r), r, center)
    }) {
        StationArt(s, size, Modifier.scale(1f + 0.02f * breath * on))
    }
}

/** Cột sóng nhạc: nhảy khi đang phát, nằm im khi dừng. */
@Composable
fun Equalizer(playing: Boolean, hue: Float, modifier: Modifier, bars: Int = 28) {
    val t = rememberInfiniteTransition(label = "eq")
    val time by t.animateFloat(0f, 1000f, infiniteRepeatable(tween(400_000, easing = LinearEasing)), label = "t")
    val amp by animateFloatAsState(if (playing) 1f else 0f, tween(700), label = "amp")
    val seeds = remember(bars) { List(bars) { i -> Triple(1.3f + (i * 37 % 11) / 4f, (i * 53 % 17) / 3f, 0.6f + (i * 29 % 7) / 10f) } }
    val top = hueColor(hue, 0.45f, 1f)
    val bottom = hueColor(hue + 30f, 0.85f, 0.75f)
    Canvas(modifier) {
        val gap = size.width / bars * 0.35f
        val bw = size.width / bars - gap
        for (i in 0 until bars) {
            val (sp, ph, k) = seeds[i]
            val v = abs(sin(time * sp + ph)) * 0.6f + abs(sin(time * sp * 0.43f + ph * 2f)) * 0.4f
            val h = size.height * (0.07f + 0.93f * amp * v * k)
            val x = i * (bw + gap) + gap / 2
            drawRoundRect(
                Brush.verticalGradient(listOf(top, bottom), size.height - h, size.height),
                Offset(x, size.height - h), Size(bw, h), CornerRadius(bw / 2, bw / 2),
                alpha = 0.35f + 0.65f * amp,
            )
        }
    }
}

/** Nhãn trạng thái: ● TRỰC TIẾP (nhấp nháy) / ĐANG KẾT NỐI / TẠM DỪNG / LỖI. */
@Composable
fun StatusBadge(phase: Phase) {
    val t = rememberInfiniteTransition(label = "live")
    val blink by t.animateFloat(0.25f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "blink")
    val (label, color) = when (phase) {
        Phase.PLAYING -> "TRỰC TIẾP" to Live
        Phase.CONNECTING -> "ĐANG KẾT NỐI" to Warn
        Phase.PAUSED -> "TẠM DỪNG" to Muted
        Phase.ERROR -> "KHÔNG PHÁT ĐƯỢC" to Live
        Phase.IDLE -> "SẴN SÀNG" to Muted
    }
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(color.copy(alpha = 0.16f)).padding(horizontal = 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(8.dp).alpha(if (phase == Phase.PLAYING || phase == Phase.CONNECTING) blink else 1f)
            .clip(CircleShape).background(color))
        Spacer(Modifier.width(8.dp))
        Text(label, color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
    }
}

/** Sóng nhỏ trên ô kênh đang phát. */
@Composable
fun MiniBars(color: Color, modifier: Modifier) {
    val t = rememberInfiniteTransition(label = "mini")
    val a by t.animateFloat(0.2f, 1f, infiniteRepeatable(tween(420), RepeatMode.Reverse), label = "a")
    val b by t.animateFloat(1f, 0.3f, infiniteRepeatable(tween(530), RepeatMode.Reverse), label = "b")
    val c by t.animateFloat(0.4f, 0.9f, infiniteRepeatable(tween(360), RepeatMode.Reverse), label = "c")
    Canvas(modifier) {
        val bw = size.width / 5
        listOf(a, b, c).forEachIndexed { i, v ->
            val h = size.height * v
            drawRoundRect(color, Offset(i * bw * 2, size.height - h), Size(bw, h), CornerRadius(bw / 2, bw / 2))
        }
    }
}
