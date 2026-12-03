#!/usr/bin/env bash
# Install the newest signed release on the phone connected over USB, keeping its data.
# Usage: tools/update_phone.sh            (newest release/SaveRoom-*.apk)
#        tools/update_phone.sh 1.1        (a specific version)
# Network: none. Changes only the app on the connected phone (update in place, data kept).
set -euo pipefail
cd "$(dirname "$0")/../.."                    # ~/voice_plushie_editor
if [ -n "${1:-}" ]; then APK="release/SaveRoom-$1.apk"
else APK=$(ls -t release/SaveRoom-[0-9]*.apk 2>/dev/null | head -1 || true); fi
[ -n "$APK" ] && [ -f "$APK" ] || { echo "No release APK found. Build one with tools/release.sh first."; exit 1; }
adb get-state >/dev/null 2>&1 || { echo "No phone connected. PowerShell (admin): usbipd attach --wsl --busid <ID>, then tap Allow on the phone."; exit 1; }
echo "Installing $APK on $(adb shell getprop ro.product.model | tr -d '\r') ..."
adb install -r "$APK"
echo "Done. Open the app: progress is kept, and the update card disappears."
