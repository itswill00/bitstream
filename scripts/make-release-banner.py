#!/usr/bin/env python3
"""Render an optional fallback Bitstream banner for Telegram (landscape by default).

Normal release posts reuse the evergreen `assets/telegram-banner.jpg`; this
script is a deterministic fallback and avatar/asset renderer. The banner is
brand-matched to the in-app BitstreamMark and rendered with Pillow, so the
version text is always crisp. The only hard
dependency is Pillow; numpy is used for the background glow when available and
falls back to a plain gradient otherwise.

Example:
  scripts/make-release-banner.py --version 2026.12.11-1525 \
      --tagline "Subtitles and fullscreen, polished." \
      --chips "Subtitle sync,Zoom fix,Cutout aware,Tap to seek" \
      --out dist/telegram-2026.12.11-1525.png
"""
import argparse
import sys

from PIL import Image, ImageDraw, ImageFont

BLUE = (91, 140, 255)
CYAN = (34, 211, 238)
VIOLET = (167, 139, 250)
WHITE = (230, 233, 240)
MUTED = (154, 160, 174)
FAINT = (95, 102, 117)

BOLD_FONTS = [
    "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
    "/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf",
]
REG_FONTS = [
    "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
    "/usr/share/fonts/truetype/liberation/LiberationSans-Regular.ttf",
]


def load_font(bold, size):
    for path in (BOLD_FONTS if bold else REG_FONTS):
        try:
            return ImageFont.truetype(path, size)
        except OSError:
            continue
    return ImageFont.load_default()


def text_len(font, text):
    try:
        return font.getlength(text)
    except AttributeError:
        return font.getsize(text)[0]


def fit_font(bold, text, max_w, start):
    size = max(8, start)
    while size > 8:
        font = load_font(bold, size)
        if text_len(font, text) <= max_w:
            return font
        size -= 2
    return load_font(bold, 8)


def background(w, h):
    try:
        import numpy as np
    except ImportError:
        img = Image.new("RGB", (w, h), (11, 13, 18))
        px = img.load()
        for y in range(h):
            k = y / h
            px_row = (int(22 * (1 - k) + 11 * k), int(26 * (1 - k) + 13 * k), int(40 * (1 - k) + 18 * k))
            for x in range(w):
                px[x, y] = px_row
        return img

    yy, xx = np.mgrid[0:h, 0:w].astype("float32")
    top = np.array([22, 26, 40], dtype="float32")
    bot = np.array([11, 13, 18], dtype="float32")
    t = (yy / h)[:, :, None]
    base = top * (1 - t) + bot * t
    glows = [
        (0.23 * w, 0.42 * h, 0.48 * w, np.array(BLUE) / 255, 0.42),
        (0.79 * w, 0.65 * h, 0.48 * w, np.array(VIOLET) / 255, 0.34),
        (0.59 * w, 0.17 * h, 0.41 * w, np.array(CYAN) / 255, 0.20),
    ]
    for cx, cy, r, col, s in glows:
        d = np.sqrt((xx - cx) ** 2 + (yy - cy) ** 2)
        a = np.clip(1 - d / r, 0, 1) ** 2 * s
        base += a[:, :, None] * col[None, None, :] * 255
    return Image.fromarray(np.clip(base, 0, 255).astype("uint8"), "RGB")


def draw_mark(draw, cx, cy, size):
    bar_w = 0.11 * size
    gap = 0.055 * size
    total = bar_w * 4 + gap * 3
    x = cx - total / 2
    for frac, col in zip([0.24, 0.44, 0.64, 0.34], [BLUE, CYAN, VIOLET, CYAN]):
        bh = size * frac
        draw.rounded_rectangle(
            [x, cy - bh / 2, x + bar_w, cy + bh / 2], radius=bar_w / 2, fill=col + (255,)
        )
        x += bar_w + gap


def main():
    ap = argparse.ArgumentParser(description="Render a Bitstream release banner.")
    ap.add_argument("--version", required=True, help="release version, e.g. 2026.12.11-1525")
    ap.add_argument("--tagline", default="", help="one-line summary under the version")
    ap.add_argument("--chips", default="", help="comma-separated highlight chips")
    ap.add_argument("--label", default="NEW RELEASE", help="small label above the version")
    ap.add_argument("--wordmark", default="Bitstream", help="wordmark under the mark")
    ap.add_argument("--footer", default="Extension-based Android media center")
    ap.add_argument("--url", default="github.com/itswill00/bitstream")
    ap.add_argument("--width", type=int, default=1280)
    ap.add_argument("--height", type=int, default=720)
    ap.add_argument("--out", required=True, help="output PNG path")
    args = ap.parse_args()

    w, h = args.width, args.height
    img = background(w, h)
    draw = ImageDraw.Draw(img, "RGBA")

    s = w / 1280.0
    mark_cx, mark_cy, mark_size = 0.199 * w, 0.43 * h, 0.234 * w
    draw_mark(draw, mark_cx, mark_cy, mark_size)

    wm = load_font(True, max(12, int(58 * s)))
    draw.text((mark_cx - text_len(wm, args.wordmark) / 2, 0.70 * h), args.wordmark,
              font=wm, fill=WHITE)

    rx = 0.367 * w
    max_w = w - rx - 0.07 * w
    draw.text((rx, 0.285 * h), args.label, font=load_font(True, max(10, int(30 * s))), fill=CYAN)
    vf = fit_font(True, args.version, max_w, int(88 * s))
    draw.text((rx, 0.345 * h), args.version, font=vf, fill=WHITE)

    y = 0.40 * h + vf.size
    if args.tagline:
        tf = fit_font(False, args.tagline, max_w, int(40 * s))
        draw.text((rx, y), args.tagline, font=tf, fill=MUTED)
        y += tf.size + int(28 * s)

    chips = [c.strip() for c in args.chips.split(",") if c.strip()]
    if chips:
        cf = load_font(True, max(10, int(26 * s)))
        chip_h = int(46 * s)
        pad = int(22 * s)
        cx = rx
        for chip in chips:
            cw = text_len(cf, chip) + pad * 2
            if cx + cw > w - 0.07 * w:
                cx = rx
                y += chip_h + int(16 * s)
            draw.rounded_rectangle([cx, y, cx + cw, y + chip_h], radius=chip_h / 2,
                                   fill=(255, 255, 255, 18), outline=CYAN + (120,), width=2)
            draw.text((cx + pad, y + chip_h * 0.17), chip, font=cf, fill=WHITE)
            cx += cw + int(16 * s)

    foot = load_font(False, max(9, int(26 * s)))
    draw.text((0.086 * w, 0.915 * h), args.footer, font=foot, fill=FAINT)
    draw.text((w - 0.086 * w - text_len(foot, args.url), 0.915 * h), args.url, font=foot, fill=CYAN)

    img.save(args.out)
    print("saved %s (%dx%d)" % (args.out, w, h))


if __name__ == "__main__":
    sys.exit(main())
