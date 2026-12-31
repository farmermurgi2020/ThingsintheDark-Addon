"""Workshop thumbnail of the add-on: the main mod's own thumbnail plus two strips that say it is an add-on and needs ZombieBuddy, with that mod's icon (owner, 2026-12-31).
Run: py tools/workshop/thumbnail.py   Uses ../FMG-Things-in-the-Dark/content/Image/out/thumbnail_1024.png (not in git; that mod's tools/thumbnail.py)
and Content/zombiebuddy_icon.png (icon_256.png of Workshop item 3619862853).
Writes Content/thumbnail_draft.png; with --apply (once approved) workshop/preview.png and ThingsintheDarkAddon/poster.png (512)."""
import os
import sys
import numpy as np
from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..")
MAIN = os.path.join(ROOT, "..", "FMG-Things-in-the-Dark", "content", "Image", "out", "thumbnail_1024.png")
FONT = os.path.join(ROOT, "..", "FMG-ServerManagmentTool", "java", "res", "fonts", "Anton-Regular.ttf")


def tag(text, size, px, fill, light):
    """A strip with pixel letters."""
    f = ImageFont.truetype(FONT, size)
    l, t, r, b = f.getbbox(text)
    wide = sum(round(f.getlength(c)) + 1 for c in text)
    im = Image.new("RGBA", (wide + 14, b - t + 10), (12, 9, 12, 255))
    d = ImageDraw.Draw(im)
    d.rectangle([1, 1, im.width - 2, im.height - 2], fill=fill)
    d.rectangle([1, 1, im.width - 2, 1], fill=light)
    m = Image.new("L", im.size)
    x = 7
    for c in text:
        ImageDraw.Draw(m).text((x, 5 - t), c, font=f, fill=255)
        x += round(f.getlength(c)) + 1
    on = np.asarray(m) > 120
    a = np.asarray(im).copy()
    a[np.roll(on, (1, 1), (0, 1))] = (20, 6, 8, 255)
    a[on] = (246, 238, 220, 255)
    return Image.fromarray(a).resize((im.width * px, im.height * px), Image.NEAREST)


bg = Image.open(MAIN).convert("RGBA")
strip = tag("VOICE ADD-ON", 26, 3, (142, 24, 28), (206, 60, 54))
bg.alpha_composite(strip, (round(512 - strip.width / 2), 788))
strip = tag("NEEDS ZOMBIEBUDDY", 20, 2, (44, 52, 66), (104, 120, 146))
icon = Image.open(os.path.join(ROOT, "Content", "zombiebuddy_icon.png")).convert("RGBA").resize((76, 76), Image.LANCZOS)
x = round(512 - (icon.width + strip.width - 12) / 2)
bg.alpha_composite(strip, (x + icon.width - 12, 894))
bg.alpha_composite(icon, (x, 894 + strip.height // 2 - icon.height // 2))
out = bg.convert("RGB")
out.save(os.path.join(ROOT, "Content", "thumbnail_draft.png"))
if "--apply" in sys.argv:
    out = out.resize((512, 512), Image.LANCZOS)
    out.save(os.path.join(ROOT, "workshop", "preview.png"), optimize=True)
    out.save(os.path.join(ROOT, "ThingsintheDarkAddon", "poster.png"), optimize=True)
