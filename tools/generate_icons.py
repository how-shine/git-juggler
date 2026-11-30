"""Generate Git Juggler app icons from the source PNG.

Usage:
    python tools/generate_icons.py <source.png>

Outputs:
    desktopApp/icons/app_icon_source.png   (copied source)
    desktopApp/icons/app_icon_1024.png     (master, transparent)
    desktopApp/icons/app_icon.png          (512, Linux)
    desktopApp/icons/app_icon.ico          (Windows)
    desktopApp/icons/app_icon.icns         (macOS)
    desktopApp/src/main/resources/app_icon.png (window icon)
    build/icon-preview.png                 (visual check)
"""

from __future__ import annotations

import io
import shutil
import struct
import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

REPO = Path(__file__).resolve().parents[1]
ICON_DIR = REPO / "desktopApp" / "icons"
RES_DIR = REPO / "desktopApp" / "src" / "main" / "resources"
PREVIEW = REPO / "build" / "icon-preview.png"

CANVAS = 1024
LOGO_HEIGHT = 0.91    # 透明背景，留出适度呼吸边距
ALPHA_CUTOFF = 32


def load_logo(path: Path) -> Image.Image:
    image = Image.open(path).convert("RGBA")
    alpha = image.getchannel("A")
    mask = alpha.point(lambda value: 255 if value > ALPHA_CUTOFF else 0)
    bbox = mask.getbbox()
    if bbox is None:
        raise SystemExit("source image is fully transparent")
    return image.crop(bbox)


def make_master(logo: Image.Image) -> Image.Image:
    canvas = Image.new("RGBA", (CANVAS, CANVAS), (0, 0, 0, 0))

    target_height = int(CANVAS * LOGO_HEIGHT)
    scale = target_height / logo.height
    target_width = max(1, int(logo.width * scale))
    scaled = logo.resize((target_width, target_height), Image.LANCZOS)
    position = ((CANVAS - target_width) // 2, (CANVAS - target_height) // 2)
    canvas.alpha_composite(scaled, position)
    return canvas


def png_bytes(image: Image.Image) -> bytes:
    buffer = io.BytesIO()
    image.save(buffer, format="PNG", optimize=True)
    return buffer.getvalue()


def write_icns(master: Image.Image, path: Path) -> None:
    # macOS accepts PNG payloads for these types.
    sizes = [
        (b"icp4", 16),
        (b"icp5", 32),
        (b"icp6", 64),
        (b"ic07", 128),
        (b"ic08", 256),
        (b"ic09", 512),
        (b"ic10", 1024),
        (b"ic11", 32),
        (b"ic12", 64),
        (b"ic13", 256),
        (b"ic14", 512),
    ]
    body = b""
    for icon_type, size in sizes:
        data = png_bytes(master.resize((size, size), Image.LANCZOS))
        body += icon_type + struct.pack(">I", len(data) + 8) + data
    path.write_bytes(b"icns" + struct.pack(">I", len(body) + 8) + body)


def make_preview(master: Image.Image, path: Path) -> None:
    sizes = [16, 24, 32, 48, 64, 128, 256]
    backgrounds = [(250, 250, 247), (18, 18, 18)]
    width = 1240
    row_height = 340
    image = Image.new("RGB", (width, row_height * 2), backgrounds[0])
    draw = ImageDraw.Draw(image)
    try:
        font = ImageFont.load_default(size=13)
    except TypeError:
        font = ImageFont.load_default()

    for row, background in enumerate(backgrounds):
        top = row * row_height
        draw.rectangle((0, top, width, top + row_height), fill=background)
        text_color = (60, 60, 60) if sum(background) > 400 else (220, 220, 220)
        x = 40
        for size in sizes:
            icon = master.resize((size, size), Image.LANCZOS)
            y = top + 40 + (256 - size) // 2
            image.paste(icon, (x, y), icon)
            draw.text((x, top + 310), f"{size}px", fill=text_color, font=font)
            x += size + 55
    path.parent.mkdir(parents=True, exist_ok=True)
    image.save(path)


def main() -> None:
    if len(sys.argv) < 2:
        raise SystemExit("usage: python tools/generate_icons.py <source.png>")

    source = Path(sys.argv[1])
    ICON_DIR.mkdir(parents=True, exist_ok=True)
    RES_DIR.mkdir(parents=True, exist_ok=True)

    shutil_source = ICON_DIR / "app_icon_source.png"
    if source.resolve() != shutil_source.resolve():
        shutil.copyfile(source, shutil_source)
    logo = load_logo(shutil_source)
    master = make_master(logo)

    master.save(ICON_DIR / "app_icon_1024.png", optimize=True)
    master.resize((512, 512), Image.LANCZOS).save(ICON_DIR / "app_icon.png", optimize=True)
    master.save(
        ICON_DIR / "app_icon.ico",
        format="ICO",
        sizes=[(16, 16), (24, 24), (32, 32), (48, 48), (64, 64), (128, 128), (256, 256)],
    )
    write_icns(master, ICON_DIR / "app_icon.icns")
    master.resize((256, 256), Image.LANCZOS).save(RES_DIR / "app_icon.png", optimize=True)
    make_preview(master, PREVIEW)

    print("logo source size:", logo.size)
    print("wrote:", ICON_DIR / "app_icon_1024.png")
    print("wrote:", ICON_DIR / "app_icon.png")
    print("wrote:", ICON_DIR / "app_icon.ico")
    print("wrote:", ICON_DIR / "app_icon.icns")
    print("wrote:", RES_DIR / "app_icon.png")
    print("preview:", PREVIEW)


if __name__ == "__main__":
    main()
