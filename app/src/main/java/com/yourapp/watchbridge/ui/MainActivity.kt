package com.yourapp.watchbridge.ui

import android.content.Intent
import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.yourapp.watchbridge.assistant.AssistantClient
import com.yourapp.watchbridge.audio.WavPlayer
import com.yourapp.watchbridge.rtc.OkHttpSignaling
import com.yourapp.watchbridge.rtc.RtcClient

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.yourapp.watchbridge.R
import com.yourapp.watchbridge.bridge.BridgeService
import com.yourapp.watchbridge.ha.HomeAssistantClient
import com.yourapp.watchbridge.net.ApiClient
import com.yourapp.watchbridge.settings.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONObject

class MainActivity : AppCompatActivity() {

    private val REQ_SPEECH = 1001
    private var useScoForPlayback: Boolean = false
    private var rtcClient: RtcClient? = null


    private val scope = CoroutineScope(Dispatchers.Main)

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
    super.onActivityResult(requestCode, resultCode, data)
    if (requestCode == REQ_SPEECH && resultCode == RESULT_OK) {
        val results = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
        val text = results?.firstOrNull()?.trim().orEmpty()
        if (text.isNotBlank()) {
            runAssistant(text)
        }
    }
}

private fun ensureNotifChannel() {
    val nm = getSystemService(NotificationManager::class.java)
    nm.createNotificationChannel(NotificationChannel("assistant", "Assistant", NotificationManager.IMPORTANCE_DEFAULT))
}

private fun showAssistantNotification(title: String, body: String) {
    ensureNotifChannel()
    val nm = getSystemService(NotificationManager::class.java)
    val n = NotificationCompat.Builder(this, "assistant")
        .setSmallIcon(android.R.drawable.ic_btn_speak_now)
        .setContentTitle(title)
        .setContentText(body)
        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
        .build()
    nm.notify(2001, n)
}

private fun requestMicPermissionIfNeeded(): Boolean {
    val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    if (granted) return true
    ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 9001)
    return false
}

private fun startSpeechToText() {
    if (!requestMicPermissionIfNeeded()) return
    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak…")
    }
    try {
        startActivityForResult(intent, REQ_SPEECH)
    } catch (e: Exception) {
        // STT not available
    }
}

private fun runAssistant(userText: String) {
    val tvStatus = findViewById<TextView>(R.id.tvStatus)

            val cbSco = findViewById<android.widget.CheckBox>(R.id.cbSco)
            cbSco.setOnCheckedChangeListener { _, isChecked -> useScoForPlayback = isChecked }

            findViewById<Button>(R.id.btnTalk).setOnClickListener { startSpeechToText() }
findViewById<Button>(R.id.btnStartRtc).setOnClickListener {
    scope.launch(Dispatchers.IO) {
        val s = store.get()
        val token = s.serverApiKey.ifBlank { null }
        val offerUrl = etRtcOfferUrl.text.toString().ifBlank {
            (s.serverBaseUrl.ifBlank { "https://ai-api.cetimmer-web.nl" }.trimEnd('/') + "/rtc/offer")
        }
        launch(Dispatchers.Main) { tvStatus.text = "RTC: starting…" }
        rtcClient?.stop()
        rtcClient = RtcClient(this@MainActivity, OkHttpSignaling(token))
        launch(Dispatchers.Main) {
            rtcClient?.start(offerUrl) { st ->
                runOnUiThread { tvStatus.text = "RTC: $st" }
            }
        }
    }
}

findViewById<Button>(R.id.btnStopRtc).setOnClickListener {
    rtcClient?.stop()
    rtcClient = null
    tvStatus.text = "RTC: stopped"
}

    val store = SettingsStore(this)
    scope.launch(Dispatchers.IO) {
        try {
            val s = store.get()
            val token = s.serverApiKey.ifBlank { null } // use as Bearer
            val baseUrl = s.serverBaseUrl.ifBlank { "https://ai-api.cetimmer-web.nl" }
            val res = AssistantClient.chatTtsJson(baseUrl, token, userText, useWeb = false, language = "en")
            // Show text on phone (and mirrored to watch via notification)
            showAssistantNotification("Assistant", res.answer)
            launch(Dispatchers.Main) { tvStatus.text = "Assistant: ${res.answer.take(80)}" }

            // Get WAV (best-effort; server returns a string)
            val wavResp = res.audioB64
            WavPlayer.play(
                context = this@MainActivity,
                wavString = wavResp,
                useSco = useScoForPlayback,
                onError = { msg -> launch(Dispatchers.Main) { tvStatus.text = "TTS play fail: $msg" } },
                onDone = { /* noop */ }
            )
        } catch (e: Exception) {
            launch(Dispatchers.Main) { tvStatus.text = "Assistant FAIL: ${e.message}" }
        }
    }
}

override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val etServerBaseUrl = findViewById<EditText>(R.id.etServerBaseUrl)
        val etServerApiKey = findViewById<EditText>(R.id.etServerApiKey)
        val etHaBaseUrl = findViewById<EditText>(R.id.etHaBaseUrl)
        val etHaToken = findViewById<EditText>(R.id.etHaToken)
            val etRtcOfferUrl = findViewById<EditText>(R.id.etRtcOfferUrl)
        val tvStatus = findViewById<TextView>(R.id.tvStatus)

            val cbSco = findViewById<android.widget.CheckBox>(R.id.cbSco)
            cbSco.setOnCheckedChangeListener { _, isChecked -> useScoForPlayback = isChecked }

            findViewById<Button>(R.id.btnTalk).setOnClickListener { startSpeechToText() }
findViewById<Button>(R.id.btnStartRtc).setOnClickListener {
    scope.launch(Dispatchers.IO) {
        val s = store.get()
        val token = s.serverApiKey.ifBlank { null }
        val offerUrl = etRtcOfferUrl.text.toString().ifBlank {
            (s.serverBaseUrl.ifBlank { "https://ai-api.cetimmer-web.nl" }.trimEnd('/') + "/rtc/offer")
        }
        launch(Dispatchers.Main) { tvStatus.text = "RTC: starting…" }
        rtcClient?.stop()
        rtcClient = RtcClient(this@MainActivity, OkHttpSignaling(token))
        launch(Dispatchers.Main) {
            rtcClient?.start(offerUrl) { st ->
                runOnUiThread { tvStatus.text = "RTC: $st" }
            }
        }
    }
}

findViewById<Button>(R.id.btnStopRtc).setOnClickListener {
    rtcClient?.stop()
    rtcClient = null
    tvStatus.text = "RTC: stopped"
}


        val store = SettingsStore(this)

        scope.launch(Dispatchers.IO) {
            val s = store.get()
            launch(Dispatchers.Main) {
                etServerBaseUrl.setText(s.serverBaseUrl)
                etServerApiKey.setText(s.serverApiKey)
                etHaBaseUrl.setText(s.haBaseUrl)
                etHaToken.setText(s.haToken)
            }
        }

        findViewById<Button>(R.id.btnSave).setOnClickListener {
            scope.launch(Dispatchers.IO) {
                store.set(
                    serverBaseUrl = etServerBaseUrl.text.toString(),
                    serverApiKey = etServerApiKey.text.toString(),
                    haBaseUrl = etHaBaseUrl.text.toString(),
                    haToken = etHaToken.text.toString()
                )
                launch(Dispatchers.Main) { tvStatus.text = "Status: saved" }
            }
        }

        findViewById<Button>(R.id.btnTestAi).setOnClickListener {
            scope.launch(Dispatchers.IO) {
                try {
                    val s = store.get()
                    val url = s.serverBaseUrl.trimEnd('/') + "/health"
                    val res = ApiClient.get(url, bearer = if (s.serverApiKey.isBlank()) null else s.serverApiKey)
                    launch(Dispatchers.Main) { tvStatus.text = "AI OK: $res" }
                } catch (e: Exception) {
                    launch(Dispatchers.Main) { tvStatus.text = "AI FAIL: ${e.message}" }
                }
            }
        }

        findViewById<Button>(R.id.btnTestHa).setOnClickListener {
            scope.launch(Dispatchers.IO) {
                try {
                    val s = store.get()
                    HomeAssistantClient.pushState(
                        haBaseUrl = s.haBaseUrl,
                        haToken = s.haToken,
                        entityId = "sensor.watchbridge_test",
                        state = "1",
                        attributes = mapOf(
                            "friendly_name" to "WatchBridge Test",
                            "unit_of_measurement" to "count"
                        )
                    )
                    launch(Dispatchers.Main) { tvStatus.text = "HA OK: sensor.watchbridge_test updated" }
                } catch (e: Exception) {
                    launch(Dispatchers.Main) { tvStatus.text = "HA FAIL: ${e.message}" }
                }
            }
        }

        findViewById<Button>(R.id.btnStart).setOnClickListener {
            val i = Intent(this, BridgeService::class.java)
            startForegroundService(i)
            tvStatus.text = "Status: bridge started"
        }

        findViewById<Button>(R.id.btnStop).setOnClickListener {
            stopService(Intent(this, BridgeService::class.java))
            tvStatus.text = "Status: bridge stopped"
        }
    }
}
