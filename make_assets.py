#!/usr/bin/env python3
"""Generate the GitHub README artwork for TALON (banners, theme mockups, GIF, flags).

Requires Pillow + numpy (already available on this machine). Run from anywhere:

    python F:\\bm-build\\android-compose\\docs\\make_assets.py

Outputs into android-compose/docs/assets/. The app itself never uses these files.
"""

from __future__ import annotations

import math
import os

import numpy as np
from PIL import Image, ImageDraw, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
ASSETS = os.path.join(HERE, "assets")
ROOT = os.path.dirname(HERE)
LOGO_SRC = os.path.join(ROOT, "app", "src", "main", "res", "drawable", "logo_talon.png")
FONT_DIR = r"C:\Windows\Fonts"
os.makedirs(ASSETS, exist_ok=True)

# ── brand palette ────────────────────────────────────────────────────────────
RED = (255, 59, 77)
RED_DARK = (217, 31, 51)
BG = (7, 8, 12)
SURFACE = (14, 16, 22)
SURFACE_LOW = (11, 13, 18)
SURFACE_HIGH = (23, 26, 35)
SURFACE_HIGHEST = (31, 35, 48)
OUTLINE = (42, 46, 58)
TEXT = (244, 245, 247)
MUTED = (154, 160, 174)
LIGHT_BG = (247, 248, 250)
LIGHT_SURFACE = (255, 255, 255)
LIGHT_HIGH = (238, 240, 244)
LIGHT_OUTLINE = (213, 216, 224)
LIGHT_TEXT = (18, 20, 26)
LIGHT_MUTED = (90, 96, 112)
VIOLET = (179, 157, 255)
GREEN = (92, 219, 164)
BLUE = (124, 184, 255)


def font(name: str, size: int) -> ImageFont.FreeTypeFont:
    return ImageFont.truetype(os.path.join(FONT_DIR, name), size)


BOLD = "segoeuib.ttf"
SEMI = "segoeuisl.ttf"
REG = "segoeui.ttf"
MONO = "consolab.ttf"


def tracked(draw: ImageDraw.ImageDraw, xy, text: str, f, fill, tracking: float = 0.0):
    """Draw text with letter spacing, left baseline anchored at xy."""
    x, y = xy
    for ch in text:
        draw.text((x, y), ch, font=f, fill=fill, anchor="ls")
        x += f.getlength(ch) + tracking


def tracked_width(text: str, f, tracking: float) -> float:
    return sum(f.getlength(ch) for ch in text) + tracking * max(0, len(text) - 1)


def vgrad(w: int, h: int, top, bottom) -> Image.Image:
    t = np.linspace(0.0, 1.0, h, dtype=np.float32)[:, None]
    a = np.array(top, dtype=np.float32)[None, :]
    b = np.array(bottom, dtype=np.float32)[None, :]
    row = (a * (1 - t) + b * t).astype(np.uint8)
    arr = np.repeat(row[:, None, :], w, axis=1)
    return Image.fromarray(arr, "RGB").convert("RGBA")


def mix(c1, c2, t: float):
    """Opaque blend (Pillow does not alpha-composite RGBA draw fills)."""
    return tuple(int(round(a * (1 - t) + b * t)) for a, b in zip(c1, c2))


def dot_grid(img: Image.Image, step: int = 30, color=(255, 255, 255, 14)) -> None:
    overlay = Image.new("RGBA", img.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(overlay)
    w, h = img.size
    for y in range(20, h, step):
        for x in range(20, w, step):
            d.ellipse((x, y, x + 2, y + 2), fill=color)
    img.alpha_composite(overlay)


def chip(draw: ImageDraw.ImageDraw, x, y, text, f, *, fill, outline, fg, pad_x=16, h=38, dot=None, tracking=0.0):
    w = int(tracked_width(text, f, tracking) + pad_x * 2 + (14 if dot else 0))
    draw.rounded_rectangle((x, y, x + w, y + h), radius=h // 2, fill=fill, outline=outline, width=1)
    tx = x + pad_x
    if dot:
        draw.ellipse((tx, y + h / 2 - 3, tx + 6, y + h / 2 + 3), fill=dot)
        tx += 14
    tracked(draw, (tx, y + h / 2 + 5), text, f, fg, tracking)
    return w


# ── logo preparation ─────────────────────────────────────────────────────────
def build_logo_mark() -> Image.Image:
    """Original red shield has a transparent T cut-out; fill the T white for dark UIs."""
    from collections import deque

    src = Image.open(LOGO_SRC).convert("RGBA")
    alpha = np.array(src.getchannel("A"))
    transparent = alpha == 0
    h, w = transparent.shape
    exterior = np.zeros_like(transparent, dtype=bool)
    q = deque()
    for x in range(w):
        for y in (0, h - 1):
            if transparent[y, x] and not exterior[y, x]:
                exterior[y, x] = True
                q.append((y, x))
    for y in range(h):
        for x in (0, w - 1):
            if transparent[y, x] and not exterior[y, x]:
                exterior[y, x] = True
                q.append((y, x))
    while q:
        y, x = q.popleft()
        for dy, dx in ((-1, 0), (1, 0), (0, -1), (0, 1)):
            ny, nx = y + dy, x + dx
            if 0 <= ny < h and 0 <= nx < w and transparent[ny, nx] and not exterior[ny, nx]:
                exterior[ny, nx] = True
                q.append((ny, nx))

    arr = np.array(src)
    inside_cutout = transparent & ~exterior
    arr[inside_cutout, 0:3] = 255
    arr[inside_cutout, 3] = 255
    out = Image.fromarray(arr, "RGBA")
    out.save(os.path.join(ASSETS, "logo-mark.png"))
    out.resize((256, 256), Image.LANCZOS).save(os.path.join(ASSETS, "logo-256.png"))
    return out


# ── banners ──────────────────────────────────────────────────────────────────
def build_banner(dark: bool, logo: Image.Image) -> None:
    w, h = 1280, 420
    img = vgrad(w, h, BG, (11, 13, 18)) if dark else vgrad(w, h, (250, 251, 253), LIGHT_BG)
    dot_grid(img, color=(255, 255, 255, 12) if dark else (18, 20, 26, 10))
    d = ImageDraw.Draw(img)

    fg = TEXT if dark else LIGHT_TEXT
    muted = MUTED if dark else LIGHT_MUTED
    outline = OUTLINE if dark else LIGHT_OUTLINE
    surface = SURFACE if dark else LIGHT_SURFACE

    d.rectangle((0, 0, w, 6), fill=RED)
    d.rectangle((352, 74, 354, 338), fill=RED_DARK if not dark else RED)

    # logo card
    card = (72, 86, 72 + 248, 86 + 248)
    d.rounded_rectangle(card, radius=54, fill=(255, 255, 255), outline=outline, width=1)
    mark = logo.resize((196, 196), Image.LANCZOS)
    img.alpha_composite(mark, (98, 112))

    # eyebrow
    f_small = font(BOLD, 13)
    chip(d, 386, 76, "OFFLINE PRIVATE VAULT", f_small,
         fill=mix(BG if dark else LIGHT_BG, RED, 0.10),
         outline=mix(BG if dark else LIGHT_BG, RED, 0.45), fg=RED, h=32, pad_x=14, dot=RED, tracking=2.0)

    # wordmark + tagline
    tracked(d, (382, 200), "TALON", font(BOLD, 96), fg, 9)
    d.text((386, 224), "Your files. Encrypted. On your device.", font=font(REG, 27), fill=muted)

    # chips
    f_chip = font(SEMI, 14)
    cx = 386
    for label in ("AES-256-GCM", "PIN + recovery code", "Zero permissions"):
        cw = chip(d, cx, 274, label, f_chip, fill=surface, outline=outline, fg=fg, h=40, dot=RED)
        cx += cw + 12

    d.text((386, 368), "com.talon.vault  ·  v1.1.0  ·  Android 10+", font=font(REG, 15), fill=muted)

    name = "banner-dark.png" if dark else "banner-light.png"
    img.convert("RGB").save(os.path.join(ASSETS, name), optimize=True)


# ── small vector-ish icons ───────────────────────────────────────────────────
def icon_lock(d, cx, cy, s, color, width=2):
    d.rounded_rectangle((cx - s * 0.42, cy - s * 0.10, cx + s * 0.42, cy + s * 0.55), radius=s * 0.12,
                        outline=color, width=width)
    d.arc((cx - s * 0.27, cy - s * 0.55, cx + s * 0.27, cy + s * 0.02), 180, 360, fill=color, width=width)


def icon_gear(d, cx, cy, s, color, width=2):
    d.ellipse((cx - s * 0.28, cy - s * 0.28, cx + s * 0.28, cy + s * 0.28), outline=color, width=width)
    for i in range(8):
        a = math.pi * 2 * i / 8
        x1, y1 = cx + math.cos(a) * s * 0.38, cy + math.sin(a) * s * 0.38
        x2, y2 = cx + math.cos(a) * s * 0.52, cy + math.sin(a) * s * 0.52
        d.line((x1, y1, x2, y2), fill=color, width=width)


def icon_search(d, cx, cy, s, color, width=2):
    d.ellipse((cx - s * 0.42, cy - s * 0.42, cx + s * 0.18, cy + s * 0.18), outline=color, width=width)
    d.line((cx + s * 0.10, cy + s * 0.10, cx + s * 0.46, cy + s * 0.46), fill=color, width=width)


def icon_image(d, cx, cy, s, color, width=2):
    d.rounded_rectangle((cx - s * 0.5, cy - s * 0.4, cx + s * 0.5, cy + s * 0.4), radius=s * 0.12,
                        outline=color, width=width)
    d.ellipse((cx + s * 0.10, cy - s * 0.24, cx + s * 0.26, cy - s * 0.08), fill=color)
    d.polygon(((cx - s * 0.34, cy + s * 0.30), (cx - s * 0.02, cy - s * 0.04),
               (cx + s * 0.36, cy + s * 0.30)), fill=color)


def icon_video(d, cx, cy, s, color, width=2):
    d.rounded_rectangle((cx - s * 0.5, cy - s * 0.36, cx + s * 0.5, cy + s * 0.36), radius=s * 0.12,
                        outline=color, width=width)
    d.polygon(((cx - s * 0.12, cy - s * 0.18), (cx + s * 0.24, cy), (cx - s * 0.12, cy + s * 0.18)), fill=color)


def icon_audio(d, cx, cy, s, color, width=2):
    d.ellipse((cx - s * 0.38, cy + s * 0.12, cx - s * 0.06, cy + s * 0.40), outline=color, width=width)
    d.line((cx - s * 0.06, cy + s * 0.26, cx - s * 0.06, cy - s * 0.40), fill=color, width=width)
    d.line((cx - s * 0.06, cy - s * 0.40, cx + s * 0.38, cy - s * 0.28), fill=color, width=width)
    d.line((cx + s * 0.38, cy - s * 0.28, cx + s * 0.38, cy + s * 0.14), fill=color, width=width)


def icon_doc(d, cx, cy, s, color, width=2):
    d.rounded_rectangle((cx - s * 0.34, cy - s * 0.5, cx + s * 0.34, cy + s * 0.5), radius=s * 0.08,
                        outline=color, width=width)
    for i in range(3):
        y = cy - s * 0.20 + i * s * 0.18
        d.line((cx - s * 0.20, y, cx + s * 0.20, y), fill=color, width=max(1, width - 1))


def icon_plus(d, cx, cy, s, color, width=3):
    d.line((cx - s * 0.32, cy, cx + s * 0.32, cy), fill=color, width=width)
    d.line((cx, cy - s * 0.32, cx, cy + s * 0.32), fill=color, width=width)


def icon_dots(d, cx, cy, s, color):
    for dx in (-s * 0.34, 0, s * 0.34):
        d.ellipse((cx + dx - 2, cy - 2, cx + dx + 2, cy + 2), fill=color)


def status_icons(d, x, y, color):
    # signal bars
    for i in range(4):
        bh = 3 + i * 2
        d.rectangle((x + i * 4, y + 10 - bh, x + i * 4 + 2, y + 10), fill=color)
    # wifi arcs
    wx = x + 28
    for r in (4, 8, 12):
        d.arc((wx - r, y + 10 - r, wx + r, y + 10 + r), 215, 325, fill=color, width=1)
    d.ellipse((wx - 1, y + 8, wx + 1, y + 10), fill=color)
    # battery
    bx = x + 48
    d.rounded_rectangle((bx, y + 3, bx + 18, y + 10), radius=2, outline=color, width=1)
    d.rectangle((bx + 2, y + 5, bx + 14, y + 8), fill=color)
    d.rectangle((bx + 19, y + 5, bx + 20, y + 8), fill=color)


# ── phone mock-up ────────────────────────────────────────────────────────────
def draw_phone(img: Image.Image, x: int, y: int, w: int, h: int, dark: bool) -> None:
    d = ImageDraw.Draw(img)
    bg = BG if dark else LIGHT_BG
    surface = SURFACE_LOW if dark else LIGHT_SURFACE
    high = SURFACE_HIGH if dark else LIGHT_HIGH
    highest = SURFACE_HIGHEST if dark else (228, 231, 237)
    outline = OUTLINE if dark else LIGHT_OUTLINE
    fg = TEXT if dark else LIGHT_TEXT
    muted = MUTED if dark else LIGHT_MUTED

    # body + screen
    d.rounded_rectangle((x, y, x + w, y + h), radius=46, fill=(16, 18, 24) if dark else (250, 250, 252),
                        outline=outline, width=2)
    d.rounded_rectangle((x + 9, y + 9, x + w - 9, y + h - 9), radius=39, fill=bg)
    d.rounded_rectangle((x + w / 2 - 44, y + 18, x + w / 2 + 44, y + 38), radius=10, fill=(0, 0, 0))

    pad = 22
    left = x + pad
    right = x + w - pad
    d.text((left, y + 48), "9:41", font=font(SEMI, 10), fill=fg)
    status_icons(d, right - 72, y + 48, fg)

    # header
    tracked(d, (left, y + 92), "TALON", font(BOLD, 18), fg, 2.0)
    icon_lock(d, right - 42, y + 84, 15, muted, 2)
    icon_gear(d, right - 14, y + 84, 15, muted, 2)

    # offline badge
    d.rounded_rectangle((left, y + 108, left + 206, y + 134), radius=13,
                        fill=mix(bg, RED, 0.10), outline=None)
    d.ellipse((left + 12, y + 118, left + 18, y + 124), fill=RED)
    d.text((left + 25, y + 112), "OFFLINE · AES-256 ON-DEVICE", font=font(SEMI, 8), fill=RED if dark else RED_DARK)

    # stats
    tile_w = (right - left - 10) / 2
    for i, (value, label) in enumerate((("12", "FILES"), ("48.2 MB", "ENCRYPTED SIZE"))):
        tx = left + i * (tile_w + 10)
        d.rounded_rectangle((tx, y + 146, tx + tile_w, y + 214), radius=14, fill=surface, outline=outline, width=1)
        d.ellipse((tx + 12, y + 158, tx + 18, y + 164), fill=RED)
        d.text((tx + 24, y + 155), label, font=font(SEMI, 7), fill=muted)
        d.text((tx + 12, y + 172), value, font=font(BOLD, 22), fill=fg)

    # search
    d.rounded_rectangle((left, y + 226, right, y + 264), radius=12, fill=surface, outline=outline, width=1)
    icon_search(d, left + 18, y + 244, 14, muted, 2)
    d.text((left + 32, y + 237), "Search vault", font=font(REG, 11), fill=muted)

    # filter chips
    f_chip = font(SEMI, 9)
    cx = left
    for i, label in enumerate(("All", "Images", "Videos", "Docs")):
        cw = int(f_chip.getlength(label) + 22)
        selected = i == 0
        d.rounded_rectangle((cx, y + 276, cx + cw, y + 302), radius=13,
                            fill=RED if selected else surface, outline=None if selected else outline, width=1)
        d.text((cx + 11, y + 282), label, font=f_chip, fill=(255, 255, 255) if selected else muted)
        cx += cw + 7

    # file rows
    rows = (
        ("passport-scan.jpg", "Image · 2.4 MB · 12 May", "image"),
        ("vault-tour.mp4", "Video · 18.6 MB · 11 May", "video"),
        ("recovery-notes.txt", "Document · 8 KB · 10 May", "doc"),
    )
    ry = y + 314
    for name, meta, kind in rows:
        d.rounded_rectangle((left, ry, right, ry + 58), radius=15, fill=surface, outline=outline, width=1)
        tint = {"image": (RED if dark else RED_DARK), "video": VIOLET, "doc": BLUE}[kind]
        d.rounded_rectangle((left + 10, ry + 10, left + 48, ry + 48), radius=11,
                            fill=mix(surface, tint, 0.16))
        if kind == "image":
            icon_image(d, left + 29, ry + 29, 21, tint, 2)
        elif kind == "video":
            icon_video(d, left + 29, ry + 29, 21, tint, 2)
        else:
            icon_doc(d, left + 29, ry + 29, 21, tint, 2)
        d.text((left + 58, ry + 12), name, font=font(SEMI, 10), fill=fg)
        d.text((left + 58, ry + 29), meta, font=font(REG, 8), fill=muted)
        icon_dots(d, right - 16, ry + 29, 10, muted)
        ry += 66

    # FAB
    fab_w, fab_h = 122, 40
    fx, fy = right - fab_w, y + h - 74
    d.rounded_rectangle((fx, fy, fx + fab_w, fy + fab_h), radius=16, fill=RED)
    icon_plus(d, fx + 22, fy + fab_h / 2, 14, (255, 255, 255), 2)
    d.text((fx + 36, fy + 12), "Add files", font=font(SEMI, 11), fill=(255, 255, 255))

    # home indicator
    d.rounded_rectangle((x + w / 2 - 45, y + h - 18, x + w / 2 + 45, y + h - 12), radius=3,
                        fill=mix(bg, fg, 0.30))


def build_themes(logo: Image.Image) -> None:
    w, h = 1280, 880
    img = vgrad(w, h, BG, (10, 12, 17))
    dot_grid(img, color=(255, 255, 255, 12))
    d = ImageDraw.Draw(img)

    d.text((70, 62), "One vault. Three themes.", font=font(BOLD, 46), fill=TEXT)
    d.text((72, 122), "Dark, light, or follow the system — the brand red stays the same.",
           font=font(REG, 19), fill=MUTED)

    # theme chips
    f_chip = font(SEMI, 12)
    chip(d, 930, 64, "SYSTEM", f_chip, fill=SURFACE, outline=OUTLINE, fg=MUTED, h=34, pad_x=14, tracking=1.4)
    chip(d, 1048, 64, "DARK", f_chip, fill=mix(SURFACE, RED, 0.14), outline=mix(OUTLINE, RED, 0.7),
         fg=RED, h=34, pad_x=16, dot=RED, tracking=1.4)
    chip(d, 1148, 64, "LIGHT", f_chip, fill=(255, 255, 255), outline=(255, 255, 255), fg=LIGHT_TEXT,
         h=34, pad_x=16, tracking=1.4)

    draw_phone(img, 212, 180, 360, 620, dark=True)
    draw_phone(img, 708, 180, 360, 620, dark=False)

    d.text((212, 826), "DARK", font=font(BOLD, 13), fill=RED)
    d.text((708, 826), "LIGHT", font=font(BOLD, 13), fill=RED_DARK)
    d.text((212, 846), "OLED-friendly #07080C", font=font(REG, 13), fill=MUTED)
    d.text((708, 846), "Daylight-friendly #F7F8FA", font=font(REG, 13), fill=MUTED)

    # small logo on the right of the title
    mark = logo.resize((74, 74), Image.LANCZOS)
    img.alpha_composite(mark, (1152, 116))

    img.convert("RGB").save(os.path.join(ASSETS, "themes.png"), optimize=True)


def build_palette() -> None:
    w, h = 1280, 330
    img = vgrad(w, h, (10, 12, 17), BG)
    dot_grid(img, color=(255, 255, 255, 10))
    d = ImageDraw.Draw(img)
    d.text((70, 48), "Brand palette", font=font(BOLD, 34), fill=TEXT)
    d.text((70, 94), "Flat surfaces, no glows, one accent red.", font=font(REG, 17), fill=MUTED)

    rows = (
        ("DARK", (RED, BG, SURFACE, OUTLINE, TEXT, MUTED), ("#FF3B4D", "#07080C", "#0E1016", "#2A2E3A", "#F4F5F7", "#9AA0AE")),
        ("LIGHT", (RED_DARK, LIGHT_BG, LIGHT_SURFACE, LIGHT_OUTLINE, LIGHT_TEXT, LIGHT_MUTED),
         ("#D91F33", "#F7F8FA", "#FFFFFF", "#D5D8E0", "#12141A", "#5A6070")),
    )
    for r, (label, colors, names) in enumerate(rows):
        y = 142 + r * 92
        d.text((70, y + 28), label, font=font(BOLD, 12), fill=RED)
        for i, (c, name) in enumerate(zip(colors, names)):
            x = 150 + i * 172
            d.rounded_rectangle((x, y, x + 132, y + 54), radius=12, fill=c, outline=(255, 255, 255, 28))
            tc = LIGHT_TEXT if sum(c) > 380 else (255, 255, 255)
            d.text((x + 12, y + 19), name, font=font(MONO, 10), fill=tc)

    img.convert("RGB").save(os.path.join(ASSETS, "palette.png"), optimize=True)


# ── flags ────────────────────────────────────────────────────────────────────
def rounded_flag(img: Image.Image, radius: int = 5) -> Image.Image:
    mask = Image.new("L", img.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, img.width - 1, img.height - 1), radius=radius, fill=255)
    out = Image.new("RGBA", img.size, (0, 0, 0, 0))
    out.paste(img, (0, 0), mask)
    d = ImageDraw.Draw(out)
    d.rounded_rectangle((0, 0, img.width - 1, img.height - 1), radius=radius, outline=(0, 0, 0, 40), width=1)
    return out


def build_flags() -> None:
    fw, fh = 96, 64

    # United Kingdom (simplified Union Jack)
    gb = Image.new("RGBA", (fw, fh), (1, 33, 105, 255))
    d = ImageDraw.Draw(gb)
    d.line((0, 0, fw, fh), fill=(255, 255, 255), width=13)
    d.line((fw, 0, 0, fh), fill=(255, 255, 255), width=13)
    d.line((0, 0, fw, fh), fill=(200, 16, 46), width=6)
    d.line((fw, 0, 0, fh), fill=(200, 16, 46), width=6)
    d.rectangle((fw / 2 - 11, 0, fw / 2 + 11, fh), fill=(255, 255, 255))
    d.rectangle((0, fh / 2 - 8, fw, fh / 2 + 8), fill=(255, 255, 255))
    d.rectangle((fw / 2 - 6, 0, fw / 2 + 6, fh), fill=(200, 16, 46))
    d.rectangle((0, fh / 2 - 4, fw, fh / 2 + 4), fill=(200, 16, 46))
    rounded_flag(gb).save(os.path.join(ASSETS, "flag-en.png"))

    # Saudi Arabia (green, white sword + abstract shahada line)
    sa = Image.new("RGBA", (fw, fh), (0, 103, 58, 255))
    d = ImageDraw.Draw(sa)
    d.line((14, 22, 82, 22), fill=(255, 255, 255), width=2)
    d.line((20, 28, 76, 28), fill=(255, 255, 255), width=2)
    d.line((18, 44, 70, 44), fill=(255, 255, 255), width=3)
    d.polygon(((70, 40), (80, 44), (70, 48)), fill=(255, 255, 255))
    d.line((18, 49, 18, 54), fill=(255, 255, 255), width=2)
    rounded_flag(sa).save(os.path.join(ASSETS, "flag-ar.png"))

    # Russia
    ru = Image.new("RGBA", (fw, fh), (255, 255, 255, 255))
    d = ImageDraw.Draw(ru)
    d.rectangle((0, fh // 3, fw, fh * 2 // 3), fill=(0, 57, 166, 255))
    d.rectangle((0, fh * 2 // 3, fw, fh), fill=(213, 43, 30, 255))
    rounded_flag(ru).save(os.path.join(ASSETS, "flag-ru.png"))

    # France
    fr = Image.new("RGBA", (fw, fh), (255, 255, 255, 255))
    d = ImageDraw.Draw(fr)
    d.rectangle((0, 0, fw // 3, fh), fill=(0, 35, 149, 255))
    d.rectangle((fw * 2 // 3, 0, fw, fh), fill=(237, 41, 57, 255))
    rounded_flag(fr).save(os.path.join(ASSETS, "flag-fr.png"))


# ── demo GIF ─────────────────────────────────────────────────────────────────
def gif_scene_logo(logo: Image.Image, t: float) -> Image.Image:
    w, h = 900, 600
    img = vgrad(w, h, BG, (10, 12, 17))
    dot_grid(img, step=28, color=(255, 255, 255, 11))
    d = ImageDraw.Draw(img)
    d.rectangle((0, 0, w, 5), fill=RED)

    scale = 0.82 + 0.18 * min(1.0, t * 3)
    size = int(146 * scale)
    card = 192
    cx, cy = w / 2, 222
    d.rounded_rectangle((cx - card / 2, cy - card / 2, cx + card / 2, cy + card / 2), radius=42, fill=(255, 255, 255))
    mark = logo.resize((size, size), Image.LANCZOS)
    img.alpha_composite(mark, (int(cx - size / 2), int(cy - size / 2)))

    alpha = 1.0
    fg = tuple(int(v * alpha + BG[i] * (1 - alpha)) for i, v in enumerate(TEXT))
    red = tuple(int(v * alpha + BG[i] * (1 - alpha)) for i, v in enumerate(RED))
    muted = tuple(int(v * alpha + BG[i] * (1 - alpha)) for i, v in enumerate(MUTED))

    tracked(d, (w / 2 - tracked_width("TALON", font(BOLD, 78), 8) / 2, 436), "TALON", font(BOLD, 78), fg, 8)
    d.text((w / 2, 476), "Your files. Encrypted. On your device.", font=font(REG, 19), fill=muted, anchor="ma")
    d.rectangle((w / 2 - 70 * alpha, 514, w / 2 + 70 * alpha, 519), fill=red)
    return img


def gif_scene_phone(logo: Image.Image, dark: bool) -> Image.Image:
    w, h = 900, 600
    img = vgrad(w, h, BG if dark else (250, 251, 253), (10, 12, 17) if dark else LIGHT_BG)
    dot_grid(img, step=28, color=(255, 255, 255, 10) if dark else (18, 20, 26, 8))
    d = ImageDraw.Draw(img)
    d.rectangle((0, 0, w, 5), fill=RED)

    # Draw the phone at native size on a transparent layer, then scale it to fit.
    layer = Image.new("RGBA", (360, 620), (0, 0, 0, 0))
    draw_phone(layer, 0, 0, 360, 620, dark=dark)
    phone = layer.resize((306, 527), Image.LANCZOS)
    img.alpha_composite(phone, (66, 38))

    fg = TEXT if dark else LIGHT_TEXT
    muted = MUTED if dark else LIGHT_MUTED
    x = 438
    d.text((x, 132), "Locked with a PIN" if dark else "Pick your theme", font=font(BOLD, 38), fill=fg)
    d.text((x, 184), "6 digits. Recovery code. Auto-lock." if dark else "Dark, light, or follow the system.",
           font=font(REG, 17), fill=muted)

    items = ("AES-256-GCM at rest", "Nothing leaves the device", "Screenshots blocked") if dark else \
        ("Flat brand surfaces", "One accent red", "Instant switch")
    for i, text in enumerate(items):
        y = 266 + i * 54
        d.ellipse((x, y + 7, x + 10, y + 17), fill=RED)
        d.text((x + 24, y), text, font=font(SEMI, 19), fill=fg)

    if not dark:
        f_chip = font(SEMI, 13)
        cx = x
        for i, label in enumerate(("SYSTEM", "DARK", "LIGHT")):
            cw = chip(d, cx, 448, label, f_chip,
                      fill=LIGHT_SURFACE if i != 2 else RED,
                      outline=LIGHT_OUTLINE if i != 2 else RED,
                      fg=LIGHT_MUTED if i != 2 else (255, 255, 255), h=40, pad_x=16, tracking=1.2)
            cx += cw + 9

    return img


def gif_scene_languages(logo: Image.Image) -> Image.Image:
    w, h = 900, 600
    img = vgrad(w, h, BG, (10, 12, 17))
    dot_grid(img, step=28, color=(255, 255, 255, 11))
    d = ImageDraw.Draw(img)
    d.rectangle((0, 0, w, 5), fill=RED)
    d.text((w / 2, 98), "Speaks your language", font=font(BOLD, 42), fill=TEXT, anchor="ma")
    d.text((w / 2, 154), "Including right-to-left Arabic — instantly, in-app.", font=font(REG, 17),
           fill=MUTED, anchor="ma")

    langs = (("flag-en.png", "English", "EN"), ("flag-ar.png", "Arabic", "AR · RTL"),
             ("flag-ru.png", "Russian", "RU"), ("flag-fr.png", "French", "FR"))
    card_w, gap = 186, 16
    total = card_w * 4 + gap * 3
    x0 = (w - total) / 2
    for i, (flag_name, label, code) in enumerate(langs):
        x = x0 + i * (card_w + gap)
        d.rounded_rectangle((x, 218, x + card_w, 406), radius=20, fill=SURFACE, outline=OUTLINE, width=1)
        flag = Image.open(os.path.join(ASSETS, flag_name)).convert("RGBA").resize((78, 52), Image.LANCZOS)
        img.alpha_composite(flag, (int(x + 22), 244))
        d.text((x + 22, 326), label, font=font(SEMI, 17), fill=TEXT)
        d.text((x + 22, 354), code, font=font(MONO, 11), fill=MUTED)

    d.text((w / 2, 478), "English  ·  Arabic  ·  Russian  ·  French", font=font(REG, 17), fill=MUTED, anchor="ma")
    mark = logo.resize((48, 48), Image.LANCZOS)
    img.alpha_composite(mark, (w - 84, 36))
    return img


def build_gif(logo: Image.Image) -> None:
    w, h = 900, 600
    logo_frames = [gif_scene_logo(logo, i / 12) for i in range(12)]
    dark = gif_scene_phone(logo, True)
    light = gif_scene_phone(logo, False)
    langs = gif_scene_languages(logo)

    frames = []
    frames.extend(logo_frames)
    frames.extend([dark] * 16)
    frames.extend([light] * 16)
    frames.extend([langs] * 16)

    # transitions: soft crossfade for the two UI themes, fade-through-black into languages
    for a, b, through_bg in ((logo_frames[-1], dark, False), (dark, light, False), (light, langs, True)):
        if through_bg:
            bg = Image.new("RGBA", (w, h), BG + (255,))
            for k in range(1, 5):
                frames.append(Image.blend(a, bg, k / 5))
            for k in range(1, 5):
                frames.append(Image.blend(bg, b, k / 5))
        else:
            for k in range(1, 6):
                frames.append(Image.blend(a, b, k / 6))

    # progress bar
    out = []
    total = len(frames)
    for i, f in enumerate(frames):
        f = f.convert("RGB").copy()
        d = ImageDraw.Draw(f)
        d.rectangle((0, h - 5, w, h), fill=(24, 26, 34))
        d.rectangle((0, h - 5, int(w * (i + 1) / total), h), fill=RED)
        out.append(f.convert("P", palette=Image.Palette.ADAPTIVE, colors=128))

    out[0].save(
        os.path.join(ASSETS, "demo.gif"),
        save_all=True,
        append_images=out[1:],
        duration=100,
        loop=0,
        optimize=True,
        disposal=2,
    )


# ── download cards ───────────────────────────────────────────────────────────
def draw_android_logo(d: ImageDraw.ImageDraw, cx: float, cy: float, s: float, color, bg) -> None:
    half = s * 0.44
    # head dome + flat-bottomed body
    d.pieslice((cx - half, cy - s * 0.42, cx + half, cy + s * 0.30), 180, 360, fill=color)
    d.rectangle((cx - half, cy - s * 0.06, cx + half, cy + s * 0.30), fill=color)
    w = max(2, int(s * 0.07))
    # antennas with round tips
    for sign in (-1, 1):
        x1, y1 = cx + sign * half * 0.50, cy - s * 0.30
        x2, y2 = cx + sign * half * 0.82, cy - s * 0.56
        d.line((x1, y1, x2, y2), fill=color, width=w)
        r = w / 2
        d.ellipse((x2 - r, y2 - r, x2 + r, y2 + r), fill=color)
    # eyes
    er = s * 0.055
    for sign in (-1, 1):
        ex, ey = cx + sign * half * 0.40, cy - s * 0.10
        d.ellipse((ex - er, ey - er, ex + er, ey + er), fill=bg)


def draw_windows_logo(d: ImageDraw.ImageDraw, cx: float, cy: float, s: float, color) -> None:
    gap = s * 0.09
    pane = (s - gap) / 2
    radius = max(2, int(s * 0.055))
    for row in range(2):
        for col in range(2):
            x = cx - s / 2 + col * (pane + gap)
            y = cy - s / 2 + row * (pane + gap)
            d.rounded_rectangle((x, y, x + pane, y + pane), radius=radius, fill=color)


def draw_download_arrow(d: ImageDraw.ImageDraw, cx: float, cy: float, s: float, color, width: int) -> None:
    d.line((cx, cy - s * 0.52, cx, cy + s * 0.42), fill=color, width=width)
    d.line((cx - s * 0.40, cy + s * 0.02, cx, cy + s * 0.42), fill=color, width=width)
    d.line((cx + s * 0.40, cy + s * 0.02, cx, cy + s * 0.42), fill=color, width=width)
    r = width / 2
    for px, py in ((cx, cy + s * 0.42), (cx - s * 0.40, cy + s * 0.02), (cx + s * 0.40, cy + s * 0.02), (cx, cy - s * 0.52)):
        d.ellipse((px - r, py - r, px + r, py + r), fill=color)


def build_download_card(dark: bool, platform: str) -> None:
    """A themed platform download card: Android (APK) or Windows (EXE)."""
    K = 2
    w, h = 640, 360

    def px(v: float) -> int:
        return int(round(v * K))

    img = Image.new("RGBA", (w * K, h * K), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    if platform == "android":
        accent = (61, 220, 132) if dark else (22, 163, 74)
        eyebrow = "ANDROID · ANDROID 10+"
        title = "TALON for Android"
        subtitle = "Native vault · Kotlin + Jetpack Compose"
        filename, size_label, version = "setup.apk", "2.7 MB", "1.1.0"
        button_label = "Download APK"
        note1, note2 = "Signed release", "Sideload · allow this source"
        out_name = f"download-android-{'dark' if dark else 'light'}.png"
    else:
        accent = (76, 194, 255) if dark else (0, 120, 212)
        eyebrow = "WINDOWS · 10 / 11"
        title = "TALON for Windows"
        subtitle = "Desktop vault · WebView2 app"
        filename, size_label, version = "TalonSetup.exe", "46.9 MB", "1.0.0"
        button_label = "Download EXE"
        note1, note2 = "Per-user install", "No admin required"
        out_name = f"download-windows-{'dark' if dark else 'light'}.png"

    surface = SURFACE if dark else LIGHT_SURFACE
    outline = OUTLINE if dark else LIGHT_OUTLINE
    fg = TEXT if dark else LIGHT_TEXT
    muted = MUTED if dark else LIGHT_MUTED
    button = RED if dark else RED_DARK

    # card body
    d.rounded_rectangle((px(1), px(1), px(w - 1), px(h - 1)), radius=px(28), fill=surface, outline=outline, width=px(2))

    # icon tile
    tile_bg = mix(surface, accent, 0.16)
    tile_outline = mix(outline, accent, 0.40)
    d.rounded_rectangle((px(38), px(40), px(142), px(144)), radius=px(24), fill=tile_bg, outline=tile_outline, width=px(2))
    if platform == "android":
        draw_android_logo(d, px(90), px(93), px(72), accent, tile_bg)
    else:
        draw_windows_logo(d, px(90), px(92), px(64), accent)

    # header text
    f_eye = font(BOLD, 12 * K)
    tracked(d, (px(164), px(66)), eyebrow, f_eye, accent, tracking=1.8 * K)
    d.text((px(162), px(108)), title, font=font(BOLD, 34 * K), fill=fg, anchor="ls")
    d.text((px(164), px(136)), subtitle, font=font(REG, 14 * K), fill=muted, anchor="ls")

    # divider
    d.line((px(38), px(166), px(w - 38), px(166)), fill=outline, width=px(1))

    # info columns
    cols = ((38, "FILE", filename), (300, "SIZE", size_label), (446, "VERSION", version))
    f_lab = font(BOLD, 10 * K)
    f_val = font(BOLD, 18 * K)
    for x, label, value in cols:
        tracked(d, (px(x), px(196)), label, f_lab, muted, tracking=1.4 * K)
        d.text((px(x), px(222)), value, font=f_val, fill=fg, anchor="ls")

    # CTA button
    bx1, by1, bx2, by2 = 38, 262, 348, 320
    d.rounded_rectangle((px(bx1), px(by1), px(bx2), px(by2)), radius=px(19), fill=button)
    f_btn = font(BOLD, 17 * K)
    tw = f_btn.getlength(button_label)
    icon_w, gap_w = 18 * K, 10 * K
    start_x = (px(bx1) + px(bx2)) / 2 - (tw + icon_w + gap_w) / 2
    cy_btn = px((by1 + by2) / 2)
    draw_download_arrow(d, start_x + icon_w / 2, cy_btn, 16 * K, (255, 255, 255), px(3))
    d.text((start_x + icon_w + gap_w, cy_btn + 6 * K), button_label, font=f_btn, fill=(255, 255, 255), anchor="ls")

    # side notes
    d.text((px(370), px(288)), note1, font=font(SEMI, 14 * K), fill=fg, anchor="ls")
    d.text((px(370), px(308)), note2, font=font(REG, 13 * K), fill=muted, anchor="ls")

    out = img.resize((w, h), Image.LANCZOS)
    out.save(os.path.join(ASSETS, out_name), optimize=True)


def build_download_cards() -> None:
    for dark in (True, False):
        for platform in ("android", "windows"):
            build_download_card(dark, platform)


def main() -> None:
    logo = build_logo_mark()
    build_banner(True, logo)
    build_banner(False, logo)
    build_themes(logo)
    build_palette()
    build_flags()
    build_download_cards()
    build_gif(logo)
    print("Wrote assets to", ASSETS)
    for name in sorted(os.listdir(ASSETS)):
        p = os.path.join(ASSETS, name)
        print(f"  {name:22s} {os.path.getsize(p):>10,d} bytes")


if __name__ == "__main__":
    main()
