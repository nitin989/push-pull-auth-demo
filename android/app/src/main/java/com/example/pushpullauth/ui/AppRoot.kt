package com.example.pushpullauth.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.pushpullauth.Constants
import com.example.pushpullauth.data.AppPreferences
import com.example.pushpullauth.network.ApiClient
import kotlinx.coroutines.launch

/**
 * [deepLinkChallenge] is set by MainActivity when the process is started (or brought to the
 * foreground) via a notification tap; (challengeId, source) pair, source is always "push" here.
 * It is intentionally *not* cleared until it has actually been navigated to, so that a tap
 * received while logged out survives through the login screen (see [Routes.LOGIN] handling
 * below) instead of being lost.
 */
@Composable
fun AppRoot(deepLinkChallenge: MutableState<Pair<String, String>?>) {
    val navController = rememberNavController()
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var isLoggedIn by remember { mutableStateOf(AppPreferences.isLoggedIn) }
    val startDestination = remember { if (AppPreferences.isLoggedIn) Routes.HOME else Routes.LOGIN }

    // Notification tap takes priority over the generic resume pull-check below. Only acts
    // once logged in - if not, the target stays stashed for LoginScreen's success handler.
    LaunchedEffect(deepLinkChallenge.value, isLoggedIn) {
        val pending = deepLinkChallenge.value
        if (pending != null && isLoggedIn) {
            val (challengeId, source) = pending
            navController.navigateToApproval(challengeId, source)
            deepLinkChallenge.value = null
        }
    }

    // Fires on cold start and every time the app is brought back to the foreground -
    // the "pull" side of the demo: always ask the server directly, independent of push.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scope.launch {
                    if (!isLoggedIn) return@launch
                    if (deepLinkChallenge.value != null) return@launch
                    if (navController.currentDestination?.route == Routes.APPROVAL_PATTERN) return@launch
                    val userId = AppPreferences.sessionUserId ?: return@launch
                    try {
                        val challenge = ApiClient.getPending(userId)
                        if (challenge != null) {
                            navController.navigateToApproval(challenge.id, "pull")
                        }
                    } catch (_: Exception) {
                        // No connectivity yet on cold start; the background poller will
                        // pick this up on its next cycle instead.
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    NavHost(navController = navController, startDestination = startDestination) {
        composable(Routes.LOGIN) {
            LoginScreen(
                onLoginSuccess = {
                    AppPreferences.login(Constants.USER_ID)
                    isLoggedIn = true
                    scope.launch { completeLogin(navController, deepLinkChallenge) }
                },
            )
        }
        composable(Routes.HOME) {
            HomeScreen(
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                onOpenLog = { navController.navigate(Routes.LOG) },
            )
        }
        composable(
            Routes.APPROVAL_PATTERN,
            arguments = listOf(
                navArgument("challengeId") { type = NavType.StringType },
                navArgument("source") { type = NavType.StringType; defaultValue = "pull" },
            ),
        ) { backStackEntry ->
            val challengeId = backStackEntry.arguments?.getString("challengeId").orEmpty()
            val source = backStackEntry.arguments?.getString("source") ?: "pull"
            ApprovalScreen(
                challengeId = challengeId,
                source = source,
                onDone = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.HOME) { inclusive = true }
                    }
                },
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onLoggedOut = {
                    isLoggedIn = false
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(Routes.HOME) { inclusive = true }
                    }
                },
            )
        }
        composable(Routes.LOG) {
            LogScreen(onBack = { navController.popBackStack() })
        }
    }
}

/**
 * Runs right after a successful login: a pending deep link (from a notification tapped
 * while logged out) wins; otherwise this is the "customer opens app fresh and logs in"
 * pull trigger - ask the server directly and go straight to the approval screen if there's
 * something pending.
 */
private suspend fun completeLogin(
    navController: NavHostController,
    deepLinkChallenge: MutableState<Pair<String, String>?>,
) {
    val pending = deepLinkChallenge.value
    val target = if (pending != null) {
        deepLinkChallenge.value = null
        Routes.approval(pending.first, pending.second)
    } else {
        val userId = AppPreferences.sessionUserId
        val challenge = userId?.let {
            try {
                ApiClient.getPending(it)
            } catch (_: Exception) {
                null
            }
        }
        if (challenge != null) Routes.approval(challenge.id, "pull") else Routes.HOME
    }

    navController.navigate(target) {
        popUpTo(Routes.LOGIN) { inclusive = true }
    }
}
