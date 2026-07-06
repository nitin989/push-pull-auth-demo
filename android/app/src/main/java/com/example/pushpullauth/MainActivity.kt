package com.example.pushpullauth

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import com.example.pushpullauth.ui.AppRoot

class MainActivity : ComponentActivity() {

    private val deepLinkChallenge = mutableStateOf<Pair<String, String>?>(null)

    private val requestNotificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* no-op */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestNotificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }

        handleIntent(intent)

        setContent {
            MaterialTheme {
                AppRoot(deepLinkChallenge)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme == Constants.DEEP_LINK_SCHEME && data.host == Constants.DEEP_LINK_HOST) {
            val challengeId = data.pathSegments.firstOrNull() ?: return
            val source = data.getQueryParameter("source") ?: "push"
            deepLinkChallenge.value = challengeId to source
        }
    }
}
