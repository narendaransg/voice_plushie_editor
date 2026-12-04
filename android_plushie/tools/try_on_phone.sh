#!/usr/bin/env bash
# Try the current code on YOUR phone before releasing. Signed with the release key (so it installs
# over the real app and keeps progress), same version number, nothing committed, tagged or published.
# Usage:  tools/try_on_phone.sh full        build FULL, adb install -r
#         tools/try_on_phone.sh lite        build LITE, adb install -r
#         tools/try_on_phone.sh lite-file   build LITE and copy it to the phone's Download folder,
#                                           so you install it from the Files app like a browser download
#                                           (this is the real Play Protect test for the lite edition)
# Network: none (local Gradle build). Changes only the app on the connected phone / one file in Download.
set -euo pipefail
WHAT="${1:?usage: tools/try_on_phone.sh full|lite|lite-file}"
case "$WHAT" in full) ED=full ;; lite|lite-file) ED=lite ;; *) echo "full, lite or lite-file"; exit 1 ;; esac
cd "$(dirname "$0")/.."                      # android_plushie
KS="${SAVEROOM_KEYSTORE:-$HOME/.android-keys/saveroom.jks}"
[ -f "$KS" ] || { echo "No signing key at $KS."; exit 1; }
adb get-state >/dev/null 2>&1 || { echo "No phone connected. PowerShell (admin): usbipd attach --wsl --busid 2-5, then tap Allow."; exit 1; }

TASK="assemble${ED^}Release"
read -rsp "Keystore password: " SP; echo
read -rsp "Key password (press Enter if the same): " KP; echo
KP="${KP:-$SP}"
ORG_GRADLE_PROJECT_saveroomStoreFile="$KS" \
ORG_GRADLE_PROJECT_saveroomStorePassword="$SP" \
ORG_GRADLE_PROJECT_saveroomKeyPassword="$KP" \
    ./gradlew --no-daemon "$TASK" || { unset SP KP; echo "Build failed."; exit 1; }
unset SP KP

APK="app/build/outputs/apk/$ED/release/app-$ED-release.apk"
[ -f "$APK" ] || { echo "No signed APK at $APK (wrong password?)."; exit 1; }
ls -lh "$APK"
if [ "$WHAT" = "lite-file" ]; then
    adb push "$APK" /sdcard/Download/SaveRoom-lite-test.apk
    echo "On the phone: Files -> Download -> SaveRoom-lite-test.apk -> Install. Note what Play Protect says."
else
    adb install -r "$APK"
    echo "Installed the $ED test build. Progress kept."
fi
