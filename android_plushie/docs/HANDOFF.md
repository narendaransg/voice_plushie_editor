# u got this!!! (the Save Room app): developer handoff

Read this first when you, or an AI helper, pick the app up again. For step-by-step operations (posters, releases, first install) see `OPERATOR_MANUAL.md`.

## What it is
The app name under the icon is **u got this!!!** (`app_name` in res/values/strings.xml; the gate shows it too). "Save Room" is the name of the base inside the app.

An Android focus and study companion built as a gift. It's a single-activity Jetpack Compose app (`com.raccoon.plushie`) with Resident Evil and Call of Duty flavour: focus blocks, pets, a 3×3 garden, a reels counter with a cap, posters, and easter eggs. Everything is stored on the phone; the only network use is the public poster/update feed.

## Repo layout (`~/voice_plushie_editor`)
```
android_plushie/
  app/src/main/java/com/raccoon/plushie/
    MainActivity.kt          UI: all screens (Compose), navigation, timer, rewards. ~3.8k lines.
    data/PlushieState.kt     The whole app state (one data class) + JSON load/save (PlushieStorage).
    data/SaveRoomBackup.kt   Backup/restore to a user-picked file.
    data/EasterEggClues.kt   Riddles for the hidden features.
    reels/ReelsCounter.kt    Daily rollover (reels charts, calendar month, streak) + counting rules.
    reels/ReelsWatcherService.kt  Accessibility service: counts Instagram reels by ViewPager index.
    service/ContainmentService.kt Focus shield, reels pill, friction card (overlays). Runs in "watch mode" outside blocks.
    care/AxolotlCareService.kt    Pet-care notification + decay tick every 45 s; calls SaveRoomReminders.
    care/SaveRoomReminders.kt     Once-a-day reminders (box, streak, garden), 10:00–21:30.
    care/RoamingAxolotlLayer.kt   Roaming axolotl composable + care card.
    overlay/LeonOverlayService.kt Floating Leon helper (start/pause, pet, feed, open app).
    music/MusicDeck.kt, MediaListener.kt   Media-session controls (notification access; notifications ignored).
    alarm/TaskAlarmScheduler.kt, TimePickers.kt  Alarms, calendar inserts, breach notifications.
    poster/RemotePosterRepository.kt  Poster feed (FEED_BASE), cache, offline spotlights.
    update/UpdateChecker.kt  Reads version.json; home shows an "update is ready" reminder (installs go over USB).
    nav/DeepLinks.kt         Notification → section deep links.
  app/src/main/res/drawable/ WebP sprites (≤512 px short side). Names must be [a-z0-9_].
  docs/                      This file, USER_GUIDE, POSTERS, RELEASING, EASTER_EGGS_SPOILERS.
  tools/                     make_poster.py, release.sh, shrink_drawables.py, feed-template/.
```

## Navigation model
- `AppSection` enum: one value per screen. `MainTab` groups sections into the 4 bottom tabs. Sub-tab pills show `shortLabel`.
- Home, Tasks, Calendar and Challenges are all `MinimalHomeScreen` with a `HomeMode`.
- **To add a screen:**
  1. Add an `AppSection` value.
  2. Add its `shortLabel`.
  3. Put it in a `MainTab` list.
  4. Add a branch in the `when (section)` in `SaveRoomApp`.

## State and persistence
- `PlushieState` is immutable. Change it with `updateState { it.copy(...) }`, which saves to SharedPreferences (`save_room_plushie_v2`) right away.
- **Services write the same prefs.** The app reloads on resume and on the broadcasts `ACTION_OVERLAY_STATE_CHANGED` and `ACTION_CARE_UPDATED`. Saved data is the source of truth.
- **To add a field:** add it to the data class with a default, add it in `load()` (with `opt*` and a default), and add it in `save()`. Old installs then load fine.
- **Daily rollover** (`ReelsCounter.rollover`) runs on app start and resume:
  - it moves yesterday's reels into the charts;
  - it clears the calendar on a new month;
  - it zeroes the streak if a day was missed.

## Key rules (keep them consistent)
- **Focus reward:** `minutes×2 + habitat/prop bonuses`, doubled by Double XP.
- **Ending a block early:** before 25% done gives FP only for the minutes done, with no killstreak.
- **Streak:** +1 per calendar day with at least one completed block (`recordFocusDay`).
- **Breach:** caused by opening a blocked app during a block, or by going over the reel cap. Cure it with a herb, spray, beacon, or the 99%/100% chocolate. Pet, feed and grow are locked while a breach is active, in the app and in the Leon overlay.
- **Reels counting:** every path goes through `ReelsCounter.add`: auto-count, the pill's +1, and Stats +1/+5. That keeps per-app counts, charts and the cap alert consistent.
- **Timer:** the end time is saved (`targetEndTimeMs`). After the app is killed, the block resumes or completes.

## Build, test, ship
- **Build and install to a USB phone:**
  ```bash
  cd android_plushie && ./gradlew clean && plushie build
  ```
  - Run `usbipd attach --wsl --busid 2-5` first, in admin PowerShell.
  - Always `clean` before a build you'll share: debug builds keep dead space and balloon in size.
- **Release a version to her phone:** see `docs/RELEASING.md`.
- **Posters:** see `docs/POSTERS.md`.

## Change workflow (with an AI helper)
1. Make changes as **patches** (`git diff --full-index`).
2. Check with `git apply --check --directory=android_plushie file.patch`, then apply.
3. Build, test on the phone, and commit with a clear message. Push `declutter-stage1`, or merge to `main` when stable.
4. If a patch doesn't apply, send the helper the current file rather than forcing it.

## Gotchas learned the hard way
- **Accessibility on OPPO/ColorOS:** the phone may switch the reel counter off after a reinstall, or kill it in the background. Users must allow background running.
- **Android 13+:** sideloaded APKs get "Restricted setting" for accessibility. adb installs avoid it. Otherwise: App info → ⋮ → Allow restricted settings.
- **Play Protect blocks sideloaded installs** of apps using accessibility or a notification listener (fraud rule). Browser and in-app installs of this app fail; adb installs work. So updates are announced remotely and installed over USB (`tools/update_phone.sh`).
- **YouTube Shorts** sends no usable accessibility events, so Shorts are counted manually with the pill's +1. Probing showed only content-change noise.
- **Drawables are found by name at runtime** (`getIdentifier`). Don't enable `shrinkResources`, or sprites will vanish.
- **Windows `*:Zone.Identifier` files** break the build. Delete them: `find . -name '*:Zone.Identifier' -delete`.
- **Sprite strips:** `sprite_doctor.py` cuts sheets into frames. Frame names follow `<pet>_evo_NN`, `_move_NN`, `_swim_NN`, `_breach_NN`, and `sheet_<pet>_cheer_NN`. Missing evo frames fall back to the nearest older one.

## Privacy promises (don't break these)
- The reel counter can't read screen content (`canRetrieveWindowContent=false`, Instagram and YouTube only).
- The music listener ignores notifications.
- No analytics. The only network use is reading the public feed.
- Her app data (usage, focus stats, chats) is never sent anywhere. That includes Mikasa, unless she chooses to share it.

## Backlog / ideas
- Release signing and the in-app update path: set up once, see RELEASING.md.
- A dismiss button on posters.
- A Shorts estimate from YouTube foreground time (optional, privacy-neutral).
- The plushie's own AI (Mikasa idea 4, planned for January).
- Remove the unused full-strip sprite sheets (`sheet_*_cheer.webp`, `tree_*_anim.webp`, `tree_*_growth.webp`) after confirming nothing loads them.
