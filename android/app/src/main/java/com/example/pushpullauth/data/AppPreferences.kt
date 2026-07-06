package com.example.pushpullauth.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import java.util.UUID

/**
 * Local, on-device persistence standing in for a real backend/DB. See README
 * "Real-world swap points" — the log in particular would normally live server-side
 * so it survives reinstalls and is visible across devices.
 */
object AppPreferences {
    private const val PREFS_NAME = "push_pull_auth_prefs"
    private const val KEY_DEVICE_ID = "device_id"
    private const val KEY_LAST_NOTIFIED_CHALLENGE_ID = "last_notified_challenge_id"
    private const val KEY_LOG_ENTRIES = "log_entries"
    private const val KEY_SESSION_USER_ID = "session_user_id"

    private lateinit var prefs: SharedPreferences

    private val _logEntries = MutableStateFlow<List<LogEntry>>(emptyList())
    val logEntries: StateFlow<List<LogEntry>> = _logEntries

    fun init(context: Context) {
        prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        _logEntries.value = readLogEntries()
    }

    val deviceId: String by lazy {
        prefs.getString(KEY_DEVICE_ID, null) ?: UUID.randomUUID().toString().also { generated ->
            prefs.edit().putString(KEY_DEVICE_ID, generated).apply()
        }
    }

    var lastNotifiedChallengeId: String?
        get() = prefs.getString(KEY_LAST_NOTIFIED_CHALLENGE_ID, null)
        set(value) {
            prefs.edit().putString(KEY_LAST_NOTIFIED_CHALLENGE_ID, value).apply()
        }

    /**
     * Stand-in for a real authenticated session: set once the (mock) login screen
     * succeeds, read by everything that needs "the current user" instead of a
     * hardcoded constant. Persisted so a real notification tap can reach the approval
     * screen without re-prompting for login after the process has been killed.
     */
    var sessionUserId: String?
        get() = prefs.getString(KEY_SESSION_USER_ID, null)
        private set(value) {
            prefs.edit().putString(KEY_SESSION_USER_ID, value).apply()
        }

    val isLoggedIn: Boolean get() = sessionUserId != null

    fun login(userId: String) {
        sessionUserId = userId
    }

    fun logout() {
        sessionUserId = null
    }

    fun addLogEntry(entry: LogEntry) {
        val updated = listOf(entry) + _logEntries.value
        _logEntries.value = updated
        persistLogEntries(updated)
    }

    private fun readLogEntries(): List<LogEntry> {
        val raw = prefs.getString(KEY_LOG_ENTRIES, null) ?: return emptyList()
        val array = JSONArray(raw)
        return (0 until array.length()).map { LogEntry.fromJson(array.getJSONObject(it)) }
    }

    private fun persistLogEntries(entries: List<LogEntry>) {
        val array = JSONArray()
        entries.forEach { array.put(it.toJson()) }
        prefs.edit().putString(KEY_LOG_ENTRIES, array.toString()).apply()
    }
}
