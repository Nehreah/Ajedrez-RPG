# Plan 2.5D Pixel Art Moderno sin Blender · Fases 2–10

Implementación del plan [`Plan_Ajedrez_RPG_2_5D_Sin_Blender.md`](../../Plan_Ajedrez_RPG_2_5D_Sin_Blender.md) manteniendo **100 % 2D en ejecución** con Compose Multiplatform, sin Blender ni motor 3D. No se modificaron reglas FIDE, IDs de los 16 soldados, campaña, mazmorras ni funcionamiento offline.

## Resumen por fase

| Fase | Implementación | Evidencia |
|---|---|---|
| **1 · Auditoría** | Inventario de 48 sprites, 5 atlas, IDs permanentes y correspondencias. | [`AUDITORIA_2_5D.md`](AUDITORIA_2_5D.md) |
| **2 · Prototipo 2.5D** | Los 48 sprites base (4 órdenes × 6 clases × Campaña/Gala) se publican en **64×64 RGBA** con luz cálida superior-izquierda y sombra fría inferior-derecha. | `composeResources/drawable/*.png` y `art-source/pixel-masters/` |
| **3 · Paletas y capas** | Paleta por orden en `art-source/palettes/*.json`: brillo, sombra, remate, gema/glow y colores de peana clara/oscura. Catálogo visual con anclaje `(0.5, 0.90)`, sombra y peana. | `palettes/`, `files/catalog.json`, `UnitPalettes` |
| **4 · Automatización Python** | Un comando regenera los 48 sprites 64×64, `line_units.png` (512×512) y `march_units.png` (896×2560), y publica el catálogo. El validador comprueba dimensiones, alfa, esquinas transparentes, maestros y coherencia del catálogo. | `art-source/export-tools/build_pixel_art.py`, `audit_assets.py`, `catalog_audit.json` |
| **5 · Migración por lotes** | Las 4 órdenes y las 48 variantes conservan exactamente los mismos IDs (`<orden>_<clase>_<armadura>`); los maestros originales de 32×32 permanecen intactos en `art-source/referencia/arte/`. | `SpriteCatalog.kt`, `ArtworkResourcesTest.kt` |
| **6 · Renderizador Compose** | `UnitRenderer` resuelve sprite, sombra proyectada, peana con grosor y relieve por orden, gema de orden, insignia de bando y elevación. El tablero ordena filas con `zIndex` y prioriza fila seleccionada/en movimiento sin cambiar las 64 áreas táctiles. Respaldo automático en `SpriteCatalog.fallbackKey`. | `UnitRenderer.kt`, `MatchBoardScreen.kt`, `SpriteCatalog.kt` |
| **7 · Animaciones y micro-detalles** | Marcha de 5 poses por celda de 64 px, salto de caballo, aceleración de torre, énfasis de promoción, pulso de selección y destello breve de captura/jaque. Todo se desactiva o salta al estado final con `LocalReducedMotion`. | `UnitRenderer.kt`, `MatchBoardScreen.kt`, `march_units.png` |
| **8 · Escenarios e interfaz** | Se conservan los 4 panoramas de orden (`realm_views.png`), retratos, marcos dorados, tipografía serif y el degradado atmosférico de cabecera; las partículas de orden ya estaban condicionadas a `LocalReducedMotion`. El tablero mantiene el marco oro/madera oscura y los avisos accesibles. | `MedievalComponents.kt`, `Theme.kt`, `MatchBoardScreen.kt` |
| **9 · Optimización** | Evaluación con Pillow de PNG frente a WebP sin pérdida (ver abajo). Se decide mantener PNG en este lote. | Medición reproducible con Pillow 10.2 |
| **10 · Validación final** | Pruebas JVM, lint y compilación debug ejecutadas en PC; APK debug actualizado y publicado. | Sección de validación |

## Recursos y pipeline

```text
Proyecto/art-source/
├── palettes/                    # onice.json, alba.json, raiz.json, astro.json
├── pixel-masters/               # 48 sprites + line_units/march_units 64×64 (fuera del APK)
├── referencia/arte/             # 48 maestros originales 32×32 (sin modificar)
├── referencia/atlas_32/         # referencias 32×32 de line_units y march_units
├── fase8/line.cjs, march.cjs    # generan las referencias 32×32 en referencia/atlas_32
└── export-tools/
    ├── build_pixel_art.py       # regenera sprites, atlas y catálogo
    ├── audit_assets.py          # valida recursos y catálogo
    └── catalog_audit.json       # reporte generado

Proyecto/shared/src/commonMain/composeResources/
├── drawable/                    # 48 sprites 64×64, 2 atlas 64×64/celda y 3 atlas RGB
└── files/catalog.json           # metadatos, paletas, anclajes, sombra y peana
```

Regeneración completa y validación:

```bash
cd Proyecto
node art-source/fase8/line.cjs
node art-source/fase8/march.cjs
python3 art-source/export-tools/build_pixel_art.py
python3 art-source/export-tools/audit_assets.py
python3 tools/art_check.py
node tools/gallery_smoke.cjs
python3 tools/dungeon_storage_smoke.py
python3 tools/duel_wire_smoke.py
```

Los scripts `fase8` escriben ahora en `art-source/referencia/atlas_32/`, de modo que no sobrescriben los recursos publicados de 64×64.

## Evaluación PNG vs WebP sin pérdida (Fase 9)

Medición con Pillow 10.2 (`lossless=True`, `method=6`):

| Conjunto | PNG | WebP sin pérdida |
|---|---:|---:|
| 48 sprites 64×64 | 72 773 B | 33 262 B |
| `line_units.png` + `march_units.png` | 427 897 B | 64 670 B |
| **Total generado 2.5D** | **500 670 B** | **97 932 B** |
| Todos los recursos gráficos (incluidos retratos y panoramas) | 7 814 323 B | 7 411 585 B |

Se mantiene **PNG** en este lote: el ahorro principal (≈1,55 MiB) proviene de retratos y panoramas preexistentes, mientras que los sprites/atlas nuevos solo ahorran ≈0,29 MiB y se benefician de compatibilidad directa con `ImageIO` en las pruebas JVM y con el pipeline 2D actual. Reevaluar si se ajusta el presupuesto del APK o se migran también los atlas estáticos.

## Validación ejecutada (PC)

- `python3 art-source/export-tools/build_pixel_art.py`: **OK**, 48 sprites 64×64, 2 atlas 2.5D y catálogo.
- `python3 art-source/export-tools/audit_assets.py`: **OK**, 48 sprites + 5 atlas (7,45 MiB) y catálogo coherente.
- `python3 tools/art_check.py`: **OK**, 48 recursos originales 32×32, 64 celdas únicas 64×64, 16 retratos, 4 panoramas y 112 secuencias de marcha (560 fotogramas 64×64).
- `node tools/gallery_smoke.cjs`: **OK**, 128 selecciones y 640 poses; `GALERIA.html` actualizada a celdas de 64 px.
- `python3 tools/dungeon_storage_smoke.py` y `python3 tools/duel_wire_smoke.py`: **OK**.
- `./gradlew :shared:jvmTest`: **125/125 pruebas correctas** (nuevas pruebas de animación continua por fotogramas, avance automático de campaña programado y cancelable, recursos de interfaz y flujo Sí/No; se conservan perft, validación estricta de FEN/UCI, captura al paso defensiva, avisos de tablero y flujo de tablas/jugada ilegal rival).
- `./gradlew :androidApp:lintDebug`: **0 errores**, 21 avisos (versiones disponibles e iconos de lanzador).
- `./gradlew :androidApp:assembleDebug`: **BUILD SUCCESSFUL**; APK debug `0.8.5-2.5d-preview` (`versionCode 12`), 28 256 670 bytes.
- APK publicado en [`docs/downloads/ajedrez-rpg-debug.apk`](../../docs/downloads/ajedrez-rpg-debug.apk); SHA-256: `7d2cdece39504b3a841e7e4929d18fe4b58ffca0da3552ea1e9d943fa33dee3d`.

## Actualización 0.8.2 · tablero intuitivo y reglas reforzadas

- Resaltado visual más claro en `MatchSquare`: selección con fondo y marco, destinos vacíos con halo y punto, capturas con anillo y marco tenue, enroque con doble indicador y captura al paso con anillo, todo con colores de alto contraste y semántica (`movimiento legal`, `captura legal`, `enroque legal`, `captura al paso legal`).
- Avisos de tablero más precisos para peones bloqueados, capturas diagonales sin objetivo y turnos ajenos; los controles por coordenadas distinguen partida terminada, turno rival y espera de la IA.
- El sonido de jugada solo se dispara cuando se añade una jugada nueva (no al reabrir partidas ni al reclamar tablas).
- `ChessMoveGenerator` exige fila correcta y peón enemigo presente para generar captura al paso; `ChessRules.fromFen`, `CastlingRights.fromFen` y `RecordedMove.toMove` rechazan FEN/UCI malformados en lugar de aceptarlos en silencio.
- Pruebas nuevas: perft inicial a profundidad 4 y Kiwipete a profundidad 3, FEN/UCI inválidos, captura al paso sin peón capturable, flujo de jugada ilegal de la IA, reclamación de tablas persistida y atajos de peón/promoción/aviso.

## Actualización 0.8.3 · entrenamiento progresivo, arte 2.5D y toques durante la animación

- **Academia del cuartel ampliada a 11 lecciones progresivas:** fundamentos (avance doble del peón, salto del caballo y captura diagonal), apertura y enroque (enroque corto, ocupa el centro y desarrolla piezas), defensa ante jaque (bloqueo), coronación, tenedor, clavada y mate en una. Cada problema incluye `lesson` (idea clave antes de jugar), `hint`, y `explanation` (refuerzo al acertar); los IDs históricos y la recompensa repetible se conservan.
- **Auto-avance y feedback en entrenamiento:** `TrainingScreen` usa el tablero 2.5D con `UnitRenderer`, muestra progreso de ruta, selección/destinos legales, promoción, explicación tras acertar y avanza automáticamente a la siguiente lección (o permite hacerlo al instante), cerrando la ruta al completar la última.
- **Cuartel con ruta visible:** `BarracksScreen` muestra la siguiente lección recomendada, progreso resuelto/total y las 11 lecciones numeradas con su estado (resuelta, siguiente o pendiente).
- **Toques durante la animación de jugada:** si el jugador toca el tablero mientras una pieza se desliza, la animación se asienta al instante (`step = 6`) y ese toque se consume, evitando evaluar la pulsación contra una posición visual desincronizada. Cubierto por `isBoardMoveAnimationPending` y pruebas en `MatchPresentationTest`.
- **Arte 2.5D con más relieve:** `build_pixel_art.py` añade contorno iluminado/oscurecido (2 px de remate direccional), bisel interior y oclusión ambiental de 2 px manteniendo las esquinas transparentes; `UnitRenderer` refuerza la sombra de contacto (sombra ambiental ancha + núcleo) y el brillo de la peana. Los 48 sprites, `line_units.png` y `march_units.png` se regeneraron y validaron con `art_check.py` y `audit_assets.py`.
- **Validación:** `:shared:jvmTest` **119/119** (nuevo `TrainingCatalogTest` y pruebas de animación), `:androidApp:assembleDebug` correcto (`0.8.3-2.5d-preview`, `versionCode 10`, 21 623 428 bytes) y `:androidApp:lintDebug` **0 errores** (21 avisos conocidos). Se eliminó un test de diagnóstico temporal `PerftDiagTest` ya cubierto por las suite de perft.

Pendiente en dispositivo físico: revisar legibilidad en 360/412/800 dp con fuente al 200 %, TalkBack, movimiento reducido real y fluidez/consumo de la marcha y los destellos en un teléfono Android. No se modificó la lógica de juego durante este plan.


## Actualización 0.8.4 · inicio con continuación, animaciones por pieza y avance de campaña

- **Apertura en Ejército con “Continuar partida: Sí o no”:** `AppStateHolder.initialize()` ya no entra directamente al tablero ni agenda la IA. Si existe partida o expedición guardada, deja `route = Army` y expone `pendingResume` (`PendingResume.Match` / `PendingResume.Campaign`); la app muestra un `AlertDialog` con Sí/No. Sí llama a `confirmPendingResume()` y restaura `MatchBoard`/`CampaignBoard` con su `backStack` y respuesta rival; No llama a `dismissPendingResume()` y conserva intactos `activeMatch`, `campaign` y los repositorios. Desde `MatchSetupScreen` (“Continuar partida”) o `CampaignOverviewScreen` (“Continuar expedición”) se retoma sin perder datos; iniciar una nueva partida o expedición sobrescribe el guardado como antes.
- **Avance automático de campaña:** al superar un capítulo con siguiente nivel (`CHAPTER_CLEARED` y `chapter.next != null`), `CampaignBoardScreen` muestra la victoria y llama automáticamente a `nextCampaignChapter()` mediante `shouldAutoAdvanceCampaign`; el capítulo final (`EXPEDITION_COMPLETED`) y las repeticiones (`REPEAT_CHAPTER`) mantienen su decisión manual.
- **Animaciones de movimiento específicas por ficha:** `UnitRenderer` recibe `UnitMotionState` con elevación, polvo, estiramiento y curva de desplazamiento propias de cada clase (salto alto del caballo, marcha pesada de la torre, planeo del alfil, brinco del peón, etc.), además del fotograma de marcha existente.
- **Animaciones de ataque:** nueva fase `UnitAttackState` tras el desplazamiento con embestida, elevación, estela, chispas radiales y aro/destello de impacto por clase (peón, caballo, alfil, torre, dama y rey). `capturedUnitForLastMove` reconstruye la pieza víctima (incluida captura al paso) y `MatchSquare` la hace retroceder y desvanecerse al impactar; `MatchBoardGrid` calcula pasos de movimiento+ataque, mantiene el asentado de toques durante la animación (`isBoardMoveAnimationPending`) y respeta `LocalReducedMotion` saltando todas las fases animadas.
- **Validación:** `:shared:jvmTest` **123/123** (nuevas pruebas de flujo Sí/No en partida y campaña, avance automático de capítulo, fases de ataque y reconstrucción de captura al paso), `:androidApp:assembleDebug` correcto (`0.8.4-2.5d-preview`, `versionCode 11`, 21 639 812 bytes) y `:androidApp:lintDebug` **0 errores** (21 avisos conocidos). APK publicado en `docs/downloads/ajedrez-rpg-debug.apk`; SHA-256 `023e134779ac8e3970d32455baa955393af747134295e0d014fbf5ae638c6f4e`.

## Actualización 0.8.5 · interfaz medieval premium, animación continua y auto-avance

- **Interfaz medieval premium (100 % 2D Compose):** fondos de bosque con textura y viñeta (`backdrop_forest.png`), estandartes pixel-art (`hero_tree.png`, `hero_barracks.png`, `hero_campaign.png`, `hero_armory.png`, `hero_company.png`) en `HeroBannerHeader(hero)`; tipografía serif *Cormorant Garamond* / *EB Garamond* con subtítulos itálicos en crema/oro, cargada desde `composeResources/font/` con `MedievalFonts.kt` y respaldo del sistema si faltara. Sus 10 TTF se distribuyen bajo OFL en `Proyecto/licenses/`.
- **Ornamentos y componentes:** divisores con rombo y laureles (`OrnamentalDivider`), cintas de pergamino (`RibbonHeader`), botones hexagonales de bronce con bisel y doble borde (`MedievalHexButton`), botones circulares de bronce, tarjetas y filas con medallón, retratos circulares con doble aro dorado (`CircularFounderPortrait`, `SoldierPortrait`), iconos vectoriales dorados propios (`ElegantIcon`, `ElegantGlyph`, `LaurelTitle`) en sustitución de emojis y marco dorado con degradado bronce y doble filete en `MatchBoardGrid`. La paleta del tema claro pasa a un bosque oscuro legible para textos crema/oro.
- **Animación continua del tablero:** `MatchBoardScreen` usa `withFrameNanos` para avanzar a ~60 fps en lugar de fotogramas discretos: `BOARD_MOVE_ANIMATION_MS = 420L` y `BOARD_ATTACK_ANIMATION_MS = 320L` (740 ms totales), con progreso/fotograma por clase y `isBoardMoveAnimationPending(elapsedMs, totalMs, lastMove, reducedMotion)`; el modo de movimiento reducido sigue saltando las fases animadas y el toque durante la animación la asienta sin evaluar una casilla desincronizada.
- **Ritmo de la IA y auto-avance de campaña:** los evaluadores por defecto de `AppStateHolder` esperan `AI_RESPONSE_DELAY_MS = 780L` antes de responder; el auto-avance de campaña se traslada a `AppStateHolder.scheduleCampaignAutoAdvanceIfNeeded(campaign)` con `CAMPAIGN_AUTO_ADVANCE_DELAY_MS = 1200L`, tarea `campaignAutoAdvanceJob` cancelable y reprogramación al confirmar reanudación, volver a `CampaignBoard` o navegar. La regla de `CampaignEngine.completeVictory` (`EXPEDITION_WITHDRAWN` si `aliveKingOnly` en capítulos I–III) y `shouldAutoAdvanceCampaign` se conservan cubiertas por pruebas.
- **Validación:** `:shared:jvmTest` **125/125** (nuevas pruebas de animación continua, avance automático programado/cancelable y recursos de interfaz; `ArtworkResourcesTest` valida los nuevos PNG de interfaz ≥ 512×512 sin alterar los 48 sprites 64×64 con alfa), `:androidApp:assembleDebug` correcto (`0.8.5-2.5d-preview`, `versionCode 12`, 28 256 670 bytes) y `:androidApp:lintDebug` **0 errores** (21 avisos conocidos). APK publicado en `docs/downloads/ajedrez-rpg-debug.apk`; SHA-256 `7d2cdece39504b3a841e7e4929d18fe4b58ffca0da3552ea1e9d943fa33dee3d`.
