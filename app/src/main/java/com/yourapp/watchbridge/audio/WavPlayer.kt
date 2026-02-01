package com.yourapp.watchbridge.audio

import android.content.Context
import android.media.AudioManager
import android.media.MediaPlayer
import android.util.Base64
import java.io.File
import java.io.FileOutputStream
import java.net.URL

object WavPlayer {

    /**
     * Plays WAV data returned either as:
     *  - URL string (starts with http:// or https://), OR
     *  - base64 string (otherwise)
     *
     * If useSco is true, we try to route audio via VOICE_CALL / SCO (experimental).
     */
    fun play(context: Context, wavString: String, useSco: Boolean, onError: (String) -> Unit, onDone: () -> Unit) {
        try {
            val am = context.getSystemService(AudioManager::class.java)

            if (useSco) {
                // Try to force VOIP/call style routing.
                am.mode = AudioManager.MODE_IN_COMMUNICATION
                try { am.startBluetoothSco() } catch (_: Exception) {}
                am.isBluetoothScoOn = true
            }

            val bytes = if (wavString.trim().startsWith("http://") || wavString.trim().startsWith("https://")) {
                URL(wavString.trim()).openStream().use { it.readBytes() }
            } else {
                // Some servers return JSON-encoded string. Try to unwrap quotes if present.
                val raw = wavString.trim().trim('"')
                Base64.decode(raw, Base64.DEFAULT)
            }

            val f = File(context.cacheDir, "tts_${System.currentTimeMillis()}.wav")
            FileOutputStream(f).use { it.write(bytes) }

            val mp = MediaPlayer()
            if (useSco) {
                // Deprecated but still works broadly for forcing call stream in many devices.
                @Suppress("DEPRECATION")
                mp.setAudioStreamType(AudioManager.STREAM_VOICE_CALL)
            }

            mp.setDataSource(f.absolutePath)
            mp.setOnPreparedListener { it.start() }
            mp.setOnCompletionListener {
                try {
                    it.reset()
                    it.release()
                } catch (_: Exception) {}
                if (useSco) {
                    try { am.isBluetoothScoOn = false } catch (_: Exception) {}
                    try { am.stopBluetoothSco() } catch (_: Exception) {}
                    am.mode = AudioManager.MODE_NORMAL
                }
                onDone()
            }
            mp.setOnErrorListener { player, what, extra ->
                try { player.release() } catch (_: Exception) {}
                if (useSco) {
                    try { am.isBluetoothScoOn = false } catch (_: Exception) {}
                    try { am.stopBluetoothSco() } catch (_: Exception) {}
                    am.mode = AudioManager.MODE_NORMAL
                }
                onError("MediaPlayer error what=$what extra=$extra")
                true
            }
            mp.prepareAsync()
        } catch (e: Exception) {
            onError(e.message ?: "Unknown error")
        }
    }
}
