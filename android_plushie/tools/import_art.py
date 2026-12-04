#!/usr/bin/env python3
"""Import generated art into the app: check it, rename it, and convert it to WebP drawables.

Usage (from android_plushie):
  python3 tools/import_art.py <folder of images> <mapping file>            # dry run: checks only, writes nothing
  python3 tools/import_art.py <folder of images> <mapping file> --apply    # writes app/src/main/res/drawable/<name>.webp

Add "cutout" after a mapping line to remove a flat background colour (for generators that can't do
transparency), e.g.  Weathered Olive Supply Chest.png -> crate_idle_01 cutout
Add "checker" instead when the generator painted a fake grey checkerboard as the "transparent" background.

Mapping file: one line per image, "<file name in the folder> -> <drawable name>". Blank lines and
lines starting with # are ignored. Example:
  Weathered Olive Supply Chest.png -> crate_idle_01
  Golden Radiant Burst Overlay.png -> reward_glow_legendary

Sizes: *_tile textures 512 px. Checks: the drawable name is legal for Android (a-z, 0-9, _; starts with a letter), the source exists
and opens, sprites have a transparent background (bg_* and *_tile may be opaque), and no two lines
write the same name. Sizes: bg_* keep the long side <= 1280 px, everything else the short side <= 512 px.
ic_stat_* (notification icons) become pure white on transparent, 96 px.
Network: none. With --apply, a drawable that already has the same name is replaced (Android can't keep
name.png and name.webp side by side); the dry run lists these as "(replaces existing)". Nothing else is deleted.
Undo: git checkout -- app/src/main/res/drawable, and delete any new .webp files.
"""
import re, sys
from pathlib import Path
from PIL import Image

DRAWABLE = Path("app/src/main/res/drawable")
NAME_OK = re.compile(r"^[a-z][a-z0-9_]*$")


def target_size(name, w, h):
    if name.startswith("ic_stat_"):
        s = 96 / max(w, h)
    elif name.endswith("_tile"):                 # repeating textures: 512 is plenty
        s = min(1.0, 512 / max(w, h))
    elif name.startswith("bg_"):
        s = min(1.0, 1280 / max(w, h))
    else:
        s = min(1.0, 512 / min(w, h))
    return max(1, round(w * s)), max(1, round(h * s))


def transparent_share(im):
    """Fraction of pixels that are mostly transparent."""
    if im.mode != "RGBA":
        return 0.0
    hist = im.getchannel("A").resize((64, 64)).histogram()
    return sum(hist[:32]) / (64 * 64)


def cutout(im, tol=40):
    """Remove a flat background: flood-fill from the four corners with colour tolerance [tol]."""
    from PIL import ImageDraw
    work = im.convert("RGB")
    w, h = work.size
    marker = (255, 0, 254)
    for xy in ((0, 0), (w - 1, 0), (0, h - 1), (w - 1, h - 1)):
        if work.getpixel(xy) != marker:
            ImageDraw.floodfill(work, xy, marker, thresh=tol)
    r, g, b = work.split()
    is_bg = Image.merge("RGB", (r.point(lambda v: 255 if v == 255 else 0),
                                g.point(lambda v: 255 if v == 0 else 0),
                                b.point(lambda v: 255 if v == 254 else 0))).convert("L").point(lambda v: 0 if v == 255 else 255)
    out = im.convert("RGBA")
    alpha = Image.composite(out.getchannel("A"), Image.new("L", (w, h), 0), is_bg)
    out.putalpha(alpha)
    return out


def cutout_checker(im):
    """Remove a fake transparency checkerboard painted into the image: grey, colourless, light pixels
    connected to the edge go transparent. Coloured pixels (the object, glows) are kept."""
    from collections import deque
    rgb = im.convert("RGB")
    w, h = rgb.size
    px = rgb.load()
    def greyish(x, y):
        r, g, b = px[x, y]
        return max(r, g, b) - min(r, g, b) < 20 and max(r, g, b) > 105
    seen = bytearray(w * h)
    q = deque((x, y) for x in range(w) for y in (0, h - 1)) 
    q.extend((x, y) for y in range(h) for x in (0, w - 1))
    mask = Image.new("L", (w, h), 255)
    m = mask.load()
    while q:
        x, y = q.popleft()
        i = y * w + x
        if seen[i] or not greyish(x, y):
            continue
        seen[i] = 1
        m[x, y] = 0
        if x > 0: q.append((x - 1, y))
        if x < w - 1: q.append((x + 1, y))
        if y > 0: q.append((x, y - 1))
        if y < h - 1: q.append((x, y + 1))
    from PIL import ImageFilter
    mask = mask.filter(ImageFilter.MinFilter(3)).filter(ImageFilter.GaussianBlur(1))   # trim the grey fringe
    out = im.convert("RGBA")
    out.putalpha(Image.composite(out.getchannel("A"), Image.new("L", (w, h), 0), mask))
    return out


def white_silhouette(im):
    """Notification icon: keep the shape, make it pure white. Dark-on-light sources are inverted first."""
    im = im.convert("RGBA")
    if transparent_share(im) < 0.05:          # opaque background: take the darker shape as the icon
        g = im.convert("L")
        corner = g.getpixel((0, 0))
        mask = g.point(lambda v: 255 if abs(v - corner) > 60 else 0)
    else:
        mask = im.getchannel("A")
    out = Image.new("RGBA", im.size, (255, 255, 255, 0))
    out.putalpha(mask)
    return out


def main():
    if len(sys.argv) < 3:
        sys.exit(__doc__)
    src, mapping, apply = Path(sys.argv[1]), Path(sys.argv[2]), "--apply" in sys.argv
    if not DRAWABLE.is_dir():
        sys.exit("Run this from android_plushie (app/src/main/res/drawable not found).")
    rows, seen, problems = [], set(), 0
    for n, line in enumerate(mapping.read_text(encoding="utf-8").splitlines(), 1):
        line = line.strip()
        if not line or line.startswith("#"):
            continue
        if "->" not in line:
            print(f"line {n}: missing '->'"); problems += 1; continue
        file, name = (x.strip() for x in line.split("->", 1))
        cut = "cutout" if name.endswith(" cutout") else "checker" if name.endswith(" checker") else ""
        name = name.removesuffix(" cutout").removesuffix(" checker").strip()
        if not NAME_OK.match(name):
            print(f"line {n}: '{name}' isn't a legal drawable name (a-z, 0-9, _)"); problems += 1; continue
        if name in seen:
            print(f"line {n}: '{name}' is used twice"); problems += 1; continue
        seen.add(name)
        rows.append((n, src / file, name, cut))

    for n, path, name, cut in rows:
        if not path.is_file():
            print(f"line {n}: not found: {path.name}"); problems += 1; continue
        try:
            im = Image.open(path); im.load()
        except Exception as e:  # noqa: BLE001
            print(f"line {n}: can't open {path.name}: {e}"); problems += 1; continue
        if cut == "cutout":
            im = cutout(im)
        elif cut == "checker":
            im = cutout_checker(im)
        w, h = im.size
        tw, th = target_size(name, w, h)
        clear = transparent_share(im.convert("RGBA") if im.mode in ("P", "LA", "RGB") else im)
        note = ""
        if not (name.startswith("bg_") or name.endswith("_tile") or name.startswith("ic_stat_")) and clear < 0.05:
            note = "  ! no transparent background (add 'cutout' or 'checker' to this line)"; problems += 1
        exists = " (replaces existing)" if any(DRAWABLE.glob(name + ".*")) else ""
        print(f"{path.name:45.45} -> {name}.webp  {w}x{h} -> {tw}x{th}  clear {clear:.0%}{exists}{note}")
        if apply and not note:
            out = white_silhouette(im) if name.startswith("ic_stat_") else im.convert("RGBA")
            out = out.resize((tw, th), Image.LANCZOS)
            for old in DRAWABLE.glob(name + ".*"):
                old.unlink()                     # the old version of this same drawable
            out.save(DRAWABLE / f"{name}.webp", "WEBP", quality=90, method=4)

    print(f"\n{len(rows)} images, {problems} problem(s).", "Written." if apply else "Dry run: nothing written.")
    if problems and apply:
        print("Lines with problems were skipped. Fix them and run again.")


if __name__ == "__main__":
    main()
