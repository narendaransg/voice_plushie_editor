# Scroll: plushie (the "u got this!!!" app, Save Room inside)

description: How to run the Save Room Android app (com.raccoon.plushie): posters, releases and updates, first install on her phone, the signing key, troubleshooting. The full runbook is OPERATOR_MANUAL.md in ~/voice_plushie_editor/android_plushie/docs.

## Quick commands
- **Debug build to my phone:** `cd ~/voice_plushie_editor/android_plushie && ./gradlew clean && plushie build`. Attach USB first: `usbipd attach --wsl --busid 2-5` in admin PowerShell.
- **Send a poster:**
  ```bash
  python3 tools/make_poster.py add "Title" "Message" --cta SECTION "Button" --days 7
  cd ~/save-room-feed && git add posters.json && git commit -m poster && git push
  ```
- **List or remove posters:** `python3 tools/make_poster.py list` / `remove <id>`
- **Release an update:** `tools/release.sh 1.x "what's new"`. It asks for the key password at the prompt, then prints 3 publish steps:
  1. push the code and tag;
  2. create a GitHub Release in save-room-feed with `SaveRoom.apk` attached;
  3. push `version.json`.
- **Install an update on her phone:** USB attach, then `tools/update_phone.sh`. Browser installs are blocked by Play Protect.
- **First install on her phone:** `adb install ~/voice_plushie_editor/release/SaveRoom-1.0.apk`, over USB with USB debugging on.

## Rules
- **Same key and same applicationId**, always. The key is at `~/.android-keys/saveroom.jks`, backed up on E:, with the password in Google Password Manager. Never in git and never in chat.
- **Posters are public:** nothing private in them.
- **Her app data** (usage, focus stats, chats) is never sent to Mikasa or anywhere else unless she chooses to share it.
- **Never enable shrinkResources.** Sprites are loaded by name.

## Troubleshooting (short)
| Symptom | Fix |
|---|---|
| Huge APK | Run `./gradlew clean` |
| Build error mentioning Zone.Identifier | Delete those files |
| Counter stopped | Toggle the accessibility service off and on, and allow background running |
| No update card | Raise `version_code` in `version.json` |
| "App not installed" | Wrong key, or a debug build |
