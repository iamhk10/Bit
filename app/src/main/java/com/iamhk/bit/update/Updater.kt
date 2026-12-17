package com.iamhk.bit.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import com.iamhk.bit.data.Prefs
import com.iamhk.bit.ui.lock.Lock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** In-app updates: looks at the latest GitHub release, downloads Bit.apk and hands it to the installer. */
object Updater {
    private const val REPO = "iamhk10/Bit"

    class Info(val code: Int, val name: String, val notes: String, val url: String, val size: Long)

    enum class State { Idle, Downloading, Ready, NeedPermission, Error }

    var available by mutableStateOf<Info?>(null)
    var state by mutableStateOf(State.Idle)
    var progress by mutableStateOf(0f)
    var error by mutableStateOf("")
    var dismissed by mutableStateOf(false)

    fun versionCode(ctx: Context): Int {
        val pi = ctx.packageManager.getPackageInfo(ctx.packageName, 0)
        return if (Build.VERSION.SDK_INT >= 28) pi.longVersionCode.toInt() else @Suppress("DEPRECATION") pi.versionCode
    }

    fun versionName(ctx: Context): String =
        ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "1.0"

    private fun open(url: String): HttpURLConnection {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 12000
        c.readTimeout = 20000
        c.instanceFollowRedirects = true
        c.setRequestProperty("Accept", "application/vnd.github+json")
        c.setRequestProperty("User-Agent", "Bit-App")
        return c
    }

    private fun cleanNotes(body: String): String =
        body.lines().map { it.trim() }
            .filter { it.startsWith("* ") || it.startsWith("- ") }
            .map { it.drop(2).replace(Regex(" by @\\S+ in \\S+$"), "").trim() }
            .filter { it.isNotEmpty() }
            .take(6).joinToString("\n") { "•  $it" }

    /** Returns true if a newer version exists (and makes the update dialog show). */
    suspend fun check(ctx: Context): Boolean? = withContext(Dispatchers.IO) {
        try {
            val c = open("https://api.github.com/repos/$REPO/releases/latest")
            if (c.responseCode != 200) return@withContext null
            val j = JSONObject(c.inputStream.bufferedReader().use { it.readText() })
            val tag = j.optString("tag_name")
            val code = tag.substringAfterLast('.').filter { it.isDigit() }.toIntOrNull() ?: return@withContext null
            var url = ""
            var size = 0L
            val assets = j.optJSONArray("assets")
            if (assets != null) for (i in 0 until assets.length()) {
                val a = assets.getJSONObject(i)
                if (a.optString("name").endsWith(".apk")) {
                    url = a.optString("browser_download_url")
                    size = a.optLong("size")
                    break
                }
            }
            Prefs.lastUpdateCheck = System.currentTimeMillis()
            Prefs.save()
            if (code > versionCode(ctx) && url.startsWith("https://github.com/$REPO/")) {
                available = Info(code, tag.removePrefix("v"), cleanNotes(j.optString("body")), url, size)
                dismissed = false
                if (state == State.Error) state = State.Idle
                true
            } else {
                available = null
                false
            }
        } catch (e: Exception) {
            null
        }
    }

    suspend fun autoCheck(ctx: Context) {
        if (!Prefs.autoUpdate) return
        if (System.currentTimeMillis() - Prefs.lastUpdateCheck < 30 * 60 * 1000L) return
        check(ctx)
    }

    suspend fun download(ctx: Context) = withContext(Dispatchers.IO) {
        val info = available ?: return@withContext
        state = State.Downloading
        progress = 0f
        try {
            val dir = File(ctx.cacheDir, "updates").apply {
                mkdirs()
                listFiles()?.forEach { it.delete() }
            }
            val f = File(dir, "Bit-update.apk")
            val c = open(info.url)
            c.setRequestProperty("Accept", "application/octet-stream")
            if (c.responseCode != 200) throw IllegalStateException("Server said " + c.responseCode)
            val total = c.contentLengthLong.takeIf { it > 0 } ?: info.size
            var done = 0L
            c.inputStream.use { ins ->
                f.outputStream().use { out ->
                    val buf = ByteArray(32 * 1024)
                    while (true) {
                        val n = ins.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        done += n
                        if (total > 0) progress = (done.toFloat() / total).coerceIn(0f, 1f)
                    }
                }
            }
            if (f.length() < 100_000) throw IllegalStateException("Downloaded file looks incomplete")
            state = State.Ready
            install(ctx)
        } catch (e: Exception) {
            error = e.message ?: "Download failed"
            state = State.Error
        }
    }

    /** Opens the system installer; Android verifies the new APK has the same signature as this app. */
    fun install(ctx: Context) {
        val app = ctx.applicationContext
        val f = File(File(app.cacheDir, "updates"), "Bit-update.apk")
        if (!f.exists()) {
            state = State.Idle
            return
        }
        Lock.bypass = true
        if (Build.VERSION.SDK_INT >= 26 && !app.packageManager.canRequestPackageInstalls()) {
            state = State.NeedPermission
            app.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + app.packageName))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            return
        }
        val uri = FileProvider.getUriForFile(app, app.packageName + ".fileprovider", f)
        app.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        state = State.Ready
    }
}
