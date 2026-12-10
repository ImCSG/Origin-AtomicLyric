package com.enddream.atomiclyric

import android.os.SystemClock
import com.hchen.superlyricapi.LyricListener
import com.hchen.superlyricapi.LyricView
import com.hchen.superlyricapi.Receiver
import com.hchen.superlyricapi.SuperLyric
import com.hchen.superlyricapi.model.PlaybackState
import com.hchen.superlyricapi.model.Stop

object SuperLyricSource {
    private const val FRESH_MS = 15000L
    private const val RETRY_MS = 3000L
    private const val CHECK_MS = 5000L

    private val lock = Any()

    @Volatile
    private var installed = false

    @Volatile
    private var lastFrameAt = 0L

    @Volatile
    private var lastId = ""

    @Volatile
    private var cached: Lrc? = null

    @Volatile
    private var lastResult: Receiver.RegisterResult? = null

    @Volatile
    private var docTitle: String = ""

    @Volatile
    private var kick = false

    @JvmStatic
    fun docTitle(): String = docTitle

    @JvmStatic
    fun kick() {
        kick = true
    }

    private val listener = object : LyricListener {
        override fun onLyric(view: LyricView) {
            try {
                accept(view)
            } catch (t: Throwable) {
                Logx.e("superlyric frame", t)
            }
        }

        override fun onStop(stop: Stop) {
            lastFrameAt = 0L
            lastId = ""
            cached = null
            docTitle = ""
            NowPlaying.lrc = null
            Dump.line("SL stop")
        }
    }

    @JvmStatic
    fun install() {
        if (installed) {
            return
        }
        synchronized(lock) {
            if (installed) {
                return
            }
            installed = true
        }
        val thread = Thread({ loop() }, "superlyric")
        thread.isDaemon = true
        thread.priority = Thread.MIN_PRIORITY
        thread.start()
    }

    @JvmStatic
    fun active(): Boolean {
        val at = lastFrameAt
        return at > 0L && SystemClock.elapsedRealtime() - at < FRESH_MS
    }

    @JvmStatic
    fun cachedLrc(): Lrc? = cached

    @Volatile
    private var lastPoll = 0L

    @Volatile
    private var lastDiag = 0L

    @JvmStatic
    fun poll(): Boolean {
        val now = SystemClock.elapsedRealtime()
        if (now - lastPoll < 1000L) {
            return active()
        }
        lastPoll = now
        return try {
            if (!SuperLyric.isAvailable()) {
                diag("SL poll unavailable")
                return false
            }
            val view = SuperLyric.receiver().latest()
            if (view == null) {
                diag("SL latest null")
                return false
            }
            accept(view)
            NowPlaying.pkg.isNotEmpty() && view.publisher == NowPlaying.pkg
        } catch (t: Throwable) {
            diag("SL poll err " + t)
            false
        }
    }

    @JvmStatic
    fun onTrackChanged() {
        cached = null
        lastId = ""
    }

    private fun loop() {
        while (true) {
            try {
                if (!SuperLyric.isAvailable()) {
                    sleep(RETRY_MS)
                    continue
                }
                val result = SuperLyric.receiver().register(listener)
                if (result != lastResult) {
                    lastResult = result
                    Logx.i("superlyric register " + result)
                    Dump.lineForce("SL register " + result)
                }
                if (result != Receiver.RegisterResult.OK) {
                    sleep(RETRY_MS)
                    continue
                }
                while (true) {
                    sleep(CHECK_MS)
                    if (kick) {
                        kick = false
                        Dump.line("SL kick re-register")
                        break
                    }
                    if (!SuperLyric.isAvailable()) {
                        break
                    }
                    if (!SuperLyric.receiver().isRegistered(listener)) {
                        break
                    }
                }
            } catch (t: Throwable) {
                Logx.e("superlyric loop", t)
                diag("SL loop err " + t)
            }
            sleep(RETRY_MS)
        }
    }

    private fun diag(msg: String) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastDiag < 30000L) return
        lastDiag = now
        Dump.lineForce(msg)
    }

    private fun trim(v: String?): String {
        if (v == null) return ""
        return if (v.length > 24) v.substring(0, 24) else v
    }

    private fun sleep(ms: Long) {
        try {
            Thread.sleep(ms)
        } catch (_: InterruptedException) {
        }
    }

    @Volatile
    private var lastSkipLog = 0L

    private fun accept(view: LyricView) {
        val pub = view.publisher
        val cur = NowPlaying.pkg
        if (pub != null && pub.isNotEmpty() && cur.isNotEmpty() && pub != cur) {
            val now = SystemClock.elapsedRealtime()
            if (now - lastSkipLog > 30000L) {
                lastSkipLog = now
                Dump.lineForce("SL skip pub=" + pub + " cur=" + cur)
            }
            return
        }
        val doc = view.lyric
        val id = doc.id
        var lrc = cached
        if (id != lastId || lrc == null) {
            val src = doc.lines
            if (src.isEmpty()) {
                return
            }
            val times = LongArray(src.size)
            val texts = arrayOfNulls<String>(src.size)
            val trans = arrayOfNulls<String>(src.size)
            val words = arrayOfNulls<Array<Lrc.Word>>(src.size)
            var withWords = 0
            for (i in src.indices) {
                val line = src[i]
                times[i] = line.start
                texts[i] = line.text
                trans[i] = line.translation
                val ws = line.words
                if (!ws.isNullOrEmpty()) {
                    words[i] = Array(ws.size) { j ->
                        val w = ws[j]
                        Lrc.Word(w.text ?: "", w.start, w.end)
                    }
                    withWords++
                }
            }
            lrc = Lrc.fromLines(times, texts, trans, words) ?: return
            cached = lrc
            lastId = id
            docTitle = doc.title ?: ""
            NowPlaying.lrc = lrc
            var mapped = 0
            var sample: Lrc.Word? = null
            for (l in lrc.lines) {
                if (l.words != null && l.words.isNotEmpty()) {
                    mapped++
                    if (sample == null) {
                        sample = l.words[0]
                    }
                }
            }
            Dump.lineForce("SL doc id=" + id + " n=" + src.size + " words=" + withWords + "/" + src.size
                + " mapped=" + mapped + " w0=[" + trim(sample?.text) + "]"
                + " title=[" + trim(doc.title) + "] first=[" + trim(texts[0]) + "]")
            Logx.i("superlyric frame " + src.size + " lines id=" + id)
        }
        if (id == lastId && lrc != null && NowPlaying.lrc == null) {
            NowPlaying.lrc = lrc
        }
        var pos = view.position
        val lines = lrc.lines
        if (pos <= 0L) {
            val idx = view.index
            if (idx in lines.indices) {
                pos = lines[idx].time
            }
        }
        NowPlaying.frame(
            doc.title,
            doc.artist,
            doc.album,
            doc.duration,
            pos,
            view.speed,
            view.state == PlaybackState.PLAYING,
        )
        lastFrameAt = SystemClock.elapsedRealtime()
    }
}
