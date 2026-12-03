import sys
from pathlib import Path
from PIL import Image

def main():
    if len(sys.argv) < 4:
        print("Usage: python3 split_strip.py <path_to_strip.png> <out_prefix> <num_frames>")
        sys.exit(1)

    src_path = Path(sys.argv[1])
    prefix = sys.argv[2]
    n = int(sys.argv[3])

    im = Image.open(src_path).convert("RGBA")
    w, h = im.size
    out_dir = Path("manual_splits") / prefix
    out_dir.mkdir(parents=True, exist_ok=True)

    step = w / n
    for i in range(n):
        x0 = int(round(i * step))
        x1 = int(round((i + 1) * step))
        frame = im.crop((x0, 0, x1, h))
        out_file = out_dir / f"{prefix}_{i+1:02d}.png"
        frame.save(out_file, "PNG")
        print(f"Saved {out_file} ({frame.size[0]}x{frame.size[1]})")

if __name__ == "__main__":
    main()
