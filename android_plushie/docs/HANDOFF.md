# u got this!!! (the Save Room app): developer handoff

> **Start here for any change:** [`PROCEDURES.md`](PROCEDURES.md) (standard procedures P0–P10). New pets and trees: [`templates/`](templates/).

Read this first when you, or an AI helper, pick the app up again. For step-by-step operations (posters, releases, first install) see `OPERATOR_MANUAL.md`.

## What it is
The app name under the icon is **u got this!!!** (`app_name` in res/values/strings.xml; the gate shows it too). "Save Room" is the name of the base inside the app.

An Android focus and study companion built as a gift. It's a single-activity Jetpack Compose app (`com.raccoon.plushie`) with Resident Evil and Call of Duty flavour: focus blocks, pets, a 3×3 garden, a daily time limit for Instagram/YouTube, posters, and easter eggs. Since 1.2 it declares no accessibility service and no notification listener, so it installs and updates from the browser. Everything is stored on the phone; the only network use is the public poster/update feed.

## Repo layout (`~/voice_plushie_editor`)
```
android_plushie/
  app/src/main/java/com/raccoon/plushie/
    MainActivity.kt          UI: all screens (Compose), navigation, timer, rewards. ~3.8k lines.
    data/PlushieState.kt     The whole app state (one data class) + JSON load/save (PlushieStorage).
    data/SaveRoomBackup.kt   Backup/restore to a user-picked file.
    data/EasterEggClues.kt   Riddles for the hidden features.
    focus/FocusLog.kt        Focus minutes / blocks / FP per day (maps in state); charts and totals derive from them.
    focus/Countdown.kt       "5h 12m" labels, time to midnight.
    care/PetMeals.kt         Three meals a day (random minute in fixed windows, seeded by date + install); fullness from the clock.
    crate/DailyCrate.kt      Loot table and rarity odds (60/28/10/2; event drop 30/45/20/5).
    event/OutbreakOps.kt     Weekly surprise event day (seeded by week + install), 1.5× FP, badge at 3 blocks.
    poster/PosterNotifier.kt Creator posters as notifications (every 3 h check, 1/day, own channel).
    CrateAndEventCards.kt    Animated crate card, reward reveal, Outbreak Ops banner + supply drop.
    FocusStatsCards.kt       Focus stats card + chart, calendar with minutes and day details.
    reels/AppTime.kt         Daily app-time limit: minutes per app from UsageEvents (usage access), refresh + breach.
    reels/ReelsCounter.kt    Daily rollover (charts, calendar month, streak) + recordFocusDay.
    service/ContainmentService.kt Focus shield, app-time pill, pause card (overlays). Runs in "watch mode" outside blocks.
    care/AxolotlCareService.kt    Pet-care notification + decay tick every 45 s; calls SaveRoomReminders.
    care/SaveRoomReminders.kt     Once-a-day reminders (box, streak, garden), 10:00–21:30.
    care/RoamingAxolotlLayer.kt   Roaming axolotl composable + care card.
    overlay/LeonOverlayService.kt Floating Leon helper (start/pause, pet, feed, open app).
    music/MusicDeck.kt       Play/pause/skip via media-key events (AudioManager), like headphone buttons. No permission.
    alarm/TaskAlarmScheduler.kt, TimePickers.kt  Alarms, calendar inserts, breach notifications.
    poster/RemotePosterRepository.kt  Poster feed (FEED_BASE), cache, offline spotlights.
    update/UpdateChecker.kt  Reads version.json; home shows "update is ready" (apk_url).
    update/UpdateInstaller.kt  In-app update: download with progress (cache/updates, FileProvider), check package +
                             version + signing key, then Android's installer. UpdateInstallPanel.kt is the card UI.
    nav/DeepLinks.kt         Notification → section deep links.
  app/src/main/res/drawable/ WebP sprites (≤512 px short side). Names must be [a-z0-9_].
  docs/                      This file, USER_GUIDE, POSTERS, RELEASING, EASTER_EGGS_SPOILERS.
  tools/                     make_poster.py, release.sh, try_on_phone.sh, update_phone.sh, shrink_drawables.py,
                             phone-install/ (phone guide), usb-kit/ (backup route), feed-template/.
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
  - it moves yesterday's minutes into the charts (`AppTime.refresh` first recounts the old day from Android's records);
  - it clears the calendar on a new month;
  - it zeroes the streak if a day was missed.

## Key rules (keep them consistent)
- **Focus reward:** `minutes×2 + habitat/prop bonuses`, doubled by Double XP.
- **Ending a block early:** before 25% done gives FP only for the minutes done, with no killstreak.
- **Streak:** +1 per calendar day with at least one completed block (`recordFocusDay`).
- **Breach:** caused by opening a blocked app during a block, or by crossing the daily app-time limit (only on the crossing, so a cure sticks). Cure it with a herb, spray, beacon, or the 99%/100% chocolate. Pet, feed and grow are locked while a breach is active, in the app and in the Leon overlay.
- **App time:** `AppTime.refresh(context, state)` is the only path. It recounts today from `UsageEvents` (resume/pause pairs, screen-off closes), so the number is right even if the service was killed. Called by the service every 5 s while a restricted app is open, and by the app on resume. The old reel fields hold minutes now (`dailyReelsWatched`, `dailyReelsCap`, `instaReelsToday`, `ytShortsToday`, the series); `limitUnit: "min"` in the JSON marks it, and older saves are reset once.
- **No blocked permissions, ever:** never declare an accessibility service, a notification listener, READ_SMS or RECEIVE_SMS. Play Protect then blocks browser installs and updates break for everyone.
- **Timer:** the end time is saved (`targetEndTimeMs`). After the app is killed, the block resumes or completes.

## Build, test, ship
- **Build and install to a USB phone:**
  ```bash
  cd android_plushie && tools/try_on_phone.sh          # or: tools/try_on_phone.sh file (Play Protect test)
  ```
  - Release-signed, same version, nothing committed: it installs over the real app and keeps progress.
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
- **OPPO/ColorOS kills background services.** The pause card needs the service; the minutes don't (they come from Android's records). Users should allow background running.
- **Play Protect blocks sideloaded installs** (browser, chat, file manager) of apps declaring accessibility, a notification listener, READ_SMS or RECEIVE_SMS (fraud rule, India and other regions). Up to 1.1 the app had two of them and had to go over USB. 1.2 dropped both: reel counting became a time limit (usage access), and music uses media-key events (no song title, but no permission).
- **Android 8.1 has no SCREEN_NON_INTERACTIVE event;** AppTime relies on the activity pause that screen-off causes there, and on `PowerManager.isInteractive` for the open interval.
- **Drawables are found by name at runtime** (`getIdentifier`). Don't enable `shrinkResources`, or sprites will vanish.
- **Windows `*:Zone.Identifier` files** break the build. Delete them: `find . -name '*:Zone.Identifier' -delete`.
- **Sprite strips:** `sprite_doctor.py` cuts sheets into frames. Frame names follow `<pet>_evo_NN`, `_move_NN`, `_swim_NN`, `_breach_NN`, and `sheet_<pet>_cheer_NN`. Missing evo frames fall back to the nearest older one.

## Privacy promises (don't break these)
- The app-time limit only reads which app was on screen and for how long (usage access). No screen content.
- Music control sends button presses only; the app reads nothing from other apps.
- No analytics. The only network use is reading the public feed.
- Her app data (usage, focus stats, chats) is never sent anywhere. That includes Mikasa, unless she chooses to share it.

## Backlog / ideas
- Release signing and the in-app update path: set up once, see RELEASING.md.
- A dismiss button on posters.
- A picker for which apps count toward the time limit (today: Instagram, YouTube and `blockedPackages`).
- The plushie's own AI (Mikasa idea 4, planned for January).
- Remove the unused full-strip sprite sheets (`sheet_*_cheer.webp`, `tree_*_anim.webp`, `tree_*_growth.webp`) after confirming nothing loads them.
