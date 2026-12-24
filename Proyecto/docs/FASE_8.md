# Fase 8 · Ejército fundador y accesibilidad · entrega parcial

Abrir GALERIA.html desde la carpeta raíz descomprimida. La vista web sirve para revisar el arte y no representa una captura Android. Los controles no escriben en la partida.

## Material e integración
- Tres láminas originales generadas con asistencia de IA, utilizadas por ArmyArt.kt mediante regiones internas con margen. line_faces.png contiene los ocho fundadores de a2 a h2 en dos filas. officer_faces.png contiene a Bram, Gael, Nilo, Iria, Alder, Sora, Lina y Tessa de a1 a h1. Los retratos son ilustraciones y no cambian el equipo. realm_views.png agrupa cuatro paisajes, en orden Ónice, Alba, Raíz y Astrolabio. Se usan al elegir orden, en Ejército y en la presentación de campaña.
- line_units.png contiene 64 sprites originales, ocho columnas de infantería y dos filas por orden (campaña y gala). Regenerar desde Proyecto con node art-source/fase8/line.cjs. Las 48 imágenes base siguen intactas. En ficha y partida se busca por ID. Se mantiene la silueta de clase al coronar. Los reclutas usan la ilustración genérica. El protocolo de duelos solo conserva la casilla de origen, por lo que un sucesor puede verse como un fundador durante el duelo.
- Círculo claro y cuadrado oscuro identifican bandos. Selector de coordenadas en duelos. Señal semántica de selección y aviso de jaque. A partir de escala de texto 1,25 la lista pasa a una columna.
- Seis intervalos de 32 ms para desplazamiento, arco de caballo, aceleración de guardia pesada y énfasis de promoción. No hay animación de fondo continua. Movimiento reducido salta directamente al estado final. El motor no depende de estos efectos.

## Evidencia y límites
Ejecutados tools/art_check.py (Pillow), tools/dungeon_storage_smoke.py y tools/duel_wire_smoke.py. Se revisó la lámina de sprites ampliada y se simularon las 128 selecciones del HTML en Node. No se ha probado en navegador real. La revisión de SQL y TCP es independiente de Android. El entorno no descargó Gradle 9.5.0, de modo que las pruebas Kotlin y la compilación no están certificadas.

## Encargo para el PC
Desde Proyecto ejecutar ./gradlew :shared:jvmTest :androidApp:assembleDebug :androidApp:lintDebug. En Windows usar gradlew.bat. Resolver los errores y validar la migración de fase 6 y los duelos de fase 7 antes de publicar. Revisar 360, 412 y 800 dp, horizontal y vertical, fuente 100 y 200 %, TalkBack, teclado, contraste, movimiento reducido. Capturar la orden, una ficha de Mara, un tablero girado con dos ejércitos iguales y una promoción. Comprobar que no se filtran vecinos del atlas y que ningún indicador es ambiguo. Medir memoria y tiempo de fotograma en teléfono. Al volver a ChatGPT adjuntar capturas y lista de fallos por ID.

Quedan pendientes las escenas interactivas de edificios, la navegación adaptada a pantallas anchas, sonido y revisión final de accesibilidad. No avanzar a publicación sin validar las fases pendientes.

## Entrega 8.3 · Marcha

El tablero utiliza cinco poses entre la salida y la llegada. El reloj existente avanza cada 32 ms durante seis intervalos. Solo cambia de pose la unidad que llega al destino de la jugada. En el enroque se anima el rey y la torre se coloca directamente. La coronación muestra la clase nueva. El modo de movimiento reducido salta al resultado. No se añadieron temporizadores de reposo, servicios ni operaciones de red.

La lámina march_units.png contiene 14 columnas de 32 píxeles (seis clases y ocho fundadores de infantería). Hay cinco filas por uniforme, primero campaña y luego gala para cada orden. Si la lámina aún está cargando se mantiene el sprite en reposo. Los oficiales de la misma clase comparten animación y conservan retratos propios.

Desde Proyecto se regenera con `node art-source/fase8/march.cjs`. Ejecutar `python tools/art_check.py` y `node tools/gallery_smoke.cjs`. Las pruebas comprueban 112 secuencias con cinco poses distintas cada una y 128 selecciones en un DOM simulado. GALERIA.html permite examinar manualmente las poses o reproducir una vez en tiempo normal o lento. La galería muestra la postura en una casilla fija. El desplazamiento se realiza en Compose.

En dispositivo quedan por verificar la carga inicial, la orientación del tablero, las promociones, el enroque, el modo reducido, el consumo energético y el rendimiento de los fotogramas. No se midió autonomía.

## Cierre de verificación en PC (actualización)

- Eliminados los avisos de Kotlin en `Captives.kt` y `DuelScreen.kt`.
- Añadido adaptador de audio local (`SoundController` / `AndroidSoundController`) con volúmenes separados de efectos y música persistidos en `PreferencesState` (`AndroidPreferencesRepository`), pausa automática en `onPause()`/`onDestroy()` de `MainActivity` y controles deslizantes en `SettingsScreen`.
- Añadida distribución adaptable en pantalla ancha (`>= 720 dp`) en `MatchBoardScreen` (tablero a la izquierda y ficha/estado/controles al lateral).
- Verificaciones ejecutadas en este entorno (offline):
  - `python3 tools/dungeon_storage_smoke.py`, `python3 tools/art_check.py` y `python3 tools/duel_wire_smoke.py`: OK (`gallery_smoke.cjs` pendiente por ausencia de `node`).
  - `:shared:jvmTest`: **99/99 pruebas correctas** (incluye `BackupCodecTest`).
  - Esquema Room `5.json` generado y APK debug compilado (`0.8.0-arte-preview`).

## Actualización 2.5D (`0.8.1-2.5d-preview`)

- `line_units.png` y `march_units.png` pasan a celdas de **64 × 64 px** (atlas 512 × 512 y 896 × 2560) y los 48 sprites base a 64 × 64, generados desde los maestros de 32 × 32 mediante `python3 art-source/export-tools/build_pixel_art.py`.
- Los scripts `art-source/fase8/line.cjs` y `march.cjs` escriben ahora las referencias 32 × 32 en `art-source/referencia/atlas_32/` y ya no sobrescriben los recursos publicados.
- `GALERIA.html` y `tools/gallery_smoke.cjs` leen las celdas de 64 px; el detalle completo del lote está en [`FASE_2_5D.md`](FASE_2_5D.md).
- Verificación final en PC: `:shared:jvmTest` 108/108, `:androidApp:assembleDebug` correcto y `:androidApp:lintDebug` con 0 errores.
