package com.enddream.atomiclyric

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** 从 GitHub Release 检查新版本。只做提示和跳转，不在应用内静默安装。 */
object UpdateChecker {
    private const val API = "https://api.github.com/repos/ImCSG/Origin-AtomicLyric/releases/latest"
    private const val PREFS = "update_check"
    private const val INTERVAL = 6 * 3600_000L

    data class Release(
        val tag: String,
        val body: String,
        val page: String,
        val apk: String?,
        val assetTime: Long = 0L,
    )

    var latest by mutableStateOf<Release?>(null)
        private set
    var status by mutableStateOf("")
        private set

    private var checking = false
    private var lastShown = ""

    fun auto(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (now - prefs.getLong("last", 0L) < INTERVAL) return
        prefs.edit().putLong("last", now).apply()
        check(context, false)
    }

    fun manual(context: Context) = check(context, true)

    fun dismiss() {
        lastShow = latest?.tag
        latest = null
    }

    private var lastShow: String? = null

    private fun check(context: Context, manual: Boolean) {
        if (checking) return
        checking = true
        if (manual) status = "检查中…"
        val pkg = try {
            context.packageManager.getPackageInfo(context.packageName, 0)
        } catch (_: Throwable) {
            null
        }
        val current = "v" + (pkg?.versionName ?: "?")
        val installedAt = pkg?.lastUpdateTime ?: 0L
        Thread {
            try {
                val r = fetch()
                if (r == null) {
                    status = if (manual) "检查失败，请稍后重试" else ""
                } else if (newer(r.tag, current) ||
                    (r.tag == current && r.assetTime > installedAt + 120_000L)
                ) {
                    if (lastShow != r.tag) latest = r
                    status = "发现新版本 " + r.tag
                } else {
                    status = if (manual) "已是最新版本" else ""
                }
            } catch (t: Throwable) {
                status = if (manual) "检查失败：" + (t.message ?: t.javaClass.simpleName) else ""
            } finally {
                checking = false
            }
        }.start()
    }

    private fun fetch(): Release? {
        val conn = URL(API).openConnection() as HttpURLConnection
        conn.connectTimeout = 8000
        conn.readTimeout = 8000
        conn.setRequestProperty("User-Agent", "OriginAtomicLyric")
        conn.setRequestProperty("Accept", "application/vnd.github+json")
        try {
            if (conn.responseCode != 200) return null
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            val o = JSONObject(text)
            val tag = o.optString("tag_name").trim()
            if (tag.isEmpty()) return null
            var apk: String? = null
            var assetTime = 0L
            val assets = o.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val a = assets.getJSONObject(i)
                    if (a.optString("name").lowercase().endsWith(".apk")) {
                        apk = a.optString("browser_download_url")
                        assetTime = parseTime(a.optString("updated_at"))
                        break
                    }
                }
            }
            return Release(
                tag = tag,
                body = o.optString("body").trim(),
                page = o.optString("html_url", "https://github.com/ImCSG/Origin-AtomicLyric/releases"),
                apk = apk,
                assetTime = assetTime,
            )
        } finally {
            conn.disconnect()
        }
    }

    private fun parseTime(iso: String): Long = try {
        java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }.parse(iso)?.time ?: 0L
    } catch (_: Throwable) {
        0L
    }

    private fun newer(remote: String, local: String): Boolean {
        val r = Regex("(?i)csgv(\\d+)").find(remote)?.groupValues?.get(1)?.toIntOrNull()
        val l = Regex("(?i)csgv(\\d+)").find(local)?.groupValues?.get(1)?.toIntOrNull()
        if (r != null && l != null) return r > l
        return remote != local && r != null
    }
}
