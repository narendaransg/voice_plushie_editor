#!/usr/bin/env bash
# Build a signed Save Room release, both editions.  Usage:  tools/release.sh 1.2 "What's new, one line"
#   LITE (SaveRoom-lite.apk): installs from the browser; updates download from the app.
#   FULL (SaveRoom.apk):      adds music controls; installed over USB (Play Protect blocks browser installs).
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
     ./gradlew --no-daemon clean assembleLiteRelease assembleFullRelease; then
    git checkout -- "$G"; unset SP KP
    echo "Build failed. Version change undone."; exit 1
fi
unset SP KP

APK=app/build/outputs/apk/full/release/app-full-release.apk
LITE=app/build/outputs/apk/lite/release/app-lite-release.apk
for f in "$APK" "$LITE"; do
    [ -f "$f" ] || { git checkout -- "$G"; echo "No signed APK at $f (wrong password?). Version change undone."; exit 1; }
done

# Show who signed them (needs Android build-tools; skipped if not found)
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$(grep -oP '^sdk.dir=\K.*' local.properties 2>/dev/null || true)}}"
APKSIGNER=$(ls -d "$SDK"/build-tools/*/apksigner 2>/dev/null | sort -V | tail -1 || true)
for f in "$APK" "$LITE"; do
    [ -n "$APKSIGNER" ] && { echo "$(basename "$f"):"; "$APKSIGNER" verify --print-certs "$f" | grep -m2 -E "Signer #1 certificate (DN|SHA-256)"; } || true
done

mkdir -p ../release
OUT="../release/SaveRoom-$VER.apk"
OUT_LITE="../release/SaveRoom-lite-$VER.apk"
cp "$APK" "$OUT"
cp "$LITE" "$OUT_LITE"
cp "$APK" ../release/SaveRoom.apk            # the names the update links expect
cp "$LITE" ../release/SaveRoom-lite.apk
ls -lh "$OUT" "$OUT_LITE"

# USB install kit (FULL edition) for anyone with a Windows PC: SaveRoom.apk + install.bat + instructions
KIT="../release/u-got-this-usb-kit-$VER.zip"
python3 - "$KIT" "$APK" tools/usb-kit/install.bat tools/usb-kit/HOW_TO_INSTALL.txt tools/lite-kit/HOW_TO_INSTALL_LITE.txt <<'PY'
import sys, zipfile
kit, apk, bat, txt, lite = sys.argv[1:]
with zipfile.ZipFile(kit, "w", zipfile.ZIP_DEFLATED) as z:
    z.write(apk, "u-got-this/SaveRoom.apk")
    z.write(bat, "u-got-this/install.bat")
    z.write(txt, "u-got-this/HOW_TO_INSTALL.txt")
    z.write(lite, "u-got-this/HOW_TO_INSTALL_LITE.txt")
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
base = "https://github.com/narendaransg/save-room-feed/releases/latest/download/"
d.update(version_code=code, version_name=name, notes=notes or d.get("notes", ""),
         apk_url=base + "SaveRoom.apk",             # FULL (and 1.1 and older)
         lite_apk_url=base + "SaveRoom-lite.apk")   # LITE: the in-app Download button
open(p, "w").write(json.dumps(d, indent=2) + "\n")
PY
    echo "Updated $FEED_DIR/version.json (not pushed)."
fi

cat <<NEXTSTEPS

Done. Nothing has been published yet. To ship v$VER:

 1. Push the app code:     git push && git push origin v$VER
 2. Publish on GitHub, either with the gh CLI (one command):
      gh release create v$VER ../release/SaveRoom.apk ../release/SaveRoom-lite.apk "$KIT" --repo narendaransg/save-room-feed \
         --title "u got this!!! $VER" --notes "$NOTES" --latest
    or in the browser: github.com/narendaransg/save-room-feed -> Releases -> "Draft a new release"
      tag: v$VER   title: Save Room $VER   notes: $NOTES
      attach:  $(realpath ../release/SaveRoom.apk)        (must be named SaveRoom.apk)
               $(realpath ../release/SaveRoom-lite.apk)   (must be named SaveRoom-lite.apk)
      -> Publish release
 3. ONLY after step 2 shows "Latest" on the releases page, tell phones about it:
                           cd $FEED_DIR && git add version.json && git commit -m "Release $VER" && git push
    (LITE phones get a Download button; FULL phones get a "connect to the laptop" reminder)
 4. FULL edition phones, over USB (Play Protect blocks browser installs of the full edition):
      from this laptop:    tools/update_phone.sh $VER          (lite instead: tools/update_phone.sh $VER lite)
      on a Windows PC:     send $(realpath "$KIT")
                           (unzip, add platform-tools, double-click install.bat)
NEXTSTEPS
