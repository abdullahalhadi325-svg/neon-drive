#!/usr/bin/env python3
"""
make-icons.py — generate Neon Drive icon + splash PNGs from the FBVS logo.

Source: ~/workspace/fbvs-brand/references/01-logo-lime.png (geometric lime FB logo)
Brand: bright lime on near-black (#060806).

Outputs into assets/:
  icon-1024.png              master icon (logo centred on near-black)
  icon-foreground-432.png    adaptive-icon foreground (transparent bg,
                             logo inside the safe zone)
  icon-background-432.png    adaptive-icon background (solid near-black)
  splash-2732x2732.png       Capacitor splash master (logo centred, small)
  mipmap-*/ic_launcher*.png  legacy launcher densities (48..192)

Run: python3 scripts/make-icons.py
Then scripts/apply-android-overrides.mjs copies these into the Android
project during the GitHub Actions build (or run it locally after cap add).
"""
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
LOGO = Path.home() / "workspace/fbvs-brand/references/01-logo-lime.png"
ASSETS = ROOT / "assets"
BG = (6, 8, 6, 255)  # near-black #060806

logo = Image.open(LOGO).convert("RGB")

# Source logo is lime on WHITE. Key out the white by blue channel
# (lime has very low blue, white/edge-blend pixels have high blue) so
# anti-aliased edges don't leave a white fringe on near-black.
def logo_rgba():
    im = logo.convert("RGBA")
    px = im.load()
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, _ = px[x, y]
            if b <= 80:
                alpha = 255
            elif b >= 235:
                alpha = 0
            else:
                alpha = round(255 * (235 - b) / 155)
            px[x, y] = (r, g, b, alpha)
    # Trim transparent border
    bbox = im.getbbox()
    return im.crop(bbox) if bbox else im

mark = logo_rgba()

def centred(canvas_size, mark_fraction, background):
    """Canvas of canvas_size (w,h); logo scaled so its larger side is
    mark_fraction of the smaller canvas side, centred."""
    canvas = Image.new("RGBA", canvas_size, background)
    target = int(min(canvas_size) * mark_fraction)
    scale = target / max(mark.size)
    resized = mark.resize(
        (max(1, round(mark.width * scale)), max(1, round(mark.height * scale))),
        Image.LANCZOS,
    )
    canvas.alpha_composite(
        resized,
        ((canvas_size[0] - resized.width) // 2, (canvas_size[1] - resized.height) // 2),
    )
    return canvas

ASSETS.mkdir(parents=True, exist_ok=True)
outputs = []

def save(im, rel):
    p = ASSETS / rel
    p.parent.mkdir(parents=True, exist_ok=True)
    im.save(p)
    outputs.append((rel, im.size))

# Master + adaptive icon layers (432 = 108dp @ xxxhdpi; safe zone ~66%)
save(centred((1024, 1024), 0.72, BG), "icon-1024.png")
save(centred((432, 432), 0.58, (0, 0, 0, 0)), "icon-foreground-432.png")
save(Image.new("RGBA", (432, 432), BG), "icon-background-432.png")

# Splash master (Capacitor generates densities from a 2732x2732 source;
# we also ship it directly as drawable/splash via the overrides script)
save(centred((2732, 2732), 0.34, BG), "splash-2732x2732.png")

# Legacy launcher densities
for folder, size in [
    ("mipmap-mdpi", 48), ("mipmap-hdpi", 72), ("mipmap-xhdpi", 96),
    ("mipmap-xxhdpi", 144), ("mipmap-xxxhdpi", 192),
]:
    save(centred((size, size), 0.72, BG), f"{folder}/ic_launcher.png")
    save(centred((size, size), 0.72, BG), f"{folder}/ic_launcher_round.png")

for rel, size in outputs:
    print(f"assets/{rel}  {size[0]}x{size[1]}")
print(f"Done: {len(outputs)} PNGs from {LOGO}")
