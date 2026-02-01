package com.yourapp.watchbridge.ha

import com.yourapp.watchbridge.net.ApiClient
import org.json.JSONObject

object HomeAssistantClient {

    fun pushState(
        haBaseUrl: String,
        haToken: String,
        entityId: String,
        state: String,
        attributes: Map<String, Any?> = emptyMap()
    ): String {
        require(haBaseUrl.isNotBlank()) { "HA base URL is blank" }
        require(haToken.isNotBlank()) { "HA token is blank" }

        val url = haBaseUrl.trimEnd('/') + "/api/states/" + entityId
        val obj = JSONObject()
        obj.put("state", state)

        if (attributes.isNotEmpty()) {
            val attrs = JSONObject()
            for ((k, v) in attributes) attrs.put(k, v)
            obj.put("attributes", attrs)
        }

        return ApiClient.postJson(url, obj.toString(), bearer = haToken)
    }
}
