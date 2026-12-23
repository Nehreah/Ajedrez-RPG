# Fase 2 · Motor de ajedrez comprobable

Estado de implementación de la **Fase 2** según [`Plan_Ajedrez_RPG_simple.md`](../Plan_Ajedrez_RPG_simple.md).

## Módulos creados (`shared/src/commonMain/kotlin/com/ajedrezrpg/shared/domain/chess/`)

Motor escrito íntegramente en Kotlin puro (sin dependencias de Android, Compose, SQL ni archivos):

- `ChessTypes.kt`: `Side`, `PieceKind`, `PieceId`, `ChessPiece`, `Square`, `CastlingRights`, `GameVariant` (`CLASSIC`, `NO_ENEMY_KING`), `Move`, `Board` inmutable de 64 casillas, `PositionKey`, `Position`, `DrawClaim`, `DrawReason`, `VariantVictoryReason` y `GameOutcome`.
- `ChessAttacks.kt`: cálculo puro de ataques (`isSquareAttackedBy`, `attackedSquaresByPiece`), compartido por ambas variantes.
- `PositionValidator.kt`: validación previa de posiciones antes de jugar, cargar o reproducir:
  - En `CLASSIC`: exactamente un rey por bando y el bando en espera no puede estar ya en jaque.
  - En `NO_ENEMY_KING`: exactamente un rey blanco y cero reyes negros (capítulos I–III de campaña).
  - Peones fuera de filas 1 y 8, sin `PieceId` duplicados, derechos de enroque coherentes con rey/torres en origen, captura al paso coherente con turno y peón enemigo, contadores no negativos.
- `ChessMoveGenerator.kt`: generación de candidatos pseudolegales (avances, capturas, al paso, cuatro promociones, candidatos de enroque) y `isInCheck`.
- `ChessRules.kt`:
  - Filtrado de legalidad (seguridad del rey, enroque fuera de jaque / sin pasar ni llegar a casilla atacada, prohibición de capturar al rey blanco en `NO_ENEMY_KING`).
  - `applyMove` / `applyMoveUnchecked`: preserva `PieceId` en promociones, revoca derechos de enroque al mover rey/torre o al capturar una torre en su casilla de origen, actualiza captura al paso, reloj de medio movimiento, número de jugada e historial de claves canónicas.
  - `evaluateOutcome` y `claimDraw`: distingue mate, ahogado, material insuficiente, tablas automáticas (quíntuple repetición y 75 movimientos) y reclamables (triple repetición y 50 movimientos), así como victoria por captura total o rendición enemiga en `NO_ENEMY_KING`.
  - `replay`, `perft`, `standardInitialPosition`, `fromFen` y `toFen`.

## Pruebas (`shared/src/commonTest/kotlin/com/ajedrezrpg/shared/domain/chess/ChessEngineTest.kt`)

11 pruebas nuevas que no requieren Android:

1. `perft` desde la posición inicial clásica: **20** (profundidad 1), **400** (profundidad 2) y **8 902** (profundidad 3).
2. `perft` de Kiwipete: **48** (profundidad 1) y **2 039** (profundidad 2).
3. Captura al paso que expone al rey en fila (rechazada).
4. Captura al paso legal retirando el peón correcto y limpiando el objetivo EP.
5. Enroque por casilla atacada y enroque estando en jaque (rechazados).
6. Captura de torre en su casilla de origen revocando el derecho de enroque.
7. Cuatro promociones (avance y captura) conservando el `PieceId` (por ejemplo, `pawn_e2`).
8. Reproducción desde posición inicial y lista de jugadas reconstruyendo tablero, contadores, turno e identidades.
9. Validador rechazando partida clásica sin rey negro y aceptando `NO_ENEMY_KING`.
10. Variante `NO_ENEMY_KING`: impide capturar al rey blanco, detecta victoria al eliminar enemigos y rendición cuando el rival queda sin jugadas legales.
11. Mate, ahogado, material insuficiente, tablas reclamables (50 movimientos / triple repetición) y tablas automáticas (75 movimientos / quíntuple repetición).

## Evidencia verificada en este entorno (offline)

- **`:shared:jvmTest`**: `BUILD SUCCESSFUL` — **27/27 pruebas correctas** (11 de `ChessEngineTest` + 16 previas de Fases 0 y 1).
- Nota: el motor no requiere cambios de interfaz ni permisos; la integración con el tablero interactivo corresponde a la **Fase 3**.
