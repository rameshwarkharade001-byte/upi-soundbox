package com.upisoundbox.app

import android.content.Context
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import java.util.Locale

object SoundboxSpeaker {
    private var tts: TextToSpeech? = null
    private var isReady = false
    private val pendingQueue = mutableListOf<Pair<Double, String>>()
    private val mainHandler = Handler(Looper.getMainLooper())

    fun init(ctx: Context) {
        if (tts != null) return
        val appCtx = ctx.applicationContext
        tts = TextToSpeech(appCtx) { status ->
            if (status == TextToSpeech.SUCCESS) {
                isReady = true
                flushQueue(appCtx)
            }
        }
    }

    fun announce(ctx: Context, amount: Double, appName: String) {
        val appCtx = ctx.applicationContext
        if (tts == null) {
            pendingQueue.add(amount to appName)
            init(appCtx)
            return
        }
        if (!isReady) {
            pendingQueue.add(amount to appName)
            return
        }
        playChimeAndSpeak(appCtx, amount, appName)
    }

    private fun flushQueue(ctx: Context) {
        if (pendingQueue.isEmpty()) return
        val items = pendingQueue.toList()
        pendingQueue.clear()
        for ((amt, app) in items) {
            playChimeAndSpeak(ctx, amt, app)
        }
    }

    private fun playChimeAndSpeak(ctx: Context, amount: Double, appName: String) {
        mainHandler.post {
            try {
                if (PaymentStore.isVolumeBoost(ctx)) {
                    val am = ctx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                    if (am != null) {
                        val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                        val target = (maxVol * 0.92).toInt().coerceAtLeast(1)
                        val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC)
                        if (cur < target) {
                            am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
                        }
                    }
                }
            } catch (_: Exception) {
            }

            try {
                val mp = MediaPlayer.create(ctx, R.raw.payment_chime)
                mp?.setOnCompletionListener { player ->
                    try { player.release() } catch (_: Exception) {}
                }
                mp?.start()
            } catch (_: Exception) {
            }

            mainHandler.postDelayed({
                speakNow(ctx, amount, appName)
            }, 340L)
        }
    }

    private fun speakNow(ctx: Context, amount: Double, appName: String) {
        val engine = tts ?: return
        val lang = PaymentStore.getLanguage(ctx)
        val amtText = if (amount % 1.0 == 0.0) amount.toInt().toString() else String.format(Locale.US, "%.2f", amount)

        val (locale, phrase) = when (lang) {
            "mr" -> Locale("mr", "IN") to "$amtText रुपये $appName वरून मिळाले"
            "hi" -> Locale("hi", "IN") to "$amtText रुपये $appName पर प्राप्त हुए"
            else -> Locale("en", "IN") to "$amtText rupees received on $appName"
        }

        val res = engine.setLanguage(locale)
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(Locale("en", "IN"))
            engine.setSpeechRate(0.95f)
            engine.speak("$amtText rupees received on $appName", TextToSpeech.QUEUE_ADD, null, "upi_${System.currentTimeMillis()}")
        } else {
            engine.setSpeechRate(0.95f)
            engine.speak(phrase, TextToSpeech.QUEUE_ADD, null, "upi_${System.currentTimeMillis()}")
        }
    }
}
