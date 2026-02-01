package com.yourapp.watchbridge.ui

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.yourapp.watchbridge.rtc.RtcForegroundService

class IntentEntryActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        when (intent?.action) {
            "com.yourapp.watchbridge.ACTION_TALK" -> {
                startForegroundService(Intent(this, RtcForegroundService::class.java).apply {
                    action = RtcForegroundService.Actions.START
                })
                startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP))
            }
            "com.yourapp.watchbridge.ACTION_STOP" -> {
                startService(Intent(this, RtcForegroundService::class.java).apply {
                    action = RtcForegroundService.Actions.STOP
                })
            }
        }
        finish()
    }
}
