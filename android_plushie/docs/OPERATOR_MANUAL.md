# u got this!!!: operator manual

> **Start here for any change:** [`PROCEDURES.md`](PROCEDURES.md) (standard procedures P0–P10). New pets and trees: [`templates/`](templates/).

The app is called **u got this!!!** on her phone. Inside it, the Save Room is the name of the base.

Your step-by-step runbook for running the app: first-time setup, giving it to her, posters, updates, and what to do when something breaks. Mikasa has a copy of this as a scroll (`plushie`), so you can ask it, for example "how do I send a poster?".

**Conventions**
- Commands run in **WSL** unless marked **PowerShell (admin)**.
- `~/voice_plushie_editor` is the app repo. The app itself is in `android_plushie/`.
- `~/save-room-feed` is the public feed repo, for posters and updates.
- Nothing here asks you to paste a password into a chat. Passwords are typed only at your own terminal prompt.

---

## Part A: one-time setup (about 30 minutes)

### Step 1: create the public feed repo
1. Open github.com, then **New repository**.
   - Name: `save-room-feed`
   - Visibility: **Public**
   - Don't add a README.
   - Click **Create**.
2. In WSL:
   ```bash
   cd ~ && git clone git@github.com:narendaransg/save-room-feed.git
   cp ~/voice_plushie_editor/android_plushie/tools/feed-template/* ~/save-room-feed/
   cd ~/save-room-feed && git add . && git commit -m "Feed: first poster + version" && git push
   ```
3. **Check:** open <https://raw.githubusercontent.com/narendaransg/save-room-feed/main/posters.json> in a browser. It should show the welcome poster.

   GitHub may need up to 5 minutes the first time.

### Step 2: create your signing key
The key proves updates come from you. Android only accepts an update signed with the same key as the installed app.
```bash
mkdir -p ~/.android-keys && chmod 700 ~/.android-keys
keytool -genkeypair -v -keystore ~/.android-keys/saveroom.jks -alias saveroom \
  -keyalg RSA -keysize 4096 -validity 10000
chmod 600 ~/.android-keys/saveroom.jks
```
- `keytool` asks for a password, plus a name and city (anything is fine). Choose a strong password **at that prompt**.
- **Back up two things, today:**
  1. **The password:** save it in Google Password Manager as "Save Room signing key".
  2. **The key file:**
     ```bash
     mkdir -p /mnt/e/keys && cp ~/.android-keys/saveroom.jks /mnt/e/keys/
     ```
- If you lose either one, you can never update her app again. She'd have to uninstall it and restore from a backup file.
- **Never** put the key in git or the feed repo.

### Step 3: build the first signed release
```bash
cd ~/voice_plushie_editor/android_plushie
git status --short            # must be empty: commit first if not
tools/release.sh 1.0 "First release. Welcome to the Save Room."
```
- It asks for the key password twice. For the second prompt, press Enter if it's the same.
- **What it does:**
  1. sets the version;
  2. builds a signed, shrunk APK (about 12 MB);
  3. copies it to `~/voice_plushie_editor/release/SaveRoom-1.0.apk` and `SaveRoom.apk`;
  4. commits and tags `v1.0` locally;
  5. updates `~/save-room-feed/version.json` locally.

  It publishes nothing.
- Then do the three publish steps it prints:
  1. `git push && git push origin v1.0`
  2. Publish the GitHub release. The quickest way is the gh CLI (setup in Part G):
     ```bash
     gh release create v1.0 ~/voice_plushie_editor/release/SaveRoom.apk ~/voice_plushie_editor/release/u-got-this-usb-kit-1.0.zip \
       --repo narendaransg/save-room-feed --title 'u got this!!! 1.0' --notes 'First release.' --latest
     ```
     Or in the browser: github.com/narendaransg/save-room-feed → **Releases → Draft a new release**:
     - tag: `v1.0`
     - attach `release/SaveRoom.apk`. The name must be exactly `SaveRoom.apk`.
     - click **Publish**.
  3. **Only after the release shows "Latest"** on the releases page: `cd ~/save-room-feed && git add version.json && git commit -m "Release 1.0" && git push`

     Order matters. If version.json goes out first, phones see an update card for a file that isn't there yet.

**Your own phone has the debug build.** A release can't install over a debug build, because the signatures are different. Before testing the release on your phone:
1. Save a backup file in the app.
2. Uninstall the app.
3. Install the release with `adb install ~/voice_plushie_editor/release/SaveRoom-1.0.apk`.
4. Restore your backup.

---

## Part B: giving it to her (first install)

**The easy way (phone only):** send her the link, or `tools/phone-install/HOW_TO_INSTALL_ON_PHONE.txt` (also in the gift zip):
`https://github.com/narendaransg/save-room-feed/releases/latest/download/SaveRoom.apk`
She opens it in Chrome, installs, done. Then do step 5 below with her.

**Backup: over USB** (no internet on the phone, or Play Protect misbehaves):
- **With your laptop:** steps 1–5 below.
- **On any Windows PC, without you there:** send her the kit zip that `release.sh` makes (`release/u-got-this-usb-kit-<version>.zip`). Inside, `HOW_TO_INSTALL.txt` walks anyone through it: download Google's platform-tools once, turn on USB debugging, double-click `install.bat`. The same text is in `docs/INSTALL_WITH_USB.md`.


1. **On her phone:** Settings → About phone → tap **Build number** 7 times. Then Settings → Developer options → **USB debugging** on.
2. **PowerShell (admin):**
   - `usbipd list` and find her phone's BUSID. It won't be 2-5: that's yours.
   - `usbipd bind --busid <ID>`, then `usbipd attach --wsl --busid <ID>`.
3. **WSL:**
   - `adb devices`. Tap **Allow** on her phone.
   - `adb install ~/voice_plushie_editor/release/SaveRoom-1.2.apk`
4. USB debugging can be turned off again afterwards: updates come from the app's Download button.
5. **Walk her through setup:**
   - the gate (her name, any keycode);
   - the permissions: notifications, usage access (the daily time limit), display over other apps (time pill, pause card);
   - the daily limit: Comms → Stats → pick minutes;
   - **on OPPO, Realme, OnePlus, Vivo or Xiaomi phones:** Settings → Battery → Save Room → allow background running.
6. **Give her the guide:** send `docs/USER_GUIDE.md`, or a PDF of it. Its "Secrets" page holds the riddles.

---

## Part C: sending a poster (2 minutes)
```bash
cd ~/voice_plushie_editor/android_plushie
python3 tools/make_poster.py add "Exam week mode" "Short blocks win. Three 25s today?" --cta TASKS "Plan it" --days 7
python3 tools/make_poster.py list
cd ~/save-room-feed && git add posters.json && git commit -m "poster: exam week" && git push
```
- `python3 tools/make_poster.py sections` lists the screens a button can open.
- It shows on her phone the next time she opens the app, after GitHub's cache of about 5 minutes.
- To remove one: `python3 tools/make_poster.py remove <id>`, then commit and push.
- **Never put private things in posters.** The feed is public.
- More ideas are in `docs/POSTERS.md`.

---

## Part D: making and shipping an update

**How updates reach her.** The update card has a **Download** button; she installs it herself. This works because the app declares none of the permissions Play Protect blocks for browser installs (accessibility, notification listener, SMS). Up to 1.1 it had two of them (reel counter, music listener) and needed USB. **Keep it that way:** never add one of those, or updates break for everyone.

1. **Make the change:** yourself, or with Claude or Mikasa helping. Work as patches.
2. **Test on your phone** without releasing: `tools/try_on_phone.sh` (`tools/try_on_phone.sh file` tests the Play Protect path).
3. **Commit:** `git add -A && git commit -m '...' && git push`
4. **Release:** `tools/release.sh 1.1 'One line: what is new'`, then its publish steps:
   1. push the code and tag;
   2. create the GitHub release with `SaveRoom.apk` and check it says **Latest**;
   3. push `version.json`.

   Her app then shows **"Update 1.1 is ready"** with a **Download** button. That's it.
5. **Backup only, over USB:** connect USB (Part B, steps 1–3), then:
   ```bash
   cd ~/voice_plushie_editor/android_plushie && tools/update_phone.sh
   ```
   It installs the newest release in place, so her progress stays. The card disappears when she opens the app.

**Version names:** `1.1`, `1.2` … for features; `1.1.1` for fixes; `2.0` for big changes. The script bumps the internal number (`versionCode`) by itself.

**Never** change `applicationId` (`com.raccoon.plushie`), and never sign with a different key. Either one breaks updates.



---

## Part E: troubleshooting

| Problem | Fix |
|---|---|
| Build fails with `Zone.Identifier` | `find . -name '*:Zone.Identifier' -delete` |
| "No phone connected" / "waiting for device" | Reconnect USB: in PowerShell (admin), `usbipd attach --wsl --busid 2-5` |
| APK is suddenly huge (100+ MB) | Debug builds keep dead space: run `./gradlew clean` and build again |
| Pause card or time pill doesn't appear | Usage access and Display over other apps must be on. Allow background running in Battery settings. The minutes are still right (they come from Android's records). |
| Music buttons do nothing | Start the song once in the music app; Play then resumes the last app that played. |
| Poster doesn't appear | Check the raw URL in a browser, wait 5 minutes, then close and reopen the app. Check `--days` hasn't expired it. |
| No "update is ready" card | `version_code` in `version.json` must be **higher** than the installed one, and `apk_url` must point to `save-room-feed/releases/...` |
| Update won't install ("App not installed") | It was signed with a different key, or the APK is a debug build. Always use `tools/release.sh`. |
| "Harmful app blocked" / Play Protect blocks the install | Shouldn't happen from 1.2. Check nothing new declares accessibility, a notification listener or SMS. Meanwhile install over USB: `tools/update_phone.sh` |
| Release build crashes but debug works | Code shrinking removed something. Add a `-keep` rule in `app/proguard-saveroom.pro`. |
| A sprite shows as "St.1" or "BREACH" text | A drawable is missing or misnamed. Names must be `[a-z0-9_]`. See HANDOFF "Gotchas". |
| Terminal stuck at `dquote>` after a command with `!` | zsh treats `!!` as "repeat last command". Press Ctrl+C, use single quotes, or add `setopt NO_BANG_HIST` to `~/.zshrc` once |
| A patch from Claude doesn't apply | Don't force it. Send the current file and ask for a fresh patch. |

---

## Part F: working with Mikasa (and Claude)
- **Mikasa knows this app** through the `plushie` scroll. Install or refresh it with:
  ```bash
  cp ~/voice_plushie_editor/android_plushie/docs/mikasa-scroll-plushie.md ~/mikasa/docs/scrolls/plushie.md
  cd ~/mikasa && git add docs/scrolls/plushie.md && git commit -m "scroll: plushie app runbook"
  ```
  The commit hook re-indexes, so Mikasa can answer from it.
- **Good questions to ask Mikasa:** "how do I send a poster", "steps to release 1.2", "pause card isn't showing, what now".
- **For code changes**, give Claude (or Mikasa's cloud bridge) `docs/HANDOFF.md` plus the file you want changed. Ask for a patch. Apply it with `git apply --check` first.
- **Privacy rule:** her app data never goes to Mikasa or anywhere else unless she chooses to share it.

## Part G: GitHub CLI (gh), optional, one-time
Lets you publish releases from the terminal instead of the browser.
```bash
sudo apt update && sudo apt install gh     # installs the official GitHub CLI from Ubuntu's archive
gh auth login                              # GitHub.com → SSH → "Login with a web browser": it shows a one-time code to type at github.com/login/device
gh auth status
```
You never paste a token anywhere. The login happens in your browser.

## Where everything lives
| What | Where |
|---|---|
| App code | `~/voice_plushie_editor/android_plushie` (GitHub: voice_plushie_editor, private) |
| Docs | `android_plushie/docs/`: OPERATOR_MANUAL (this), HANDOFF, USER_GUIDE, POSTERS, RELEASING, EASTER_EGGS_SPOILERS |
| Tools | `android_plushie/tools/`: release.sh, update_phone.sh, usb-kit/ (install.bat + HOW_TO_INSTALL.txt), make_poster.py, shrink_drawables.py, feed-template/ |
| Signed APKs | `~/voice_plushie_editor/release/` |
| Signing key | `~/.android-keys/saveroom.jks`, with a backup on the E: drive. The password is in Google Password Manager. |
| Poster and update feed | `~/save-room-feed` (GitHub: save-room-feed, **public**) |
