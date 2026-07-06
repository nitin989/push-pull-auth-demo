package com.example.pushpullauth

object Constants {
    // Emulator alias for the host machine's localhost. For a physical device on the
    // same Wi-Fi, replace with your machine's LAN IP, e.g. "http://192.168.1.23:3001".
    const val BASE_URL = "http://10.0.2.2:3001"

    // Hardcoded stand-in for a real authenticated session. See README "Real-world
    // swap points" for how this would be replaced.
    const val USER_ID = "demo-user-1"

    const val POLL_WORK_NAME = "challenge-poll-work"
    const val POLL_INTERVAL_SECONDS = 12L

    const val NOTIFICATION_CHANNEL_ID = "challenge_alerts"
    const val NOTIFICATION_ID = 1001

    const val DEEP_LINK_SCHEME = "pushpullauth"
    const val DEEP_LINK_HOST = "approval"
}
