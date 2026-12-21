package com.fytcan.radio.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fytcan.radio.core.News
import com.fytcan.radio.data.Store
import com.fytcan.radio.news.NewsReader
import com.fytcan.radio.news.NewsReader.Phase

/** Khung trái ở chế độ Tin tức: tin đang đọc thật to, nút điều khiển lớn. */
@Composable
fun NewsNow(st: NewsReader.State, hue: Float, modifier: Modifier) {
    val ctx = LocalContext.current
    val reading = st.phase == Phase.READING
    Column(
        modifier.clip(RoundedCornerShape(32.dp)).background(Glass).border(1.dp, GlassEdge, RoundedCornerShape(32.dp))
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(RIcons.Paper, null, tint = hueColor(hue, 0.4f, 1f), modifier = Modifier.size(26.dp))
            Spacer(Modifier.width(8.dp))
            Text("BẢN TIN ${st.topic.label.uppercase()}", color = hueColor(hue, 0.35f, 1f), fontSize = 14.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        }
        AnimatedContent(st.index to st.phase, transitionSpec = { fadeIn(tween(400)) togetherWith fadeOut(tween(250)) }, label = "news") { (i, ph) ->
            val item = st.items.getOrNull(i)
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                when {
                    ph == Phase.LOADING -> {
                        CircularProgressIndicator(color = hueColor(hue, 0.5f, 1f))
                        Spacer(Modifier.height(12.dp))
                        Text("Đang tải tin…", color = Muted, fontSize = 18.sp)
                    }
                    ph == Phase.ERROR -> {
                        Text(st.message ?: "Có lỗi", color = Live, fontSize = 18.sp, textAlign = TextAlign.Center)
                        if (st.needVoice) {
                            Spacer(Modifier.height(10.dp))
                            Pill("Cài giọng đọc tiếng Việt", true, hue, big = true) { NewsReader.installVoice(ctx) }
                        }
                    }
                    item != null -> {
                        SourceTag(item.source, hue)
                        Spacer(Modifier.height(10.dp))
                        Text(item.title, color = Ink, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold,
                            maxLines = 3, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, lineHeight = 30.sp)
                        Spacer(Modifier.height(8.dp))
                        Text(News.shortSummary(item), color = Muted, fontSize = 16.sp, maxLines = 3,
                            overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                    }
                    ph == Phase.READING && i < 0 -> Text("Bắt đầu bản tin…", color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    else -> {
                        Text("Nghe tin mà không cần nhìn", color = Ink, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(6.dp))
                        Text("Bấm nút bên dưới hoặc phím ⏯ trên vô lăng khi đang ở màn này.", color = Muted, fontSize = 15.sp, textAlign = TextAlign.Center)
                    }
                }
            }
        }
        if (st.items.isNotEmpty() && st.active) Progress(st.items.size, st.index, hue)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            val has = st.items.isNotEmpty() && st.active
            RoundButton(RIcons.Stop, 56.dp, enabled = st.active) { NewsReader.stop() }
            RoundButton(RIcons.Prev, 64.dp, enabled = has) { NewsReader.previous() }
            BigButton(if (reading || st.phase == Phase.LOADING) RIcons.Pause else RIcons.Play, 92.dp, hue) {
                if (st.active) NewsReader.toggle() else NewsReader.start(ctx, Store.settings.value.newsTopic)
            }
            RoundButton(RIcons.Next, 64.dp, enabled = has) { NewsReader.next() }
            Spacer(Modifier.width(56.dp))
        }
    }
}

@Composable
private fun Progress(total: Int, index: Int, hue: Float) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(if (index < 0) "Mở đầu" else "Tin ${index + 1}/$total", color = Muted, fontSize = 14.sp)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(total) { i ->
                Box(Modifier.size(width = if (i == index) 22.dp else 8.dp, height = 8.dp).clip(CircleShape)
                    .background(if (i <= index) hueColor(hue, 0.5f, 1f) else Color.White.copy(alpha = 0.18f)))
            }
        }
    }
}

@Composable
fun BigButton(icon: androidx.compose.ui.graphics.vector.ImageVector, size: Dp, hue: Float, onClick: () -> Unit) {
    Box(
        Modifier.size(size).clip(CircleShape)
            .background(Brush.linearGradient(listOf(hueColor(hue, 0.6f, 1f), hueColor(hue + 40f, 0.85f, 0.7f))))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = Color.White, modifier = Modifier.size(size * 0.46f)) }
}

@Composable
private fun SourceTag(src: News.Source, hue: Float) {
    Text(src.label, color = Color(0xFF06101F), fontSize = 13.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(hueColor(hue, 0.45f, 1f)).padding(horizontal = 12.dp, vertical = 4.dp))
}

/** Khung phải ở chế độ Tin tức: chủ đề, báo, danh sách tin (chạm để đọc từ tin đó). */
@Composable
fun NewsList(st: NewsReader.State, hue: Float, modifier: Modifier) {
    val ctx = LocalContext.current
    val set by Store.settings.collectAsStateWithLifecycle()
    Column(modifier) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 10.dp)) {
            items(News.Topic.entries) { t ->
                Pill(t.label, set.newsTopic == t, hue, big = true) {
                    Store.settings { it.copy(newsTopic = t) }
                    NewsReader.start(ctx, t)
                }
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 10.dp)) {
            items(News.Source.entries) { src ->
                val on = src in set.newsSources
                val n = st.sources[src]
                val note = when {
                    !on -> ""
                    st.sources.containsKey(src) && n == null -> " · lỗi"
                    n != null -> " · $n"
                    else -> ""
                }
                Pill((if (on) "✓ " else "") + src.label + note, on, hue) {
                    Store.settings { s ->
                        val list = if (on) s.newsSources - src else s.newsSources + src
                        s.copy(newsSources = list.ifEmpty { s.newsSources })
                    }
                }
            }
        }
        if (st.items.isEmpty()) {
            Empty("Chưa có bản tin", "Chọn chủ đề phía trên hoặc bấm ▶ để nghe ${set.newsCount} tin mới nhất từ các báo đã chọn.")
        } else {
            val list = rememberLazyListState()
            LaunchedEffect(st.index) { if (st.index >= 0) list.animateScrollToItem(st.index) }
            LazyColumn(state = list, verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 12.dp)) {
                itemsIndexed(st.items) { i, item ->
                    val cur = i == st.index && st.active
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                            .background(if (cur) hueColor(hue, 0.6f, 0.55f).copy(alpha = 0.35f) else Glass)
                            .border(if (cur) 2.dp else 1.dp, if (cur) hueColor(hue, 0.5f, 1f) else GlassEdge, RoundedCornerShape(18.dp))
                            .clickable { NewsReader.readFrom(ctx, i) }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("${i + 1}", color = if (cur) hueColor(hue, 0.4f, 1f) else Muted, fontSize = 22.sp,
                            fontWeight = FontWeight.Black, modifier = Modifier.width(36.dp))
                        Column(Modifier.weight(1f)) {
                            Text(item.title, color = Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(listOfNotNull(item.source.label, item.time?.let { hhmm(it) }).joinToString(" · "), color = Muted, fontSize = 13.sp)
                        }
                        if (cur && st.phase == Phase.READING) MiniBars(hueColor(hue, 0.4f, 1f), Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
