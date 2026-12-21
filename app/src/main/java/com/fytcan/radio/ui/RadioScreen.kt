@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.fytcan.radio.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import android.os.SystemClock
import kotlinx.coroutines.delay
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fytcan.radio.core.Genre
import com.fytcan.radio.core.Library
import com.fytcan.radio.core.Station
import com.fytcan.radio.data.Store
import com.fytcan.radio.player.RadioEngine
import com.fytcan.radio.player.RadioEngine.Phase
import com.fytcan.radio.update.Updater
import com.fytcan.radio.news.NewsReader

enum class Tab(val label: String) { ALL("Tất cả"), FAV("Yêu thích"), RECENT("Gần đây"), SEARCH("Tìm kênh") }

@Composable
fun RadioScreen() {
    val ui by RadioEngine.ui.collectAsStateWithLifecycle()
    val lib by Store.library.collectAsStateWithLifecycle()
    val news by NewsReader.state.collectAsStateWithLifecycle()
    val ambient by UiBus.ambient.collectAsStateWithLifecycle()
    var settings by remember { mutableStateOf(false) }
    var mode by rememberSaveable { mutableStateOf(Mode.RADIO) }
    // Bản tin bắt đầu đọc (kể cả từ phím vô lăng): chuyển sang màn Tin tức.
    LaunchedEffect(news.phase) { if (news.phase == NewsReader.Phase.LOADING) mode = Mode.NEWS }
    val set by Store.settings.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    // Không chạm đủ lâu: tự vào màn tối. Khi đang mở: kiểm bản mới định kỳ.
    LaunchedEffect(set.ambientMinutes) {
        while (true) {
            delay(5_000)
            val idle = SystemClock.uptimeMillis() - UiBus.lastTouch
            if (set.ambientMinutes > 0 && !UiBus.ambient.value && idle > set.ambientMinutes * 60_000L) UiBus.ambient.value = true
        }
    }
    LaunchedEffect(Unit) {
        while (true) { delay(60 * 60_000L); Updater.checkOccasionally(ctx) }
    }
    val hue = if (mode == Mode.NEWS) 205f else ui.station?.hue ?: 222f
    Box(Modifier.fillMaxSize()) {
        Backdrop(hue, ui.phase == Phase.PLAYING || news.phase == NewsReader.Phase.READING)
        BoxWithConstraints(Modifier.fillMaxSize().padding(20.dp)) {
            val wide = maxWidth > maxHeight * 1.15f
            val wideArt = (maxHeight * 0.40f).coerceIn(140.dp, 280.dp)
            val tallArt = (maxWidth * 0.42f).coerceIn(120.dp, 240.dp)
            val left: @Composable (Modifier, Dp) -> Unit = { m, art ->
                if (mode == Mode.NEWS) NewsNow(news, hue, m) else NowPlaying(ui, lib, m, art)
            }
            val right: @Composable (Modifier) -> Unit = { m ->
                Column(m) {
                    TopBar(mode, hue, onMode = { mode = it }, onSettings = { settings = true })
                    Spacer(Modifier.height(14.dp))
                    if (mode == Mode.NEWS) NewsList(news, hue, Modifier.fillMaxSize()) else Browser(ui, lib, Modifier.fillMaxSize())
                }
            }
            if (wide) {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                    left(Modifier.weight(0.42f).fillMaxHeight(), wideArt)
                    right(Modifier.weight(0.58f).fillMaxHeight())
                }
            } else {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    left(Modifier.fillMaxWidth(), tallArt)
                    right(Modifier.weight(1f).fillMaxWidth())
                }
            }
        }
        if (settings) SettingsDialog(lib) { settings = false }
        UpdatePrompt()
        if (ambient) AmbientScreen(onExit = { UiBus.ambient.value = false })
    }
}

/** Thanh trên: tên app, Radio / Tin tức, đồng hồ, màn tối, cài đặt. */
@Composable
private fun TopBar(mode: Mode, hue: Float, onMode: (Mode) -> Unit, onSettings: () -> Unit) {
    val now by clockFlow().collectAsStateWithLifecycle(System.currentTimeMillis())
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(RIcons.Waves, null, tint = hueColor(hue, 0.45f, 1f), modifier = Modifier.size(30.dp))
        Spacer(Modifier.width(10.dp))
        Mode.entries.forEach { m ->
            Pill(m.label, mode == m, hue, big = true) { onMode(m) }
            Spacer(Modifier.width(8.dp))
        }
        Spacer(Modifier.weight(1f))
        Text(hhmm(now), color = Ink, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(12.dp))
        RoundButton(RIcons.Moon, 48.dp) { UiBus.ambient.value = true }
        Spacer(Modifier.width(8.dp))
        RoundButton(RIcons.Settings, 48.dp, onClick = onSettings)
    }
}

/** Bản mới đã tải xong: hỏi cài ngay. */
@Composable
private fun UpdatePrompt() {
    val st by Updater.state.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val r = st as? Updater.State.Ready ?: return
    if (Updater.postponed == r.info.versionCode) return
    var hide by remember(r.info.versionCode) { mutableStateOf(false) }
    if (hide) return
    AlertDialog(
        onDismissRequest = { Updater.postponed = r.info.versionCode; hide = true },
        title = { Text("Có bản mới ${r.info.versionName}", fontWeight = FontWeight.Bold) },
        text = { Text("Đã tải sẵn. ${r.info.notes}".trim(), color = Muted) },
        confirmButton = { TextButton(onClick = { Updater.install(ctx, r.info) }) { Text("Cài ngay") } },
        dismissButton = { TextButton(onClick = { Updater.postponed = r.info.versionCode; hide = true }) { Text("Để sau") } },
    )
}

// ---------------- Đang phát ----------------

@Composable
private fun NowPlaying(ui: RadioEngine.Ui, lib: Library, modifier: Modifier, artSize: Dp) {
    val s = ui.station
    val playing = ui.phase == Phase.PLAYING
    Column(
        modifier.clip(RoundedCornerShape(32.dp)).background(Glass).border(1.dp, GlassEdge, RoundedCornerShape(32.dp))
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        AnimatedContent(s, transitionSpec = { fadeIn(tween(450)) togetherWith fadeOut(tween(300)) }, label = "art") { st ->
            GlowArt(st, artSize, playing)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            StatusBadge(ui.phase)
            Spacer(Modifier.height(10.dp))
            Text(s?.name ?: "Chọn một kênh để nghe", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            Text(
                listOfNotNull(s?.subtitle, s?.detail?.takeIf { it.isNotBlank() }).joinToString(" · ").ifEmpty { "Radio trực tuyến miễn phí" },
                color = Muted, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            val line = ui.message ?: ui.song?.let { "♪ $it" }
            Text(
                line ?: " ",
                color = if (ui.phase == Phase.ERROR) Live else hueColor(s?.hue ?: 220f, 0.35f, 1f),
                fontSize = 15.sp, maxLines = 1, textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp).basicMarquee(),
            )
        }
        Equalizer(playing, s?.hue ?: 220f, Modifier.fillMaxWidth().height(46.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            val fav = s != null && lib.isFavorite(s.id)
            RoundButton(if (fav) RIcons.Heart else RIcons.HeartOutline, 56.dp, tint = if (fav) Live else Ink, enabled = s != null) {
                s?.let { st -> Store.update { it.toggleFavorite(st.id) } }
            }
            RoundButton(RIcons.Prev, 64.dp, enabled = s != null) { RadioEngine.previous() }
            PlayButton(ui, 92.dp)
            RoundButton(RIcons.Next, 64.dp, enabled = s != null) { RadioEngine.next() }
            Spacer(Modifier.width(56.dp))
        }
    }
}

@Composable
private fun PlayButton(ui: RadioEngine.Ui, size: Dp) {
    val hue = ui.station?.hue ?: 220f
    val c1 by animateColorAsState(hueColor(hue, 0.6f, 1f), tween(800), label = "p1")
    val c2 by animateColorAsState(hueColor(hue + 40f, 0.85f, 0.7f), tween(800), label = "p2")
    Box(
        Modifier.size(size).clip(CircleShape).background(Brush.linearGradient(listOf(c1, c2)))
            .clickable(enabled = ui.station != null) { RadioEngine.toggle() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(if (ui.active) RIcons.Pause else RIcons.Play, contentDescription = if (ui.active) "Tạm dừng" else "Phát",
            tint = Color.White, modifier = Modifier.size(size * 0.46f))
    }
}

@Composable
internal fun RoundButton(icon: ImageVector, size: Dp, tint: Color = Ink, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        Modifier.size(size).clip(CircleShape).background(Color.White.copy(alpha = 0.08f))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = if (enabled) tint else tint.copy(alpha = 0.35f), modifier = Modifier.size(size * 0.45f))
    }
}

// ---------------- Danh sách kênh ----------------

@Composable
private fun Browser(ui: RadioEngine.Ui, lib: Library, modifier: Modifier) {
    var tab by rememberSaveable { mutableStateOf(if (lib.favorites.isNotEmpty()) Tab.FAV else Tab.ALL) }
    var genre by rememberSaveable { mutableStateOf<Genre?>(null) }
    val update by Updater.state.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    Column(modifier) {
        (update as? Updater.State.Available)?.let { a ->
            Row(
                Modifier.padding(bottom = 10.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Good.copy(alpha = 0.16f))
                    .clickable { Updater.install(ctx, a.info) }.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Có bản mới ${a.info.versionName}", color = Good, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("Cập nhật", color = Good, fontWeight = FontWeight.Black)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Tab.entries.forEach { t ->
                val count = when (t) { Tab.FAV -> lib.favorites.size; else -> 0 }
                Pill(t.label + if (count > 0) "  $count" else "", tab == t, ui.station?.hue ?: 220f, big = true) { tab = t }
            }
        }
        Spacer(Modifier.height(12.dp))
        val play: (Station, List<Station>) -> Unit = { s, list -> RadioEngine.play(s, list) }
        when (tab) {
            Tab.ALL -> {
                val all = lib.all()
                val genres = Genre.entries.filter { g -> all.any { it.genre == g } }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 10.dp)) {
                    item { Pill("Mọi thể loại", genre == null, ui.station?.hue ?: 220f) { genre = null } }
                    items(genres) { g -> Pill(g.label, genre == g, ui.station?.hue ?: 220f) { genre = if (genre == g) null else g } }
                }
                val list = all.filter { genre == null || it.genre == genre }
                StationGrid(list, ui, lib, play)
            }
            Tab.FAV -> {
                val list = lib.favoriteStations()
                if (list.isEmpty()) Empty("Chưa có kênh yêu thích", "Chạm ♡ trên ô kênh hoặc ở khung Đang phát để thêm. Phím ⏮ ⏭ sẽ chuyển giữa các kênh yêu thích.")
                else StationGrid(list, ui, lib, play)
            }
            Tab.RECENT -> {
                val list = lib.recentStations()
                if (list.isEmpty()) Empty("Chưa nghe kênh nào", "Các kênh bạn nghe sẽ hiện ở đây.")
                else StationGrid(list, ui, lib, play)
            }
            Tab.SEARCH -> SearchPanel(ui, lib, Modifier.fillMaxSize())
        }
    }
}

@Composable
fun Pill(text: String, selected: Boolean, hue: Float, big: Boolean = false, onClick: () -> Unit) {
    val bg by animateColorAsState(if (selected) hueColor(hue, 0.55f, 0.95f) else Color.White.copy(alpha = 0.07f), tween(300), label = "pill")
    Box(
        Modifier.clip(RoundedCornerShape(50)).background(bg).clickable(onClick = onClick)
            .padding(horizontal = if (big) 18.dp else 14.dp, vertical = if (big) 10.dp else 7.dp),
    ) {
        Text(text, color = if (selected) Color(0xFF06101F) else Ink, fontSize = if (big) 16.sp else 14.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
    }
}

@Composable
private fun StationGrid(list: List<Station>, ui: RadioEngine.Ui, lib: Library, play: (Station, List<Station>) -> Unit) {
    var remove by remember { mutableStateOf<Station?>(null) }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(220.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(list, key = { it.id }) { s ->
            StationCard(
                s, current = ui.station?.id == s.id, playing = ui.station?.id == s.id && ui.active, fav = lib.isFavorite(s.id),
                onClick = { play(s, list) },
                onLongClick = { if (s.custom) remove = s },
                onFav = { Store.update { it.toggleFavorite(s.id) } },
            )
        }
    }
    remove?.let { s ->
        AlertDialog(
            onDismissRequest = { remove = null },
            title = { Text("Xóa kênh \"${s.name}\"?") },
            text = { Text("Kênh bạn tự thêm sẽ bị xóa khỏi danh sách. Bạn có thể tìm và thêm lại sau.") },
            confirmButton = { TextButton(onClick = { Store.update { it.removeCustom(s.id) }; remove = null }) { Text("Xóa") } },
            dismissButton = { TextButton(onClick = { remove = null }) { Text("Để lại") } },
        )
    }
}

@Composable
fun StationCard(
    s: Station, current: Boolean, playing: Boolean, fav: Boolean,
    onClick: () -> Unit, onLongClick: () -> Unit, onFav: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    val bg by animateColorAsState(if (current) hueColor(s.hue, 0.6f, 0.55f).copy(alpha = 0.35f) else Glass, tween(300), label = "card")
    val edge = if (current) hueColor(s.hue, 0.5f, 1f) else GlassEdge
    Row(
        Modifier.fillMaxWidth().height(84.dp).clip(RoundedCornerShape(20.dp)).background(bg)
            .border(if (current) 2.dp else 1.dp, edge, RoundedCornerShape(20.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StationArt(s, 58.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(s.name, color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (playing) {
                    MiniBars(hueColor(s.hue, 0.4f, 1f), Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text(s.subtitle, color = Muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (trailing != null) trailing()
        else Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onFav), contentAlignment = Alignment.Center) {
            Icon(if (fav) RIcons.Heart else RIcons.HeartOutline, if (fav) "Bỏ yêu thích" else "Yêu thích",
                tint = if (fav) Live else Muted, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
fun Empty(title: String, body: String) {
    Column(Modifier.fillMaxSize().padding(top = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(RIcons.Waves, null, tint = Muted, modifier = Modifier.size(56.dp))
        Spacer(Modifier.height(12.dp))
        Text(title, color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(body, color = Muted, fontSize = 15.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp, start = 40.dp, end = 40.dp))
    }
}
