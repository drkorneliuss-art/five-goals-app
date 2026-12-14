package com.shamil.fivegoals.audio

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.speech.tts.TextToSpeech
import java.io.File
import java.util.Locale

/** Диктофон: запись в AAC (.m4a) во внутреннюю память приложения. */
class VoiceRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var file: File? = null
    private var startedAt = 0L

    val isRecording: Boolean get() = recorder != null

    fun dir(): File = File(context.filesDir, "recordings").apply { mkdirs() }

    fun start(): Boolean {
        stopSafely()
        val f = File(dir(), "rec_${System.currentTimeMillis()}.m4a")
        val r = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(context) else @Suppress("DEPRECATION") MediaRecorder()
        return try {
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioEncodingBitRate(96_000)
            r.setAudioSamplingRate(44_100)
            r.setOutputFile(f.absolutePath)
            r.prepare(); r.start()
            recorder = r; file = f; startedAt = System.currentTimeMillis(); true
        } catch (e: Exception) {
            runCatching { r.release() }; f.delete(); false
        }
    }

    /** Возвращает (имя файла, длительность) или null, если запись не удалась. */
    fun stop(): Pair<String, Long>? {
        val r = recorder ?: return null
        val f = file
        recorder = null; file = null
        val ok = runCatching { r.stop() }.isSuccess
        runCatching { r.release() }
        if (!ok || f == null || !f.exists() || f.length() == 0L) { f?.delete(); return null }
        return f.name to (System.currentTimeMillis() - startedAt)
    }

    fun stopSafely() { runCatching { recorder?.stop() }; runCatching { recorder?.release() }; recorder = null }
}

class Player {
    private var mp: MediaPlayer? = null
    var playing: String? = null; private set

    fun play(file: File, onDone: () -> Unit) {
        stop()
        val p = MediaPlayer()
        try {
            p.setDataSource(file.absolutePath)
            p.setOnCompletionListener { stop(); onDone() }
            p.prepare(); p.start()
            mp = p; playing = file.name
        } catch (e: Exception) { runCatching { p.release() }; onDone() }
    }

    fun stop() { runCatching { mp?.stop() }; runCatching { mp?.release() }; mp = null; playing = null }
}

/** Офлайн-озвучка английских слов через системный TextToSpeech (голос английского языка должен быть установлен на телефоне). */
class Speaker(context: Context) : TextToSpeech.OnInitListener {
    private val tts = TextToSpeech(context.applicationContext, this)
    var ready = false; private set
    var missingVoice = false; private set

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) return
        val r = tts.setLanguage(Locale.US)
        missingVoice = r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED
        ready = !missingVoice
        tts.setSpeechRate(0.9f)
    }

    fun say(text: String, slow: Boolean = false) {
        if (!ready) return
        tts.setSpeechRate(if (slow) 0.6f else 0.9f)
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, text.hashCode().toString())
    }

    fun shutdown() { runCatching { tts.stop(); tts.shutdown() } }
}
