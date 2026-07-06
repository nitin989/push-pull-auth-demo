package com.example.pushpullauth.network

import org.json.JSONObject

data class Challenge(
    val id: String,
    val userId: String,
    val action: String,
    val status: String,
    val createdAt: Long,
    val expiresAt: Long,
    val resolvedAt: Long?,
    val resolvedBySource: String?,
    val resolvedByDeviceId: String?,
) {
    val isPending: Boolean get() = status == "pending"

    companion object {
        fun fromJson(json: JSONObject): Challenge {
            val resolvedBy = json.optJSONObject("resolvedBy")
            return Challenge(
                id = json.getString("id"),
                userId = json.getString("userId"),
                action = json.getString("action"),
                status = json.getString("status"),
                createdAt = json.getLong("createdAt"),
                expiresAt = json.getLong("expiresAt"),
                resolvedAt = if (json.isNull("resolvedAt")) null else json.optLong("resolvedAt"),
                resolvedBySource = resolvedBy?.optString("source"),
                resolvedByDeviceId = resolvedBy?.optString("deviceId"),
            )
        }
    }
}
