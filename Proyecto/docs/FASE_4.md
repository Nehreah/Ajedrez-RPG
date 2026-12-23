# Fase 4 · Campaña «La caída de Eryndor»

Estado de implementación de la **Fase 4** según [`Plan_Ajedrez_RPG_simple.md`](../Plan_Ajedrez_RPG_simple.md). La app pasa a `versionCode = 4` / `versionName = "0.4.0-fase4"`.

## Qué se implementó

### 1. Dominio de campaña (`shared/src/commonMain/kotlin/com/ajedrezrpg/shared/domain/campaign/`)

- `CampaignModels.kt`:
  - Capítulos `CHAPTER_I`..`CHAPTER_IV` con título, objetivo, variante, perfil de IA y nombre del rival.
  - Roster de expedición con identidad permanente (`soldierId`), casilla de origen, clase original, clase actual y estado vivo/baja.
  - Estado persistible con `chapterStartRoster`, `prisoners`, `chapterStartPrisoners`, `completedChapters`, batalla activa, resolución y revisión.
- `CampaignEngine.kt` (transiciones puras):
  - Formaciones rivales: I Isolde (d8) y caballos (b8, g8); II Severin (a8), torre (h8) y alfil (c8); III alfil (f8) y ocho peones (a7–h7); IV formación clásica completa de 16 con Oswald en e8.
  - Blancas empiezan; I–III usan la variante sin rey rival. Solo el rey aliado requiere protección y el rival nunca puede capturarlo.
  - Captura aliada registra baja definitiva; captura rival registra prisionero por ID sin duplicados. Una pieza promovida conserva su ID y clase, y el prisionero promovido mantiene su identidad.
  - Si el rival se queda sin jugadas legales en I–III se rinde: sus supervivientes se retiran sin generar cautivos.
  - Ahogado aliado, repetición o tablas en I–III/IV permiten repetir el capítulo desde su entrada. `retryChapter` restaura roster y prisioneros de entrada y genera una batalla nueva.
  - Si solo queda el rey aliado antes de IV, la expedición se cierra por retirada (`EXPEDITION_WITHDRAWN`). Jaque mate aliado en IV completa la campaña (`EXPEDITION_COMPLETED`).
  - Cada batalla despliega a los supervivientes en sus casillas de origen con huecos vacíos; las promociones vuelven a la casilla del peón original conservando la clase. Se reinician captura al paso, contadores y derechos de enroque según la presencia del rey y las torres originales.
  - `validateState` rechaza resurrecciones, prisioneros desaparecidos, desajustes tablero/roster, piezas enemigas ajenas, cautivos sin registrar y prisioneros reaparecidos. `createChapterBattle(..., forceAlternativeDeployment = true)` ofrece un despliegue alternativo validado ante conflictos de promoción.
- `CampaignAi.kt`:
  - Reutiliza el generador legal de `ChessRules`.
  - Búsqueda con poda alfa-beta, profundidad máxima, límite de tiempo y evaluación por perfil desde la perspectiva negra.
  - Isolde pondera ataques dobles y amenazas materiales; Severin coordina líneas, movilidad y defensa mutua; Hijos del reino impulsan avance protegido y promoción; Oswald elige entre candidatos legales con evaluación superficial de ganancia inmediata, sin descontar recapturas futuras.
  - Semillas fijas para ordenar candidatos y repetibilidad; devuelve profundidad, nodos y tiempo medido.
- `CampaignSimulation.kt`:
  - Simulador local determinista con repositorio inyectado; guarda y recarga entre capítulos y después de cada jugada.
  - Políticas blancas `CAUTIOUS` y `RECKLESS` para comparar rutas con pocas y muchas bajas.
  - Informe con victorias, bajas por clase, vivos por clase, prisioneros por capítulo y distintos, eventos duplicados, repeticiones, abandonos, retiros, derrotas, tiempos de IA/parcial y guardados entre capítulos.

### 2. Persistencia Android

- `shared/src/commonMain/kotlin/com/ajedrezrpg/shared/data/CampaignCodec.kt`: serialización estable y sin dependencias externas de roster, prisioneros, capítulos completados y batalla activa; rechaza datos corruptos.
- `InMemoryCampaignRepository`: implementación para JVM y pruebas.
- `androidMain/data/AjedrezDatabase.kt`: tabla `campaign_state` de fila única, `CampaignDao`, base Room **versión 3** y `MIGRATION_2_3` explícita. Esquema exportado en `shared/schemas/com.ajedrezrpg.shared.data.AjedrezDatabase/3.json`.
- `androidMain/data/RoomCampaignRepository.kt`: valida estado, reconstruye la posición activa al cargar y elimina la fila si está corrupta; valida de nuevo al guardar.
- `AndroidAppContainer` y `MainActivity`: inyectan `CampaignRepository` en la app; `resetKingdom` elimina también la campaña guardada.

### 3. Estado, sincronización y UI

- `AppState.kt`:
  - Rutas `CampaignOverview` y `CampaignBoard`.
  - Toda mutación pasa por un `Mutex` y se guarda antes de publicar el estado en la UI (jugada, respuesta rival, tablas, giro, avance de capítulo y repetición).
  - La petición a la IA rival lleva `(campaignId, revision, capítulo, posición, semilla, tiempo, profundidad)`; la respuesta se descarta si cambió la expedición o la revisión, o si la jugada ya no es legal.
  - Al reabrir la app con una batalla guardada se restaura el tablero; si el turno es rival se calcula una sola respuesta para esa revisión. Fallo o respuesta nula muestra «Reintentar jugada rival».
  - `resetKingdom` cancela la IA y limpia el guardado de campaña.
- `CampaignOverviewScreen.kt`: resumen de expedición (vivos, bajas, prisioneros, promociones), continuar/ver resultado, nueva expedición con confirmación si hay una en curso, tarjetas de los cuatro capítulos con objetivo y conducta rival, y reglas.
- `CampaignBoardScreen.kt`: reutiliza tablero accesible, ficha de pieza, diálogo de promoción y selección por coordenadas de Fase 3; añade giro persistido, estado de turno, objetivo, resultado del capítulo, avance al siguiente capítulo, repetición desde la entrada, reintento de IA y diario de expedición con capturas y revisión.
- `ArmyScreen.kt`: acceso «Campaña · La caída de Eryndor».
- `MatchModels.kt`: alias legibles para las piezas rivales de campaña.

### 4. Pruebas añadidas (27 nuevas; 72 en total)

- `CampaignEngineTest` (13): formaciones y posiciones válidas de los cuatro capítulos; captura/baja/prisionero sin duplicados ni reaparición; rendición rival sin cautivos; jaque mate aliado como derrota; retirada con solo rey antes de IV; ahogado aliado y repetición con restauración de recursos; promoción aliada y enemiga con ID/clase; despliegue alternativo; huecos y derechos de enroque; tercera repetición reclamada; tablas en IV; rey aliado nunca capturable en la variante.
- `CampaignAiTest` (5): legalidad y determinismo con semilla fija por perfil; límite de tiempo; elección de ganancia inmediata de Oswald ignorando recaptura; evaluación de coordinación/desgaste/ataque doble; búsqueda alfa-beta encontrando mate en uno.
- `CampaignCodecTest` (3): ida y vuelta de expedición y batalla; promociones, bajas y prisioneros; rechazo de datos corruptos.
- `CampaignFlowTest` (4): inicio y jugada con guardado y una sola respuesta rival; cierre durante turno rival y reanudación; descarte de respuesta de expedición anterior; avance de capítulo con supervivientes y repetición restaurando la entrada.
- `CampaignSimulationTest` (2): campaña completa con guardado entre capítulos, verificación de bajas/prisioneros/roster final de 16 personajes y comparación de rutas cauta/imprudente.

## Evidencia verificada en este entorno (offline)

Comando ejecutado desde `Proyecto/` con `JAVA_HOME` (OpenJDK 25.0.4.1) y `ANDROID_HOME` configurados:

```bash
./gradlew clean :androidApp:assembleDebug :shared:jvmTest :androidApp:lintDebug --console=plain
```

Resultado: `BUILD SUCCESSFUL` (93 tareas, 55 s).

- **`:shared:jvmTest`**: **72/72 pruebas correctas**, 0 fallos, 0 errores, 0 omitidas:
  - 45 previas de Fases 0–3.
  - 27 nuevas de Fase 4: `CampaignEngineTest` 13, `CampaignAiTest` 5, `CampaignCodecTest` 3, `CampaignFlowTest` 4, `CampaignSimulationTest` 2.
- **`:androidApp:assembleDebug`**: `BUILD SUCCESSFUL`; APK en `Proyecto/androidApp/build/outputs/apk/debug/androidApp-debug.apk` (13 028 906 bytes). Versión `0.4.0-fase4`, `versionCode 4`.
- **`:androidApp:lintDebug`**: **0 errores, 11 avisos**, todos de versiones más recientes disponibles en dependencias/plugins (`GradleDependency`, `AndroidGradlePluginVersion`, `NewerVersionAvailable`); sin avisos de código nuevo.
- **Esquema Room**: `shared/schemas/com.ajedrezrpg.shared.data.AjedrezDatabase/3.json` contiene `campaign_state` con las mismas columnas y clave primaria que crea `MIGRATION_2_3`.
- **Alcance del APK**: manifiesto sin permiso de Internet (solo permiso interno `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`); 48 recursos de sprite; sin HTML, JavaScript ni copias de `Originales/`/`art-source/`.

### Simulaciones locales de campaña (JVM, semillas fijas)

Configuración: profundidad blanca 3, negra 2, límite de tiempo 5000 ms por búsqueda, máximo 200 plies por capítulo. Los tiempos son de este entorno y pueden variar.

| Ruta | Estado | Jugadas (I/II/III/IV) | Tiempo total / IA | Vivos | Bajas por clase | Prisioneros | Repeticiones | Abandonos / derrotas / retiros |
|---|---|---|---|---|---|---|---|---|
| Cauta (`CAUTIOUS`, semilla 20260404) | 4/4 capítulos, victoria | 198 (49/51/47/51) | 5 347 ms / 271 ms | 7 (rey 1, torre 1, alfil 1, caballo 2, peón 2) | 9 (dama 1, torre 1, alfil 1, peón 6) | 24 distintos de 24 | 0 | 0 / 0 / 0 |
| Imprudente (`RECKLESS`, semilla +77) | 4/4 capítulos, victoria | 1 342 (39/61/85/1 157) | 6 929 ms / 64 ms | 4 | 12 | 30 distintos de 30 | 15 | 0 / 0 / 0 |

Comprobaciones de las simulaciones:

- Tres guardados y recargas entre capítulos en ambas rutas (I→II, II→III, III→IV).
- Ninguna baja confirmada reaparece en un capítulo posterior; ningún prisionero reaparece sobre el tablero ni se duplica en los eventos registrados.
- El roster final conserva los 16 personajes originales con sus IDs y casillas de origen; el rey sigue vivo.
- Todos los capítulos requieren al menos 39 plies en las rutas probadas: ninguna apertura resuelve un capítulo de forma trivial, por lo que no fue necesario ajustar las posiciones iniciales.
- La ruta imprudente acumula más bajas (12 frente a 9), conserva menos supervivientes (4 frente a 7) y necesita repeticiones en el capítulo IV.

## Pendiente de verificación manual en dispositivo/emulador

No fue posible obtener capturas ni ejecutar la app en un dispositivo: en este entorno no existe `/dev/kvm`, el emulador por software no llegó a arrancar y no hay dispositivo físico conectado (`adb` no está instalado). Por tanto, la evidencia visual de la Fase 4 y estas comprobaciones manuales siguen pendientes antes de dar por cerrada la salida del plan:

1. Desde Ejército, abrir la campaña, iniciar expedición, mover una pieza blanca y comprobar la respuesta rival y el guardado.
2. Cerrar el proceso durante el turno rival y reabrir: debe restaurarse el capítulo con una sola respuesta añadida para esa revisión.
3. Completar los cuatro capítulos en dispositivo comprobando el guardado entre capítulos, que no reaparecen bajas, que no se duplican prisioneros y que el resumen final conserva los 16 personajes.
4. Provocar una promoción aliada y verificar que conserva clase e ID al avanzar de capítulo y vuelve a la casilla del peón original; comprobar huecos y enroque con torres ausentes.
5. Probar tablas/repetición en I–III y IV, retirada con solo rey antes de IV, derrota por mate y reinicio de reino.
6. Revisar en pantalla pequeña/texto ampliado, TalkBack/teclado, selección por coordenadas, diálogo de promoción, giro de tablero y orientación.
7. Capturar pantallas reales del resumen y tablero de campaña para el lote artístico correspondiente y crear la etiqueta Git de fase cuando el árbol de trabajo se confirme.
