package com.yourapp.watchbridge.rtc

import com.yourapp.watchbridge.net.ApiClient
import org.json.JSONObject

class OkHttpSignaling(private val bearerToken: String?) : RtcClient.HttpSignaling {
    override fun sendOffer(offerUrl: String, sdpOffer: String): String {
        val req = JSONObject().put("sdp", sdpOffer).toString()
        val resp = ApiClient.postJson(offerUrl, req, bearer = bearerToken)
        return try {
            JSONObject(resp).optString("sdp", resp).trim().trim('"')
        } catch (_: Exception) {
            resp.trim().trim('"')
        }
    }
}
