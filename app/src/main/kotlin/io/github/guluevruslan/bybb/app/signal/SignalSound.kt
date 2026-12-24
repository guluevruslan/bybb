package io.github.guluevruslan.bybb.app.signal

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator

/** The sound and vibration of a signal while the app is visible. */
object SignalSound {
    fun play(context: Context) {
        var tone: ToneGenerator? = null
        try {
            tone = ToneGenerator(AudioManager.STREAM_MUSIC, 100)
            tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 600)
            val playing = tone
            Handler(Looper.getMainLooper()).postDelayed({ playing.release() }, 1000L)
        } catch (_: RuntimeException) {
            tone?.release()
        }
        val vibrator = context.getSystemService(Vibrator::class.java)
        vibrator?.vibrate(
            VibrationEffect.createOneShot(400L, VibrationEffect.DEFAULT_AMPLITUDE),
        )
    }
}
