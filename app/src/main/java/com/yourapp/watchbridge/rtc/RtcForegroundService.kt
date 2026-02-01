package com.yourapp.watchbridge.rtc

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.yourapp.watchbridge.settings.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class RtcForegroundService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var rtc: RtcClient? = null

    private val defaultOfferUrl = "https://rtc.cetimmer-web.nl/rtc/offer"

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            Actions.START -> startRtc()
            Actions.STOP -> stopRtc()
        }
        return START_STICKY
    }

    private fun startRtc() {
        startForeground(3001, buildNotif("RTC: starting…"))

        scope.launch(Dispatchers.IO) {
            val s = SettingsStore(this@RtcForegroundService).get()
            val token = s.serverApiKey.ifBlank { null }

            rtc?.stop()
            rtc = RtcClient(this@RtcForegroundService, OkHttpSignaling(token))

            rtc?.start(defaultOfferUrl) { st ->
                updateNotif("RTC: $st")

                if (st.contains("failed", true) || st.contains("disconnected", true)) {
                    scope.launch {
                        updateNotif("RTC: reconnecting…")
                        delay(1200)
                        rtc?.stop()
                        rtc = RtcClient(this@RtcForegroundService, OkHttpSignaling(token))
                        rtc?.start(defaultOfferUrl) { st2 -> updateNotif("RTC: $st2") }
                    }
                }
            }
        }
    }

    private fun stopRtc() {
        rtc?.stop()
        rtc = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun ensureChannel() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("rtc", "RTC", NotificationManager.IMPORTANCE_LOW))
    }

    private fun buildNotif(text: String): Notification =
        NotificationCompat.Builder(this, "rtc")
            .setContentTitle("WatchBridge RTC")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.stat_sys_phone_call)
            .setOngoing(true)
            .build()

    private fun updateNotif(text: String) {
        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(3001, buildNotif(text))
    }

    override fun onBind(intent: Intent?): IBinder? = null

    object Actions {
        const val START = "START"
        const val STOP = "STOP"
    }
}
