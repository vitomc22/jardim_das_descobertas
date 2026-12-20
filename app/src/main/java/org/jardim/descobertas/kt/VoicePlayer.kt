// Reprodutor de voz offline em Ogg/Opus (assets/voice/) com fallback melhorado para TextToSpeech.
package org.jardim.descobertas.kt

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

class VoicePlayer(private val context: Context) {
    private val assets = context.assets
    private val available: Set<String> = runCatching {
        assets.list("voice")?.toHashSet() ?: emptySet()
    }.getOrDefault(emptySet())

    private val mainHandler = Handler(Looper.getMainLooper())
    private var mediaPlayer: MediaPlayer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var playToken = 0
    private var pendingOnDone: (() -> Unit)? = null

    init {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val engine = tts ?: return@TextToSpeech
                val ptBr = Locale.forLanguageTag("pt-BR")
                engine.language = ptBr
                // Seleciona a melhor voz pt-BR offline disponível como fallback.
                runCatching {
                    val best = engine.voices
                        ?.filter { it.locale.language == "pt" && it.locale.country.equals("BR", ignoreCase = true) && !it.isNetworkConnectionRequired }
                        ?.maxByOrNull { it.quality }
                    if (best != null) engine.voice = best
                }
                engine.setSpeechRate(0.96f)
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        val expected = "jardim-$playToken"
                        if (utteranceId == expected) {
                            mainHandler.post { notifyDone() }
                        }
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        mainHandler.post { notifyDone() }
                    }
                })
                ttsReady = true
            }
        }
    }

    private fun notifyDone() {
        val cb = pendingOnDone
        pendingOnDone = null
        cb?.invoke()
    }

    fun speak(segments: List<String>, onDone: (() -> Unit)? = null) {
        val clean = segments.map { it.trim() }.filter { it.isNotEmpty() }
        if (clean.isEmpty()) {
            onDone?.let { mainHandler.post(it) }
            return
        }

        mainHandler.post {
            stopInternal()
            val token = playToken
            pendingOnDone = onDone
            val files = clean.map { voiceClipKey(it) }
            if (files.all { it in available }) {
                playQueue(files, 0, token)
            } else if (ttsReady) {
                val joined = clean.joinToString(" ")
                val res = tts?.speak(joined, TextToSpeech.QUEUE_FLUSH, null, "jardim-$token")
                if (res != TextToSpeech.SUCCESS) {
                    notifyDone()
                }
            } else {
                notifyDone()
            }
        }
    }

    private fun playQueue(files: List<String>, index: Int, token: Int) {
        if (token != playToken) return
        if (index >= files.size) {
            notifyDone()
            return
        }
        val fileName = files[index]
        runCatching {
            val mp = MediaPlayer()
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            assets.openFd("voice/$fileName").use { afd ->
                mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            }
            mp.setOnCompletionListener { finished ->
                finished.release()
                if (mediaPlayer === finished) mediaPlayer = null
                if (token == playToken) {
                    if (index + 1 < files.size) {
                        mainHandler.postDelayed({ playQueue(files, index + 1, token) }, 90L)
                    } else {
                        notifyDone()
                    }
                }
            }
            mp.setOnErrorListener { failed, _, _ ->
                failed.release()
                if (mediaPlayer === failed) mediaPlayer = null
                if (token == playToken) {
                    playQueue(files, index + 1, token)
                }
                true
            }
            mediaPlayer = mp
            mp.prepare()
            mp.start()
        }.onFailure {
            mediaPlayer?.release()
            mediaPlayer = null
            if (token == playToken) {
                playQueue(files, index + 1, token)
            }
        }
    }

    private fun stopInternal() {
        playToken++
        pendingOnDone = null
        mainHandler.removeCallbacksAndMessages(null)
        runCatching {
            mediaPlayer?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        }
        mediaPlayer = null
        runCatching { tts?.stop() }
    }

    fun stop() {
        mainHandler.post { stopInternal() }
    }

    fun release() {
        stopInternal()
        runCatching { tts?.shutdown() }
        tts = null
        ttsReady = false
    }
}
