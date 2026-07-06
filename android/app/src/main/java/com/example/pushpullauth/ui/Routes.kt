package com.example.pushpullauth.ui

import androidx.navigation.NavHostController

object Routes {
    const val LOGIN = "login"
    const val HOME = "home"
    const val SETTINGS = "settings"
    const val LOG = "log"
    const val APPROVAL_PATTERN = "approval/{challengeId}?source={source}"

    fun approval(challengeId: String, source: String) = "approval/$challengeId?source=$source"
}

fun NavHostController.navigateToApproval(challengeId: String, source: String) {
    // Avoid piling up duplicate approval screens if we're already showing this challenge.
    if (currentDestination?.route == Routes.APPROVAL_PATTERN &&
        currentBackStackEntry?.arguments?.getString("challengeId") == challengeId
    ) {
        return
    }
    navigate(Routes.approval(challengeId, source))
}
