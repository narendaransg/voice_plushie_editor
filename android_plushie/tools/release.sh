#!/usr/bin/env bash
# Build a signed Save Room release.  Usage:  tools/release.sh 1.2 "What's new, one line"
# From 1.2 the app has no accessibility service or notification listener, so phones install and
# update it from the browser (the update card's Download button). USB stays as a backup route.
# Network: none (only the local Gradle build). Deletes nothing outside app/build.
# It edits app/build.gradle.kts (version), commits that one change and tags it locally.
# It updates version.json in ~/save-room-feed locally but NEVER pushes or publishes:
# it prints the exact publish commands for you to run.
set -euo pipefail

VER="${1:?usage: tools/release.sh VERSION_NAME \"notes\"}"
NOTES="${2:-}"
cd "$(dirname "$0")/.."                      # android_plushie
G=app/build.gradle.kts
KS="${SAVEROOM_KEYSTORE:-$HOME/.android-keys/saveroom.jks}"
FEED_DIR="${FEED_DIR:-$HOME/save-room-feed}"

[ -z "$(git status --porcelain)" ] || { echo "Commit or stash your changes first (git status)."; exit 1; }
[ -f "$KS" ] || { echo "No signing key at $KS. Create it first: docs/OPERATOR_MANUAL.md, step 2."; exit 1; }
git rev-parse "v$VER" >/dev/null 2>&1 && { echo "Tag v$VER already exists. Pick a new version."; exit 1; }

CUR=$(grep -oP 'versionCode = \K[0-9]+' "$G")
NEXT=$((CUR + 1))
echo "Version $VER  (versionCode $CUR -> $NEXT)"

read -rsp "Keystore password: " SP; echo
read -rsp "Key password (press Enter if the same): " KP; echo
KP="${KP:-$SP}"

sed -i "s/versionCode = $CUR/versionCode = $NEXT/; s/versionName = \"[^\"]*\"/versionName = \"$VER\"/" "$G"

# Passwords go to this one Gradle run only (no daemon, nothing written to disk)
if ! ORG_GRADLE_PROJECT_saveroomStoreFile="$KS" \
     ORG_GRADLE_PROJECT_saveroomStorePassword="$SP" \
     ORG_GRADLE_PROJECT_saveroomKeyPassword="$KP" \
     ./gradlew --no-daemon clean assembleRelease; then
    git checkout -- "$G"; unset SP KP
    echo "Build failed. Version change undone."; exit 1
fi
unset SP KP

APK=app/build/outputs/apk/release/app-release.apk
[ -f "$APK" ] || { git checkout -- "$G"; echo "No signed APK produced (wrong password?). Version change undone."; exit 1; }

# Show who signed it (needs Android build-tools; skipped if not found)
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$(grep -oP '^sdk.dir=\K.*' local.properties 2>/dev/null || true)}}"
APKSIGNER=$(ls -d "$SDK"/build-tools/*/apksigner 2>/dev/null | sort -V | tail -1 || true)
[ -n "$APKSIGNER" ] && "$APKSIGNER" verify --print-certs "$APK" | grep -m2 -E "Signer #1 certificate (DN|SHA-256)" || true

mkdir -p ../release
OUT="../release/SaveRoom-$VER.apk"
cp "$APK" "$OUT"
cp "$APK" ../release/SaveRoom.apk            # the name the update link expects
ls -lh "$OUT"

# Backup USB install kit for a Windows PC (if a phone install ever fails): APK + install.bat + both guides
KIT="../release/u-got-this-usb-kit-$VER.zip"
python3 - "$KIT" "$APK" tools/usb-kit/install.bat tools/usb-kit/HOW_TO_INSTALL.txt tools/phone-install/HOW_TO_INSTALL_ON_PHONE.txt <<'PY'
import sys, zipfile
kit, apk, bat, txt, phone = sys.argv[1:]
with zipfile.ZipFile(kit, "w", zipfile.ZIP_DEFLATED) as z:
    z.write(apk, "u-got-this/SaveRoom.apk")
    z.write(bat, "u-got-this/install.bat")
    z.write(txt, "u-got-this/HOW_TO_INSTALL.txt")
    z.write(phone, "u-got-this/HOW_TO_INSTALL_ON_PHONE.txt")
PY
ls -lh "$KIT"

git add "$G"
git commit -qm "Release $VER (versionCode $NEXT)"
git tag -a "v$VER" -m "${NOTES:-Release $VER}"

if [ -f "$FEED_DIR/version.json" ]; then
    python3 - "$FEED_DIR/version.json" "$NEXT" "$VER" "$NOTES" <<'PY'
import json, sys
p, code, name, notes = sys.argv[1], int(sys.argv[2]), sys.argv[3], sys.argv[4]
d = json.load(open(p))
d.update(version_code=code, version_name=name, notes=notes or d.get("notes", ""),
         apk_url="https://github.com/narendaransg/save-room-feed/releases/latest/download/SaveRoom.apk")
open(p, "w").write(json.dumps(d, indent=2) + "\n")
PY
    echo "Updated $FEED_DIR/version.json (not pushed)."
fi

cat <<NEXTSTEPS

Done. Nothing has been published yet. To ship v$VER:

 1. Push the app code:     git push && git push origin v$VER
 2. Publish on GitHub, either with the gh CLI (one command):
      gh release create v$VER ../release/SaveRoom.apk "$KIT" --repo narendaransg/save-room-feed \
         --title "u got this!!! $VER" --notes "$NOTES" --latest
    or in the browser: github.com/narendaransg/save-room-feed -> Releases -> "Draft a new release"
      tag: v$VER   title: Save Room $VER   notes: $NOTES
      attach:  $(realpath ../release/SaveRoom.apk)   (must be named SaveRoom.apk)
      -> Publish release
 3. ONLY after step 2 shows "Latest" on the releases page, tell phones about it:
                           cd $FEED_DIR && git add version.json && git commit -m "Release $VER" && git push
    (phones on 1.2+ show "Update is ready" with a Download button: that's all she does)
 4. Phones still on 1.1 or older: their card has no Download button. Open the link below in Chrome
    on that phone once, or over USB:   tools/update_phone.sh $VER
 5. New install on any phone: send the link (or tools/phone-install/HOW_TO_INSTALL_ON_PHONE.txt):
      https://github.com/narendaransg/save-room-feed/releases/latest/download/SaveRoom.apk
NEXTSTEPS
