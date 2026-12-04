# Standard procedures (Save Room / u got this!!!)

description: The standard procedures for the u got this!!! (Save Room) Android app: golden rules, making a change, adding art, new pets and trees, testing, releasing, hotfixes, posters, rollback, keeping Mikasa updated, and the definition of done.

Every change to the app follows one of these. Each is a short list to run top to bottom. Commands run from `~/voice_plushie_editor/android_plushie` unless they say otherwise.

## P0. Golden rules

1. **No blocked permissions, ever:** no accessibility service, notification listener, READ_SMS, RECEIVE_SMS, and no REQUEST_INSTALL_PACKAGES (an in-app updater: 1.3.2 tried it and Play Protect called the app harmful). Play Protect blocks sideloaded installs of any app with them, and then updates break for everyone. Updates go through Chrome.
2. **Never paste the signing-key password anywhere.** The scripts ask for it with hidden input. The key lives in `~/.android-keys/saveroom.jks`, with a backup in `E:\keys\`.
3. **Publish order:** GitHub release first, check it says **Latest**, *then* push `version.json`.
4. **The version only goes up.** Android refuses to install a lower versionCode, so a fix for a bad release is a new, higher release, never a re-upload.
5. **Her data stays on her phone.** No feature sends her usage, focus stats or chats anywhere, and Mikasa never gets them.
6. **Drawable names:** lowercase `a-z`, `0-9`, `_` only, starting with a letter. A file with spaces or capitals in `res/drawable` breaks the build.

## P1. Making a change

**With Claude (patches):**
1. `git status` shows a clean tree. Note the branch (`declutter-stage1`).
2. Download the patch, then:
   ```bash
   cd ~/voice_plushie_editor
   P=$(ls -t /mnt/c/Users/*/Downloads/<name>.patch | head -1); echo "$P"
   git apply --check -v --directory=android_plushie "$P"     # must end without "error"
   git apply --directory=android_plushie "$P"
   git add -A && git commit -m "<what changed>"
   ```
3. If `--check` fails, apply nothing. Send Claude the output and the files it names.
4. Then P4 (test).

**On your own:** edit, then P4, then `git add -A && git commit -m "…"`. Keep one idea per commit.

**Handing a task to Claude or Mikasa:** say which procedure, paste `git log --oneline -3`, and attach the files you touched.

## P2. Adding art

1. Generate the images. Prompts: `docs/ASSET_PROMPTS.md`, `docs/templates/NEW_PET.md`, `docs/templates/NEW_TREE.md`.
2. Put them in a folder under `~/voice_plushie_editor/assets/<topic>/`, with a `map.txt`: one line per image, `file name.png -> drawable_name`. Add ` cutout` if the background is a flat colour.
3. Check, then import:
   ```bash
   python3 tools/import_art.py ../assets/<topic> ../assets/<topic>/map.txt           # writes nothing
   python3 tools/import_art.py ../assets/<topic> ../assets/<topic>/map.txt --apply
   ```
4. Every line must say 0 problems. "no transparent background" → add ` cutout`, or regenerate.
5. P4, then commit: `git add -A && git commit -m "Art: <topic>"`.

## P3. A new pet or tree

Follow `docs/templates/NEW_PET.md` or `docs/templates/NEW_TREE.md`. Each is P2 plus one line of code, then P4.

## P4. Testing on your phone

1. USB: in PowerShell (admin) `usbipd attach --wsl --busid 2-5`, then tap Allow on the phone.
2. `tools/try_on_phone.sh`. It's signed like a release, keeps your progress, and commits nothing.
3. Smoke test (5 minutes):
   - the app opens past the gate;
   - start a 15-minute block, pause, reopen the app, the time is still there, end it;
   - Instagram shows the time pill;
   - the music buttons work;
   - the crate opens;
   - the garden sways;
   - pet and feed the pet;
   - Settings shows the version.
4. Plus whatever the change touched.
5. Before a release, once: `tools/try_on_phone.sh file`, then install from Files. Play Protect must not block it.

## P5. Releasing

1. Clean tree, P4 passed.
2. `tools/release.sh 1.3 'One line: what's new'`. It bumps the version, builds, signs, checks the key, commits and tags.
3. Publish, in this order:
   ```bash
   git push && git push origin v1.3
   gh release create v1.3 ../release/SaveRoom.apk ../release/u-got-this-usb-kit-1.3.zip --repo narendaransg/save-room-feed --title 'u got this!!! 1.3' --notes '<same line>' --latest
   ```
   Open the releases page and check that **1.3 · Latest** is there.
4. Then tell the phones:
   ```bash
   cd ~/save-room-feed && git add version.json && git commit -m 'Release 1.3' && git push
   ```
5. Verify: open the app on your phone (wait up to 5 minutes). The "Update 1.3 is ready" card appears. Tap Download, then Update, and your progress stays.
6. Merge: `git checkout main && git merge declutter-stage1 && git push && git checkout declutter-stage1`.
7. P9 (Mikasa).

Version numbers: **1.x** for new features, **1.x.y** for fixes only.

## P6. Hotfix (something broke after a release)

1. Fix it (P1), test it (P4).
2. Release as `1.x.1` (P5). Her app offers the update.
3. If you can't fix it quickly, roll back (P8) and release that as the hotfix.

## P7. Posters

```bash
python3 tools/make_poster.py add "Title" "Message" --cta SECTION "Button" --days 7
cd ~/save-room-feed && git add posters.json && git commit -m poster && git push
```
- **She gets every poster as a notification,** 5–10 minutes after you push. Each poster arrives once. If she opens the app first, she sees it there instead.
- Between 23:00 and 07:00 it waits until 07:00. Add `--anytime` to skip that, for example for a midnight birthday wish.
- A new release notifies her too ("Update 1.x is ready"), once per version.

`list` / `remove <id>` manage them. Details are in `docs/POSTERS.md`.

## P8. Rollback

- **Not released yet:** `git revert --no-edit <commit>`. This makes a new commit that undoes it; nothing is lost.
- **Already released:** revert, then release a higher version (P5). You can never re-release an old version number.

## P9. Keeping Mikasa updated

After every release, and whenever these docs change:
```bash
tools/sync_mikasa.sh
```
It copies the scroll, these procedures, the templates and the asset prompts into `~/mikasa/docs/scrolls/` and commits only those files there.

## P10. Backups

- **Signing key:** `~/.android-keys/saveroom.jks`, with a copy in `E:\keys\`. Losing it means she can never update; she'd have to uninstall.
- **Code:** pushed to GitHub (P5 step 3). Feed: `save-room-feed` on GitHub.
- **Her progress:** her own backup file (Settings → Save backup file).

## Definition of done

- [ ] P4 smoke test passed on your phone
- [ ] Play Protect check (`try_on_phone.sh file`) passed, if the manifest or permissions changed
- [ ] `docs/USER_GUIDE.md` updated, if she'd notice the change
- [ ] `docs/HANDOFF.md` updated, if the code structure changed
- [ ] Released (P5) and verified on your phone
- [ ] Mikasa synced (P9)
