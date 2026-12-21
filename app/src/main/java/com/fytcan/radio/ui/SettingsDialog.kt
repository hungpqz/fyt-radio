package com.fytcan.radio.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fytcan.radio.core.Library
import com.fytcan.radio.data.Store
import com.fytcan.radio.update.Updater

@Composable
fun SettingsDialog(lib: Library, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val up by Updater.state.collectAsStateWithLifecycle()
    var cleared by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = { TextButton(onClick = onClose) { Text("Xong") } },
        title = { Text("Cài đặt", fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Tự phát kênh cuối khi khởi động máy", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text("Khi màn hình khởi động lại, phát tiếp kênh nghe gần nhất.", color = Muted, fontSize = 13.sp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(checked = lib.autoplay, onCheckedChange = { v -> Store.update { it.copy(autoplay = v) } })
                }
                HorizontalDivider()
                Text("Phiên bản ${Updater.currentName(ctx)}", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    when (val s = up) {
                        Updater.State.Idle -> "Bấm để kiểm tra bản mới."
                        Updater.State.Checking -> "Đang kiểm tra…"
                        is Updater.State.UpToDate -> "Đang dùng bản mới nhất."
                        is Updater.State.Available -> "Có bản mới ${s.info.versionName}: ${s.info.notes}"
                        is Updater.State.Downloading -> "Đang tải ${s.percent}%…"
                        Updater.State.WaitingUser -> "Bấm \"Cập nhật\" trên bảng của Android để cài."
                        is Updater.State.Error -> s.message
                    },
                    color = Muted, fontSize = 13.sp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { Updater.check(ctx) }) { Text("Kiểm tra") }
                    (up as? Updater.State.Available)?.let { a ->
                        OutlinedButton(onClick = { Updater.install(ctx, a.info) }) { Text("Cập nhật") }
                    }
                }
                HorizontalDivider()
                Text("Link phát", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    "Kênh VOV dùng link phát của VOV Media, có link dự phòng. Kênh khác được tra qua Radio Browser " +
                        "(radio-browser.info) rồi nhớ lại. Một kênh không phát được thì xóa link đã nhớ để tra lại.",
                    color = Muted, fontSize = 13.sp,
                )
                OutlinedButton(onClick = { Store.clearUrlCache(); cleared = true }) {
                    Text(if (cleared) "Đã xóa link đã nhớ" else "Xóa link đã nhớ")
                }
                HorizontalDivider()
                Text("Mẹo: phím ⏮ ⏭ trên vô lăng chuyển kênh trong danh sách bạn đang xem (Yêu thích, Tất cả…). " +
                    "Giữ lâu ô kênh tự thêm để xóa.", color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(4.dp))
                Text("Mã nguồn: github.com/hungpqz/fyt-radio", color = Muted, fontSize = 12.sp, modifier = Modifier.fillMaxWidth().padding(top = 2.dp))
            }
        },
    )
}
