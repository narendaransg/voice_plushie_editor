# Posters: how to make and publish them

Posters are the cards at the top of the Save Room home screen. They come from a small **public** GitHub repo, `save-room-feed`, which the app reads when it opens.

## One-time setup (5 minutes)

1. On github.com, create a **public** repo named `save-room-feed` under `narendaransg`. Leave it empty.
2. On the laptop:
   ```bash
   cd ~ && git clone git@github.com:narendaransg/save-room-feed.git
   cp ~/voice_plushie_editor/android_plushie/tools/feed-template/* ~/save-room-feed/
   cd ~/save-room-feed && git add . && git commit -m "Feed: first posters + version" && git push
   ```
3. Check in a browser: <https://raw.githubusercontent.com/narendaransg/save-room-feed/main/posters.json> should show the JSON.

The app already points at this address. Nothing in the feed is private: never put personal details in a poster.

## Make a poster

```bash
cd ~/voice_plushie_editor/android_plushie
python3 tools/make_poster.py add "Exam week mode" "Short blocks win. Three 25-minute blocks today?" --cta HOME "Start a block" --days 7
python3 tools/make_poster.py list
cd ~/save-room-feed && git add posters.json && git commit -m "poster: exam week" && git push
```

- `--cta SECTION "Button"` adds a button that opens a screen. Run `python3 tools/make_poster.py sections` to see the choices.
- `--days N` makes the poster expire after N days.
- `--badge "TEXT"` sets the small label above the title. The default is "ADMIN VERIFIED".
- **Limits:** title 120 characters, message 600, button 28. The tool refuses anything longer.
- The app shows the **newest live poster**. When there's no internet, or no live poster, it shows one of its 10 built-in spotlights.
- After a push, GitHub can take about 5 minutes to serve the new file.
- **Her phone shows it as a notification** 5–10 minutes after you push, even if the app is closed (each poster once). Tapping it opens the app (or the poster's `--cta` section). If she opens the app first, she sees it on home instead.
- **Quiet hours:** a poster pushed between 23:00 and 07:00 notifies at 07:00. Add `--anytime` to notify straight away:
  ```bash
  python3 tools/make_poster.py add "Happy birthday!!" "u got this, today and every day." --anytime --days 2
  ```
- It never interrupts a focus block: it arrives when the block ends.

To take a poster down: `python3 tools/make_poster.py remove <poster_id>`, then commit and push.

## Poster ideas
- Exam countdowns, with a CTA to TASKS.
- "New pet unlocked at level 2!", with a CTA to SANCTUARY.
- Weekly encouragement on Monday mornings.
- Seasonal events (Diwali, New Year) with a CTA to MARKETPLACE.
- Riddles for new easter eggs. Use `--badge "INTERCEPTED TRANSMISSION"`.

## Optional: signed posters
The app can require each poster to carry a SHA-256 signature, using a key set on the device. It's off by default, because GitHub over HTTPS already protects the feed. See `computePosterDigest` in `RemotePosterRepository.kt` if you ever want it.
