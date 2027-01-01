package com.gymhelper.app.util

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator

/**
 * The interval gong. It plays on the media stream, so it follows the phone's media
 * volume (the one the volume keys change in the app), not the alarm or ringer volume.
 * It mixes with music that is playing instead of pausing it.
 */
class GongPlayer(context: Context) {
    private val toneGenerator = ToneGenerator(AudioManager.STREAM_MUSIC, ToneGenerator.MAX_VOLUME)

    fun playGong() {
        toneGenerator.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 800)
    }

    fun release() {
        toneGenerator.release()
    }
}
