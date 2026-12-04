#!/usr/bin/env bash
# Try the current code on YOUR phone before releasing. Signed with the release key (so it installs
# over the real app and keeps progress), same version number, nothing committed, tagged or published.
# Usage:  tools/try_on_phone.sh          build and adb install -r (keeps data)
#         tools/try_on_phone.sh file     build and copy it to the phone's Download folder, so you install
#                                        it from the Files app like a browser download (the Play Protect test)
# Network: none (local Gradle build). Changes only the app on the connected phone / one file in Download.
set -euo pipefail
MODE="${1:-install}"
case "$MODE" in install|file) ;; *) echo "usage: tools/try_on_phone.sh [file]"; exit 1 ;; esac
cd "$(dirname "$0")/.."                      # android_plushie
KS="${SAVEROOM_KEYSTORE:-$HOME/.android-keys/saveroom.jks}"
[ -f "$KS" ] || { echo "No signing key at $KS."; exit 1; }
adb get-state >/dev/null 2>&1 || { echo "No phone connected. PowerShell (admin): usbipd attach --wsl --busid 2-5, then tap Allow."; exit 1; }

read -rsp "Keystore password: " SP; echo
read -rsp "Key password (press Enter if the same): " KP; echo
KP="${KP:-$SP}"
ORG_GRADLE_PROJECT_saveroomStoreFile="$KS" \
ORG_GRADLE_PROJECT_saveroomStorePassword="$SP" \
ORG_GRADLE_PROJECT_saveroomKeyPassword="$KP" \
    ./gradlew --no-daemon assembleRelease || { unset SP KP; echo "Build failed."; exit 1; }
unset SP KP

APK="app/build/outputs/apk/release/app-release.apk"
[ -f "$APK" ] || { echo "No signed APK at $APK (wrong password?)."; exit 1; }
ls -lh "$APK"
if [ "$MODE" = "file" ]; then
    adb push "$APK" /sdcard/Download/SaveRoom-test.apk
    echo "On the phone: Files -> Download -> SaveRoom-test.apk -> Install. Note what Play Protect says."
else
    adb install -r "$APK"
    echo "Installed the test build. Progress kept."
fi
