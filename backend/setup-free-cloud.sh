#!/usr/bin/env bash
set -euo pipefail

# Amir Cloud Phone — Free Self-Hosted Cloud Android Setup Script
# Works on Ubuntu 22.04/24.04 (including Oracle Cloud Always Free ARM) & WSL2.
# Starts real Redroid Android 12 + ws-scrcpy live streaming + authenticated Control Gateway.

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

echo "=== Amir Cloud Phone: Free Cloud Android Setup ==="

if ! command -v docker >/dev/null 2>&1; then
  echo "[1/5] Installing Docker..."
  curl -fsSL https://get.docker.com | sh
  sudo usermod -aG docker "$USER" || true
  echo "Docker installed. If permission errors appear, log out and back in."
else
  echo "[1/5] Docker already installed."
fi

if ! command -v openssl >/dev/null 2>&1; then
  echo "Please install openssl first (sudo apt install -y openssl)."
  exit 1
fi

echo "[2/5] Checking Android binder kernel module (needed by Redroid)..."
if ! lsmod | grep -q binder_linux; then
  sudo modprobe binder_linux devices="binder,hwbinder,vndbinder" || {
    echo "Warning: Could not load binder_linux automatically."
    echo "On Ubuntu, run: sudo apt install -y linux-modules-extra-\$(uname -r)"
  }
fi

echo "[3/5] Generating salted scrypt password hash (no plaintext saved)..."
if command -v node >/dev/null 2>&1; then
  read -rsp "Enter your Amir Cloud Phone admin password: " ADMIN_PW
  echo ""
  if [[ ${#ADMIN_PW} -lt 6 ]]; then
    echo "Password must be at least 6 characters."
    exit 1
  fi
  export ADMIN_PW
  HASH_LINE="$(node -e "
    const crypto = require('crypto');
    const pw = process.env.ADMIN_PW;
    const salt = crypto.randomBytes(16).toString('hex');
    const hash = crypto.scryptSync(pw, salt, 64).toString('hex');
    console.log(salt + ':' + hash);
  ")"
  unset ADMIN_PW
else
  echo "Node.js not found on host. Generating hash using temporary node:20-alpine container..."
  read -rsp "Enter your Amir Cloud Phone admin password: " ADMIN_PW
  echo ""
  if [[ ${#ADMIN_PW} -lt 6 ]]; then
    echo "Password must be at least 6 characters."
    exit 1
  fi
  HASH_LINE="$(docker run --rm -e ADMIN_PW="$ADMIN_PW" node:20-alpine node -e "
    const crypto = require('crypto');
    const pw = process.env.ADMIN_PW;
    const salt = crypto.randomBytes(16).toString('hex');
    const hash = crypto.scryptSync(pw, salt, 64).toString('hex');
    console.log(salt + ':' + hash);
  ")"
  unset ADMIN_PW
fi

SESSION_SECRET="$(openssl rand -hex 32)"

read -rp "Optional public HTTPS ws-scrcpy stream URL (press Enter to skip for now): " STREAM_URL
read -rp "Optional GApps/Play Store Redroid image (Enter for default AOSP 12 without Play Store): " REDROID_IMAGE
REDROID_IMAGE="${REDROID_IMAGE:-redroid/redroid:12.0.0-latest}"

cat > .env <<EOF
AMIR_ADMIN_PASSWORD_HASH=${HASH_LINE}
AMIR_SESSION_SECRET=${SESSION_SECRET}
PUBLIC_STREAM_URL=${STREAM_URL}
REDROID_IMAGE=${REDROID_IMAGE}
EOF
chmod 600 .env

echo "[4/5] Starting Redroid (${REDROID_IMAGE}) + ws-scrcpy + Control Gateway..."
docker compose up -d --build

echo "[5/5] Stack is running locally on loopback ports:"
echo "  Control API Gateway : http://127.0.0.1:8787"
echo "  Live Stream (scrcpy): http://127.0.0.1:8000"
echo "  Redroid Image       : ${REDROID_IMAGE}"
echo ""
if [[ "${REDROID_IMAGE}" == "redroid/redroid:12.0.0-latest" ]]; then
  echo "Note: Default Redroid image ships without Google Play Store."
  echo "To install real Play Store (GApps), build a GApps image using remote-android/redroid-script"
  echo "and re-run this script with REDROID_IMAGE set to your GApps image (see BACKEND_SETUP.md)."
  echo ""
fi
echo "To get free public HTTPS URLs for the Android app, run Cloudflare Tunnel:"
echo "  cloudflared tunnel --url http://127.0.0.1:8787   # Paste into Control API Base URL"
echo "  cloudflared tunnel --url http://127.0.0.1:8000   # Paste into Direct Stream URL"
echo ""
echo "Done! Secrets are stored only in backend/.env (chmod 600)."
