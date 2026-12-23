# Auditoría de recursos y rendimiento base (Fase 1 — Plan 2.5D Pixel Art sin Blender)

## 1. Inventario de recursos gráficos actuales (`composeResources/drawable`)

| Recurso | Tipo | Dimensiones | Modo | Peso aproximado | Uso en app |
|---|---|---|---|---|---|
| `48 × <orden>_<clase>_<uniforme>.png` | Sprites individuales | 32 × 32 px | RGBA | ~48 × < 1 KiB | Oficiales, promociones, vestidor y armería |
| `line_units.png` | Atlas 8 × 8 | 256 × 256 px | RGBA | 8,5 KiB | Los 8 peones fundadores en reposo por orden y uniforme |
| `march_units.png` | Atlas 14 × 40 | 448 × 1280 px | RGBA | 104,6 KiB | 5 fotogramas de marcha por clase/peón, orden y uniforme |
| `line_faces.png` | Atlas 4 × 2 | 1774 × 887 px | RGB | 1,78 MiB | Retratos de los 8 peones fundadores |
| `officer_faces.png` | Atlas 4 × 2 | 1774 × 887 px | RGB | 2,16 MiB | Retratos de los 8 oficiales (rey, dama, torres, alfiles, caballos) |
| `realm_views.png` | Atlas 1 × 4 | 1536 × 1024 px | RGB | 3,03 MiB | Escenarios de cabecera por orden |

**Total de recursos gráficos:** ~7,2 MiB sin comprimir en APK (el APK debug actual pesa **20,55 MiB** incluyendo código, librerías Compose/Room y recursos).

## 2. Correspondencia de IDs permanentes

- **Peones fundadores (`pawn_a2` .. `pawn_h2`)**: resueltos mediante `founderIndex(id)` en [ArmyArt.kt](file:///home/nehreah/Proyectos/Ajedrez-RPG/Proyecto/shared/src/commonMain/kotlin/com/ajedrezrpg/shared/design/ArmyArt.kt) hacia `line_units.png`, `march_units.png` y `line_faces.png`.
- **Oficiales (`rook_a1`, `knight_b1`, `bishop_c1`, `queen_d1`, `king_e1`, `bishop_f1`, `knight_g1`, `rook_h1`)**: resueltos mediante `officerIndex(id)` hacia `officer_faces.png` y `SpriteCatalog` / `march_units.png`.
- **Sucesores y piezas promocionadas**: conservan su `PieceId` y usan respaldo automático por clase/orden sin perder identidad.

## 3. Validación automatizada

Ejecutar desde la raíz del repositorio:

```bash
python3 Proyecto/art-source/export-tools/audit_assets.py
```

Valida integridad de los 48 sprites base, dimensiones de los 5 atlas, transparencia RGBA y genera `catalog_audit.json`.
