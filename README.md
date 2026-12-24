# Ajedrez RPG simple

Juego de ajedrez con elementos de RPG para Android, construido con **Kotlin Multiplatform** y **Compose Multiplatform**. Funciona **sin conexión, sin cuentas, sin publicidad, sin analítica y sin SDK de monetización**.

## Descarga directa (APK de prueba)

- **APK de prueba (`0.8.4-2.5d-preview`, debug):** [Descargar `ajedrez-rpg-debug.apk`](docs/downloads/ajedrez-rpg-debug.apk) (~20 MB · Android 8.0+ / API 26)
- **Enlace directo desde GitHub:** [https://github.com/Nehreah/Ajedrez-RPG/raw/main/docs/downloads/ajedrez-rpg-debug.apk](https://github.com/Nehreah/Ajedrez-RPG/raw/main/docs/downloads/ajedrez-rpg-debug.apk)
- **Página de presentación (`docs/index.html`):** [Ver índice web](docs/index.html) (GitHub Pages: `https://nehreah.github.io/Ajedrez-RPG/`)
- **SHA-256:** `023e134779ac8e3970d32455baa955393af747134295e0d014fbf5ae638c6f4e`

> Este APK es de **depuración para pruebas**. Más adelante se publicará la versión firmada fuera del repositorio.

## Características principales

- **Reino y ejército persistente:** 16 soldados con ID permanente, rasgos, emblema, origen y vestidor individual (**Campaña** / **Gala**) en cuatro órdenes (*Vigilia de Ónice*, *Caballeros del Alba*, *Guardia de la Raíz* y *Jinetes del Astrolabio*).
- **Motor de ajedrez en Kotlin puro:** enroque, captura al paso, cuatro promociones conservando `PieceId`, tablas automáticas y reclamables, reproducción de historial y variante `NO_ENEMY_KING`.
- **Campaña *La caída de Eryndor*:** cuatro capítulos con guardado por jugada, bajas persistentes dentro de la expedición, IA táctica y avance automático al siguiente capítulo al vencer.
- **Cuartel y memoria:** oro, provisiones y conocimiento offline, reclutamiento de sucesores sin borrar veteranos, entrenamiento gratuito progresivo con auto-avance y títulos verificables.
- **Mazmorras y ahorcado:** expedientes derivados de capturas de campaña en español (Ñ independiente y tildes equivalentes) guardados en Room v5.
- **Duelo cercano (opcional bajo demanda):** entre dos teléfonos Android por Bluetooth clásico o Wi-Fi LAN con código de 12 cifras y reconexión.
- **Arte 2.5D sin Blender:** sprites pixel art de 64 × 64 con luz direccional, peana con grosor, sombra proyectada, catálogo de paletas por orden, respaldo de sprites y animaciones de movimiento/ataque específicas por pieza (con pieza capturada y destellos de captura/jaque) respetando el modo de movimiento reducido, todo renderizado en Compose.
- **Accesibilidad, audio local y copias:** tablero reversible, entrada por coordenadas, alto contraste, movimiento reducido, distribución lateral en pantalla ancha (`>= 720 dp`), volúmenes separados con pausa en segundo plano y copias de seguridad validadas con SAF.

## Estado actual

- **Fases 0–9 (código) + lote 2.5D:** verificadas en PC con **123/123 pruebas JVM** (`:shared:jvmTest`), compilación debug correcta (`:androidApp:assembleDebug`, versión `0.8.4-2.5d-preview`, `versionCode 11`) y **0 errores** en `:androidApp:lintDebug` (21 avisos de versiones disponibles e iconos de lanzador).
- **Inicio y continuidad (0.8.4):** al reabrir la app se landea en **Ejército** y pregunta “Continuar partida: Sí o no”. **Sí** retoma la partida o expedición guardada y su turno rival; **No** conserva el guardado intacto para continuarlo desde **Jugar partida** o **Campaña** (iniciar una nueva partida/expedición lo sustituye).
- **Animaciones por pieza y campaña (0.8.4):** movimiento con elevación, polvo y ritmo propios de peón, caballo, alfil, torre, dama y rey; ataque con embestida, estela, chispas y aro según la clase, incluida la reconstrucción de la pieza capturada (también al paso) y el respeto a `LocalReducedMotion`; al superar un capítulo con siguiente nivel la campaña avanza automáticamente.
- **Tablero y reglas (0.8.3):** resaltado intuitivo de selección, destinos legales, capturas, enroque y captura al paso con semántica accesible; avisos explicativos por pieza; validación FEN/UCI y generación de captura al paso endurecidas; los toques durante la animación de jugada asientan la pieza y no seleccionan una casilla desincronizada.
- **Entrenamiento y arte 2.5D (0.8.3):** academia del cuartel con 11 lecciones progresivas (fundamentos, apertura/enroque, defensa, coronación, táctica y mate), idea clave, pista, explicación al acertar y auto-avance; el entrenamiento usa el tablero 2.5D y el arte suma contorno direccional, bisel interior, oclusión ambiental y sombra de contacto reforzada.
- **Fase 10:** **desactivada** (`FeatureFlags.PHASE_10_ENABLED = false`) hasta reactivación manual por el usuario.
- **Pendiente en dispositivo físico / publicación:** migración Room `4 → 5` sobre datos reales, prueba de copias SAF, duelo cercano en dos teléfonos, revisión de accesibilidad (`360/412/800 dp`, fuente `200 %`, TalkBack), mediciones de rendimiento y firma del AAB fuera del repositorio.

## Estructura del repositorio

- `Proyecto/`: proyecto Gradle/KMP (`:androidApp` y `:shared`), documentación por fase (`Proyecto/docs/FASE_0.md` … `FASE_9.md`), documentación del lote 2.5D (`Proyecto/docs/FASE_2_5D.md`), herramientas de comprobación y [plan completo](Proyecto/Plan_Ajedrez_RPG_simple.md).
- `docs/`: página de presentación ([`docs/index.html`](docs/index.html)) y APK de prueba ([`docs/downloads/ajedrez-rpg-debug.apk`](docs/downloads/ajedrez-rpg-debug.apk)).
- `LICENSE`: licencia **GNU General Public License v3.0 (GPL-3.0)**.

## Compilar y probar

```bash
cd Proyecto
./gradlew :shared:jvmTest
./gradlew :androidApp:assembleDebug
./gradlew :androidApp:lintDebug
```

En Windows usar `gradlew.bat`.

## Licencia

Este proyecto se distribuye bajo la **GNU General Public License v3.0 (GPL-3.0)**. Consulta el archivo [LICENSE](LICENSE) para ver el texto completo.
