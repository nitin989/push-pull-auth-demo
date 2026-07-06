package com.example.pushpullauth.network

import com.example.pushpullauth.Constants
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class ApiException(val code: Int, message: String) : Exception(message)

object ApiClient {
    private val JSON = "application/json; charset=utf-8".toMediaType()

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    suspend fun createChallenge(
        userId: String,
        action: String = "replace_card",
    ): Challenge = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("userId", userId)
            put("action", action)
        }.toString().toRequestBody(JSON)

        val request = Request.Builder()
            .url("${Constants.BASE_URL}/challenge")
            .post(body)
            .build()

        Challenge.fromJson(execute(request))
    }

    suspend fun getPending(userId: String): Challenge? =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url("${Constants.BASE_URL}/challenge/pending?userId=$userId")
                .get()
                .build()

            val json = execute(request)
            val challengeJson = json.optJSONObject("challenge")
            challengeJson?.let { Challenge.fromJson(it) }
        }

    suspend fun getStatus(challengeId: String): Challenge = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("${Constants.BASE_URL}/challenge/$challengeId/status")
            .get()
            .build()

        Challenge.fromJson(execute(request))
    }

    suspend fun respond(
        challengeId: String,
        decision: String,
        deviceId: String,
        source: String,
    ): Challenge = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("decision", decision)
            put("deviceId", deviceId)
            put("source", source)
        }.toString().toRequestBody(JSON)

        val request = Request.Builder()
            .url("${Constants.BASE_URL}/challenge/$challengeId/respond")
            .post(body)
            .build()

        Challenge.fromJson(execute(request))
    }

    private fun execute(request: Request): JSONObject {
        client.newCall(request).execute().use { response ->
            val bodyString = response.body?.string().orEmpty()
            val json = if (bodyString.isNotBlank()) JSONObject(bodyString) else JSONObject()
            if (!response.isSuccessful) {
                val message = json.optString("error", "request failed (${response.code})")
                throw ApiException(response.code, message)
            }
            return json
        }
    }
}
