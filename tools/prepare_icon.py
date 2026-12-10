"""Prepare the launcher icon from a real, public-domain bağlama photograph."""

from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter, ImageOps, PngImagePlugin

ROOT = Path(__file__).resolve().parent.parent
SOURCE = ROOT / "assets" / "baglama-original.jpg"
PHOTO_URL = "https://commons.wikimedia.org/wiki/File:Baglama_turc_manche_long.jpg"

image = Image.open(SOURCE).convert("RGBA")
# Trace the photographed instrument, excluding the cloth and cast shadow.
outline = [
    (10, 92), (19, 91), (29, 97), (36, 95), (41, 102), (158, 125),
    (183, 105), (208, 86), (237, 75), (272, 67), (307, 66), (346, 69),
    (380, 78), (404, 94), (422, 119), (432, 150), (434, 180),
    (425, 207), (405, 231), (379, 251), (347, 267), (322, 275),
    (295, 268), (267, 254), (240, 237), (216, 216), (194, 195),
    (178, 175), (166, 153), (159, 143), (42, 115), (38, 124), (29, 125),
    (24, 119), (20, 111), (13, 107), (10, 102),
]
mask = Image.new("L", (image.width * 4, image.height * 4))
ImageDraw.Draw(mask).polygon([(x * 4, y * 4) for x, y in outline], fill=255)
mask = mask.resize(image.size, Image.Resampling.LANCZOS)
image.putalpha(mask)
image = ImageOps.mirror(image).rotate(32, Image.Resampling.BICUBIC, expand=True)
image = image.crop(image.getbbox())
scale = 620 / max(image.size)
image = image.resize((round(image.width * scale), round(image.height * scale)), Image.Resampling.LANCZOS)
# Adaptive launcher masks show the central 72/108 of the foreground. Keep
# every opaque instrument pixel within that circle, including the headstock.
alpha = image.getchannel("A")
radius = max(
    ((x - image.width / 2) ** 2 + (y - image.height / 2) ** 2) ** 0.5
    for y in range(image.height)
    for x in range(image.width)
    if alpha.getpixel((x, y)) > 96
)
if radius > 320:
    factor = 320 / radius
    image = image.resize((round(image.width * factor), round(image.height * factor)), Image.Resampling.LANCZOS)

foreground = Image.new("RGBA", (1024, 1024))
origin = ((1024 - image.width) // 2, (1024 - image.height) // 2)
shadow = Image.new("RGBA", foreground.size)
shadow.paste((0, 0, 0, 105), (origin[0] + 8, origin[1] + 14), image.getchannel("A"))
foreground.alpha_composite(shadow.filter(ImageFilter.GaussianBlur(9)))
foreground.alpha_composite(image, origin)

metadata = PngImagePlugin.PngInfo()
metadata.add_text("Author", "JX Bardant")
metadata.add_text("Source", PHOTO_URL)
metadata.add_text("License", "Public domain; released by the photographer")
metadata.add_text("Changes", "Background removed, mirrored, rotated, resized, shadow added")
destination = ROOT / "app" / "src" / "main" / "res" / "drawable-nodpi"
destination.mkdir(parents=True, exist_ok=True)
foreground.save(destination / "baglama_photo.png", pnginfo=metadata, optimize=True)

preview = Image.new("RGBA", (1024, 1024), "#17181C")
preview.alpha_composite(foreground)
preview.convert("RGB").save(ROOT / "assets" / "baglama-icon.png", pnginfo=metadata, optimize=True)
print("Real-photo launcher icon prepared.")
