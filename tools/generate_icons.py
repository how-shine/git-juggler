"""Generate Git Juggler app icons from the SVG source.

Usage:
    python tools/generate_icons.py [source.svg]

Default source: desktopApp/icons/app_icon_source.svg

The SVG is first rasterized to desktopApp/icons/app_icon_source.png, using the
first available rasterizer:
    1. cairosvg (Python package)
    2. rsvg-convert
    3. inkscape
    4. ImageMagick (magick / convert)
    5. headless Chrome / Edge / Chromium

Outputs:
    desktopApp/icons/app_icon_source.png   (rasterized source, transparent)
    desktopApp/icons/app_icon_1024.png     (master, transparent)
    desktopApp/icons/app_icon.png          (512, Linux)
    desktopApp/icons/app_icon.ico          (Windows)
    desktopApp/icons/app_icon.icns         (macOS)
    desktopApp/src/main/resources/app_icon.png (window icon)
    build/icon-preview.png                 (visual check)
"""

from __future__ import annotations

import io
import os
import shutil
import struct
import subprocess
import sys
import tempfile
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

REPO = Path(__file__).resolve().parents[1]
ICON_DIR = REPO / "desktopApp" / "icons"
RES_DIR = REPO / "desktopApp" / "src" / "main" / "resources"
PREVIEW = REPO / "build" / "icon-preview.png"

DEFAULT_SOURCE = ICON_DIR / "app_icon_source.svg"
SOURCE_PNG = ICON_DIR / "app_icon_source.png"

CANVAS = 1024
RASTER_SIZE = 1024
LOGO_HEIGHT = 0.91    # 透明背景，留出适度呼吸边距
ALPHA_CUTOFF = 32


# ----------------------------------------------------------------------
# SVG 光栅化
# ----------------------------------------------------------------------

def _run(command: list[str]) -> None:
    subprocess.run(command, check=True, capture_output=True)


def _chrome_candidates() -> list[str]:
    candidates: list[str] = []

    env = os.environ.get("GJ_CHROME")
    if env:
        candidates.append(env)

    if sys.platform.startswith("win"):
        local = os.environ.get("LOCALAPPDATA", "")
        candidates += [
            r"C:\Program Files\Google\Chrome\Application\chrome.exe",
            r"C:\Program Files (x86)\Google\Chrome\Application\chrome.exe",
            r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe",
            r"C:\Program Files\Microsoft\Edge\Application\msedge.exe",
            os.path.join(local, r"Google\Chrome\Application\chrome.exe"),
            os.path.join(local, r"Microsoft\Edge\Application\msedge.exe"),
        ]
    elif sys.platform == "darwin":
        candidates += [
            "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome",
            "/Applications/Microsoft Edge.app/Contents/MacOS/Microsoft Edge",
            "/Applications/Chromium.app/Contents/MacOS/Chromium",
        ]
    else:
        candidates += ["google-chrome", "google-chrome-stable", "chromium", "chromium-browser", "microsoft-edge"]

    return [c for c in candidates if c and (os.path.isabs(c) is False or os.path.exists(c))]


def _rasterize_with_browser(svg: Path, out: Path) -> bool:
    """用无头浏览器把 SVG 渲染成指定尺寸的透明 PNG。"""
    for browser in _chrome_candidates():
        html = svg.parent / ".icon-render.html"
        profile = Path(tempfile.mkdtemp(prefix="gj-icon-"))
        try:
            html.write_text(
                "<!doctype html><meta charset=\"utf-8\">"
                "<style>html,body{margin:0;padding:0;background:transparent;overflow:hidden}"
                f"img{{display:block;width:{RASTER_SIZE}px;height:{RASTER_SIZE}px}}</style>"
                f"<img src=\"{svg.name}\" alt=\"\">",
                encoding="utf-8",
            )
            _run([
                browser,
                "--headless=new",
                "--disable-gpu",
                "--hide-scrollbars",
                "--no-first-run",
                "--no-default-browser-check",
                f"--user-data-dir={profile}",
                "--force-device-scale-factor=1",
                "--default-background-color=00000000",
                f"--window-size={RASTER_SIZE},{RASTER_SIZE}",
                f"--screenshot={out}",
                html.resolve().as_uri(),
            ])
        except Exception:
            continue
        finally:
            html.unlink(missing_ok=True)
            shutil.rmtree(profile, ignore_errors=True)

        if out.is_file():
            return True
    return False


def rasterize_svg(svg: Path, out: Path) -> str:
    """把 SVG 渲染为 PNG，返回使用的渲染器名称。"""
    out.parent.mkdir(parents=True, exist_ok=True)
    out.unlink(missing_ok=True)

    # 1. cairosvg（纯 Python 调用，质量最好）
    try:
        import cairosvg  # type: ignore

        cairosvg.svg2png(
            url=str(svg),
            write_to=str(out),
            output_width=RASTER_SIZE,
            output_height=RASTER_SIZE,
        )
        if out.is_file():
            return "cairosvg"
    except Exception:
        pass

    # 2. rsvg-convert
    try:
        _run(["rsvg-convert", "-w", str(RASTER_SIZE), "-h", str(RASTER_SIZE), "-o", str(out), str(svg)])
        if out.is_file():
            return "rsvg-convert"
    except Exception:
        pass

    # 3. inkscape（新版本 --export-filename，旧版本 --export-png）
    for args in (
        ["inkscape", str(svg), "--export-type=png", f"--export-filename={out}",
         f"--export-width={RASTER_SIZE}", f"--export-height={RASTER_SIZE}"],
        ["inkscape", str(svg), f"--export-png={out}",
         f"--export-width={RASTER_SIZE}", f"--export-height={RASTER_SIZE}"],
    ):
        try:
            _run(args)
            if out.is_file():
                return "inkscape"
        except Exception:
            pass

    # 4. ImageMagick（7 用 magick，6 用 convert）
    for command in ("magick", "convert"):
        try:
            _run([command, "-background", "none", str(svg),
                  "-resize", f"{RASTER_SIZE}x{RASTER_SIZE}", str(out)])
            if out.is_file():
                return command
        except Exception:
            pass

    # 5. 无头浏览器
    if _rasterize_with_browser(svg, out):
        return "headless browser"

    raise SystemExit(
        "无法渲染 SVG：请安装 cairosvg（pip install cairosvg）、rsvg-convert、Inkscape，"
        "或本机的 Chrome / Edge。"
    )


# ----------------------------------------------------------------------
# 图标生成
# ----------------------------------------------------------------------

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
            draw.text((x, top + 310), f"{size}px", font=font, fill=text_color)
            x += size + 55
    path.parent.mkdir(parents=True, exist_ok=True)
    image.save(path)


def main() -> None:
    source = Path(sys.argv[1]) if len(sys.argv) > 1 else DEFAULT_SOURCE
    if not source.is_file():
        raise SystemExit(f"source not found: {source}")

    ICON_DIR.mkdir(parents=True, exist_ok=True)
    RES_DIR.mkdir(parents=True, exist_ok=True)

    if source.suffix.lower() == ".svg":
        renderer = rasterize_svg(source, SOURCE_PNG)
        print("rasterized with:", renderer)
    else:
        if source.resolve() != SOURCE_PNG.resolve():
            shutil.copyfile(source, SOURCE_PNG)

    logo = load_logo(SOURCE_PNG)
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
    print("wrote:", ICON_DIR / "app_icon_source.png")
    print("wrote:", ICON_DIR / "app_icon_1024.png")
    print("wrote:", ICON_DIR / "app_icon.png")
    print("wrote:", ICON_DIR / "app_icon.ico")
    print("wrote:", ICON_DIR / "app_icon.icns")
    print("wrote:", RES_DIR / "app_icon.png")
    print("preview:", PREVIEW)


if __name__ == "__main__":
    main()
