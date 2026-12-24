#!/usr/bin/env python3
"""Validador de recursos gráficos para Ajedrez RPG (Plan 2.5D Pixel Art sin Blender).

Comprueba:
1. Existencia de los 48 sprites base 2.5D (4 órdenes × 6 clases × 2 uniformes) en 64×64 RGBA.
2. Que la producción coincida byte a byte con los maestros de `art-source/pixel-masters/`.
3. Dimensiones exactas y canal alfa de los atlas `line_units.png` y `march_units.png` (celdas 64×64).
4. Dimensiones y presencia de los atlas de retratos y fondos (`line_faces`, `officer_faces`, `realm_views`).
5. Coherencia del catálogo `composeResources/files/catalog.json` con los archivos y paletas reales.
6. Genera un resumen JSON de inventario y peso total de recursos en `catalog_audit.json`.
"""

from __future__ import annotations

import json
import sys
from pathlib import Path

from PIL import Image

ORDERS = ["onice", "alba", "raiz", "astro"]
CLASSES = ["raso", "jinete", "pesado", "lancero", "reina", "rey"]
ARMORS = ["campana", "gala"]

SPRITE_SIZE = (64, 64)
ANCHOR = {"x": 0.5, "y": 0.90}

ATLAS_SPECS = {
    "line_units.png": {"size": (512, 512), "require_alpha": True, "tile": 64},
    "march_units.png": {"size": (896, 2560), "require_alpha": True, "tile": 64},
    "line_faces.png": {"size": (1774, 887), "require_alpha": False, "tile": None},
    "officer_faces.png": {"size": (1774, 887), "require_alpha": False, "tile": None},
    "realm_views.png": {"size": (1536, 1024), "require_alpha": False, "tile": None},
}


def validate_resources(res_dir: Path, masters_dir: Path, catalog_path: Path) -> tuple[list[str], dict]:
    errors: list[str] = []
    sprite_entries: list[dict] = []
    total_bytes = 0

    for order in ORDERS:
        for cls in CLASSES:
            for armor in ARMORS:
                filename = f"{order}_{cls}_{armor}.png"
                path = res_dir / filename
                if not path.is_file():
                    errors.append(f"Falta sprite base: {filename}")
                    continue
                size_bytes = path.stat().st_size
                total_bytes += size_bytes
                with Image.open(path) as img:
                    if img.size != SPRITE_SIZE:
                        errors.append(f"Dimensión inesperada en {filename}: {img.size} (esperado {SPRITE_SIZE})")
                    if img.mode != "RGBA":
                        errors.append(f"Modo sin canal alfa en {filename}: {img.mode}")
                    else:
                        alpha_extrema = img.getextrema()[3]
                        if alpha_extrema[1] == 0:
                            errors.append(f"Sprite completamente transparente: {filename}")
                        for xy in ((0, 0), (63, 0), (0, 63), (63, 63)):
                            if img.getpixel(xy)[3] != 0:
                                errors.append(f"Esquina opaca {xy} en {filename}")
                master = masters_dir / filename
                if not master.is_file():
                    errors.append(f"Falta maestro pixel-art: {filename}")
                elif master.read_bytes() != path.read_bytes():
                    errors.append(f"El recurso publicado difiere del maestro: {filename}")
                sprite_entries.append({
                    "id": f"{order}_{cls}_{armor}",
                    "file": filename,
                    "width": SPRITE_SIZE[0],
                    "height": SPRITE_SIZE[1],
                    "anchor": ANCHOR,
                    "bytes": size_bytes,
                })

    atlas_entries: list[dict] = []
    for filename, spec in ATLAS_SPECS.items():
        path = res_dir / filename
        if not path.is_file():
            errors.append(f"Falta atlas: {filename}")
            continue
        size_bytes = path.stat().st_size
        total_bytes += size_bytes
        with Image.open(path) as img:
            if img.size != spec["size"]:
                errors.append(f"Dimensión inesperada en {filename}: {img.size} (esperado {spec['size']})")
            if spec["require_alpha"] and img.mode != "RGBA":
                errors.append(f"Atlas {filename} requiere canal alfa RGBA, tiene {img.mode}")
            atlas_entries.append({
                "file": filename,
                "width": img.size[0],
                "height": img.size[1],
                "mode": img.mode,
                "tile": spec["tile"],
                "bytes": size_bytes,
            })
            if spec["tile"] is not None:
                tile = spec["tile"]
                if img.size[0] % tile != 0 or img.size[1] % tile != 0:
                    errors.append(f"El atlas {filename} no es múltiplo de {tile} px")
                else:
                    for ty in range(0, img.size[1], tile):
                        for tx in range(0, img.size[0], tile):
                            corner = img.getpixel((tx, ty))
                            if len(corner) == 4 and corner[3] != 0:
                                errors.append(f"Celda con esquina opaca en {filename} ({tx},{ty})")
                                break
                        else:
                            continue
                        break
        if spec["tile"] is not None:
            master = masters_dir / filename
            if not master.is_file():
                errors.append(f"Falta maestro de atlas: {filename}")
            elif master.read_bytes() != path.read_bytes():
                errors.append(f"El atlas publicado difiere del maestro: {filename}")

    catalog_errors, catalog_summary = validate_catalog(catalog_path, res_dir)
    errors.extend(catalog_errors)

    report = {
        "schemaVersion": 2,
        "artStyle": "pixel-art-2.5d-sin-blender",
        "unitSize": {"width": SPRITE_SIZE[0], "height": SPRITE_SIZE[1]},
        "anchor": ANCHOR,
        "spriteCount": len(sprite_entries),
        "atlasCount": len(atlas_entries),
        "totalResourceBytes": total_bytes,
        "atlases": atlas_entries,
        "sprites": sprite_entries,
        "catalog": catalog_summary,
    }
    return errors, report


def validate_catalog(catalog_path: Path, res_dir: Path) -> tuple[list[str], dict]:
    errors: list[str] = []
    summary: dict = {}
    if not catalog_path.is_file():
        return [f"Falta catálogo: {catalog_path}"], summary

    try:
        catalog = json.loads(catalog_path.read_text(encoding="utf-8"))
    except json.JSONDecodeError as exc:
        return [f"Catálogo JSON inválido: {exc}"], summary

    if catalog.get("schemaVersion") != 2:
        errors.append(f"schemaVersion inesperado en catálogo: {catalog.get('schemaVersion')}")
    if catalog.get("unitSize") != {"width": 64, "height": 64}:
        errors.append(f"unitSize inesperado en catálogo: {catalog.get('unitSize')}")
    anchor = catalog.get("anchor", {})
    if abs(float(anchor.get("x", -1)) - ANCHOR["x"]) > 1e-6 or abs(float(anchor.get("y", -1)) - ANCHOR["y"]) > 1e-6:
        errors.append(f"Anclaje inesperado en catálogo: {anchor}")
    if set(catalog.get("orders", {}).keys()) != set(ORDERS):
        errors.append("El catálogo no contiene exactamente las cuatro órdenes")

    expected_ids = {
        f"{order}_{cls}_{armor}"
        for order in ORDERS for cls in CLASSES for armor in ARMORS
    }
    catalog_ids = {entry.get("id") for entry in catalog.get("sprites", [])}
    if catalog_ids != expected_ids:
        errors.append(f"IDs del catálogo incompletos o extra: {sorted(catalog_ids ^ expected_ids)}")

    for entry in catalog.get("sprites", []):
        resource = res_dir / f"{entry.get('id')}.png"
        if not resource.is_file():
            errors.append(f"El catálogo referencia un sprite inexistente: {entry.get('id')}")
            continue
        with Image.open(resource) as img:
            if img.size != (entry.get("width"), entry.get("height")):
                errors.append(f"Metadatos de tamaño desactualizados para {entry.get('id')}")
        if entry.get("file") != f"drawable/{entry.get('id')}.png":
            errors.append(f"Ruta de sprite inesperada en catálogo: {entry.get('id')}")

    for name, info in catalog.get("atlases", {}).items():
        expected = ATLAS_SPECS.get(f"{name}.png")
        if expected is None:
            errors.append(f"Atlas desconocido en catálogo: {name}")
            continue
        if (info.get("width"), info.get("height")) != expected["size"]:
            errors.append(f"Dimensiones de atlas incorrectas en catálogo: {name}")

    summary = {
        "schemaVersion": catalog.get("schemaVersion"),
        "artStyle": catalog.get("artStyle"),
        "orders": sorted(catalog.get("orders", {}).keys()),
        "spriteEntries": len(catalog.get("sprites", [])),
        "atlasEntries": len(catalog.get("atlases", {})),
    }
    return errors, summary


def main() -> int:
    repo_root = Path(__file__).resolve().parents[3]
    res_dir = repo_root / "Proyecto" / "shared" / "src" / "commonMain" / "composeResources" / "drawable"
    masters_dir = repo_root / "Proyecto" / "art-source" / "pixel-masters"
    catalog_path = (
        repo_root / "Proyecto" / "shared" / "src" / "commonMain" /
        "composeResources" / "files" / "catalog.json"
    )
    if not res_dir.is_dir():
        print(f"No existe el directorio de recursos: {res_dir}", file=sys.stderr)
        return 1

    errors, report = validate_resources(res_dir, masters_dir, catalog_path)
    if errors:
        for err in errors:
            print(f"ERROR: {err}", file=sys.stderr)
        return 1

    out_path = repo_root / "Proyecto" / "art-source" / "export-tools" / "catalog_audit.json"
    out_path.write_text(json.dumps(report, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    print(
        f"OK: {report['spriteCount']} sprites 64x64 + {report['atlasCount']} atlas validados "
        f"({report['totalResourceBytes'] / (1024 * 1024):.2f} MiB) y catálogo coherente. "
        f"Reporte en {out_path}"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
