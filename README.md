# Push/Pull Auth Demo

A demo of a unified **push/pull authentication challenge** for a "replace card" action.
Whether the user is alerted by a push notification or simply opens the app, they land on
the *exact same* approval screen, backed by the *exact same* server-side challenge.

```
web (browser)  --POST /challenge-->  backend (Express, in-memory)  <--poll/respond--  Android app
     |                                        ^                                  |
     '--------------- GET /challenge/:id/status (polling) -----------------------'
```

## Components

- **backend/** — Node/Express server, in-memory challenge store.
- **web/** — Plain HTML/JS "Replace Card" page.
- **android/** — Kotlin/Compose app: mock login, background poller, local notifications,
  deep-linked approval screen, settings screen, and a log of resolved challenges.

## Running it

### 1. Backend (also serves the web page)

```bash
cd backend
npm install
npm start
```

Serves the API and the static web page at `http://localhost:3001`.

### 2. Web

Open `http://localhost:3001` in a browser. Click **Replace Card**.

### 3. Android

```bash
cd android
./gradlew installDebug
```

Or open `android/` in Android Studio and run the `app` module. The app talks to
`http://10.0.2.2:3001` by default, which is the Android emulator's alias for the host
machine's `localhost` — no changes needed if you're running the backend on the same
machine as the emulator. For a physical device on the same Wi-Fi, change
`Constants.BASE_URL` to your machine's LAN IP (e.g. `http://192.168.1.23:3001`).

Both the web page and the Android app use a shared hardcoded test user,
`demo-user-1` (`web/app.js` and `android/.../Constants.kt`). The Android app additionally
gates everything behind a mock **login screen** (any non-empty email/password works, there
is no real backend auth) — on success it stores `demo-user-1` as the "session" user
(`AppPreferences.sessionUserId`), standing in for a real authenticated session.

## Demo test flow

1. **First launch.** Open the app. You'll land on the login screen before anything else
   is reachable — enter any email/password and tap **Log In**. Grant the notification
   permission when prompted.
2. **Notifications ON, app fully closed.** Swipe the app away from Recents (not just
   Home). On the web page, click **Replace Card**. Within ~15 seconds the background
   poller (WorkManager, which keeps running even though the app process is dead) picks up
   the pending challenge and fires a real Android notification: "Did you try to replace
   your card?". Tap it — even from this cold start, it deep-links straight to the approval
   screen (`source: push`), skipping login because the session persisted across the
   process death.
3. **Notifications OFF, logged out.** In the app, go to **Settings → Log Out**, then
   **Settings → Open Notification Settings** and turn notifications off (do this before
   logging out, or toggle it after relaunching — either order works). Fully close the
   app. Click **Replace Card** on the web page again — no notification appears, the
   challenge just sits pending. Open the app icon manually: you land on the login screen,
   log in, and are taken straight to the *same* approval screen automatically
   (`source: pull`) because a challenge was found pending immediately after login.
4. In both cases, tapping **Yes**/**No** resolves the challenge server-side, and the web
   page (still polling `GET /challenge/:id/status`) updates to Approved/Denied within a
   couple of seconds. The Android **Challenge Log** screen records how each challenge was
   surfaced, when, and the decision.

## Real-world swap points

This demo intentionally simplifies three things that a production implementation would
do differently:

- **WorkManager polling → real FCM push.** `PollWorker` (see
  `android/.../work/PollWorker.kt`) exists only because `PeriodicWorkRequest` has a
  15-minute minimum interval, too slow for this demo's ~10-15s expectation, so it
  reschedules itself as a fresh one-off request every cycle. In production there is no
  polling at all: the backend would call FCM's send API when a challenge is created, FCM
  delivers a push message to the device, and a `FirebaseMessagingService` shows the
  notification (or triggers a data-message-only silent update) directly. The "pull"
  behavior — checking `GET /challenge/pending` on every foreground/resume, and again
  immediately after login — stays exactly as it is; it's the correct, permanent fallback
  for whenever push doesn't arrive (killed process, no Google Play Services, throttled
  delivery, etc.), not just a demo stand-in. The worker also skips polling entirely while
  logged out (`AppPreferences.sessionUserId == null`), since there's no session to check
  challenges for — the same guard a real FCM registration would need.

- **In-memory store → real database.** `backend/server.js` keeps challenges in a
  `Map` that's wiped on every server restart. A production backend would persist
  challenges in Postgres/DynamoDB/Redis/etc., with proper indexing on `userId` +
  `status`, and would likely also persist the resolution log instead of leaving it purely
  client-side (see below).

- **Hardcoded test `userId` → real authenticated session.** The web page (`web/app.js`)
  hardcodes `"demo-user-1"` outright. The Android app goes one step further with a mock
  **login screen** (`LoginScreen.kt`) that accepts any non-empty email/password and stores
  a session user id (`AppPreferences.sessionUserId`) — but that id is still just
  `Constants.USER_ID` under the hood, and there's no real backend auth check. In
  production, the login screen would call a real auth endpoint, the web page would derive
  its user from an authenticated session/cookie, and the Android app would derive its
  session from whatever signed-in account/token that auth call returns — neither would
  pass a raw user id on the wire from an unauthenticated client.

One more simplification worth calling out: the Android **Challenge Log** is stored
locally in `SharedPreferences` (`AppPreferences.kt`) purely for demo visibility. A real
implementation would treat the backend's resolution record as the source of truth and
fetch/display history from there, so it survives reinstalls and is consistent across a
user's devices.
