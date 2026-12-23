# Fase 3 · Primer encuentro jugable

Estado de implementación de la **Fase 3** según [`Plan_Ajedrez_RPG_simple.md`](../Plan_Ajedrez_RPG_simple.md). La app pasa a `versionCode = 3` / `versionName = "0.3.0-fase3"`.

## Qué se implementó

### 1. Partida jugable y persistencia (`shared/src/commonMain`, `shared/src/androidMain`)

- `domain/chess/MatchEngine.kt`: operaciones puras para aplicar jugadas legales, registrar identidad de pieza movida y capturada (incluida captura al paso y promoción), reclamar tablas, calcular resultado legal y consultar movimientos legales.
- `domain/chess/MatchModels.kt`: escenarios `CLASSIC_LOCAL` (16 vs 16, jaque mate) y `QUEEN_WITHOUT_CROWN` (Isolde en d8 y dos caballos en b8/g8, variante sin rey rival), con IDs blancos asignados por casilla de origen (Mara = `pawn_e2` en e2) y alias rivales estables.
- `data/MatchCodec.kt`: serialización estable y sin dependencias externas de IDs por casilla e historial de jugadas.
- `data/InMemoryMatchRepository.kt`: implementación en memoria para JVM y pruebas.
- `androidMain/data/AjedrezDatabase.kt`: nueva tabla `active_match` de fila única, `MatchDao`, base Room **versión 2** y `MIGRATION_1_2` explícita. Esquema exportado en `shared/schemas/com.ajedrezrpg.shared.data.AjedrezDatabase/2.json`.
- `androidMain/data/RoomMatchRepository.kt`: reconstruye y valida la posición guardada al cargar; si el escenario o el historial son inválidos, descarta la fila corrupta. Al guardar valida de nuevo el historial completo.
- `AndroidAppContainer` y `MainActivity`: inyectan `MatchRepository` en la app; `resetKingdom` también elimina la partida activa.

### 2. Estado y sincronización con el rival (`shared/src/commonMain/kotlin/com/ajedrezrpg/shared/ui/AppState.kt`)

- Rutas `MatchSetup` y `MatchBoard`; pantalla de preparación accesible desde el ejército.
- Toda escritura de partida pasa por un `Mutex` y **se guarda antes de publicar** el nuevo estado en la UI, tanto la jugada del jugador como la respuesta rival, la reclamación de tablas y el giro del tablero.
- `revision` crece con cada jugada aceptada. La petición a la IA lleva `(matchId, revision, position)`; la respuesta se descarta si cambió la partida, la revisión o el turno, o si el movimiento ya no es legal.
- La IA se cancela al volver a la preparación, al cambiar de partida y al reiniciar el reino. Al reabrir la app con una partida cuyo turno es rival, se restaura el tablero (pila `Army → MatchSetup`) y se calcula **una sola** respuesta para esa revisión.
- Fallo o respuesta nula de la IA: se conserva la última jugada confirmada y aparece «Reintentar jugada rival».
- `SimpleChessAi` (Fase 2) elige solo jugadas legales con criterio material/jaque/centro y semilla determinista ligada a la revisión.

### 3. Interfaz (`shared/src/commonMain/kotlin/com/ajedrezrpg/shared/ui/board/`)

- `MatchSetupScreen.kt`: tarjeta de partida activa con «Continuar partida», tarjetas de los dos escenarios con vista previa de sprites, aviso antes de reemplazar una partida en curso y explicación de guardado.
- `MatchBoardScreen.kt`:
  - Tablero de 64 casillas accesibles (`testTag` `square_<casilla>`, descripción con bando, clase, nombre, selección, última jugada, captura legal y jaque).
  - Coordenadas con filas a la izquierda y columnas abajo; orientación reversible y persistida (blancas abajo por defecto; al girar, negras abajo y etiquetas invertidas). También se mantiene la orientación al reabrir.
  - Tocar origen y destino mueve; tocar una pieza solo selecciona para consultar su ficha. Un segundo toque en la misma casilla cancela; la tarjeta de información tiene botón separado «Abrir ficha de <nombre>» y «Cancelar selección». El arrastre se omite por ser opcional en el plan.
  - **Señales por color y forma**: última jugada con tinte y cuñas en esquinas; captura de la última jugada con rombo rojo y punto blanco; selección con marco; destinos legales con punto (avance) o anillo (captura legal); jaque con marco y triángulo rojo más indicador «Jaque». El registro textual resume la última jugada, capturas y revisión.
  - Diálogo de promoción con las cuatro clases y vista previa, conservando `PieceId`; cancelable.
  - Alternativa «Selección por coordenadas» con botones de 48 dp con desplazamiento horizontal, feedback de movimiento ilegal y botón «Mover origen → destino». El tablero se adapta al ancho disponible (`boardGridSizeDp`, máximo 560 dp) y toda la pantalla hace scroll vertical para pantallas pequeñas o texto ampliado.
  - Estado de turno, jaque, resultado, botones de reclamación de tablas (triple repetición / 50 movimientos), reintento de IA y registro de partida.
- `MatchPresentation.kt`: funciones puras de orientación, etiquetas, tamaño de tablero, descripción de piezas/resultados, última jugada y capturas.
- `ArmyScreen.kt`: botón «Jugar una partida» hacia la preparación.

### 4. Pruebas añadidas

- `MatchEngineTest` (6): creación de escenarios, jugada de Mara conservando ID/revisión, captura al paso, captura normal, promoción conservando `PieceId` y reclamación de tablas.
- `MatchCodecTest` (2): ida y vuelta de mapas/jugadas y rechazo de datos corruptos.
- `MatchFlowTest` (5): partida completa con guardado por jugada y una sola respuesta rival; cierre durante el turno rival y reapertura con restauración y una sola respuesta; descarte de respuesta obsoleta tras cambiar de partida; promoción en partida restaurada; fallo de IA con reintento.
- `MatchPresentationTest` (5): orientación/etiquetas reversibles, tamaño adaptable del tablero, captura/última jugada, ficha y sprites por bando, y textos de resultado.

## Evidencia verificada en este entorno (offline)

Comando ejecutado desde `Proyecto/` con `JAVA_HOME` (OpenJDK 25.0.4.1) y `ANDROID_HOME` configurados:

```bash
./gradlew clean :androidApp:assembleDebug :shared:jvmTest :androidApp:lintDebug --console=plain
```

Resultado: `BUILD SUCCESSFUL` (93 tareas, 44 s).

- **`:shared:jvmTest`**: **45/45 pruebas correctas**, 0 fallos, 0 errores, 0 omitidas:
  - `ChessEngineTest` 11, `KingdomModelsTest` 7, `SoldierModelsTest` 5, `ArtworkResourcesTest` 2, `AppStateHolderTest` 2 (27 previas de Fases 0–2).
  - `MatchEngineTest` 6, `MatchCodecTest` 2, `MatchFlowTest` 5, `MatchPresentationTest` 5 (18 nuevas de Fase 3).
- **`:androidApp:assembleDebug`**: `BUILD SUCCESSFUL`; APK en `Proyecto/androidApp/build/outputs/apk/debug/androidApp-debug.apk` (12 865 007 bytes). Versión `0.3.0-fase3`, `versionCode 3`.
- **`:androidApp:lintDebug`**: **0 errores, 11 avisos**, todos de versiones más recientes disponibles en dependencias/plugins (`GradleDependency`, `AndroidGradlePluginVersion`, `NewerVersionAvailable`); sin avisos de código nuevo.
- **Esquema Room**: `shared/schemas/com.ajedrezrpg.shared.data.AjedrezDatabase/2.json` contiene `active_match` con las mismas columnas y clave primaria que crea `MIGRATION_1_2`.
- **Alcance del APK**: manifiesto sin permiso de Internet; 48 recursos de sprite en `assets/composeResources/.../drawable`; sin HTML ni copias de `Originales/`/`art-source/`.

Nota sobre animaciones: en esta fase no hay animación de desplazamiento de piezas. El estado solo se publica una vez después de guardar la jugada; no existe ningún callback de animación que pueda reaplicar un movimiento. Las pruebas cubren que cada jugada incrementa la revisión una vez y que una respuesta rival obsoleta no modifica la partida.

## Pendiente de verificación manual en dispositivo/emulador

No fue posible obtener capturas ni ejecutar la app en un dispositivo: en este entorno no existe `/dev/kvm`, el emulador por software no llegó a arrancar y no hay dispositivo físico conectado (`adb` no está instalado). Por tanto, la evidencia visual de la Fase 3 y estas comprobaciones manuales siguen pendientes antes de dar por cerrada la salida del plan:

1. Fundar/elegir reino, entrar en «Jugar una partida», seleccionar a Mara en `e2`, moverla a `e4` y comprobar turno rival y respuesta única.
2. Cerrar el proceso durante el turno rival y reabrir: la app debe volver al tablero con exactamente una jugada rival añadida por turno.
3. Repetir con una captura, una promoción, el giro del tablero y una rotación de pantalla real.
4. Comprobar la UI en pantalla pequeña/texto ampliado: tablero desplazable, botones de coordenadas de 48 dp, diálogos y tarjeta de ficha.
5. Revisar TalkBack/teclado: foco por casilla, descripción de estado, botón «Abrir ficha» separado del toque en la pieza, diálogo de promoción y confirmación de reemplazo de partida.
6. Capturar la pantalla del encuentro real para el lote de tablero de la sección 4.1 del plan y crear la etiqueta Git de fase cuando el árbol de trabajo se confirme.
