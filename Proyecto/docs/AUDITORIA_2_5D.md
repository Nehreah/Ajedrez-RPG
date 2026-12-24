# Auditoría de recursos gráficos (Plan 2.5D Pixel Art sin Blender)

## 1. Inventario actual (`composeResources/drawable`)

| Recurso | Tipo | Dimensiones | Modo | Peso aproximado | Uso en app |
|---|---|---|---|---|---|
| `48 × <orden>_<clase>_<uniforme>.png` | Sprites individuales 2.5D | 64 × 64 px | RGBA | ~1 KiB cada uno (total 53,8 KiB) | Oficiales, promociones, vestidor y armería |
| `line_units.png` | Atlas 8 × 8 | 512 × 512 px (celda 64 × 64) | RGBA | 26,2 KiB | Los 8 peones fundadores en reposo por orden y uniforme |
| `march_units.png` | Atlas 14 × 40 | 896 × 2560 px (celda 64 × 64) | RGBA | 293,8 KiB | 5 fotogramas de marcha por clase/peón, orden y uniforme |
| `line_faces.png` | Atlas 4 × 2 | 1774 × 887 px | RGB | 1,87 MiB | Retratos de los 8 peones fundadores |
| `officer_faces.png` | Atlas 4 × 2 | 1774 × 887 px | RGB | 2,27 MiB | Retratos de los 8 oficiales (rey, dama, torres, alfiles, caballos) |
| `realm_views.png` | Atlas 1 × 4 | 1536 × 1024 px | RGB | 3,18 MiB | Escenarios de cabecera por orden |

**Total de recursos gráficos:** 7 687 398 bytes (~7,33 MiB) sin comprimir en APK. El APK debug de la versión `0.8.1-2.5d-preview` pesa **21 465 727 bytes** (~20,5 MiB) incluyendo código, librerías Compose/Room y recursos.

Los sprites y atlas de unidades se generan desde los maestros originales de 32 × 32 (`art-source/referencia/arte/` y `art-source/referencia/atlas_32/`). Los maestros de trabajo en 64 × 64 se guardan en `art-source/pixel-masters/`, fuera del APK.

## 2. Correspondencia de IDs permanentes

- **Peones fundadores (`pawn_a2` .. `pawn_h2`)**: resueltos mediante `founderIndex(id)` en [ArmyArt.kt](../shared/src/commonMain/kotlin/com/ajedrezrpg/shared/design/ArmyArt.kt) hacia `line_units.png`, `march_units.png` y `line_faces.png`.
- **Oficiales (`rook_a1`, `knight_b1`, `bishop_c1`, `queen_d1`, `king_e1`, `bishop_f1`, `knight_g1`, `rook_h1`)**: resueltos mediante `officerIndex(id)` hacia `officer_faces.png`, `SpriteCatalog` y `march_units.png`.
- **Sucesores y piezas promocionadas**: conservan su `PieceId` y usan respaldo automático por clase/orden (`SpriteCatalog.fallbackKey`) sin bloquear la partida.
- **Anclaje:** `(0.5, 0.90)` normalizado, compartido por los 48 sprites y los fotogramas de marcha; el renderizador 2.5D coloca sombra y peana con `baseCy = 0.88` (ajuste local preservado).

## 3. Validación automatizada

Desde la raíz del repositorio:

```bash
python3 Proyecto/art-source/export-tools/audit_assets.py
python3 Proyecto/tools/art_check.py
node Proyecto/tools/gallery_smoke.cjs
```

`audit_assets.py` valida los 48 sprites 64 × 64, los 5 atlas, transparencia RGBA, maestros y catálogo `files/catalog.json`; genera `catalog_audit.json`. `art_check.py` valida los originales 32 × 32, las 64 celdas únicas de `line_units.png`, las 112 secuencias de 5 poses de `march_units.png` y los atlas de retratos/panoramas.
