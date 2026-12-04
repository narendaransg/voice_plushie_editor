# Scroll: plushie (the "u got this!!!" app, Save Room inside)

description: How to run the Save Room Android app (com.raccoon.plushie): posters, releases and updates, first install on her phone, the signing key, troubleshooting. The standard procedures are in the plushie-procedures scroll; templates for new pets and trees are in plushie-new-pet and plushie-new-tree. The full runbook is OPERATOR_MANUAL.md in ~/voice_plushie_editor/android_plushie/docs.

## Where to look
- **Any change, release, hotfix or rollback:** the `plushie-procedures` scroll (P0–P10 and the definition of done).
- **New pet / new tree:** the `plushie-new-pet` and `plushie-new-tree` scrolls (prompts, file names, the one line of code).
- **Art:** `python3 tools/import_art.py <folder> <map.txt>` checks, renames and converts generated images; prompts in `plushie-asset-prompts`.
- **Keep these scrolls current:** `tools/sync_mikasa.sh` after every release.

## Quick commands
- **Try changes on my phone:** `cd ~/voice_plushie_editor/android_plushie && tools/try_on_phone.sh` (or `tools/try_on_phone.sh file` to test the Play Protect path). Attach USB first: `usbipd attach --wsl --busid 2-5` in admin PowerShell.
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
- **Updates on her phone:** nothing to do. From 1.2 the app's update card has a Download button.
- **First install:** send her the link https://github.com/narendaransg/save-room-feed/releases/latest/download/SaveRoom.apk (guide: `tools/phone-install/HOW_TO_INSTALL_ON_PHONE.txt`). USB (`tools/update_phone.sh`) is only a backup.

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
| Play Protect blocks the install | Something declared a blocked permission (accessibility, notification listener, SMS). Remove it. |
| No update card | Raise `version_code` in `version.json` |
| "App not installed" | Wrong key, or a debug build |
