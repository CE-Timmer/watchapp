package com.yourapp.watchbridge.net

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

object ApiClient {
    private val client = OkHttpClient()

    fun postJson(url: String, json: String, bearer: String? = null): String {
        val body = json.toRequestBody("application/json".toMediaType())
        val builder = Request.Builder().url(url).post(body)
        if (!bearer.isNullOrBlank()) builder.addHeader("Authorization", "Bearer $bearer")
        val req = builder.build()
        client.newCall(req).execute().use { resp ->
            val txt = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}: $txt")
            return txt
        }
    }

    fun get(url: String, bearer: String? = null): String {
        val builder = Request.Builder().url(url).get()
        if (!bearer.isNullOrBlank()) builder.addHeader("Authorization", "Bearer $bearer")
        val req = builder.build()
        client.newCall(req).execute().use { resp ->
            val txt = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}: $txt")
            return txt
        }
    }
}
