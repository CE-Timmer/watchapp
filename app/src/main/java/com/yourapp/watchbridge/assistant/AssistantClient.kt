package com.yourapp.watchbridge.assistant

import com.yourapp.watchbridge.net.ApiClient
import org.json.JSONObject

data class ChatTtsJsonResult(
    val answer: String,
    val audioB64: String
)

object AssistantClient {

    /**
     * Uses POST {baseUrl}/chat_tts_json
     * Body: { "message": "...", "use_web": false, "language": "en" }
     *
     * Expected response JSON:
     * {
     *   "answer": "Hello!",
     *   "audio_b64": "UklGR..."
     * }
     */
    fun chatTtsJson(
        baseUrl: String,
        bearerToken: String?,
        message: String,
        useWeb: Boolean = false,
        language: String = "en"
    ): ChatTtsJsonResult {
        val url = baseUrl.trimEnd('/') + "/chat_tts_json"
        val req = JSONObject()
        req.put("message", message)
        req.put("use_web", useWeb)
        req.put("language", language)

        val resp = ApiClient.postJson(url, req.toString(), bearer = bearerToken)
        val obj = JSONObject(resp)

        return ChatTtsJsonResult(
            answer = obj.optString("answer", ""),
            audioB64 = obj.optString("audio_b64", "")
        )
    }
}
