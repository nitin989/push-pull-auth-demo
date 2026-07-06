package com.example.pushpullauth.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.pushpullauth.data.AppPreferences
import com.example.pushpullauth.data.LogEntry
import com.example.pushpullauth.network.ApiClient
import com.example.pushpullauth.network.ApiException
import kotlinx.coroutines.launch

private enum class SubmitState { IDLE, SUBMITTING, ERROR }

@Composable
fun ApprovalScreen(
    challengeId: String,
    source: String,
    onDone: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf(SubmitState.IDLE) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun respond(decision: String) {
        state = SubmitState.SUBMITTING
        errorMessage = null
        scope.launch {
            try {
                ApiClient.respond(
                    challengeId = challengeId,
                    decision = decision,
                    deviceId = AppPreferences.deviceId,
                    source = source,
                )
                AppPreferences.addLogEntry(
                    LogEntry(
                        challengeId = challengeId,
                        source = source,
                        decision = decision,
                        timestamp = System.currentTimeMillis(),
                    )
                )
                onDone()
            } catch (e: ApiException) {
                state = SubmitState.ERROR
                errorMessage = e.message ?: "This request is no longer valid."
            } catch (e: Exception) {
                state = SubmitState.ERROR
                errorMessage = "Couldn't reach the server. Check your connection and try again."
            }
        }
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = "Did you try to replace your card?",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )

            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 16.dp),
                )
                OutlinedButton(
                    onClick = onDone,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp),
                ) {
                    Text("OK")
                }
                return@Column
            }

            if (state == SubmitState.SUBMITTING) {
                CircularProgressIndicator(modifier = Modifier.padding(top = 32.dp))
                return@Column
            }

            Button(
                onClick = { respond("yes") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 32.dp),
            ) {
                Text("Yes, this was me")
            }

            OutlinedButton(
                onClick = { respond("no") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
            ) {
                Text("No, this wasn't me")
            }
        }
    }
}
