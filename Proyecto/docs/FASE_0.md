# Fase 0 · Base reproducible en el PC

## Resultado

La Fase 0 queda implementada en los módulos `:androidApp` y `:shared`. La pantalla de prueba es `Fase0SamplerApp` (en `shared/src/commonMain/kotlin/com/ajedrezrpg/shared/ui/Fase0SamplerApp.kt`) y muestra:

- Una cuadrícula 3 × 2 con las seis clases: raso (peón), jinete (caballo), pesado (torre), lancero (alfil), reina (dama) y rey.
- Cada casilla de la cuadrícula mide lo mismo que una casilla de un tablero de ocho columnas que ocupa el ancho útil de la pantalla.
- Casillas alternas claras y oscuras para probar contraste y legibilidad de cada silueta.
- Selectores de orden (Ónice, Alba, Raíz, Astrolabio) y armadura (Campaña, Gala) para recorrer las 48 combinaciones del catálogo.
- Cambio de tema claro/oscuro y ficha del soldado seleccionado con vista ampliada sobre casilla clara y oscura.
- Semántica accesible: cada casilla anuncia clase, nombre de ajedrez, orden, armadura, tipo de casilla y estado de selección; el selector de tema y las vistas ampliadas tienen descripción propia.

## Medidas y colores

| Dato | Valor |
|---|---|
| Columnas del tablero de referencia | 8 |
| Ancho útil utilizado para calcular la casilla | Ancho de la pantalla menos 32 dp de margen horizontal (16 dp por lado) |
| Fórmula de la casilla | `ancho_util / 8` |
| Dispositivo de referencia disponible | AVD Medium Phone API 37.0: 1080 × 2400 px, densidad 420 dpi (2.625×) |
| Ancho lógico en el dispositivo de referencia | 1080 / 2.625 = 411.4 dp |
| Ancho útil en el dispositivo de referencia | 411.4 − 32 = 379.4 dp |
| Casilla calculada en el dispositivo de referencia | 47.4 dp ≈ 125 px |
| Vista ampliada de la ficha | Hasta 144 dp (≈ 378 px a 2.625×) |
| Casilla clara | `#D8CEB8` |
| Casilla oscura | `#4B435C` |
| Borde de selección sobre casilla oscura | `#ECC488` |
| Borde de selección sobre casilla clara | `#9E6B21` |
| Fondo de tema oscuro | `#171523` |
| Fondo de tema claro | `#F5F1E8` |

La casilla se calcula en tiempo de composición con `maxWidth / 8f` dentro de un `BoxWithConstraints`; la medida exacta depende del ancho real del dispositivo. Los valores de la tabla son los del AVD disponible, no una captura ejecutada en hardware.

## Recursos

- Ruta de los originales de referencia: `art-source/referencia/arte/*.png`.
- Ruta empaquetada en Compose Resources: `shared/src/commonMain/composeResources/drawable/<orden>_<clase>_<armadura>.png`.
- Ruta dentro del APK: `assets/composeResources/ajedrezrpg.shared.generated.resources/drawable/<id>.png`.
- Convención de identificadores: `onice|alba|raiz|astro` + `raso|jinete|pesado|lancero|reina|rey` + `campana|gala` (48 archivos).
- Tamaño verificado: todos los PNG son 32 × 32, RGBA con canal alfa, esquinas transparentes y al menos un píxel opaco.
- Los 48 archivos de producción son copia byte a byte de los originales de referencia; los originales no se modificaron.
- El dibujo usa `BitmapPainter` con `FilterQuality.None` y `ContentScale.Fit` para evitar suavizado.

## Comprobaciones ejecutadas

| Comando | Resultado |
|---|---|
| `./gradlew tasks --all` | `BUILD SUCCESSFUL`; se confirmaron `:androidApp:assembleDebug`, `:shared:jvmTest` y `:androidApp:lintDebug`. |
| `./gradlew :androidApp:assembleDebug` | `BUILD SUCCESSFUL`. APK generado en `androidApp/build/outputs/apk/debug/androidApp-debug.apk` (≈ 12 MB). |
| `./gradlew :shared:jvmTest` | `BUILD SUCCESSFUL`. 7 pruebas, 0 fallos: 5 de `SoldierModelsTest` (común) y 2 de `ArtworkResourcesTest` (JVM, incluye carga de los 48 PNG vía `Res.readBytes` y comparación con originales). |
| `./gradlew :androidApp:lintDebug` | `BUILD SUCCESSFUL`. 0 errores y 6 avisos, todos de versiones más nuevas disponibles (AGP, Gradle, Activity Compose y Kotlin); no hay avisos de manifiesto, icono ni respaldo. |

### Pruebas comunes y de recursos

- `shared/src/commonTest/kotlin/com/ajedrezrpg/shared/domain/army/SoldierModelsTest.kt`: unicidad de las 48 combinaciones, convención de identificadores, descripciones accesibles y nombres de clases/órdenes.
- `shared/src/jvmTest/kotlin/com/ajedrezrpg/shared/design/ArtworkResourcesTest.kt`: decodifica cada PNG cargado con Compose Resources, comprueba 32 × 32, canal alfa, transparencia en las cuatro esquinas, presencia de píxeles opacos y copia exacta respecto a `art-source/referencia/arte/`.

## Pendiente de dispositivo

No se pudo obtener una captura ejecutada en Android en este entorno:

- No existe `/dev/kvm` (virtualización deshabilitada), por lo que el emulador x86_64 no tiene aceleración por hardware.
- Se intentó arrancar el AVD `Medium_Phone_API_37.0` con emulación por software (`ANDROID_I_WANT_MY_TCG=yes`, `-accel off`, `-no-window`, `-gpu swiftshader_indirect`); el dispositivo permaneció en estado `offline` tras varios minutos de arranque y se detuvo sin poder instalar el APK ni capturar pantalla.
- Tampoco hay un teléfono físico conectado por ADB.

Queda pendiente para el autor, en un equipo con KVM o un teléfono real:

1. Instalar `androidApp/build/outputs/apk/debug/androidApp-debug.apk` y abrir la aplicación en modo avión.
2. Capturar la pantalla del muestrario y comprobar a 1× y 3× la nitidez y el contraste de las seis siluetas sobre ambas casillas.
3. Confirmar TalkBack, cambio de tema, cambio de orden/armadura y giro de pantalla.
4. Anexar la captura PNG, la densidad y el tamaño real de casilla observados al paquete de intercambio de la Fase 0.

Detenerse aquí antes de abrir la Fase 1, según el plan.
