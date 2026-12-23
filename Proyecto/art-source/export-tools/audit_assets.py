#!/usr/bin/env python3
"""Validador de recursos gráficos para Ajedrez RPG (Plan 2.5D Pixel Art sin Blender).

Comprueba:
1. Existencia de los 48 sprites base (4 órdenes × 6 clases × 2 uniformes) en 32×32 RGBA.
2. Dimensiones exactas y canal alfa de los atlas line_units.png y march_units.png.
3. Dimensiones y presencia de los atlas de retratos (line_faces, officer_faces) y fondos (realm_views).
4. Genera un resumen JSON de inventario y peso total de recursos.
"""

from __future__ import annotations

import json
import os
import sys
from pathlib import Path

from PIL import Image

ORDERS = ["onice", "alba", "raiz", "astro"]
CLASSES = ["raso", "jinete", "pesado", "lancero", "reina", "rey"]
ARMORS = ["campana", "gala"]

ATLAS_SPECS = {
    "line_units.png": {"size": (256, 256), "require_alpha": True},
    "march_units.png": {"size": (448, 1280), "require_alpha": True},
    "line_faces.png": {"size": (1774, 887), "require_alpha": False},
    "officer_faces.png": {"size": (1774, 887), "require_alpha": False},
    "realm_views.png": {"size": (1536, 1024), "require_alpha": False},
}


def validate_resources(res_dir: Path) -> tuple[list[str], dict]:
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
                    if img.size != (32, 32):
                        errors.append(f"Dimensión inesperada en {filename}: {img.size} (esperado 32x32)")
                    if img.mode != "RGBA":
                        errors.append(f"Modo sin canal alfa en {filename}: {img.mode}")
                    else:
                        alpha_extrema = img.getextrema()[3]
                        if alpha_extrema[1] == 0:
                            errors.append(f"Sprite completamente transparente: {filename}")
                sprite_entries.append({
                    "id": f"{order}_{cls}_{armor}",
                    "file": filename,
                    "width": 32,
                    "height": 32,
                    "anchor": {"x": 0.5, "y": 0.9375},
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
                "bytes": size_bytes,
            })

    report = {
        "schemaVersion": 1,
        "spriteCount": len(sprite_entries),
        "atlasCount": len(atlas_entries),
        "totalResourceBytes": total_bytes,
        "atlases": atlas_entries,
        "sprites": sprite_entries,
    }
    return errors, report


def main() -> int:
    repo_root = Path(__file__).resolve().parents[3]
    res_dir = repo_root / "Proyecto" / "shared" / "src" / "commonMain" / "composeResources" / "drawable"
    if not res_dir.is_dir():
        print(f"No existe el directorio de recursos: {res_dir}", file=sys.stderr)
        return 1

    errors, report = validate_resources(res_dir)
    if errors:
        for err in errors:
            print(f"ERROR: {err}", file=sys.stderr)
        return 1

    out_path = repo_root / "Proyecto" / "art-source" / "export-tools" / "catalog_audit.json"
    out_path.write_text(json.dumps(report, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    print(
        f"OK: {report['spriteCount']} sprites + {report['atlasCount']} atlas validados "
        f"({report['totalResourceBytes'] / (1024 * 1024):.2f} MiB). Reporte en {out_path}"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
