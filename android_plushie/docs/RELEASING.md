# Releasing an update to her phone

The step-by-step version, with first-time setup, is in `docs/OPERATOR_MANUAL.md`. This page is the short reference.

**Two editions, one release.** `tools/release.sh` builds both, with the same key and version:
- **LITE** (`SaveRoom-lite.apk`): everything except music play/pause. No notification access, no accessibility, so Play Protect allows browser installs. Updates: the home card's **Download** button.
- **FULL** (`SaveRoom.apk`): adds music controls (notification access), so Play Protect blocks browser installs. Updates: over USB.

Either can replace the other (same app id and key); progress stays.

**How it works:**
1. You build both signed APKs and attach them to a GitHub Release in the public `save-room-feed` repo.
2. You bump `version.json` (`apk_url` for FULL, `lite_apk_url` for LITE).
3. Next time the app opens, an **Update is ready** card appears on home.
4. LITE: she taps **Download**, then Update. FULL: you install it over USB with `tools/update_phone.sh`. Progress stays.

**Every update must be signed with the same key as the version already on her phone.** Android refuses the update otherwise, and she'd have to uninstall, losing local data unless she restores a backup. Keep the signing key safe and backed up.

## One-time: create your signing key
Run this on the laptop. It asks for passwords: choose them there and never paste them anywhere.
```bash
mkdir -p ~/.android-keys && chmod 700 ~/.android-keys
keytool -genkeypair -v -keystore ~/.android-keys/saveroom.jks -alias saveroom \
  -keyalg RSA -keysize 4096 -validity 10000
chmod 600 ~/.android-keys/saveroom.jks
```
- Back up `~/.android-keys/saveroom.jks` and its password, for example in Google Password Manager plus a copy on the E: drive.
- **Never commit the key to git.**
- Passwords are never stored anywhere. `tools/release.sh` asks for them each time and passes them to that one build only.

## Each release
```bash
cd ~/voice_plushie_editor/android_plushie
tools/release.sh 1.1 "Friction card, music deck and a calmer home screen."
```
**What the script does:**
1. Bumps `versionCode` and `versionName`.
2. Runs a clean release build.
3. Checks the APK is signed with your key.
4. Copies it to `release/SaveRoom-1.1.apk`.
5. Prints the remaining steps:
   - create a GitHub Release (tag `v1.1`) in `save-room-feed` and attach `SaveRoom.apk` **and** `SaveRoom-lite.apk` (exact names);
   - update `version.json` (`version_code`, `version_name`, `notes`) and push.

It doesn't publish anything itself.

**Test before releasing:** `tools/try_on_phone.sh full` (or `lite`) installs the current code on your phone without releasing. `tools/try_on_phone.sh lite-file` puts the LITE APK in the phone's Download folder so you can install it from Files exactly like a browser download, and see what Play Protect says.

**Test before telling her:** install the previous version on your phone, push `version.json`, open the app (the card should appear), then update (LITE: Download button; FULL: `tools/update_phone.sh`) and check your progress stayed.

## First install on her phone
- **LITE:** send her the link (or the guide `tools/lite-kit/HOW_TO_INSTALL_LITE.txt`):
  `https://github.com/narendaransg/save-room-feed/releases/latest/download/SaveRoom-lite.apk`
- **FULL:** over USB: `adb install release/SaveRoom-1.2.apk`, or the USB kit zip on a Windows PC. Later updates: `tools/update_phone.sh`.
