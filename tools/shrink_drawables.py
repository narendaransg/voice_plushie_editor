#!/usr/bin/env python3
"""Shrink Save Room Plushie drawables: resize oversized PNGs and convert them to WebP.

Usage:
  python3 shrink_drawables.py <res/drawable dir>            # dry run: shows what would change, writes nothing
  python3 shrink_drawables.py <res/drawable dir> --apply    # writes name.webp and deletes name.png

Rules: backgrounds (bg_*) keep the long side <= 1280 px; everything else keeps the short side
<= 512 px (so sprite-strip frames stay 512 px tall). 9-patch files are skipped. A file is only
converted if WebP saves at least 10%. Originals stay in git: `git checkout -- res/drawable` undoes it.
"""
import io, sys
from pathlib import Path
from PIL import Image

def target_size(name, w, h):
    if name.startswith("bg_"):
        s = min(1.0, 1280 / max(w, h))
    else:
        s = min(1.0, 512 / min(w, h))
    s = min(s, 4096 / max(w, h))          # never above 4096 on any side
    return max(1, round(w * s)), max(1, round(h * s))

def main():
    if len(sys.argv) < 2:
        sys.exit(__doc__)
    d = Path(sys.argv[1]); apply = "--apply" in sys.argv
    if not d.is_dir():
        sys.exit(f"not a folder: {d}")
    before = after = 0; changed = 0
    for p in sorted(d.glob("*.png")):
        if p.name.endswith(".9.png"):
            continue
        webp = p.with_suffix(".webp")
        if webp.exists():
            print(f"SKIP {p.name}: {webp.name} already exists"); continue
        size0 = p.stat().st_size
        im = Image.open(p); im.load()
        im = im.convert("RGBA") if im.mode not in ("RGB", "RGBA") else im
        w, h = im.size; nw, nh = target_size(p.stem, w, h)
        if (nw, nh) != (w, h):
            im = im.resize((nw, nh), Image.LANCZOS)
        buf = io.BytesIO()
        im.save(buf, "WEBP", quality=90, alpha_quality=100, method=6)
        size1 = buf.tell()
        before += size0
        if size1 > size0 * 0.9:
            after += size0; continue
        after += size1; changed += 1
        print(f"{p.name:45s} {w}x{h} -> {nw}x{nh}  {size0/1e6:5.2f} MB -> {size1/1e6:5.2f} MB")
        if apply:
            webp.write_bytes(buf.getvalue()); p.unlink()
    mode = "APPLIED" if apply else "DRY RUN (nothing written)"
    print(f"\n{mode}: {changed} files, {before/1e6:.1f} MB -> {after/1e6:.1f} MB")

if __name__ == "__main__":
    main()
