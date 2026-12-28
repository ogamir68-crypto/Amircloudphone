"use strict";

const express = require("express");
const cors = require("cors");
const crypto = require("crypto");
const { execFile } = require("child_process");
const { promisify } = require("util");

const execFileAsync = promisify(execFile);

const PORT = Number(process.env.PORT || 8787);
const REDROID_CONTAINER = process.env.REDROID_CONTAINER || "amir-redroid";
const ADB_TARGET = process.env.ADB_TARGET || "redroid:5555";
const STREAM_URL = process.env.PUBLIC_STREAM_URL || "";
const SESSION_TTL_SECONDS = Number(process.env.SESSION_TTL_SECONDS || 3600);
const ALLOWED_ORIGIN = process.env.ALLOWED_ORIGIN || "";
const PASSWORD_HASH_SPEC = process.env.AMIR_ADMIN_PASSWORD_HASH || ""; // format: <saltHex>:<hashHex>
const SESSION_SECRET = process.env.AMIR_SESSION_SECRET || crypto.randomBytes(32).toString("hex");

const PACKAGE_NAME_RE = /^[a-zA-Z][a-zA-Z0-9_]*(\.[a-zA-Z0-9_]+)+$/;
const ALLOWED_KEYCODES = new Set([3, 4, 24, 25, 26, 82, 187]); // HOME, BACK, VOL_UP, VOL_DOWN, POWER, MENU, RECENTS

const sessions = new Map(); // tokenHash -> { expiresAtMs }
const loginAttempts = new Map(); // ip -> { count, resetAtMs }

function verifyPassword(candidate) {
  if (!PASSWORD_HASH_SPEC.includes(":")) return false;
  if (typeof candidate !== "string" || candidate.length === 0 || candidate.length > 256) return false;
  const [saltHex, expectedHex] = PASSWORD_HASH_SPEC.split(":");
  if (!saltHex || !expectedHex) return false;
  const derived = crypto.scryptSync(candidate, saltHex, 64);
  const expected = Buffer.from(expectedHex, "hex");
  if (derived.length !== expected.length) return false;
  return crypto.timingSafeEqual(derived, expected);
}

function hashToken(token) {
  return crypto.createHmac("sha256", SESSION_SECRET).update(token).digest("hex");
}

function requireAuth(req, res, next) {
  const header = req.headers.authorization || "";
  if (!header.startsWith("Bearer ")) {
    return res.status(401).json({ ok: false, message: "Missing bearer token." });
  }
  const token = header.slice(7).trim();
  const key = hashToken(token);
  const entry = sessions.get(key);
  if (!entry || Date.now() > entry.expiresAtMs) {
    sessions.delete(key);
    return res.status(401).json({ ok: false, message: "Session expired or invalid." });
  }
  req.sessionKey = key;
  next();
}

function checkRateLimit(ip) {
  const now = Date.now();
  const entry = loginAttempts.get(ip);
  if (!entry || now > entry.resetAtMs) {
    loginAttempts.set(ip, { count: 1, resetAtMs: now + 15 * 60 * 1000 });
    return true;
  }
  if (entry.count >= 10) return false;
  entry.count += 1;
  return true;
}

async function getDockerState() {
  try {
    const { stdout } = await execFileAsync("docker", ["inspect", "-f", "{{.State.Status}}", REDROID_CONTAINER], {
      timeout: 5000,
    });
    const raw = stdout.trim().toLowerCase();
    if (raw === "running") return "running";
    if (raw === "restarting") return "restarting";
    if (raw === "created" || raw === "exited" || raw === "paused" || raw === "dead") return "stopped";
    return "error";
  } catch {
    return "unreachable";
  }
}

async function getPersistentStorageStatus() {
  try {
    const { stdout } = await execFileAsync(
      "docker",
      ["inspect", "-f", "{{range .Mounts}}{{.Destination}}:{{.Type}} {{end}}", REDROID_CONTAINER],
      { timeout: 5000 }
    );
    return stdout.includes("/data:volume") || stdout.includes("/data:bind");
  } catch {
    return false;
  }
}

async function listInstalledApps() {
  try {
    await execFileAsync("adb", ["connect", ADB_TARGET], { timeout: 5000 });
    const { stdout } = await execFileAsync("adb", ["-s", ADB_TARGET, "shell", "pm", "list", "packages", "-3"], {
      timeout: 6000,
    });
    return stdout
      .split("\n")
      .map((line) => line.replace("package:", "").trim())
      .filter((pkg) => PACKAGE_NAME_RE.test(pkg))
      .slice(0, 40)
      .map((pkg) => ({
        packageName: pkg,
        label: pkg.split(".").pop() || pkg,
        category: "User App",
      }));
  } catch {
    return [];
  }
}

const app = express();
app.use(express.json({ limit: "32kb" }));
if (ALLOWED_ORIGIN) {
  app.use(cors({ origin: ALLOWED_ORIGIN, credentials: false }));
}

app.get("/health", async (_req, res) => {
  const deviceState = await getDockerState();
  res.json({
    ok: true,
    service: "Amir Cloud Phone Gateway",
    version: "1.0.0",
    deviceState,
  });
});

app.post("/api/auth/login", (req, res) => {
  const ip = req.ip || "unknown";
  if (!checkRateLimit(ip)) {
    return res.status(429).json({ ok: false, message: "Too many login attempts. Try again later." });
  }
  if (!PASSWORD_HASH_SPEC) {
    return res.status(503).json({
      ok: false,
      message: "Backend AMIR_ADMIN_PASSWORD_HASH is not configured yet.",
    });
  }
  const password = req.body?.password;
  if (!verifyPassword(password)) {
    return res.status(401).json({ ok: false, message: "Incorrect password." });
  }
  loginAttempts.delete(ip);
  const rawToken = crypto.randomBytes(32).toString("base64url");
  sessions.set(hashToken(rawToken), { expiresAtMs: Date.now() + SESSION_TTL_SECONDS * 1000 });
  return res.json({
    token: rawToken,
    expiresInSeconds: SESSION_TTL_SECONDS,
    message: "Authenticated.",
  });
});

app.post("/api/auth/logout", requireAuth, (req, res) => {
  sessions.delete(req.sessionKey);
  res.json({ ok: true, message: "Session revoked." });
});

app.get("/api/device/status", requireAuth, async (_req, res) => {
  const state = await getDockerState();
  const persistentStorage = state !== "unreachable" ? await getPersistentStorageStatus() : false;
  let androidVersion = "—";
  let apps = [];
  let hasPlayStore = false;
  let hasChrome = false;
  if (state === "running") {
    try {
      await execFileAsync("adb", ["connect", ADB_TARGET], { timeout: 5000 });
      const { stdout } = await execFileAsync(
        "adb",
        ["-s", ADB_TARGET, "shell", "getprop", "ro.build.version.release"],
        { timeout: 5000 }
      );
      androidVersion = stdout.trim() ? `Android ${stdout.trim()}` : "Android";
      apps = await listInstalledApps();
      try {
        const { stdout: playPath } = await execFileAsync(
          "adb",
          ["-s", ADB_TARGET, "shell", "pm", "path", "com.android.vending"],
          { timeout: 4000 }
        );
        hasPlayStore = playPath.trim().startsWith("package:");
      } catch {
        hasPlayStore = false;
      }
      try {
        const { stdout: chromePath } = await execFileAsync(
          "adb",
          ["-s", ADB_TARGET, "shell", "pm", "path", "com.android.chrome"],
          { timeout: 4000 }
        );
        hasChrome = chromePath.trim().startsWith("package:");
      } catch {
        hasChrome = false;
      }
    } catch {
      androidVersion = "Android (Booting)";
    }
  }
  res.json({
    state,
    androidVersion,
    deviceModel: "Redroid Cloud Container",
    streamUrl: STREAM_URL || null,
    hasPlayStore,
    hasChrome,
    persistentStorage,
    message: state === "running" ? "Real Redroid container is live." : `Container state: ${state}.`,
    apps,
  });
});

app.post("/api/device/start", requireAuth, async (_req, res) => {
  try {
    await execFileAsync("docker", ["start", REDROID_CONTAINER], { timeout: 15000 });
    res.json({ ok: true, state: "starting", message: "Redroid container started." });
  } catch (err) {
    res.status(500).json({ ok: false, message: `Failed to start container: ${err.message}` });
  }
});

app.post("/api/device/stop", requireAuth, async (_req, res) => {
  try {
    // Allow Android up to 30s to flush /data, app databases, and downloads before exiting
    await execFileAsync("docker", ["stop", "-t", "30", REDROID_CONTAINER], { timeout: 40000 });
    res.json({ ok: true, state: "stopped", message: "Redroid container stopped cleanly (data preserved)." });
  } catch (err) {
    res.status(500).json({ ok: false, message: `Failed to stop container: ${err.message}` });
  }
});

app.post("/api/device/restart", requireAuth, async (_req, res) => {
  try {
    await execFileAsync("docker", ["restart", "-t", "30", REDROID_CONTAINER], { timeout: 45000 });
    res.json({ ok: true, state: "restarting", message: "Redroid container restarting cleanly (data preserved)." });
  } catch (err) {
    res.status(500).json({ ok: false, message: `Failed to restart container: ${err.message}` });
  }
});

app.post("/api/device/launch", requireAuth, async (req, res) => {
  const pkg = String(req.body?.packageName || "").trim();
  if (!PACKAGE_NAME_RE.test(pkg)) {
    return res.status(400).json({ ok: false, message: "Invalid Android package name." });
  }
  try {
    await execFileAsync("adb", ["connect", ADB_TARGET], { timeout: 5000 });
    await execFileAsync(
      "adb",
      ["-s", ADB_TARGET, "shell", "monkey", "-p", pkg, "-c", "android.intent.category.LAUNCHER", "1"],
      { timeout: 8000 }
    );
    res.json({ ok: true, message: `Launched ${pkg}.` });
  } catch (err) {
    res.status(500).json({ ok: false, message: `Failed to launch app: ${err.message}` });
  }
});

app.post("/api/device/playstore", requireAuth, async (req, res) => {
  const pkg = String(req.body?.packageName || "").trim();
  if (!PACKAGE_NAME_RE.test(pkg)) {
    return res.status(400).json({ ok: false, message: "Invalid Android package name." });
  }
  try {
    await execFileAsync("adb", ["connect", ADB_TARGET], { timeout: 5000 });
    await execFileAsync(
      "adb",
      [
        "-s",
        ADB_TARGET,
        "shell",
        "am",
        "start",
        "-a",
        "android.intent.action.VIEW",
        "-d",
        `market://details?id=${pkg}`,
      ],
      { timeout: 8000 }
    );
    res.json({
      ok: true,
      message: `Opened ${pkg} in the cloud phone's Play Store (requires GApps/Play Store installed in Redroid).`,
    });
  } catch (err) {
    res.status(500).json({
      ok: false,
      message: `Failed to open Play Store listing: ${err.message}`,
    });
  }
});

app.post("/api/device/keyevent", requireAuth, async (req, res) => {
  const keyCode = Number(req.body?.keyCode);
  if (!Number.isInteger(keyCode) || !ALLOWED_KEYCODES.has(keyCode)) {
    return res.status(400).json({ ok: false, message: "Unsupported keyCode." });
  }
  try {
    await execFileAsync("adb", ["connect", ADB_TARGET], { timeout: 5000 });
    await execFileAsync("adb", ["-s", ADB_TARGET, "shell", "input", "keyevent", String(keyCode)], {
      timeout: 5000,
    });
    res.json({ ok: true, message: `Keyevent ${keyCode} sent.` });
  } catch (err) {
    res.status(500).json({ ok: false, message: `Failed to send keyevent: ${err.message}` });
  }
});

app.listen(PORT, "0.0.0.0", () => {
  console.log(`Amir Cloud Phone Gateway listening on :${PORT}`);
});
