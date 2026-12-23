# Fase 5 · Cuartel, recuperación y memoria del ejército

Estado de implementación de la **Fase 5** según [`Plan_Ajedrez_RPG_simple.md`](../Plan_Ajedrez_RPG_simple.md). La app pasa a `versionCode = 5` / `versionName = "0.5.0-fase5"`.

## Qué se implementó

### 1. Dominio de cuartel y memoria (`shared/src/commonMain/kotlin/com/ajedrezrpg/shared/domain/progression/`)

- `ProgressionModels.kt`:
  - `ResourceAmount` con oro, provisiones y conocimiento; constructor y operaciones impiden saldos negativos.
  - `ProgressionCatalog` editable con costes de recluta, preparación de compañía, especialización, recompensas de capítulo/victoria/derrota/retirada y recompensa de entrenamiento.
  - `SoldierSpecialization` (`Vanguardia`, `Táctica`, `Estrategia`): memoria y prestigio comprados con conocimiento; no intervienen en `MatchEngine` ni conceden ventajas en duelos.
  - `TrainingCatalog` con cuatro problemas propios: coronación (`a7a8q`), tenedor (`b5d6`), clavada (`c4f7`) y mate en una (`g1g7`). Las soluciones se validan contra el generador legal real.
  - `TitleId` (`Fundador`, `Matagigantes`, `Ascendido`) y `TitleAward` con evento, campaña/partida, rival, turno, FEN inicial, variante, repetición UCI, pieza capturada y crónica.
  - `ArmyProgression` persistible: recursos, perfiles históricos, títulos, problemas resueltos, especializaciones, claves de premios aplicados, contador de reclutas y estado de preparación de la compañía.
- `ProgressionEngine.kt`:
  - Fundación: desbloquea `Fundador` con evento `founder:<kingdomId>` y crónica local.
  - Reclutamiento de sucesor: cuesta oro/provisiones, crea un `SoldierProfile` con **ID nuevo**, misma clase y casilla, rasgos y biografía propias; archiva al titular anterior sin sobrescribir nombre, biografía, rasgos ni ID. Valida la formación de 16 con `ArmyFactory.validateRoster`.
  - Recuperación de veterano: restaura un perfil histórico con su ID y biografía originales en una casilla compatible; el titular saliente pasa a memoria. Diferencia sucesor nuevo (`isVeteranReturn = false`) de veterano recuperado (`true`).
  - Preparación de compañía: cuesta provisiones; al cerrar una expedición la compañía queda pendiente de preparación. No se gasta nada con una expedición activa.
  - Entrenamiento: sin coste ni esperas; concede recursos y puede repetirse. Con saldo cero es la vía gratuita para costear la preparación y el reclutamiento antes de una nueva expedición.
  - Reconciliación de campaña: recompensas de capítulo y cierre idempotentes por clave; reabrir el resultado no duplica premios; la preparación de la compañía posterior sobrevive a reabrir la campaña cerrada; los títulos se conceden una sola vez.
  - Títulos verificables: `Matagigantes` al capturar una dama rival con pieza blanca; `Ascendido` al promocionar un peón blanco; ambos guardan rival, turno y repetición. `reconcileMatch` observa duelos sin conceder recursos ni ventajas.
  - `reproduceCapture`: reproduce la repetición guardada, verifica captura de dama o promoción y devuelve el resultado sin modificar recursos, títulos ni eventos. Una repetición corrupta se marca como no verificada.
  - `ChronicleGenerator`: plantillas locales que combinan nombre del soldado, hasta dos rasgos de personalidad, rival, turno y tipo de pieza capturada.

### 2. Persistencia Android

- `ProgressionCodec`: serialización textual estable con escapes para separadores, saltos de línea, perfiles históricos, títulos, especializaciones, entrenamiento y claves aplicadas; rechaza versión desconocida, recursos negativos, títulos/eventos duplicados y perfiles corruptos.
- `InMemoryProgressionRepository` para JVM y pruebas; `RoomProgressionRepository` valida al guardar y elimina filas corruptas al cargar.
- `AjedrezDatabase`: tabla `army_progression` de fila única, `ProgressionDao`, base Room **versión 4** y `MIGRATION_3_4` explícita. Esquema exportado en `shared/schemas/com.ajedrezrpg.shared.data.AjedrezDatabase/4.json`.
- `AndroidAppContainer` y `MainActivity`: inyectan `ProgressionRepository`; `resetKingdom` limpia también el progreso del cuartel.

### 3. Estado y UI

- `AppState.kt`:
  - Rutas `Barracks` y `Training(problemId)`; estado `progression` y `reproduction`.
  - Acciones persistentes y serializadas con `progressionMutex`: entrenar, preparar compañía, reclutar sucesor, recuperar veterano, comprar especialización y reproducir título.
  - Reconciliación al iniciar, tras cada jugada/respuesta/tablas/avance/repetición de campaña y tras jugadas de duelo; los guardados existentes se conservan si falla el guardado del cuartel.
  - `startCampaign` exige la compañía preparada cuando existe una expedición anterior cerrada. Reclutar, preparar y especializar se rechaza durante una expedición activa.
  - `resetKingdom` cancela trabajos pendientes y limpia reino, partida, campaña y cuartel.
- `BarracksScreen.kt`: saldos, estado de compañía, botón de preparación, catálogo de entrenamiento, formación titular con reclutamiento, memoria histórica con recuperación de veteranos, compra de especializaciones y títulos con crónica y botón de reproducción verificada.
- `TrainingScreen.kt`: tablero interactivo por coordenadas para cada problema, selección de pieza/destino, elección de promoción, pista, reinicio local y estado de resuelto.
- `CampaignOverviewScreen.kt`: tarjeta de cuartel con saldos, estado de la próxima compañía, preparación y acceso directo al Cuartel.
- `ArmyScreen.kt` y `AjedrezRpgApp.kt`: acceso «Cuartel · recursos y memoria» y cableado de las nuevas rutas.

### 4. Pruebas añadidas (14 nuevas; 86 en total)

- `ProgressionEngineTest` (9):
  - Fundador verificable.
  - Los cuatro problemas de entrenamiento resuelven su tipo, se pueden repetir y rechazan jugadas legales incorrectas.
  - Reclutamiento conserva biografía/ID histórico, crea ID nuevo, reclutamiento repetido sin duplicados y recuperación de veterano con su ID original.
  - Bloqueo de gasto en campaña activa y con saldo insuficiente.
  - Saldo cero con vía gratuita de entrenamiento para preparar y reclutar formación reglamentaria.
  - Catálogo editable aplicado a costes y premios.
  - Simulación de 10 derrotas seguidas, reapertura sin premios duplicados, reclutamiento repetido, preparación persistente y saldos nunca negativos.
  - Títulos Matagigantes y Ascendido con rival, turno, repetición y crónica; reproducción verificada sin recursos y repetición corrupta rechazada.
  - Reconciliación idempotente de capítulos y victoria.
- `ProgressionCodecTest` (2): ida y vuelta con recursos, memoria, títulos, especializaciones, entrenamiento y caracteres escapados; rechazo de datos corruptos.
- `ProgressionFlowTest` (3):
  - Saldo cero: entrenar gratis, preparar compañía e iniciar nueva expedición; bloqueo de gasto durante campaña activa.
  - Cambiar titular por recluta conservando biografía al reabrir; recuperar veterano después.
  - Duelo con captura de dama desbloquea Matagigantes y reproducirlo no modifica recursos ni títulos.

## Evidencia verificada en este entorno (offline)

Comando ejecutado desde `Proyecto/` con `JAVA_HOME` (OpenJDK 25.0.4.1) y `ANDROID_HOME` configurados:

```bash
./gradlew clean :androidApp:assembleDebug :shared:jvmTest :androidApp:lintDebug --console=plain
```

Resultado: `BUILD SUCCESSFUL` (93 tareas, 52 s).

- **`:shared:jvmTest`**: **86/86 pruebas correctas**, 0 fallos, 0 errores, 0 omitidas:
  - 72 previas de Fases 0–4.
  - 14 nuevas de Fase 5: `ProgressionEngineTest` 9, `ProgressionCodecTest` 2, `ProgressionFlowTest` 3.
- **`:androidApp:assembleDebug`**: `BUILD SUCCESSFUL`; APK en `Proyecto/androidApp/build/outputs/apk/debug/androidApp-debug.apk` (13 143 653 bytes). Versión `0.5.0-fase5`, `versionCode 5`.
- **`:androidApp:lintDebug`**: **0 errores, 11 avisos**, todos de versiones más recientes disponibles en dependencias/plugins (`GradleDependency` 6, `AndroidGradlePluginVersion` 3, `NewerVersionAvailable` 2); sin avisos de código nuevo.
- **Esquema Room**: `shared/schemas/com.ajedrezrpg.shared.data.AjedrezDatabase/4.json` contiene `army_progression` (`id` INTEGER PK, `serialized` TEXT) coincidente con `MIGRATION_3_4`.
- **Alcance del APK**: manifiesto sin permiso de Internet (solo permiso interno `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`); 48 recursos de sprite; sin HTML, JavaScript ni copias de `Originales/`/`art-source/`.

### Simulación local de Fase 5 (JVM)

- `diezDerrotasReaperturaYReclutamientoRepetidoSinSaldosNegativos`: 10 derrotas seguidas, 10 reclutas con ID único, 10 biografías archivadas (sin duplicados), reapertura del resultado sin premios extra, preparación de compañía persistente y saldo final `20 oro · 0 provisiones · 10 conocimiento`, siempre no negativo y sin bloqueos.
- Las pruebas de entrenamiento resuelven los cuatro problemas propios y confirman que repetir uno concede recompensa sin esperas; los costes y premios se sustituyen en `ProgressionCatalog` sin tocar reglas.
- La reproducción de `Matagigantes`, `Ascendido` y `Fundador` verifica la repetición local y deja recursos y títulos intactos.

## Pendiente de verificación manual en dispositivo/emulador

No fue posible obtener capturas ni ejecutar la app en un dispositivo: en este entorno no existe `/dev/kvm`, el emulador por software no llegó a arrancar y no hay dispositivo físico conectado (`adb` no está instalado). Por tanto, la evidencia visual de las Fases 3–5 y estas comprobaciones manuales siguen pendientes:

1. Desde Ejército, abrir Cuartel y comprobar saldos, catálogo de entrenamiento, formación titular, memoria histórica, especializaciones y títulos.
2. Entrenar los cuatro problemas en `TrainingScreen`, incluida la elección de promoción en coronación, y verificar recompensa repetible.
3. Cambiar un titular por un recluta, confirmar que la biografía anterior permanece en Memoria histórica y recuperar después al veterano con su ID original.
4. Cerrar una expedición (derrota/victoria/retirada), comprobar que la compañía queda por preparar, entrenar con saldo cero, preparar y empezar otra expedición.
5. Provocar Matagigantes en duelo o campaña y Ascendido con una promoción; revisar rival, turno, crónica y pulsar «Reproducir captura» comprobando que no cambian los saldos.
6. Verificar que durante una expedición activa los botones de reclutar/preparar/especializar no gastan recursos y que los duelos no reciben ventajas por especializaciones ni títulos.
7. Revisar en pantalla pequeña/texto ampliado, TalkBack/teclado, orientación y contraste; capturar pantallas reales del Cuartel, entrenamiento y crónicas para el lote artístico correspondiente.
