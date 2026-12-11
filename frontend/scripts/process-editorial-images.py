from __future__ import annotations

import random
from pathlib import Path

from PIL import Image, ImageChops, ImageEnhance, ImageFilter, ImageOps


ROOT = Path(__file__).resolve().parents[1]
SOURCE_DIR = ROOT / "tmp-imagegen"
IMAGE_DIR = ROOT / "src" / "assets" / "images"
PUBLIC_DIR = ROOT / "public"


SPECS = [
    {
        "folder": "home",
        "name": "home--hero--01",
        "source": "commons/makeup-01-high.jpg",
        "ratio": (21, 9),
        "width": 2400,
        "focus": (0.54, 0.56),
        "variants": (480, 960, 1600),
    },
    {
        "folder": "home",
        "name": "home--work--01",
        "source": "commons/openverse-lens.jpg",
        "ratio": (4, 5),
        "width": 1200,
        "focus": (0.50, 0.48),
        "variants": (480, 960),
    },
    {
        "folder": "home",
        "name": "home--work--02",
        "source": "commons/Photo_studio_equipment_-_flash_and_reflectors.jpg",
        "ratio": (4, 5),
        "width": 1200,
        "focus": (0.32, 0.48),
        "variants": (480, 960),
        "zoom": 0.62,
        "grain": 0,
        "smooth": 1.2,
    },
    {
        "folder": "home",
        "name": "home--work--03",
        "source": "anchor-portrait-calm.jpg",
        "ratio": (4, 5),
        "width": 1200,
        "focus": (0.50, 0.32),
        "variants": (480, 960),
        "grain": 0,
        "smooth": 0.9,
    },
    {
        "folder": "home",
        "name": "home--work--04",
        "source": "commons/makeup-01-high.jpg",
        "ratio": (4, 5),
        "width": 1200,
        "focus": (0.58, 0.42),
        "variants": (480, 960),
    },
    {
        "folder": "home",
        "name": "home--work--05",
        "source": "anchor-portrait-editorial.jpg",
        "ratio": (4, 5),
        "width": 1200,
        "focus": (0.50, 0.34),
        "variants": (480, 960),
    },
    {
        "folder": "home",
        "name": "home--philosophy--01",
        "source": "anchor-portrait-arch.jpg",
        "ratio": (3, 4),
        "width": 1200,
        "focus": (0.50, 0.32),
        "variants": (480, 960),
        "grain": 0,
        "smooth": 0.9,
        "grain": 0,
        "smooth": 0.9,
    },
    {
        "folder": "home",
        "name": "home--service--equipment",
        "source": "commons/openverse-lens.jpg",
        "ratio": (4, 5),
        "width": 1200,
        "focus": (0.50, 0.38),
        "variants": (480, 960),
    },
    {
        "folder": "home",
        "name": "home--service--photographer",
        "source": "anchor-portrait-editorial.jpg",
        "ratio": (4, 5),
        "width": 1200,
        "focus": (0.50, 0.26),
        "variants": (480, 960),
    },
    {
        "folder": "home",
        "name": "home--service--makeup",
        "source": "commons/makeup-05.jpg",
        "ratio": (4, 5),
        "width": 1200,
        "focus": (0.64, 0.30),
        "variants": (480, 960),
    },
    {
        "folder": "defaults",
        "name": "equipment--default--camera",
        "source": "anchor-camera-studio.jpg",
        "ratio": (1, 1),
        "width": 1000,
        "focus": (0.50, 0.50),
        "variants": (480, 960),
        "blur": [(0.44, 0.23, 0.61, 0.31), (0.63, 0.41, 0.77, 0.48)],
    },
    {
        "folder": "defaults",
        "name": "equipment--default--lens",
        "source": "commons/openverse-lens.jpg",
        "ratio": (1, 1),
        "width": 1000,
        "focus": (0.50, 0.48),
        "variants": (480, 960),
    },
    {
        "folder": "defaults",
        "name": "equipment--default--lighting",
        "source": "commons/Photo_studio_equipment_-_flash_and_reflectors.jpg",
        "ratio": (1, 1),
        "width": 1000,
        "focus": (0.36, 0.50),
        "variants": (480, 960),
        "zoom": 0.62,
        "grain": 0,
        "smooth": 0.7,
    },
    {
        "folder": "defaults",
        "name": "equipment--default--studio",
        "source": "commons/Photo_studio_equipment_-_flash_and_reflectors.jpg",
        "ratio": (4, 5),
        "width": 1200,
        "focus": (0.50, 0.64),
        "variants": (480, 960),
        "zoom": 0.62,
        "grain": 0,
        "smooth": 0.7,
    },
    {
        "folder": "personnel",
        "name": "personnel--default--photographer",
        "source": "anchor-portrait-calm.jpg",
        "ratio": (3, 4),
        "width": 1200,
        "focus": (0.50, 0.26),
        "variants": (480, 960),
        "grain": 2,
        "smooth": 0.35,
    },
    {
        "folder": "personnel",
        "name": "personnel--default--photographer-work",
        "source": "commons/openverse-lens.jpg",
        "ratio": (4, 5),
        "width": 1200,
        "focus": (0.50, 0.68),
        "variants": (480, 960),
    },
    {
        "folder": "personnel",
        "name": "personnel--default--makeup",
        "source": "commons/makeup-05.jpg",
        "ratio": (3, 4),
        "width": 1200,
        "focus": (0.66, 0.26),
        "variants": (480, 960),
    },
    {
        "folder": "personnel",
        "name": "personnel--default--makeup-work",
        "source": "commons/makeup-01-high.jpg",
        "ratio": (4, 5),
        "width": 1200,
        "focus": (0.58, 0.44),
        "variants": (480, 960),
    },
    {
        "folder": "personnel",
        "name": "personnel--default--photographer-avatar",
        "source": "anchor-portrait-calm.jpg",
        "ratio": (1, 1),
        "width": 960,
        "focus": (0.50, 0.24),
        "variants": (480,),
    },
    {
        "folder": "personnel",
        "name": "personnel--default--makeup-avatar",
        "source": "commons/makeup-05.jpg",
        "ratio": (1, 1),
        "width": 960,
        "focus": (0.68, 0.24),
        "variants": (480,),
    },
    {
        "folder": "misc",
        "name": "misc--orders-empty--01",
        "source": "commons/openverse-lens.jpg",
        "ratio": (4, 3),
        "width": 1200,
        "focus": (0.50, 0.48),
        "variants": (480, 960),
    },
    {
        "folder": "misc",
        "name": "misc--login-side--01",
        "source": "anchor-portrait-arch.jpg",
        "ratio": (3, 4),
        "width": 1200,
        "focus": (0.50, 0.24),
        "variants": (480, 960),
        "grain": 2,
        "smooth": 0.35,
    },
    {
        "folder": "public",
        "name": "og--home--01",
        "source": "commons/makeup-01-high.jpg",
        "ratio": (1200, 630),
        "width": 1200,
        "focus": (0.48, 0.56),
        "variants": (),
        "public": True,
    },
    {
        "folder": "public",
        "name": "brand--share--01",
        "source": "anchor-portrait-arch.jpg",
        "ratio": (1, 1),
        "width": 1200,
        "focus": (0.50, 0.26),
        "variants": (),
        "public": True,
    },
]


def process_source(spec: dict) -> Image.Image:
    source_path = SOURCE_DIR / spec["source"]
    image = Image.open(source_path)
    image = ImageOps.exif_transpose(image).convert("RGB")

    for bounds in spec.get("blur", []):
        left, top, right, bottom = [int(value * axis) for value, axis in zip(bounds, (image.width, image.height, image.width, image.height))]
        region = image.crop((left, top, right, bottom)).filter(ImageFilter.GaussianBlur(12))
        image.paste(region, (left, top))

    image = ImageOps.grayscale(image)
    image = ImageOps.autocontrast(image, cutoff=0.22, preserve_tone=True)
    image = ImageEnhance.Brightness(image).enhance(1.04)
    image = ImageEnhance.Contrast(image).enhance(0.89)
    image = image.convert("RGB")

    target_ratio = spec["ratio"][0] / spec["ratio"][1]
    source_ratio = image.width / image.height
    focus_x, focus_y = spec.get("focus", (0.5, 0.5))
    zoom = spec.get("zoom", 1.0)

    if source_ratio > target_ratio:
        crop_height = round(image.height * zoom)
        crop_width = round(crop_height * target_ratio)
        if crop_width > image.width:
            crop_width = round(image.width * zoom)
            crop_height = round(crop_width / target_ratio)
        crop_x = round((image.width - crop_width) * focus_x)
        crop_y = round((image.height - crop_height) * focus_y)
    else:
        crop_width = round(image.width * zoom)
        crop_height = round(crop_width / target_ratio)
        if crop_height > image.height:
            crop_height = round(image.height * zoom)
            crop_width = round(crop_height * target_ratio)
        crop_x = round((image.width - crop_width) * focus_x)
        crop_y = round((image.height - crop_height) * focus_y)

    crop_x = max(0, min(crop_x, image.width - crop_width))
    crop_y = max(0, min(crop_y, image.height - crop_height))
    image = image.crop((crop_x, crop_y, crop_x + crop_width, crop_y + crop_height))

    target_width = spec["width"]
    target_height = round(target_width / target_ratio)
    image = image.resize((target_width, target_height), Image.Resampling.LANCZOS)
    smooth = spec.get("smooth", 0)
    if smooth:
        image = image.filter(ImageFilter.GaussianBlur(smooth))
    return image


def add_grain(image: Image.Image, seed: str, strength: int = 4) -> Image.Image:
    randomizer = random.Random(seed)
    samples = [randomizer.randint(128 - strength, 128 + strength) for _ in range(image.width * image.height)]
    noise = Image.new("L", image.size)
    noise.putdata(samples)
    noise = noise.convert("RGB")
    return ImageChops.add(image, noise, scale=1, offset=-128)


def save_image(image: Image.Image, destination: Path, quality: int = 85) -> None:
    destination.parent.mkdir(parents=True, exist_ok=True)
    image.save(destination, format="WEBP", quality=quality, method=6)


def main() -> None:
    for spec in SPECS:
        image = process_source(spec)
        image = add_grain(image, spec["name"], spec.get("grain", 4))
        destination = (PUBLIC_DIR if spec.get("public") else IMAGE_DIR / spec["folder"]) / f"{spec['name']}.webp"
        save_image(image, destination, spec.get("quality", 82))

        for variant_width in spec.get("variants", ()):
            target_height = round(variant_width * image.height / image.width)
            variant = image.resize((variant_width, target_height), Image.Resampling.LANCZOS)
            save_image(variant, destination.with_name(f"{spec['name']}-{variant_width}.webp"), quality=82)


if __name__ == "__main__":
    main()
