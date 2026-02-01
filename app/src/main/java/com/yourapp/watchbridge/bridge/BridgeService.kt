package com.yourapp.watchbridge.bridge

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.yourapp.watchbridge.R
import com.yourapp.watchbridge.settings.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

/**
 * Foreground "bridge" service.
 *
 * In a real setup, you'd have the connector app forward audio chunks here (Intent extras),
 * then this service streams to your server.
 */
class BridgeService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sessions = ConcurrentHashMap<String, Int>() // sessionId -> lastSeq

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
        startForeground(1, buildNotif("Bridge running"))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Example intents:
        // ACTION_SESSION_START with session_id
        // ACTION_AUDIO_CHUNK with session_id, seq, audio_b64
        // ACTION_SESSION_END with session_id
        when (intent?.action) {
            Actions.SESSION_START -> {
                val sid = intent.getStringExtra(Extras.SESSION_ID) ?: return START_STICKY
                sessions[sid] = -1
                updateNotif("Session started: $sid")
            }
            Actions.AUDIO_CHUNK -> {
                val sid = intent.getStringExtra(Extras.SESSION_ID) ?: return START_STICKY
                val seq = intent.getIntExtra(Extras.SEQ, -1)
                val audioB64 = intent.getStringExtra(Extras.AUDIO_B64) ?: return START_STICKY
                sessions[sid] = seq
                // TODO: stream to your AI server here
            }
            Actions.SESSION_END -> {
                val sid = intent.getStringExtra(Extras.SESSION_ID) ?: return START_STICKY
                updateNotif("Session ended: $sid")
                sessions.remove(sid)
                // TODO: finalize server request, fetch response, push to HA/notification
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun ensureChannel() {
        val nm = getSystemService(NotificationManager::class.java)
        val ch = NotificationChannel("watchbridge", "WatchBridge", NotificationManager.IMPORTANCE_LOW)
        nm.createNotificationChannel(ch)
    }

    private fun buildNotif(text: String): Notification =
        NotificationCompat.Builder(this, "watchbridge")
            .setContentTitle("WatchBridge")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
            .setOngoing(true)
            .build()

    private fun updateNotif(text: String) {
        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(1, buildNotif(text))
    }

    object Actions {
        const val SESSION_START = "com.yourapp.watchbridge.SESSION_START"
        const val AUDIO_CHUNK = "com.yourapp.watchbridge.AUDIO_CHUNK"
        const val SESSION_END = "com.yourapp.watchbridge.SESSION_END"
    }
    object Extras {
        const val SESSION_ID = "session_id"
        const val SEQ = "seq"
        const val AUDIO_B64 = "audio_b64"
    }
}
