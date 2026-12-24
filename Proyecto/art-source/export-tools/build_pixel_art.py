#!/usr/bin/env python3
"""Generador del lote Pixel Art 2.5D (sin Blender) para Ajedrez RPG.

Un solo comando regenera todo el arte de unidades y atlas a partir de los maestros
originales de 32x32:

    python3 Proyecto/art-source/export-tools/build_pixel_art.py

Pasos:
1. Lee las paletas por orden de `art-source/palettes/*.json`.
2. Lee los 48 sprites originales (32x32) de `art-source/referencia/arte/` y los
   atlas originales (32x32 por celda) de `art-source/referencia/atlas_32/`.
3. Aplica realce direccional 2.5D en dos capas (luz cálida arriba-izquierda,
   sombra fría abajo-derecha con hue-shifting, borde iluminado y oclusión
   ambiental en el contorno inferior) y reescala a 64x64 con vecino más cercano.
4. Escribe los maestros editables en `art-source/pixel-masters/`.
5. Publica los PNG en `shared/src/commonMain/composeResources/drawable/` y el
   catálogo de anclajes/metadatos en `composeResources/files/catalog.json`.

Los maestros originales de 32x32 no se modifican.
"""

from __future__ import annotations

import json
import shutil
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[3]
ART_SOURCE = ROOT / "Proyecto" / "art-source"
REFERENCE_ART = ART_SOURCE / "referencia" / "arte"
REFERENCE_ATLAS = ART_SOURCE / "referencia" / "atlas_32"
PALETTES_DIR = ART_SOURCE / "palettes"
MASTERS_DIR = ART_SOURCE / "pixel-masters"
RESOURCES_DIR = ROOT / "Proyecto" / "shared" / "src" / "commonMain" / "composeResources"
DRAWABLE_DIR = RESOURCES_DIR / "drawable"
FILES_DIR = RESOURCES_DIR / "files"

ORDERS = ["onice", "alba", "raiz", "astro"]
CLASSES = ["raso", "jinete", "pesado", "lancero", "reina", "rey"]
ARMORS = ["campana", "gala"]

SOURCE_TILE = 32
TARGET_TILE = 64
ANCHOR_X = 0.5
ANCHOR_Y = 0.90  # centro inferior de la peana normalizado en el lienzo 64x64

# Realce direccional 2.5D: conserva el pixel art original y añade un contorno
# iluminado/oscurizado, un bisel interior y una segunda capa de oclusión ambiental.
HIGHLIGHT_STRENGTH = 0.44
SHADOW_STRENGTH = 0.40
RIM_LIGHT_STRENGTH = 0.22
RIM_SHADOW_STRENGTH = 0.24
INNER_LAYER_STRENGTH = 0.16

# Atlas de retratos y panoramas: no se modifican, solo se catalogan.
STATIC_ATLASES = {
    "line_faces": {"file": "drawable/line_faces.png", "width": 1774, "height": 887, "columns": 4, "rows": 2, "inset": 6},
    "officer_faces": {"file": "drawable/officer_faces.png", "width": 1774, "height": 887, "columns": 4, "rows": 2, "inset": 6},
    "realm_views": {"file": "drawable/realm_views.png", "width": 1536, "height": 1024, "columns": 1, "rows": 4, "inset": 3},
}


def hex_rgb(value: str) -> tuple[int, int, int]:
    value = value.lstrip("#")
    return int(value[0:2], 16), int(value[2:4], 16), int(value[4:6], 16)


def blend(color: tuple[int, int, int], target: tuple[int, int, int], amount: float) -> tuple[int, int, int]:
    return tuple(int(round(color[i] * (1.0 - amount) + target[i] * amount)) for i in range(3))


def load_palettes() -> dict[str, dict]:
    palettes: dict[str, dict] = {}
    for order in ORDERS:
        data = json.loads((PALETTES_DIR / f"{order}.json").read_text(encoding="utf-8"))
        data["_highlight"] = hex_rgb(data["highlight"])
        data["_shadow"] = hex_rgb(data["shadow"])
        palettes[order] = data
    return palettes


def enhance_tile(tile: Image.Image, palette: dict) -> Image.Image:
    """Realza una celda de 32x32 y la devuelve a 64x64 RGBA sin tocar los contornos."""
    source = tile.convert("RGBA")
    if source.size != (SOURCE_TILE, SOURCE_TILE):
        raise ValueError(f"Se esperaba una celda de {SOURCE_TILE}x{SOURCE_TILE}, recibido {source.size}")

    highlighted = source.resize((TARGET_TILE, TARGET_TILE), Image.Resampling.NEAREST)
    pixels = highlighted.load()
    size = TARGET_TILE

    def opaque(x: int, y: int) -> bool:
        return 0 <= x < size and 0 <= y < size and pixels[x, y][3] > 0

    def is_boundary(x: int, y: int) -> bool:
        if not opaque(x, y):
            return False
        return not (opaque(x - 1, y) and opaque(x + 1, y) and opaque(x, y - 1) and opaque(x, y + 1))

    light = palette["_highlight"]
    shade = palette["_shadow"]
    result = highlighted.copy()
    out = result.load()

    for y in range(size):
        for x in range(size):
            r, g, b, a = pixels[x, y]
            if a == 0:
                continue

            lit_edge = is_boundary(x, y - 1) or is_boundary(x - 1, y)
            shade_edge = is_boundary(x, y + 1) or is_boundary(x + 1, y)

            if is_boundary(x, y):
                # Contorno: luz cálida en caras superior/izquierda y sombra fría en
                # inferior/derecha, manteniendo el trazo original del sprite.
                if lit_edge and not shade_edge:
                    out[x, y] = (*blend((r, g, b), light, RIM_LIGHT_STRENGTH), a)
                elif shade_edge and not lit_edge:
                    out[x, y] = (*blend((r, g, b), shade, RIM_SHADOW_STRENGTH), a)
                continue

            if lit_edge and not shade_edge:
                out[x, y] = (*blend((r, g, b), light, HIGHLIGHT_STRENGTH), a)
                continue
            if shade_edge and not lit_edge:
                out[x, y] = (*blend((r, g, b), shade, SHADOW_STRENGTH), a)
                continue

            # Segunda capa a 2 px del borde: refuerza el volumen sin tocar el dibujo.
            lit_inner = is_boundary(x - 2, y) or is_boundary(x, y - 2)
            shade_inner = is_boundary(x + 2, y) or is_boundary(x, y + 2)
            if shade_inner and not lit_inner and not lit_edge:
                out[x, y] = (*blend((r, g, b), shade, INNER_LAYER_STRENGTH), a)
            elif lit_inner and not shade_inner and not shade_edge:
                out[x, y] = (*blend((r, g, b), light, INNER_LAYER_STRENGTH), a)
    return result


def write_png(image: Image.Image, master_path: Path, publish_path: Path) -> None:
    master_path.parent.mkdir(parents=True, exist_ok=True)
    publish_path.parent.mkdir(parents=True, exist_ok=True)
    image.save(master_path, format="PNG", optimize=True)
    shutil.copyfile(master_path, publish_path)


def build_sprites(palettes: dict[str, dict]) -> list[dict]:
    entries: list[dict] = []
    for order in ORDERS:
        palette = palettes[order]
        for soldier_class in CLASSES:
            for armor in ARMORS:
                name = f"{order}_{soldier_class}_{armor}.png"
                source_path = REFERENCE_ART / name
                if not source_path.is_file():
                    raise FileNotFoundError(f"Falta el maestro original: {source_path}")
                with Image.open(source_path) as source:
                    enhanced = enhance_tile(source, palette)
                write_png(enhanced, MASTERS_DIR / name, DRAWABLE_DIR / name)
                entries.append({
                    "id": f"{order}_{soldier_class}_{armor}",
                    "order": order,
                    "soldierClass": soldier_class,
                    "armor": armor,
                    "file": f"drawable/{name}",
                    "width": TARGET_TILE,
                    "height": TARGET_TILE,
                    "anchor": {"x": ANCHOR_X, "y": ANCHOR_Y},
                })
    return entries


def build_atlas(
    name: str,
    columns: int,
    rows: int,
    palette_for_row,
    palettes: dict[str, dict],
) -> dict:
    source_path = REFERENCE_ATLAS / f"{name}.png"
    if not source_path.is_file():
        raise FileNotFoundError(f"Falta el atlas original: {source_path}")
    with Image.open(source_path) as raw:
        source = raw.convert("RGBA")
    expected = (columns * SOURCE_TILE, rows * SOURCE_TILE)
    if source.size != expected:
        raise ValueError(f"{name}.png original mide {source.size}, se esperaba {expected}")

    atlas = Image.new("RGBA", (columns * TARGET_TILE, rows * TARGET_TILE), (0, 0, 0, 0))
    for row in range(rows):
        palette = palettes[palette_for_row(row)]
        for col in range(columns):
            tile = source.crop((
                col * SOURCE_TILE,
                row * SOURCE_TILE,
                (col + 1) * SOURCE_TILE,
                (row + 1) * SOURCE_TILE,
            ))
            atlas.paste(enhance_tile(tile, palette), (col * TARGET_TILE, row * TARGET_TILE))

    write_png(atlas, MASTERS_DIR / f"{name}.png", DRAWABLE_DIR / f"{name}.png")
    return {
        "file": f"drawable/{name}.png",
        "width": columns * TARGET_TILE,
        "height": rows * TARGET_TILE,
        "columns": columns,
        "rows": rows,
        "tile": TARGET_TILE,
    }


def write_catalog(palettes: dict[str, dict], sprites: list[dict], atlases: dict) -> None:
    orders = {}
    for order in ORDERS:
        palette = {k: v for k, v in palettes[order].items() if not k.startswith("_")}
        orders[order] = palette

    catalog = {
        "schemaVersion": 2,
        "artStyle": "pixel-art-2.5d-sin-blender",
        "unitSize": {"width": TARGET_TILE, "height": TARGET_TILE},
        "anchor": {"x": ANCHOR_X, "y": ANCHOR_Y},
        "lighting": {
            "direction": "superior-izquierda",
            "highlight": "#FFE8BE",
            "shadowRebound": "#3A355E",
            "rimPixels": 2,
            "highlightStrength": HIGHLIGHT_STRENGTH,
            "shadowStrength": SHADOW_STRENGTH,
            "rimLightStrength": RIM_LIGHT_STRENGTH,
            "rimShadowStrength": RIM_SHADOW_STRENGTH,
            "ambientOcclusionPixels": 2,
        },
        "shadow": {
            "offsetX": 0.02,
            "offsetY": 0.02,
            "width": 0.56,
            "height": 0.16,
            "alpha": 0.36,
        },
        "pedestal": {
            "width": 0.54,
            "height": 0.15,
            "baseY": 0.88,
            "thickness": 0.045,
            "rimPixels": 1,
        },
        "orders": orders,
        "atlases": atlases,
        "sprites": sprites,
    }
    FILES_DIR.mkdir(parents=True, exist_ok=True)
    (FILES_DIR / "catalog.json").write_text(
        json.dumps(catalog, indent=2, ensure_ascii=False) + "\n",
        encoding="utf-8",
    )


def main() -> int:
    palettes = load_palettes()
    sprites = build_sprites(palettes)
    atlases = {
        "line_units": build_atlas(
            "line_units", columns=8, rows=8,
            palette_for_row=lambda row: ORDERS[row // 2], palettes=palettes,
        ),
        "march_units": build_atlas(
            "march_units", columns=14, rows=40,
            palette_for_row=lambda row: ORDERS[(row // 5) // 2], palettes=palettes,
        ),
        **STATIC_ATLASES,
    }
    write_catalog(palettes, sprites, atlases)
    catalog = FILES_DIR / "catalog.json"
    print(
        f"OK: {len(sprites)} sprites 64x64, 2 atlas 2.5D regenerados y "
        f"{len(atlases)} atlas catalogados. Catálogo: {catalog.relative_to(ROOT)}"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
