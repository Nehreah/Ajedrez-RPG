# Ajedrez RPG simple

Juego de ajedrez con elementos de RPG para Android, construido con **Kotlin Multiplatform** y **Compose Multiplatform**. Funciona **sin conexión, sin cuentas, sin publicidad, sin analítica y sin SDK de monetización**.

## Descarga directa (APK de prueba)

- **APK de prueba (`0.8.0-arte-preview`, debug):** [Descargar `ajedrez-rpg-debug.apk`](docs/downloads/ajedrez-rpg-debug.apk) (~20 MB · Android 8.0+ / API 26)
- **Enlace directo desde GitHub:** [https://github.com/Nehreah/Ajedrez-RPG/raw/main/docs/downloads/ajedrez-rpg-debug.apk](https://github.com/Nehreah/Ajedrez-RPG/raw/main/docs/downloads/ajedrez-rpg-debug.apk)
- **Página de presentación (`docs/index.html`):** [Ver índice web](docs/index.html) (GitHub Pages: `https://nehreah.github.io/Ajedrez-RPG/`)
- **SHA-256:** `d42d0a82e6a73e2c00d18a9facde1e297d0f1773486716f274eb26aeeb54c674`

> Este APK es de **depuración para pruebas**. Más adelante se publicará la versión firmada fuera del repositorio.

## Características principales

- **Reino y ejército persistente:** 16 soldados con ID permanente, rasgos, emblema, origen y vestidor individual (**Campaña** / **Gala**) en cuatro órdenes (*Vigilia de Ónice*, *Caballeros del Alba*, *Guardia de la Raíz* y *Jinetes del Astrolabio*).
- **Motor de ajedrez en Kotlin puro:** enroque, captura al paso, cuatro promociones conservando `PieceId`, tablas automáticas y reclamables, reproducción de historial y variante `NO_ENEMY_KING`.
- **Campaña *La caída de Eryndor*:** cuatro capítulos con guardado por jugada, bajas persistentes dentro de la expedición e IA táctica.
- **Cuartel y memoria:** oro, provisiones y conocimiento offline, reclutamiento de sucesores sin borrar veteranos, entrenamiento gratuito y títulos verificables.
- **Mazmorras y ahorcado:** expedientes derivados de capturas de campaña en español (Ñ independiente y tildes equivalentes) guardados en Room v5.
- **Duelo cercano (opcional bajo demanda):** entre dos teléfonos Android por Bluetooth clásico o Wi-Fi LAN con código de 12 cifras y reconexión.
- **Accesibilidad, audio local y copias:** tablero reversible, entrada por coordenadas, alto contraste, movimiento reducido, distribución lateral en pantalla ancha (`>= 720 dp`), volúmenes separados con pausa en segundo plano y copias de seguridad validadas con SAF.

## Estado actual

- **Fases 0–9 (código):** verificadas en PC con **102/102 pruebas JVM** (`:shared:jvmTest`), compilación debug sin avisos de Kotlin (`:androidApp:assembleDebug`) y **0 errores** en `:androidApp:lintDebug` (11 avisos de versiones disponibles).
- **Fase 10:** **desactivada** (`FeatureFlags.PHASE_10_ENABLED = false`) hasta reactivación manual por el usuario.
- **Pendiente en dispositivo físico / publicación:** migración Room `4 → 5` sobre datos reales, prueba de copias SAF, duelo cercano en dos teléfonos, revisión de accesibilidad (`360/412/800 dp`, fuente `200 %`, TalkBack), mediciones de rendimiento y firma del AAB fuera del repositorio.

## Estructura del repositorio

- `Proyecto/`: proyecto Gradle/KMP (`:androidApp` y `:shared`), documentación por fase (`Proyecto/docs/FASE_0.md` … `FASE_9.md`), herramientas de comprobación y [plan completo](Proyecto/Plan_Ajedrez_RPG_simple.md).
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
