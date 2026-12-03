# Releasing an update to her phone

The step-by-step version, with first-time setup, is in `docs/OPERATOR_MANUAL.md`. This page is the short reference.

**How it works:**
1. You build a signed APK and attach it to a GitHub Release in the public `save-room-feed` repo.
2. You bump `version.json`.
3. Next time she opens the app, an **Update is ready** card appears on home.
4. You install it over USB with `tools/update_phone.sh`, and her progress stays. Play Protect blocks browser installs of this app, because it uses accessibility and notification access.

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
   - create a GitHub Release (tag `v1.1`) in `save-room-feed` and attach the APK named exactly `SaveRoom.apk`;
   - update `version.json` (`version_code`, `version_name`, `notes`) and push.

It doesn't publish anything itself.

**Test before telling her:** install the previous version on your phone, push `version.json`, open the app (the card should appear), then run `tools/update_phone.sh` and check your progress stayed.

## First install on her phone
Use adb over USB the first time. It avoids Android 13's "Restricted setting" for the reel counter:
```bash
adb install release/SaveRoom-1.0.apk
```
Later updates go the same way: `tools/update_phone.sh`.
