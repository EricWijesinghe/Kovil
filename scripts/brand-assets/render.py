"""Renders the KOVIL header wordmark (kovil in Poppins ExtraBold, STYLE in Montserrat Black) to app PNGs.

Geometry mirrors packages/ui/src/KovilLogo.tsx (viewBox 200x64; brand 44 at y42 tracking -1.5, tag 12 at y60 tracking 7).
Run in CI (.github/workflows/brand-assets.yml) with OFL fonts fetched from google/fonts at a pinned commit.
Usage: render.py <Poppins-ExtraBold.ttf> <Montserrat[wght].ttf> <outdir>
"""
import sys

from PIL import Image, ImageDraw, ImageFont

PINK = (255, 62, 138)  # #FF3E8A color.brand.bg
INK = (17, 17, 17)     # #111111 color.text
WHITE = (255, 255, 255)
MONTSERRAT_BLACK_WEIGHT = 900


def load_fonts(poppins_path, montserrat_path, size_brand, size_tag):
    brand = ImageFont.truetype(poppins_path, size_brand)
    tag = ImageFont.truetype(montserrat_path, size_tag)
    tag.set_variation_by_axes([MONTSERRAT_BLACK_WEIGHT])
    return brand, tag


def spaced_width(draw, text, font, tracking):
    return sum(draw.textlength(ch, font=font) + tracking for ch in text) - tracking


def draw_spaced(draw, cx, baseline_y, text, font, tracking, fill):
    x = cx - spaced_width(draw, text, font, tracking) / 2
    for ch in text:
        draw.text((x, baseline_y), ch, font=font, fill=fill, anchor="ls")
        x += draw.textlength(ch, font=font) + tracking


def render_logo(poppins_path, montserrat_path, canvas_w, canvas_h, logo_w, bg, tag_fill=INK):
    img = Image.new("RGBA", (canvas_w, canvas_h), bg)
    draw = ImageDraw.Draw(img)
    s = logo_w / 200.0
    top = (canvas_h - 64 * s) / 2
    cx = canvas_w / 2
    brand, tag = load_fonts(poppins_path, montserrat_path, round(44 * s), round(12 * s))
    draw_spaced(draw, cx, top + 42 * s, "kovil", brand, -1.5 * s, PINK + (255,))
    draw_spaced(draw, cx, top + 60 * s, "STYLE", tag, 7 * s, tag_fill + (255,))
    return img


def main():
    poppins, montserrat, outdir = sys.argv[1], sys.argv[2], sys.argv[3].rstrip("/")
    # Splash and app icon are the inverse lockup (prototype c-splash, .logo.big): black field, pink kovil, white STYLE.
    render_logo(poppins, montserrat, 1284, 2778, 770, INK, WHITE).convert("RGB").save(f"{outdir}/splash.png", optimize=True)
    render_logo(poppins, montserrat, 1024, 1024, 600, INK, WHITE).convert("RGB").save(f"{outdir}/icon.png", optimize=True)
    render_logo(poppins, montserrat, 1024, 1024, 440, (0, 0, 0, 0)).save(f"{outdir}/adaptive-icon.png", optimize=True)
    render_logo(poppins, montserrat, 192, 192, 150, WHITE).convert("RGB").save(f"{outdir}/favicon.png", optimize=True)
    print("rendered brand assets into", outdir)


if __name__ == "__main__":
    main()
