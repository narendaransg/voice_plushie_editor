# Scroll: plushie (the "u got this!!!" app, Save Room inside)

description: How to run the Save Room Android app (com.raccoon.plushie): two editions (LITE browser install, FULL over USB), posters, releases and updates, first install, the signing key, troubleshooting. The full runbook is OPERATOR_MANUAL.md in ~/voice_plushie_editor/android_plushie/docs.

## Quick commands
- **Try changes on my phone:** `cd ~/voice_plushie_editor/android_plushie && tools/try_on_phone.sh full` (or `lite`, or `lite-file` to test the Play Protect path). Attach USB first: `usbipd attach --wsl --busid 2-5` in admin PowerShell.
- **Send a poster:**
  ```bash
  python3 tools/make_poster.py add "Title" "Message" --cta SECTION "Button" --days 7
  cd ~/save-room-feed && git add posters.json && git commit -m poster && git push
  ```
- **List or remove posters:** `python3 tools/make_poster.py list` / `remove <id>`
- **Release an update:** `tools/release.sh 1.x "what's new"`. It asks for the key password at the prompt, then prints 3 publish steps:
  1. push the code and tag;
  2. create a GitHub Release in save-room-feed with `SaveRoom.apk` (FULL) and `SaveRoom-lite.apk` (LITE) attached;
  3. push `version.json`.
- **LITE phones update themselves:** the home card has a Download button. Guide: `tools/lite-kit/HOW_TO_INSTALL_LITE.txt`.
- **FULL phones:** USB attach, then `tools/update_phone.sh` (`tools/update_phone.sh 1.x lite` installs LITE instead). Browser installs of FULL are blocked by Play Protect.
- **First install:** LITE from the link `https://github.com/narendaransg/save-room-feed/releases/latest/download/SaveRoom-lite.apk`, or FULL over USB.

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
| Pause card doesn't appear | Usage access and Display over other apps on; allow background running (OPPO etc.) |
| LITE blocked by Play Protect | Something in `src/main` declares a blocked permission: `aapt dump permissions` / check the merged manifest |
| No update card | Raise `version_code` in `version.json` |
| "App not installed" | Wrong key, or a debug build |
