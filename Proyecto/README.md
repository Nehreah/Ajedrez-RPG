# Ajedrez RPG simple

Proyecto Android primero con Kotlin Multiplatform y Compose Multiplatform. El plan completo de producto y fases está en [`Plan_Ajedrez_RPG_simple.md`](Plan_Ajedrez_RPG_simple.md).

## Estado actual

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

- Referencia original sin modificar: `art-source/referencia/arte/*.png` (48 PNG de 32 × 32).
- Recursos de la aplicación: `shared/src/commonMain/composeResources/drawable/<orden>_<clase>_<armadura>.png`.
- Convención de nombre: `onice|alba|raiz|astro` + `raso|jinete|pesado|lancero|reina|rey` + `campana|gala`.
- Los originales del prototipo web y los ZIP de `Originales/` quedan fuera de la aplicación y no se modifican.

## Notas de alcance

Sin conexión, sin cuentas, sin publicidad, sin analítica y sin claves de firma en el repositorio. El APK de depuración se firma con la clave de depuración local; no se incluye ninguna firma de publicación.
