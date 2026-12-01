"""FF-18: the Doro launcher icon's foreground and monochrome layers, cut from the owner's picture (DEC-119 (7), (12)).

Built in for the owner's phone only, never published: the APK is never distributed and the repository stays private.
Before any publishing, every piece of the Doro icon is removed from the tree and from the git history (DEC-119 (7)):
    this generator, dev/icons/make_doro_icon.py;
    the ten layers it writes, app/src/main/res/mipmap-<density>/ic_launcher_doro_{foreground,monochrome}.png;
    the adaptive icon and its round twin, app/src/main/res/mipmap-anydpi/ic_launcher_doro{,_round}.xml;
    the ic_launcher_doro_background color in app/src/main/res/values/colors.xml;
    their oracle, app/src/test/java/com/doro/organizer/ui/theme/DoroIconArtTest.kt (testing.md I-80);
    the doroIconSource unit-test input in app/build.gradle.kts (a missing input file fails every unit-test task);
    the picture, docs/images/doro.png.

Run with an isolated interpreter that has Pillow and NumPy:
    python -I dev/icons/make_doro_icon.py

Reads docs/images/doro.png and exits without writing anything unless it is the measured picture: 768 x 768, fully
opaque, SHA-256 PICTURE_SHA256 (the crop below was measured on that file). Writes, for each launcher density, into
app/src/main/res/mipmap-<density>/:
    ic_launcher_doro_foreground.png   the 108 dp foreground: the picture, transparent outside it
    ic_launcher_doro_monochrome.png   the 108 dp themed-icon layer: black, alpha = the picture's ink lines
testing.md I-80 (DoroIconArtTest) checks the written layers against the picture.
"""
from __future__ import annotations

import hashlib
import io
import sys
from pathlib import Path

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
PICTURE = ROOT / "docs" / "images" / "doro.png"
RES = ROOT / "app" / "src" / "main" / "res"

PICTURE_SIZE = (768, 768)
PICTURE_SHA256 = "1a60fd52abf9c3a384c60c5d1aced12e66518ee45006c0b611c07f84c80b8fd3"

# The owner's crop B of X-11 (DEC-119 (12)): the 108 dp layer is the source square (-136, -124)-(872, 884): 1008 px,
# 1 dp = 9.33 source px. Its 72 dp visible square (32, 44)-(704, 716) lies inside the picture and at least 32 px from
# its edges: on an edge, resizing would blend in the transparent outside and leave a faint pale line in the icon.
# Its 66 dp safe circle (centre (368, 380), radius 308 px) holds both eyes with their lash and lid tips and the mouth.
# Outside the picture the layer is transparent, so the white background layer (@color/ic_launcher_doro_background)
# shows there, only inside the hidden outer 18 dp band.
SIDE = 1008
OFFSET = (136, 124)  # where the picture's (0, 0) lies on the layer
CLEAR = (255, 255, 255, 0)

# Monochrome alpha from the Rec. 601 luma of the sRGB values: full at Y <= 60, none at Y >= 110. It keeps every ink
# mark at full strength and leaves out the irises (Y >= 120), the pink hair and the skin, so the eyes stay empty
# (DEC-119 (11)(c)).
INK_FULL, INK_NONE = 60.0, 110.0

DENSITIES = {"mdpi": 108, "hdpi": 162, "xhdpi": 216, "xxhdpi": 324, "xxxhdpi": 432}


def load_picture() -> Image.Image:
    data = PICTURE.read_bytes()
    digest = hashlib.sha256(data).hexdigest()
    if digest != PICTURE_SHA256:
        sys.exit(f"{PICTURE}: SHA-256 {digest}, expected {PICTURE_SHA256}; nothing written")
    picture = Image.open(io.BytesIO(data))  # the hashed bytes, not a second read of the file
    picture.load()
    if picture.size != PICTURE_SIZE:
        sys.exit(f"{PICTURE}: {picture.size[0]} x {picture.size[1]}, expected 768 x 768; nothing written")
    rgba = picture.convert("RGBA")
    if rgba.getchannel("A").getextrema() != (255, 255):
        sys.exit(f"{PICTURE}: not fully opaque; nothing written")
    return rgba


def foreground_layer(picture: Image.Image) -> Image.Image:
    canvas = Image.new("RGBA", (SIDE, SIDE), CLEAR)
    canvas.paste(picture, OFFSET)
    return canvas


def monochrome_alpha(picture: Image.Image) -> Image.Image:
    rgb = np.asarray(picture.convert("RGB"), dtype=np.float64)
    luma = 0.299 * rgb[..., 0] + 0.587 * rgb[..., 1] + 0.114 * rgb[..., 2]
    ink = np.clip((INK_NONE - luma) / (INK_NONE - INK_FULL), 0.0, 1.0)
    canvas = Image.new("L", (SIDE, SIDE), 0)
    canvas.paste(Image.fromarray(np.round(ink * 255).astype(np.uint8), "L"), OFFSET)
    return canvas


def monochrome(alpha: Image.Image, size: int) -> Image.Image:
    layer = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    layer.putalpha(alpha.resize((size, size), Image.Resampling.LANCZOS))
    return layer


def main() -> None:
    picture = load_picture()
    foreground = foreground_layer(picture)
    alpha = monochrome_alpha(picture)
    total = 0
    for density, size in DENSITIES.items():
        folder = RES / f"mipmap-{density}"
        folder.mkdir(exist_ok=True)
        layers = {
            "ic_launcher_doro_foreground.png": foreground.resize((size, size), Image.Resampling.LANCZOS),
            "ic_launcher_doro_monochrome.png": monochrome(alpha, size),
        }
        for name, image in layers.items():
            path = folder / name
            image.save(path, optimize=True)
            total += path.stat().st_size
    print(f"wrote {2 * len(DENSITIES)} layers, {total} bytes")


if __name__ == "__main__":
    main()
