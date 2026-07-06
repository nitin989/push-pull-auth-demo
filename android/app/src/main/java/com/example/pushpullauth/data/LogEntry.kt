package com.example.pushpullauth.data

import org.json.JSONObject

data class LogEntry(
    val challengeId: String,
    val source: String, // "push" | "pull"
    val decision: String, // "yes" | "no"
    val timestamp: Long,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("challengeId", challengeId)
        put("source", source)
        put("decision", decision)
        put("timestamp", timestamp)
    }

    companion object {
        fun fromJson(json: JSONObject) = LogEntry(
            challengeId = json.getString("challengeId"),
            source = json.getString("source"),
            decision = json.getString("decision"),
            timestamp = json.getLong("timestamp"),
        )
    }
}
