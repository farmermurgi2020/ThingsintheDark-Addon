"""Workshop thumbnail of the add-on: the series' background, a walkie-talkie, and the Mimic saying the same thing back.
Run: py tools/workshop/thumbnail.py   Uses the main mod's art next door (../FMG-Things-in-the-Dark/content, not in git).
Writes workshop/preview.png (512) and ThingsintheDarkAddon/poster.png (512)."""
import os
import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.join(HERE, "..", "..")
MAIN = os.path.join(ROOT, "..", "FMG-Things-in-the-Dark", "content", "Image")
FONT = os.path.join(ROOT, "..", "FMG-ServerManagmentTool", "java", "res", "fonts", "Anton-Regular.ttf")
PX = 4                                   # one art pixel of the background
WAVE = [2, 5, 3, 9, 6, 12, 7, 14, 9, 11, 5, 8, 3, 6, 2]


def big(im):
    return im.resize((im.width * PX, im.height * PX), Image.NEAREST)


def mimic(height):
    """The game's model, first figure of the daylight row of mimic_shade.png, cut out of its flat background."""
    im = np.asarray(Image.open(os.path.join(MAIN, "mimic_shade.png")).convert("RGB")).astype(float)
    im = im[130:475, 190:340]
    bg = im[2, 2]
    a = np.clip((np.abs(im - bg).sum(2) - 60) / 170, 0, 1)
    red = np.clip((im[..., 0] - im[..., 1] - 12) / 20, 0, 1)
    white = np.clip((im.min(2) - 170) / 40, 0, 1)
    # only the body and the flames close to it: the pool on the ground would be cut off square
    body = Image.fromarray((((red > .5) | (white > .5)) * 255).astype("uint8")).filter(ImageFilter.MaxFilter(3))
    wide = np.asarray(body.filter(ImageFilter.MaxFilter(25))) > 0
    close = np.asarray(body.filter(ImageFilter.MaxFilter(5))) > 0
    yy = np.arange(im.shape[0])[:, None]
    a = a * np.where(yy < 150, wide, close)
    rgb = im * np.array([2.3, 1.7, 1.7]) * red[..., None] + np.array([9, 9, 14]) * (1 - red[..., None])
    rgb = rgb * (1 - white[..., None]) + 255 * white[..., None]
    rgba = np.dstack([np.clip(rgb, 0, 255), a * 255]).astype("uint8")
    h = height // PX
    small = Image.fromarray(rgba).resize((round(rgba.shape[1] * h / rgba.shape[0]), h), Image.LANCZOS)
    s = np.asarray(small).copy()
    # eyes and teeth shine: too small to survive the shrinking on their own
    shine = np.asarray(Image.fromarray((white * 255).astype("uint8")).resize((s.shape[1], s.shape[0]), Image.BOX)) > 26
    s[shine] = (255, 250, 232, 255)
    s[..., 3] = np.where(s[..., 3] > 110, 255, 0)
    return s


def rim(s, colour):
    s = np.pad(s, ((2, 2), (2, 2), (0, 0)))
    on = s[..., 3] > 0
    near = np.zeros_like(on)
    for d in ((0, 1), (0, -1), (1, 0), (-1, 0)):
        near |= np.roll(on, d, (0, 1))
    s[near & ~on] = colour + (255,)
    return Image.fromarray(s)


def radio():
    im = Image.new("RGBA", (34, 78))
    d = ImageDraw.Draw(im)
    d.rectangle([6, 0, 9, 26], fill=(24, 27, 33)); d.rectangle([7, 0, 7, 26], fill=(70, 78, 92))      # aerial
    d.rectangle([5, 0, 10, 2], fill=(24, 27, 33))
    d.rectangle([23, 19, 28, 25], fill=(38, 42, 50)); d.rectangle([24, 19, 24, 25], fill=(92, 100, 114))   # knob
    d.rectangle([2, 25, 31, 77], fill=(56, 66, 56)); d.rectangle([2, 25, 4, 77], fill=(88, 102, 84))
    d.rectangle([29, 25, 31, 77], fill=(34, 41, 35)); d.rectangle([2, 25, 31, 26], fill=(104, 118, 98))
    d.rectangle([7, 31, 26, 40], fill=(16, 20, 16)); d.rectangle([8, 32, 25, 39], fill=(122, 168, 92))    # screen
    for x, y in ((10, 34), (12, 34), (14, 34), (10, 36), (13, 36), (16, 36), (18, 34), (21, 36), (22, 34)):
        d.point((x, y), fill=(28, 48, 22))
    for y in range(47, 68, 3):
        d.rectangle([8, y, 25, y], fill=(20, 24, 20))                                             # speaker
    d.rectangle([13, 71, 20, 74], fill=(190, 38, 34)); d.rectangle([13, 71, 20, 71], fill=(238, 96, 80))
    d.rectangle([0, 44, 1, 58], fill=(196, 120, 34))                                              # talk key
    return rim(np.asarray(im), (9, 10, 14))


def bubble(colour, left):
    """A speech bubble with a sound wave; both have the same wave on purpose."""
    w, h = len(WAVE) * 3 + 9, 24
    im = Image.new("RGBA", (w + 4, h + 9))
    d = ImageDraw.Draw(im)
    d.rectangle([2, 1, w, h + 1], fill=(12, 14, 20)); d.rectangle([1, 2, w + 1, h], fill=(12, 14, 20))
    d.rectangle([3, 2, w - 1, h], fill=(236, 230, 214)); d.rectangle([2, 3, w, h - 1], fill=(236, 230, 214))
    x0 = 10 if left else w - 18
    for i in range(7):
        a, b = (x0, x0 + 7 - i) if left else (x0 + 1 + i, x0 + 8)
        d.line([a - 1, h + i, b + 1, h + i], fill=(12, 14, 20)); d.line([a, h + i, b, h + i], fill=(236, 230, 214))
    for i, v in enumerate(WAVE):
        x = 6 + i * 3
        d.rectangle([x, 13 - v // 2, x + 1, 13 + (v + 1) // 2], fill=colour)
    return im


def tag(text):
    """The red strip under the title."""
    f = ImageFont.truetype(FONT, 18)
    l, t, r, b = f.getbbox(text)
    wide = sum(round(f.getlength(c)) + 1 for c in text)
    im = Image.new("RGBA", (wide + 14, b - t + 10), (12, 9, 12, 255))
    d = ImageDraw.Draw(im)
    d.rectangle([1, 1, im.width - 2, im.height - 2], fill=(142, 24, 28)); d.rectangle([1, 1, im.width - 2, 1], fill=(206, 60, 54))
    m = Image.new("L", im.size)
    x = 7
    for c in text:
        ImageDraw.Draw(m).text((x, 5 - t), c, font=f, fill=255)
        x += round(f.getlength(c)) + 1
    on = np.asarray(m) > 120
    a = np.asarray(im).copy()
    a[np.roll(on, (1, 1), (0, 1))] = (40, 6, 8, 255)
    a[on] = (246, 238, 220, 255)
    return Image.fromarray(a)


def main():
    bg = Image.open(os.path.join(MAIN, "FMG_ThingsInTheDark_Logo_Background.jpeg")).convert("RGBA").resize((1024, 1024))
    def put(im, cx, foot):
        im = big(im)
        bg.alpha_composite(im, (round(cx - im.width / 2), round(foot - im.height)))
    sh = Image.new("RGBA", (256, 256)); d = ImageDraw.Draw(sh)
    d.ellipse([20, 222, 62, 230], fill=(0, 0, 0, 170)); d.ellipse([204, 217, 242, 225], fill=(0, 0, 0, 190))
    bg.alpha_composite(big(sh))
    put(radio(), 152, 912)
    put(rim(mimic(384), (128, 152, 186)), 890, 908)
    put(bubble((58, 92, 140), True), 170, 560)
    put(bubble((190, 30, 32), False), 846, 480)
    put(tag("VOICE ADD-ON"), 500, 880)
    out = bg.convert("RGB").resize((512, 512), Image.LANCZOS)
    out.save(os.path.join(ROOT, "workshop", "preview.png"), optimize=True)
    out.save(os.path.join(ROOT, "ThingsintheDarkAddon", "poster.png"), optimize=True)


main()
