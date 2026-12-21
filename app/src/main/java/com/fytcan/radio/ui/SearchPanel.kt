package com.fytcan.radio.ui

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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import com.fytcan.radio.core.Library
import com.fytcan.radio.core.RadioBrowser
import com.fytcan.radio.core.Station
import com.fytcan.radio.data.Net
import com.fytcan.radio.data.Store
import com.fytcan.radio.player.RadioEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Tìm kênh trên Radio Browser: gõ tên (VOH, Joy FM, BBC…), chạm để nghe thử, ＋ để thêm vào Yêu thích.
 * Ô trống = các kênh nhiều người nghe nhất.
 */
@Composable
fun SearchPanel(ui: RadioEngine.Ui, lib: Library, modifier: Modifier) {
    var q by rememberSaveable { mutableStateOf("") }
    var vnOnly by rememberSaveable { mutableStateOf(true) }
    var results by remember { mutableStateOf<List<Station>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var retry by remember { mutableStateOf(0) }
    val hue = ui.station?.hue ?: 220f

    LaunchedEffect(q, vnOnly, retry) {
        if (q.isNotBlank()) delay(600)   // chờ gõ xong
        loading = true
        error = null
        val r = withContext(Dispatchers.IO) {
            runCatching { RadioBrowser.parse(Net.text(RadioBrowser.searchUrl(q, vnOnly))).map(RadioBrowser::toStation) }
        }
        loading = false
        r.onSuccess { results = it }.onFailure { error = "Không tải được danh sách. Kiểm tra mạng rồi chạm để thử lại." }
    }

    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = q, onValueChange = { q = it }, singleLine = true,
                placeholder = { Text("Tên kênh: VOH, Joy FM, BBC…", color = Muted) },
                leadingIcon = { Icon(RIcons.Search, null, tint = Muted) },
                trailingIcon = {
                    if (q.isNotEmpty()) Box(Modifier.size(40.dp).clip(CircleShape).clickable { q = "" }, contentAlignment = Alignment.Center) {
                        Icon(RIcons.Close, "Xóa", tint = Muted, modifier = Modifier.size(20.dp))
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = hueColor(hue, 0.5f, 1f), unfocusedBorderColor = GlassEdge,
                    focusedContainerColor = Glass, unfocusedContainerColor = Glass,
                    focusedTextColor = Ink, unfocusedTextColor = Ink, cursorColor = hueColor(hue, 0.5f, 1f),
                ),
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(10.dp))
            Pill(if (vnOnly) "Việt Nam" else "Toàn thế giới", vnOnly, hue) { vnOnly = !vnOnly }
        }
        Spacer(Modifier.height(10.dp))
        when {
            loading && results.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = hueColor(hue, 0.5f, 1f))
            }
            error != null -> Box(Modifier.fillMaxSize().clickable { retry++ }, contentAlignment = Alignment.Center) {
                Text(error!!, color = Muted, fontSize = 16.sp)
            }
            results.isEmpty() -> Empty("Không thấy kênh nào", "Thử tên khác, hoặc chuyển sang \"Toàn thế giới\".")
            else -> LazyVerticalGrid(
                columns = GridCells.Adaptive(280.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(results, key = { it.id }) { s ->
                    val added = lib.byId(s.id) != null
                    StationCard(
                        s.copy(city = listOf(s.country, s.detail).filter { it.isNotBlank() }.joinToString(" · ").ifEmpty { s.city }),
                        current = ui.station?.id == s.id, playing = ui.station?.id == s.id && ui.active, fav = added,
                        onClick = { RadioEngine.play(lib.byId(s.id) ?: s, results) },
                        onLongClick = {},
                        onFav = {},
                        trailing = {
                            Box(
                                Modifier.size(44.dp).clip(CircleShape)
                                    .background(if (added) Good.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.08f))
                                    .clickable {
                                        Store.update { if (added) it.removeCustom(s.id) else it.addCustom(s) }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(if (added) RIcons.Check else RIcons.Plus, if (added) "Đã thêm" else "Thêm vào Yêu thích",
                                    tint = if (added) Good else Ink, modifier = Modifier.size(22.dp))
                            }
                        },
                    )
                }
            }
        }
    }
}

