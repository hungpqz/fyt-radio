package com.fytcan.radio.update

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import com.fytcan.radio.BuildConfig
import com.fytcan.radio.data.Net
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

/**
 * Tự cập nhật từ trang phát hành công khai của repo (version.json + RadioViet.apk).
 * Mở app là kiểm (tối đa 30 phút một lần, và mỗi giờ khi app đang mở); có bản mới thì tự tải về,
 * tải xong hiện bảng "Cài ngay". Android vẫn cần người dùng bấm Cập nhật một lần (không cài ngầm được).
 */
object Updater {
    private const val TAG = "RadioViet"
    private const val CHECK_EVERY_MS = 30 * 60 * 1000L

    data class Info(val versionCode: Long, val versionName: String, val notes: String, val apk: String)

    sealed interface State {
        data object Idle : State
        data object Checking : State
        data class UpToDate(val current: String) : State
        data class Available(val info: Info) : State
        data class Downloading(val percent: Int) : State
        /** Đã tải xong, chờ người dùng bấm Cài. */
        data class Ready(val info: Info, val file: File) : State
        data object WaitingUser : State
        data class Error(val message: String) : State
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow<State>(State.Idle)
    val state: StateFlow<State> = _state

    fun currentCode(c: Context): Long =
        c.packageManager.getPackageInfo(c.packageName, 0).let { if (Build.VERSION.SDK_INT >= 28) it.longVersionCode else @Suppress("DEPRECATION") it.versionCode.toLong() }

    fun currentName(c: Context): String = c.packageManager.getPackageInfo(c.packageName, 0).versionName ?: "?"

    /** Kiểm bản mới (bấm trong Cài đặt). */
    fun check(c: Context) = scope.launch { checkNow(c.applicationContext) }

    /** Mở app (và mỗi giờ khi đang mở): kiểm bản mới, có thì tự tải về để sẵn. Tối đa 30 phút kiểm một lần. */
    fun checkOccasionally(c: Context) {
        val app = c.applicationContext
        if (_state.value is State.Downloading || _state.value is State.Ready || _state.value is State.WaitingUser) return
        val sp = app.getSharedPreferences("update", Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (now - sp.getLong("last_check", 0) < CHECK_EVERY_MS) return
        sp.edit().putLong("last_check", now).apply()
        scope.launch {
            val info = checkNow(app) ?: return@launch
            runCatching { prepare(app, info) }.onFailure {
                Log.w(TAG, "Tải bản mới lỗi", it)
                _state.value = State.Available(info)
            }
        }
    }

    /** Bản người dùng bấm "Để sau" (không hỏi lại trong lần mở app này). */
    @Volatile var postponed: Long = 0

    /** Tải APK về và kiểm tra, xong thì trạng thái Ready. */
    private fun prepare(app: Context, info: Info): File {
        val f = File(app.cacheDir, "update.apk")
        download(BuildConfig.UPDATE_BASE + info.apk, f)
        val pi = app.packageManager.getPackageArchiveInfo(f.path, 0) ?: error("File tải về không phải APK")
        check(pi.packageName == app.packageName) { "APK sai gói: ${pi.packageName}" }
        _state.value = State.Ready(info, f)
        return f
    }

    private fun checkNow(c: Context): Info? {
        _state.value = State.Checking
        return runCatching {
            val o = JSONObject(Net.text(BuildConfig.UPDATE_BASE + "version.json"))
            val info = Info(o.getLong("versionCode"), o.optString("versionName"), o.optString("notes"),
                o.optString("apk", "RadioViet.apk"))
            if (info.versionCode > currentCode(c)) { _state.value = State.Available(info); info }
            else { _state.value = State.UpToDate(currentName(c)); null }
        }.getOrElse {
            Log.w(TAG, "Kiểm bản mới lỗi", it)
            _state.value = State.Error("Không kiểm được bản mới: ${it.message}")
            null
        }
    }

    fun install(c: Context, info: Info) {
        val app = c.applicationContext
        if (Build.VERSION.SDK_INT >= 26 && !app.packageManager.canRequestPackageInstalls()) {
            _state.value = State.Error("Cần cho phép Radio Việt cài ứng dụng: bật lên rồi bấm Cập nhật lại.")
            app.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${app.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            return
        }
        scope.launch {
            runCatching {
                val ready = _state.value as? State.Ready
                val f = if (ready != null && ready.info.versionCode == info.versionCode && ready.file.exists()) ready.file
                else prepare(app, info)
                _state.value = State.WaitingUser
                startSession(app, f)
            }.onFailure {
                Log.e(TAG, "Cập nhật lỗi", it)
                _state.value = State.Error("Cập nhật lỗi: ${it.message}")
            }
        }
    }

    private suspend fun startSession(c: Context, f: File) = withContext(Dispatchers.IO) {
        val pi = c.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
            .apply { setAppPackageName(c.packageName) }
        val id = pi.createSession(params)
        pi.openSession(id).use { s ->
            s.openWrite("RadioViet.apk", 0, f.length()).use { out ->
                f.inputStream().use { it.copyTo(out) }
                s.fsync(out)
            }
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
            val cb = PendingIntent.getBroadcast(c, id, Intent(c, InstallResultReceiver::class.java), flags)
            s.commit(cb.intentSender)
        }
    }

    private fun download(url: String, dst: File) {
        val conn = Net.open(url, readTimeout = 30_000)
        val total = conn.contentLengthLong
        conn.inputStream.use { input ->
            dst.outputStream().use { out ->
                val buf = ByteArray(64 * 1024)
                var done = 0L
                var last = -1
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                    done += n
                    val pct = if (total > 0) (done * 100 / total).toInt() else 0
                    if (pct != last) { last = pct; _state.value = State.Downloading(pct) }
                }
            }
        }
    }

    internal fun onInstallStatus(status: Int, msg: String?) {
        _state.value = when (status) {
            PackageInstaller.STATUS_SUCCESS -> State.Idle
            PackageInstaller.STATUS_PENDING_USER_ACTION -> State.WaitingUser
            PackageInstaller.STATUS_FAILURE_ABORTED -> State.Error("Đã hủy cài đặt")
            else -> State.Error("Cài không được (mã $status): ${msg ?: ""}")
        }
    }
}

/** Kết quả phiên cài: cần người dùng xác nhận thì mở màn xác nhận của Android. */
class InstallResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            @Suppress("DEPRECATION")
            val confirm = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
            confirm?.let { context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
        Updater.onInstallStatus(status, intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE))
    }
}
