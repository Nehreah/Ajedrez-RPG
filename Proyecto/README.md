# Ajedrez RPG simple

Proyecto Android primero con Kotlin Multiplatform y Compose Multiplatform. El plan completo de producto y fases está en [`Plan_Ajedrez_RPG_simple.md`](Plan_Ajedrez_RPG_simple.md).

- **Descarga directa (APK de prueba, debug):** [`../docs/downloads/ajedrez-rpg-debug.apk`](../docs/downloads/ajedrez-rpg-debug.apk) ([raw en GitHub](https://github.com/Nehreah/Ajedrez-RPG/raw/main/docs/downloads/ajedrez-rpg-debug.apk)) · más adelante se publicará la versión firmada.
- **Página web (`docs/index.html`):** [`../docs/index.html`](../docs/index.html)
- **Licencia:** GNU General Public License v3.0 (GPL-3.0) — ver [`../LICENSE`](../LICENSE).

## Estado actual (Fases 0–9 + lote 2.5D + interfaz 0.8.5 verificados en PC · Fase 10 desactivada)

- **`:shared:jvmTest`**: **125/125 pruebas correctas**.
- **`:androidApp:assembleDebug`**: APK debug generado (`0.8.5-2.5d-preview`, `versionCode 12`, 28 256 670 bytes) y esquema Room `5.json` exportado.
- **`:androidApp:lintDebug`**: 0 errores, 21 avisos (versiones disponibles e iconos de lanzador).
- **Interfaz medieval y animación continua 0.8.5**: fondos de bosque con viñeta, estandartes pixel-art (`hero_*.png`), fuentes Cormorant Garamond/EB Garamond bajo OFL (`licenses/`), divisores con rombo y laureles, botones hexagonales de bronce con bisel, cintas de pergamino, retratos circulares con doble aro dorado, iconos vectoriales propios en lugar de emojis y marco dorado del tablero. Las animaciones de movimiento/ataque usan `withFrameNanos` a ~60 fps (420 ms + 320 ms), la respuesta rival espera 780 ms por defecto y el auto-avance de campaña se programa/cancela en `AppStateHolder` con 1200 ms.
- **Inicio y continuidad 0.8.4**: al reabrir la app se aterriza en `Army` y se muestra “Continuar partida: Sí o no”; Sí restaura tablero/capítulo con su IA y No conserva el guardado para continuarlo desde Jugar partida o Campaña. En campaña, superar un capítulo con siguiente nivel avanza automáticamente.
- **Animaciones 0.8.4**: movimiento y ataque diferenciados por tipo de ficha (peón, caballo, alfil, torre, dama y rey) con elevación, polvo, embestida, estela, chispas/aro y pieza capturada reconstruida (incluida captura al paso), desactivables con `LocalReducedMotion`; los toques durante la animación la asientan sin evaluar una casilla equivocada.
- **Entrenamiento 0.8.3**: 11 lecciones progresivas con idea clave, pista, explicación y auto-avance; tablero de entrenamiento con sprites 2.5D; `BarracksScreen` muestra la ruta y la siguiente lección recomendada. Toques durante la animación de jugada asientan la pieza sin evaluar una casilla desincronizada. Arte con contorno/bisel direccional, oclusión ambiental y sombra de contacto reforzada.
- **Pruebas Python/Node offline**: `tools/dungeon_storage_smoke.py`, `tools/art_check.py`, `tools/duel_wire_smoke.py`, `tools/gallery_smoke.cjs`, `art-source/export-tools/audit_assets.py` y `art-source/export-tools/build_pixel_art.py` correctas.
- **Lote 2.5D sin Blender**: 48 sprites de 64 × 64, atlas `line_units.png` (512 × 512) y `march_units.png` (896 × 2560), paletas por orden, catálogo `files/catalog.json`, `UnitRenderer` con sombra/peana/elevación, animaciones con movimiento reducido y respaldo en `SpriteCatalog`. Detalle en [`docs/FASE_2_5D.md`](docs/FASE_2_5D.md).
- **Fase 8 completada en código**: adaptador de audio local (`SoundController` / `AndroidSoundController` con volúmenes separados de efectos y música y pausa en segundo plano) y distribución adaptable en pantalla ancha (`>= 720 dp`) en `MatchBoardScreen` y `CampaignBoardScreen`.
- **Fase 9 (código listo)**: `BackupCodec` versionado integrado con el selector de archivos de Android (SAF) en Ajustes (`Exportar copia` / `Importar copia`), con validación estricta antes de sobrescribir y recuperación ante errores. Checklist en [`docs/FASE_9.md`](docs/FASE_9.md).
- **Fase 10 (desactivada)**: fuera del alcance de 1.0 (`FeatureFlags.PHASE_10_ENABLED = false`) hasta reactivación manual por el usuario.

Documentación por fase: [`FASE_0.md`](docs/FASE_0.md), [`FASE_1.md`](docs/FASE_1.md), [`FASE_2.md`](docs/FASE_2.md), [`FASE_3.md`](docs/FASE_3.md), [`FASE_4.md`](docs/FASE_4.md), [`FASE_5.md`](docs/FASE_5.md), [`FASE_6.md`](docs/FASE_6.md), [`FASE_7.md`](docs/FASE_7.md), [`FASE_8.md`](docs/FASE_8.md), [`FASE_9.md`](docs/FASE_9.md) y [`FASE_2_5D.md`](docs/FASE_2_5D.md).

Pendiente en hardware real y publicación manual: migración Room `4→5` sobre guardado real, prueba SAF de copias, duelo cercano entre dos Android (Bluetooth y LAN), revisión de accesibilidad (`360/412/800 dp`, fuente `200 %`, TalkBack, contraste, movimiento reducido), mediciones de rendimiento y firma de AAB fuera del repositorio.

## Estado previo

**Fase 5 · Cuartel, recuperación y memoria del ejército** implementada y verificada en JVM y compilación Android (`0.5.0-fase5`, `versionCode 5`), sobre el motor, la persistencia y la campaña de las fases anteriores:

- Cuartel offline con saldos de oro, provisiones y conocimiento; catálogo editable de costes y premios (`ProgressionCatalog`).
- Reclutamiento de sucesores con ID nuevo y biografía propia sin sobrescribir la del titular, que pasa a memoria histórica; recuperación de veteranos con su ID y biografía originales.
- Preparación de la próxima compañía al cerrar una expedición; gasto bloqueado durante expediciones activas y sin ventajas compradas en duelos.
- Entrenamiento con cuatro problemas propios (coronación, tenedor, clavada y mate) sin esperas y repetible como vía gratuita desde saldo cero.
- Títulos verificables `Fundador`, `Matagigantes` y `Ascendido` con rival, turno, repetición y crónicas locales basadas en plantillas y rasgos; reproducción de la hazaña sin conceder recursos.
- Persistencia Room versión 4 (migración 3→4, tabla `army_progression`, esquema `4.json`) con repositorios en memoria y Room.
- Pantallas de Cuartel y Entrenamiento, tarjeta de cuartel en Campaña y acceso desde Ejército.
- **86/86 pruebas JVM correctas** (14 nuevas de Fase 5, incluidas simulación de 10 derrotas, reapertura sin duplicar premios, reclutamiento repetido y reproducción de títulos); APK debug compilado (13 143 653 bytes) y lint con 0 errores (11 avisos de versiones disponibles).

Evidencia y pendientes en dispositivo: [`docs/FASE_0.md`](docs/FASE_0.md), [`docs/FASE_1.md`](docs/FASE_1.md), [`docs/FASE_2.md`](docs/FASE_2.md), [`docs/FASE_3.md`](docs/FASE_3.md), [`docs/FASE_4.md`](docs/FASE_4.md) y [`docs/FASE_5.md`](docs/FASE_5.md). La verificación manual y las capturas en dispositivo/emulador de las fases 3–5 siguen pendientes porque este entorno no dispone de `/dev/kvm` ni de dispositivo conectado.

## Matriz de versiones comprobada

| Componente | Versión |
|---|---|
| JDK usado en la compilación | OpenJDK 25.0.4.1 (Android Studio JBR) |
| Gradle Wrapper | 9.5.0 |
| Android Gradle Plugin | 9.3.1 |
| Kotlin | 2.4.21 |
| Plugin Compose Compiler | 2.4.21 (alineado con Kotlin) |
| Compose Multiplatform | 1.13.0 |
| KSP | 2.3.6 (declarado para fases posteriores) |
| AndroidX Activity Compose | 1.10.1 |
| kotlinx.coroutines | 1.11.0 (pruebas JVM) |
| compileSdk | 37.1 (API 37, nivel menor 1) |
| targetSdk | 37 |
| minSdk | 26 |
| Android SDK Build-Tools | 36.0.0 |

Las versiones están fijadas en `gradle/libs.versions.toml` y en `gradle/wrapper/gradle-wrapper.properties`. No se usan versiones dinámicas.

## Compilar y probar

Requisitos: JDK 17 o superior (la matriz se verificó con JDK 25), Android SDK con la plataforma API 37.1 y Gradle Wrapper incluido. En local, `ANDROID_HOME` o `local.properties` debe apuntar al SDK.

```bash
cd Proyecto
./gradlew :androidApp:assembleDebug
./gradlew :shared:jvmTest
./gradlew :androidApp:lintDebug
```

Tareas principales verificadas con `./gradlew tasks --all`:

- `:androidApp:assembleDebug` genera `androidApp/build/outputs/apk/debug/androidApp-debug.apk`.
- `:shared:jvmTest` ejecuta las pruebas comunes y JVM.
- `:androidApp:lintDebug` genera el informe en `androidApp/build/reports/lint-results-debug.html`.

En Windows usar `gradlew.bat`. El workflow `.github/workflows/ci.yml` repite estas tres tareas en cada cambio.

## Recursos de arte

- Referencia original sin modificar: `art-source/referencia/arte/*.png` (48 PNG de 32 × 32) y `art-source/referencia/atlas_32/` (`line_units.png` 256 × 256 y `march_units.png` 448 × 1280).
- Recursos 2.5D publicados: 48 PNG de 64 × 64 en `shared/src/commonMain/composeResources/drawable/<orden>_<clase>_<armadura>.png`, más `line_units.png` (512 × 512), `march_units.png` (896 × 2560), retratos y panoramas.
- Recursos de interfaz 0.8.5: 6 PNG (`hero_tree.png`, `hero_barracks.png`, `hero_campaign.png`, `hero_armory.png`, `hero_company.png` y `backdrop_forest.png`) en `composeResources/drawable/` y 10 fuentes TTF *Cormorant Garamond* / *EB Garamond* en `composeResources/font/`; licencias OFL en [`licenses/`](licenses/).
- Convención de nombre: `onice|alba|raiz|astro` + `raso|jinete|pesado|lancero|reina|rey` + `campana|gala`.
- Maestros editables 64 × 64: `art-source/pixel-masters/`; paletas por orden: `art-source/palettes/*.json`; catálogo publicado: `shared/src/commonMain/composeResources/files/catalog.json`.
- Regenerar y validar el lote: `python3 art-source/export-tools/build_pixel_art.py` y `python3 art-source/export-tools/audit_assets.py`.
- Los originales del prototipo web y los ZIP de `Originales/` quedan fuera de la aplicación y no se modifican.

## Notas de alcance

Sin conexión, sin cuentas, sin publicidad, sin analítica y sin claves de firma en el repositorio. El APK de depuración se firma con la clave de depuración local; no se incluye ninguna firma de publicación.
