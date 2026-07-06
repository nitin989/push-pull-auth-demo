const express = require("express");
const cors = require("cors");
const crypto = require("crypto");
const path = require("path");

const PORT = process.env.PORT || 3001;
const CHALLENGE_TTL_MS = 5 * 60 * 1000; // 5 minutes

const app = express();
app.use(cors());
app.use(express.json());
app.use(express.static(path.join(__dirname, "..", "web")));

// In-memory store. Swap for a real database (Postgres/Redis/etc.) in production —
// see README "Real-world swap points".
const challenges = new Map();

function isExpired(challenge) {
  return challenge.status === "pending" && Date.now() > challenge.expiresAt;
}

// Lazily flips a pending-but-expired challenge to "expired" whenever it's touched.
function settleIfExpired(challenge) {
  if (isExpired(challenge)) {
    challenge.status = "expired";
  }
  return challenge;
}

function findPendingForUser(userId) {
  let found = null;
  for (const challenge of challenges.values()) {
    if (challenge.userId !== userId) continue;
    settleIfExpired(challenge);
    if (challenge.status === "pending") {
      if (!found || challenge.createdAt > found.createdAt) {
        found = challenge;
      }
    }
  }
  return found;
}

app.post("/challenge", (req, res) => {
  const { userId, action } = req.body || {};
  if (!userId) {
    return res.status(400).json({ error: "userId is required" });
  }

  const now = Date.now();
  const challenge = {
    id: crypto.randomUUID(),
    userId,
    action: action || "replace_card",
    status: "pending",
    createdAt: now,
    expiresAt: now + CHALLENGE_TTL_MS,
    resolvedAt: null,
    resolvedBy: null,
  };
  challenges.set(challenge.id, challenge);
  console.log(`[challenge created] ${challenge.id} for user=${userId}`);
  res.status(201).json(challenge);
});

app.get("/challenge/pending", (req, res) => {
  const { userId } = req.query;
  if (!userId) {
    return res.status(400).json({ error: "userId is required" });
  }
  const challenge = findPendingForUser(userId);
  res.json({ challenge: challenge || null });
});

app.post("/challenge/:id/respond", (req, res) => {
  const { id } = req.params;
  const { decision, deviceId, source } = req.body || {};

  const challenge = challenges.get(id);
  if (!challenge) {
    return res.status(404).json({ error: "challenge not found" });
  }
  if (!["yes", "no"].includes(decision)) {
    return res.status(400).json({ error: "decision must be 'yes' or 'no'" });
  }
  if (!["push", "pull"].includes(source)) {
    return res.status(400).json({ error: "source must be 'push' or 'pull'" });
  }

  settleIfExpired(challenge);
  if (challenge.status !== "pending") {
    return res.status(409).json({
      error: `challenge already ${challenge.status}`,
      challenge,
    });
  }

  challenge.status = decision === "yes" ? "approved" : "denied";
  challenge.resolvedAt = Date.now();
  challenge.resolvedBy = { deviceId: deviceId || null, source };

  console.log(
    `[challenge resolved] ${challenge.id} -> ${challenge.status} via ${source}`
  );
  res.json(challenge);
});

app.get("/challenge/:id/status", (req, res) => {
  const { id } = req.params;
  const challenge = challenges.get(id);
  if (!challenge) {
    return res.status(404).json({ error: "challenge not found" });
  }
  settleIfExpired(challenge);
  res.json(challenge);
});

app.listen(PORT, () => {
  console.log(`Push/pull auth backend listening on http://localhost:${PORT}`);
});
