#!/usr/bin/env python3
"""Make, list and remove Save Room posters in the public feed repo (~/save-room-feed by default).

  python3 tools/make_poster.py add "Title" "Message" [--cta SECTION "Button text"] [--days N] [--badge TEXT] [--anytime]
  python3 tools/make_poster.py list
  python3 tools/make_poster.py remove POSTER_ID
  python3 tools/make_poster.py sections          # valid --cta sections

Then publish:  cd ~/save-room-feed && git add posters.json && git commit -m "poster" && git push
Phones get it as a notification 5-10 minutes after the push (GitHub refresh ~5 min + the app's 5-minute check),
and see it on the home screen when the app opens. Between 23:00 and 07:00 the notification waits until 07:00,
unless you add --anytime (for a midnight wish).
Set FEED_DIR to use another folder. This script never pushes by itself.
"""
import json, os, re, sys, time
from pathlib import Path

FEED_DIR = Path(os.environ.get("FEED_DIR", Path.home() / "save-room-feed"))
FEED = FEED_DIR / "posters.json"
ADMIN = "narendaransg"
SECTIONS = ["HOME", "TASKS", "CALENDAR", "CHALLENGES", "SANCTUARY", "MARKETPLACE", "RE_VAULT",
            "MOTIVATION", "LEVELS", "REELS_FRIENDS", "HISTORY", "SETTINGS"]
LIMITS = {"title": 120, "message": 600, "cta": 28, "badge": 64}   # the app cuts anything longer

def load():
    if not FEED.exists():
        sys.exit(f"No feed at {FEED}. Clone your save-room-feed repo there first (see docs/POSTERS.md).")
    data = json.loads(FEED.read_text(encoding="utf-8"))
    data.setdefault("posters", [])
    return data

def save(data):
    tmp = FEED.with_suffix(".tmp")
    tmp.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    tmp.replace(FEED)

def check_len(name, value):
    if len(value) > LIMITS[name]:
        sys.exit(f"{name} is {len(value)} characters; the app shows at most {LIMITS[name]}.")

def add(args):
    if len(args) < 2:
        sys.exit(__doc__)
    title, message, rest = args[0].strip(), args[1].strip(), args[2:]
    check_len("title", title); check_len("message", message)
    p = {"poster_id": "", "title": title, "message": message, "admin_id": ADMIN}
    i = 0
    while i < len(rest):
        if rest[i] == "--cta" and i + 2 < len(rest):
            sec, label = rest[i + 1].upper(), rest[i + 2].strip()
            if sec not in SECTIONS:
                sys.exit(f"Unknown section {sec}. Valid: {', '.join(SECTIONS)}")
            check_len("cta", label)
            p["target_section"], p["cta_label"] = sec, label; i += 3
        elif rest[i] == "--days" and i + 1 < len(rest):
            p["expires_at"] = int((time.time() + float(rest[i + 1]) * 86400) * 1000); i += 2
        elif rest[i] == "--anytime":
            p["notify_anytime"] = True; i += 1
        elif rest[i] == "--badge" and i + 1 < len(rest):
            check_len("badge", rest[i + 1]); p["badge_tag"] = rest[i + 1]; i += 2
        else:
            sys.exit(f"Don't understand: {rest[i]}\n\n{__doc__}")
    slug = re.sub(r"[^a-z0-9]+", "-", title.lower()).strip("-")[:30] or "poster"
    p["poster_id"] = f"{time.strftime('%Y%m%d')}-{slug}"
    data = load()
    data["posters"] = [x for x in data["posters"] if x.get("poster_id") != p["poster_id"]]
    data["posters"].insert(0, p)          # newest first: the app shows the first one not dismissed/expired
    save(data)
    print(f"Added {p['poster_id']}. Publish with:\n  cd {FEED_DIR} && git add posters.json && git commit -m 'poster: {slug}' && git push")

def list_():
    now = time.time() * 1000
    for p in load()["posters"]:
        exp = p.get("expires_at")
        state = "expired" if exp and exp < now else "live"
        cta = f"  [{p.get('target_section')} → {p.get('cta_label')}]" if p.get("target_section") else ""
        print(f"{state:8} {p['poster_id']}: {p['title']}{cta}")

def remove(pid):
    data = load()
    before = len(data["posters"])
    data["posters"] = [x for x in data["posters"] if x.get("poster_id") != pid]
    if len(data["posters"]) == before:
        sys.exit(f"No poster {pid}")
    save(data); print(f"Removed {pid}. Commit and push to publish.")

if __name__ == "__main__":
    a = sys.argv[1:]
    if not a: sys.exit(__doc__)
    {"add": lambda: add(a[1:]), "list": list_, "remove": lambda: remove(a[1]) if len(a) > 1 else sys.exit(__doc__),
     "sections": lambda: print("\n".join(SECTIONS))}.get(a[0], lambda: sys.exit(__doc__))()
