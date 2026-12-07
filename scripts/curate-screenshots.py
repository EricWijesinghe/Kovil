#!/usr/bin/env python3
"""Resize and optimize the curated README screenshots.

Usage: curate-screenshots.py <src_dir> <out_dir>

Reads the e2e `ui-screenshots` PNGs from <src_dir> and writes one WebP per
CURATED name into <out_dir>. Fails loudly when a curated shot is missing or
too dark, so the README never points at a gap or a dark-theme leftover.
"""
import pathlib
import sys

from PIL import Image, ImageStat

# name -> (max width px, crop height px or None). Mobile sources are 390 px wide, so never upscale.
CURATED = {
    "customer-ko-mobile-home": (390, None),
    "customer-en-mobile-home": (390, None),
    "customer-ko-mobile-product": (390, None),
    "customer-ko-mobile-cart": (390, None),
    "customer-ko-mobile-likes": (390, None),
    "customer-en-desktop-home": (960, None),
    "customer-en-desktop-icons": (960, None),
    "console-en-desktop": (960, None),
    "web-en-desktop-home": (960, 1800),
    "web-ko-mobile-home": (390, None),
}
MAX_BYTES = 300_000
QUALITY_STEPS = (82, 75, 68, 60)
MIN_MEAN_LUMA = 150  # white-theme shots average ~230+; anything below this is the old dark look


def encode(img, out):
    for quality in QUALITY_STEPS:
        img.save(out, "WEBP", quality=quality, method=6)
        if out.stat().st_size <= MAX_BYTES:
            return quality
    raise SystemExit(f"{out.name} exceeds {MAX_BYTES} bytes even at q={QUALITY_STEPS[-1]}")


def curate_one(src, out_dir, name, max_width, crop_height):
    with Image.open(src) as opened:
        img = opened.convert("RGB")
    if crop_height and img.height > crop_height:
        img = img.crop((0, 0, img.width, crop_height))
    if img.width > max_width:
        img = img.resize((max_width, round(img.height * max_width / img.width)), Image.LANCZOS)
    luma = ImageStat.Stat(img.convert("L")).mean[0]
    if luma < MIN_MEAN_LUMA:
        raise SystemExit(f"{src.name} looks dark (mean luma {luma:.0f}); refusing to publish it")
    return encode(img, out_dir / f"{name}.webp"), luma


def main(argv):
    if len(argv) != 3:
        raise SystemExit("usage: curate-screenshots.py <src_dir> <out_dir>")
    src_dir, out_dir = pathlib.Path(argv[1]), pathlib.Path(argv[2])
    out_dir.mkdir(parents=True, exist_ok=True)
    for name, (max_width, crop_height) in CURATED.items():
        src = src_dir / f"{name}.png"
        if not src.is_file():
            raise SystemExit(f"missing curated shot: {src.name}")
        quality, luma = curate_one(src, out_dir, name, max_width, crop_height)
        size = (out_dir / f"{name}.webp").stat().st_size
        print(f"{name}.webp q={quality} bytes={size} luma={luma:.0f}")


if __name__ == "__main__":
    main(sys.argv)
