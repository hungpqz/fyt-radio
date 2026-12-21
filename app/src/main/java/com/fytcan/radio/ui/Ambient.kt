package com.fytcan.radio.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fytcan.radio.core.Lunar
import com.fytcan.radio.core.Market
import com.fytcan.radio.data.InfoRepo
import com.fytcan.radio.data.Store
import com.fytcan.radio.news.NewsReader
import com.fytcan.radio.player.RadioEngine

private val Dim = Color(0xFFB8C2D0)
private val Dimmer = Color(0xFF6B7686)

/**
 * Màn tối: nền đen, đồng hồ lớn, ngày dương + âm, thời tiết, giá vàng, tỷ giá (bật/tắt trong Cài đặt),
 * dòng đang phát ở dưới. Chạm vào chỗ trống để thoát. Nội dung xê dịch nhẹ mỗi phút để màn không lưu ảnh.
 */
@Composable
fun AmbientScreen(onExit: () -> Unit) {
    val ctx = LocalContext.current
    val now by clockFlow().collectAsStateWithLifecycle(System.currentTimeMillis())
    val set by Store.settings.collectAsStateWithLifecycle()
    val info by InfoRepo.info.collectAsStateWithLifecycle()
    val ui by RadioEngine.ui.collectAsStateWithLifecycle()
    val news by NewsReader.state.collectAsStateWithLifecycle()
    DisposableEffect(Unit) { InfoRepo.start(ctx); onDispose { } }
    BackHandler(onBack = onExit)

    val minute = (now / 60_000).toInt()
    val dx by animateDpAsState(((minute * 7) % 25 - 12).dp, tween(2000), label = "dx")
    val dy by animateDpAsState(((minute * 11) % 19 - 9).dp, tween(2000), label = "dy")
    val (d, m, y) = ymd(now)
    val lunar = remember(d, m, y) { Lunar.of(d, m, y) }

    Box(
        Modifier.fillMaxSize().background(Color.Black)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onExit),
        contentAlignment = Alignment.Center,
    ) {
        Column(Modifier.offset(dx, dy), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(hhmm(now), color = Dim, fontSize = 150.sp, fontWeight = FontWeight.Thin, letterSpacing = 4.sp)
            Text(dateLine(now), color = Dim, fontSize = 26.sp, fontWeight = FontWeight.Light)
            if (set.showLunar) {
                Text("Âm lịch ${lunar.day}/${lunar.month}${if (lunar.leap) " nhuận" else ""} · năm ${Lunar.yearName(lunar.year)}",
                    color = Dimmer, fontSize = 18.sp, modifier = Modifier.padding(top = 4.dp))
            }
            Spacer(Modifier.height(28.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.Top) {
                if (set.showWeather) {
                    val w = info.weather
                    Tile(
                        icon = w?.icon ?: "🌡️",
                        big = w?.let { "${it.tempC}°" } ?: "--°",
                        line1 = w?.label ?: "Đang tải thời tiết",
                        line2 = listOfNotNull(
                            info.place.ifEmpty { null },
                            if (w?.minC != null && w.maxC != null) "${w.minC}–${w.maxC}°" else null,
                            w?.rainPct?.let { "mưa $it%" },
                        ).joinToString(" · "),
                    )
                }
                if (set.showGold) {
                    val g = info.gold
                    Tile(icon = "🪙", big = g?.let { Market.millions(it.sell) } ?: "--",
                        line1 = "Vàng SJC bán ra", line2 = g?.let { "mua ${Market.millions(it.buy)} · /lượng" } ?: "Đang tải")
                }
                if (set.showUsd) {
                    Tile(icon = "💵", big = info.usd?.let { Market.grouped(it) } ?: "--",
                        line1 = "USD bán ra", line2 = "Vietcombank")
                }
            }
        }
        // Dòng đang phát + nút nhỏ (bấm được mà không thoát màn tối).
        val title = when {
            news.active -> news.current?.title ?: "Bản tin ${news.topic.label}"
            ui.station != null -> ui.station!!.name + (ui.song?.let { " · $it" } ?: "")
            else -> null
        }
        if (title != null) {
            Row(
                Modifier.align(Alignment.BottomCenter).padding(bottom = 26.dp).clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.06f)).padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val playing = if (news.active) news.phase == NewsReader.Phase.READING else ui.active
                MiniBtn(if (playing) RIcons.Pause else RIcons.Play) { if (news.active) NewsReader.toggle() else RadioEngine.toggle() }
                Spacer(Modifier.width(10.dp))
                Text(title, color = Dimmer, fontSize = 17.sp, maxLines = 1, modifier = Modifier.widthIn(max = 560.dp))
                Spacer(Modifier.width(10.dp))
                MiniBtn(RIcons.Next) { if (news.active) NewsReader.next() else RadioEngine.next() }
            }
        }
    }
}

@Composable
private fun Tile(icon: String, big: String, line1: String, line2: String) {
    Column(
        Modifier.widthIn(min = 170.dp).clip(RoundedCornerShape(22.dp)).background(Color.White.copy(alpha = 0.05f))
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(icon, fontSize = 34.sp)
            Spacer(Modifier.width(10.dp))
            Text(big, color = Dim, fontSize = 34.sp, fontWeight = FontWeight.Light)
        }
        Text(line1, color = Dimmer, fontSize = 15.sp, maxLines = 1)
        if (line2.isNotBlank()) Text(line2, color = Dimmer, fontSize = 13.sp, maxLines = 1)
    }
}

@Composable
private fun MiniBtn(icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Box(Modifier.size(44.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.08f)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = Dimmer, modifier = Modifier.size(20.dp))
    }
}
