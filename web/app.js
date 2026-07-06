// Hardcoded test user shared with the Android app's Constants.kt.
// In a real product this comes from the authenticated browser session, not a constant.
const USER_ID = "demo-user-1";
const POLL_INTERVAL_MS = 2000;

const idleState = document.getElementById("idle-state");
const pendingState = document.getElementById("pending-state");
const resultState = document.getElementById("result-state");
const replaceBtn = document.getElementById("replace-btn");
const resetBtn = document.getElementById("reset-btn");
const resultHeading = document.getElementById("result-heading");
const resultDetail = document.getElementById("result-detail");

document.getElementById("userId").textContent = USER_ID;

let pollHandle = null;

function showState(state) {
  idleState.classList.toggle("hidden", state !== "idle");
  pendingState.classList.toggle("hidden", state !== "pending");
  resultState.classList.toggle("hidden", state !== "result");
}

async function createChallenge() {
  replaceBtn.disabled = true;
  try {
    const res = await fetch("/challenge", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ userId: USER_ID, action: "replace_card" }),
    });
    if (!res.ok) throw new Error(`Failed to create challenge (${res.status})`);
    const challenge = await res.json();
    showState("pending");
    startPolling(challenge.id);
  } catch (err) {
    alert(err.message);
    replaceBtn.disabled = false;
  }
}

function startPolling(challengeId) {
  stopPolling();
  pollHandle = setInterval(async () => {
    try {
      const res = await fetch(`/challenge/${challengeId}/status`);
      if (!res.ok) return;
      const challenge = await res.json();
      if (challenge.status !== "pending") {
        stopPolling();
        showResult(challenge);
      }
    } catch (err) {
      // transient network hiccup; keep polling
      console.warn("poll failed", err);
    }
  }, POLL_INTERVAL_MS);
}

function stopPolling() {
  if (pollHandle) {
    clearInterval(pollHandle);
    pollHandle = null;
  }
}

function showResult(challenge) {
  resultHeading.className = "";
  if (challenge.status === "approved") {
    resultHeading.textContent = "Approved";
    resultHeading.classList.add("approved");
    resultDetail.textContent = `Confirmed via ${challenge.resolvedBy?.source ?? "unknown"}. Your new card is on its way.`;
  } else if (challenge.status === "denied") {
    resultHeading.textContent = "Denied";
    resultHeading.classList.add("denied");
    resultDetail.textContent = `Declined via ${challenge.resolvedBy?.source ?? "unknown"}. No card was ordered.`;
  } else {
    resultHeading.textContent = "Expired";
    resultHeading.classList.add("expired");
    resultDetail.textContent = "The request timed out before it was approved.";
  }
  showState("result");
}

replaceBtn.addEventListener("click", createChallenge);
resetBtn.addEventListener("click", () => {
  replaceBtn.disabled = false;
  showState("idle");
});
