# Amir Cloud Phone — Real Backend Setup Guide

Amir Cloud Phone **never simulates a fake Android screen**. To stream and control a **real, free virtual Android device**, deploy the included `backend/` stack using **Redroid** (open-source Android in Docker) + **ws-scrcpy** (browser/WebView live screen streaming) + the authenticated Node.js Control Gateway.

## Free Hosting Options ($0/month)

1. **Oracle Cloud Always Free ARM VM** (Recommended for 24/7 cloud access)
   - Up to 4 Ampere A1 OCPU & 24 GB RAM at **$0/month**, no subscription.
   - Install Ubuntu 22.04 + `linux-modules-extra-$(uname -r)` (for `binder_linux` / `ashmem`).
2. **Local Linux / Windows WSL2 PC**
   - Free on your own machine. Expose over HTTPS using a free **Cloudflare Tunnel**.

## Step 1: Generate Your Password Hash (Never Store Plaintext)

```bash
cd backend
node hash-password.js
```

Copy the generated `AMIR_ADMIN_PASSWORD_HASH=<salt>:<hash>` value.

## Step 2: Configure Environment & Start Stack

```bash
export AMIR_ADMIN_PASSWORD_HASH="<salt>:<hash>"
export AMIR_SESSION_SECRET="$(openssl rand -hex 32)"
export PUBLIC_STREAM_URL="https://stream.yourdomain.com"   # URL of ws-scrcpy over HTTPS

docker compose up -d --build
```

## Step 3: Expose Over HTTPS (Required for Remote Access)

Using free **Cloudflare Tunnel**:

```bash
cloudflared tunnel --url http://localhost:8787   # Control API URL
cloudflared tunnel --url http://localhost:8000   # Direct ws-scrcpy Stream URL
```

## Step 4: Connect in the Amir Cloud Phone App

1. Open **Amir Cloud Phone** and log in.
2. Open the **Setup** tab.
3. Paste your **Control API Base URL** (`https://...`) and **Direct Stream URL** (`https://...`).
4. Tap **Save & Test Connection**.
5. Log out and sign back in to establish an **HTTPS backend-verified session**, then open the **Cloud Phone** tab to start, stop, restart, launch apps, and interact with the real Android device.

## Installing Real Google Play Store on Your Redroid Cloud Phone

Standard Redroid Docker images ship with open-source AOSP (without Google Play Store pre-installed). Because Google Play Store is proprietary, it cannot be bundled directly inside the APK or simulated locally — you install it on your **real Redroid container**:

1. **Option A — Official Google Play Store (GApps via `redroid-script`):**
   - Clone `https://github.com/remote-android/redroid-script` on your cloud VM or Linux PC.
   - Build a local GApps-enabled image matching your CPU architecture (e.g., Android 12 + MindTheGapps):
     `python3 redroid.py -a 12.0.0 -g` (see that repository's README for exact flags on ARM64 vs x86_64).
   - Run `backend/setup-free-cloud.sh` and set `REDROID_IMAGE` to your built GApps image (or export `REDROID_IMAGE=<your-gapps-image>` before `docker compose up -d`).
   - Sign in with your Google account inside the live cloud phone stream.
   - `/api/device/status` automatically checks `pm path com.android.vending` and reports `hasPlayStore: true` in the app.
2. **Option B — Open-Source Store:** Install **F-Droid** or **Aurora Store** via `adb install <store>.apk` to browse and install apps without modifying the container image.
3. Once connected, tapping **Install on Cloud Phone** from any Play Store app page in **Amir Cloud Phone** calls `POST /api/device/playstore` to open `market://details?id=<package>` right inside your live cloud Android device.

## Keeping All Apps & Data Safe (Persistent `/data` Volume)

- `backend/docker-compose.yml` mounts the named Docker volume `redroid-data:/data` so all installed apps, logins, files, and settings stay inside your cloud phone even when you close **Amir Cloud Phone**, stop the container, or restart your server.
- The gateway stops and restarts Redroid with `-t 30` so Android has time to flush `/data` cleanly before exiting, and reports `persistentStorage: true` to the app.
- To update containers **without** losing data, run `docker compose up -d --build`. **Never** pass `-v` to `docker compose down`, as `-v` deletes the `redroid-data` volume.
