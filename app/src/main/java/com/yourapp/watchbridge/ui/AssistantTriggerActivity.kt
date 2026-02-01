package com.yourapp.watchbridge.ui

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.yourapp.watchbridge.bridge.BridgeService

/**
 * An exported entry point that can be triggered by other apps.
 * You can have a connector app (or a modified app) call ACTION_TALK, then this starts the BridgeService session.
 */
class AssistantTriggerActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Minimal: just start a dummy session; wire in real audio later.
        val sid = "sid_" + System.currentTimeMillis()

        startForegroundService(Intent(this, BridgeService::class.java).apply {
            action = BridgeService.Actions.SESSION_START
            putExtra(BridgeService.Extras.SESSION_ID, sid)
        })

        // Close immediately (transparent)
        finish()
    }
}
