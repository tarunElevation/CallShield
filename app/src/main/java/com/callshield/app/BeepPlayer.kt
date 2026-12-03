package com.callshield.app

import android.content.Context
import android.media.MediaPlayer

object BeepPlayer {
    private var player: MediaPlayer? = null

    fun play(context: Context) {
        try {
            player?.release()
            player = MediaPlayer.create(context, R.raw.beep).apply {
                setVolume(0.6f, 0.6f)
                start()
            }
            player?.setOnCompletionListener { it.release() }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
