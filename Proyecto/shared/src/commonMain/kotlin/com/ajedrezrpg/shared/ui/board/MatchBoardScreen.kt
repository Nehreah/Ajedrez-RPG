package com.ajedrezrpg.shared.ui.board

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.ui.zIndex
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import com.ajedrezrpg.shared.design.UnitAttackState
import com.ajedrezrpg.shared.design.UnitMotionState
import com.ajedrezrpg.shared.design.UnitRenderer
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.HorizontalDivider
import com.ajedrezrpg.shared.design.AjedrezCard
import com.ajedrezrpg.shared.design.AjedrezPrimaryButton
import com.ajedrezrpg.shared.design.AjedrezSecondaryButton
import com.ajedrezrpg.shared.design.BoardPalette
import com.ajedrezrpg.shared.design.BottomSelectionBar
import com.ajedrezrpg.shared.design.ElegantGlyph
import com.ajedrezrpg.shared.design.ElegantIcon
import com.ajedrezrpg.shared.design.MedievalIcon
import com.ajedrezrpg.shared.design.MedievalRoundButton
import com.ajedrezrpg.shared.design.LocalHighContrast
import com.ajedrezrpg.shared.design.LocalReducedMotion
import com.ajedrezrpg.shared.design.LocalSoundController
import com.ajedrezrpg.shared.design.LocalSpacing
import com.ajedrezrpg.shared.design.MedievalColors
import com.ajedrezrpg.shared.design.OrnamentalDivider
import com.ajedrezrpg.shared.design.PixelSprite
import com.ajedrezrpg.shared.design.ScreenTopBar
import com.ajedrezrpg.shared.design.SectionHeader
import com.ajedrezrpg.shared.design.SoldierPortrait
import com.ajedrezrpg.shared.design.SoundEffect
import com.ajedrezrpg.shared.design.SpriteCatalog
import com.ajedrezrpg.shared.design.StatusPill
import com.ajedrezrpg.shared.domain.army.KingdomProfile
import com.ajedrezrpg.shared.domain.chess.ChessPiece
import com.ajedrezrpg.shared.domain.chess.ChessRules
import com.ajedrezrpg.shared.domain.chess.DrawClaim
import com.ajedrezrpg.shared.domain.chess.GameOutcome
import com.ajedrezrpg.shared.domain.chess.MatchState
import com.ajedrezrpg.shared.domain.chess.Move
import com.ajedrezrpg.shared.domain.chess.PieceKind
import com.ajedrezrpg.shared.domain.chess.Position
import com.ajedrezrpg.shared.domain.chess.Side
import com.ajedrezrpg.shared.domain.chess.Square
import com.ajedrezrpg.shared.design.MedievalSerif

@Composable
fun MatchBoardScreen(
    kingdom: KingdomProfile,
    match: MatchState,
    position: Position,
    outcome: GameOutcome,
    aiThinking: Boolean,
    errorMessage: String?,
    onPlayerMove: (Move) -> Unit,
    onToggleFlip: () -> Unit,
    onOpenSoldierDetail: (String) -> Unit,
    onClaimDraw: (DrawClaim) -> Unit,
    onRetryAi: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = LocalSpacing.current
    val reducedMotion = LocalReducedMotion.current
    val sound = LocalSoundController.current
    val canInteract = !aiThinking && outcome is GameOutcome.Ongoing && position.sideToMove == Side.WHITE

    var selectedSquareText by rememberSaveable(match.matchId) { mutableStateOf<String?>(null) }
    var promotionFromText by rememberSaveable(match.matchId) { mutableStateOf<String?>(null) }
    var promotionToText by rememberSaveable(match.matchId) { mutableStateOf<String?>(null) }
    var showCoordinates by rememberSaveable { mutableStateOf(false) }
    var showJournal by rememberSaveable { mutableStateOf(false) }
    var showMoreMenu by rememberSaveable { mutableStateOf(false) }
    var originFile by rememberSaveable { mutableStateOf("e") }
    var originRank by rememberSaveable { mutableStateOf("2") }
    var destinationFile by rememberSaveable { mutableStateOf("e") }
    var destinationRank by rememberSaveable { mutableStateOf("4") }
    var coordinateFeedback by rememberSaveable { mutableStateOf<String?>(null) }
    var tapFeedbackMessage by rememberSaveable(match.matchId) { mutableStateOf<String?>(null) }
    var tapFeedbackWarning by rememberSaveable(match.matchId) { mutableStateOf(false) }
    var lastSoundMoveCount by rememberSaveable(match.matchId) { mutableStateOf(match.moveHistory.size) }

    LaunchedEffect(match.matchId, match.revision, match.claimedDrawReason) {
        selectedSquareText = null
        promotionFromText = null
        promotionToText = null
        coordinateFeedback = null
        tapFeedbackMessage = null
        tapFeedbackWarning = false
        val newMoveApplied = match.moveHistory.size > lastSoundMoveCount
        if (newMoveApplied) {
            val effect = when {
                outcome is GameOutcome.Checkmate || outcome is GameOutcome.VariantVictory -> SoundEffect.VICTORY
                outcome is GameOutcome.Ongoing && outcome.inCheck -> SoundEffect.CHECK
                match.moveHistory.lastOrNull()?.promotion != null -> SoundEffect.PROMOTION
                match.moveHistory.lastOrNull()?.capturedPieceId != null -> SoundEffect.CAPTURE
                else -> SoundEffect.MOVE
            }
            sound.play(effect)
        }
        lastSoundMoveCount = match.moveHistory.size
    }

    val selectedSquare = selectedSquareText?.let { Square.tryFromAlgebraic(it) }
    val selectedPiece = selectedSquare?.let { position.board[it] }
    val legalMovesByTarget: Map<Square, List<Move>> = remember(match.revision, selectedSquareText, position) {
        if (selectedSquare != null && selectedPiece?.side == Side.WHITE) {
            ChessRules.legalMovesFrom(position, selectedSquare).groupBy { it.to }
        } else {
            emptyMap()
        }
    }
    val checkSquare = remember(position, outcome) { checkedKingSquare(position, outcome) }
    val lastMove = match.lastMove
    val lastMoveCapture = lastMoveWasCapture(match)

    fun chooseSquare(square: Square) {
        val currentSelection = selectedSquareText?.let { Square.tryFromAlgebraic(it) }
        when (val result = handleBoardSquareTap(
            position = position,
            outcome = outcome,
            currentSelection = currentSelection,
            tappedSquare = square,
            canInteract = canInteract,
            aiThinking = aiThinking
        )) {
            is BoardTapResult.Select -> {
                selectedSquareText = result.square?.algebraic
                tapFeedbackMessage = result.notice?.message
                tapFeedbackWarning = result.notice?.isWarning == true
            }
            is BoardTapResult.ExecuteMove -> {
                onPlayerMove(result.move)
                selectedSquareText = null
                tapFeedbackMessage = null
                tapFeedbackWarning = false
            }
            is BoardTapResult.RequestPromotion -> {
                promotionFromText = result.from.algebraic
                promotionToText = result.to.algebraic
                tapFeedbackMessage = null
                tapFeedbackWarning = false
            }
        }
    }

    val activeNotice: BoardNotice? = tapFeedbackMessage?.let {
        BoardNotice(it, tapFeedbackWarning)
    } ?: explainBoardSelection(
        position = position,
        outcome = outcome,
        selectedSquare = selectedSquare,
        canInteract = canInteract,
        aiThinking = aiThinking
    )

    fun applyCoordinateMove() {
        val origin = Square.tryFromAlgebraic(originFile + originRank)
        val destination = Square.tryFromAlgebraic(destinationFile + destinationRank)
        if (origin == null || destination == null) {
            coordinateFeedback = "Coordenada inválida."
            return
        }
        if (!canInteract) {
            coordinateFeedback = when {
                aiThinking -> "Espera a que termine el turno rival."
                outcome !is GameOutcome.Ongoing -> "La partida ha terminado."
                else -> "No es tu turno."
            }
            return
        }
        val candidates = ChessRules.legalMovesFrom(position, origin).filter { it.to == destination }
        if (candidates.isEmpty()) {
            coordinateFeedback = "Movimiento no legal: ${origin.algebraic} → ${destination.algebraic}."
            selectedSquareText = origin.algebraic
            return
        }
        if (candidates.any { it.promotion != null }) {
            selectedSquareText = origin.algebraic
            promotionFromText = origin.algebraic
            promotionToText = destination.algebraic
            coordinateFeedback = null
        } else {
            onPlayerMove(candidates.first())
            selectedSquareText = null
            coordinateFeedback = null
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 720.dp
        val sideContent: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                MatchStatusCard(
                    match = match,
                    position = position,
                    outcome = outcome,
                    aiThinking = aiThinking,
                    reducedMotion = reducedMotion,
                    canInteract = canInteract,
                    errorMessage = errorMessage,
                    onClaimDraw = onClaimDraw,
                    onRetryAi = onRetryAi
                )

                PieceInfoCard(
                    kingdom = kingdom,
                    selectedSquare = selectedSquare,
                    selectedPiece = selectedPiece,
                    onOpenSoldierDetail = onOpenSoldierDetail,
                    onClearSelection = {
                        selectedSquareText = null
                        promotionFromText = null
                        promotionToText = null
                    }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs)
                ) {
                    AjedrezSecondaryButton(
                        text = "Girar tablero",
                        onClick = onToggleFlip,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("flip_board")
                    )
                    AjedrezSecondaryButton(
                        text = if (showCoordinates) "Ocultar coordenadas" else "Selección por coordenadas",
                        onClick = { showCoordinates = !showCoordinates },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("toggle_coordinate_picker")
                    )
                }

                if (showCoordinates) {
                    CoordinatePicker(
                        originFile = originFile,
                        originRank = originRank,
                        destinationFile = destinationFile,
                        destinationRank = destinationRank,
                        canInteract = canInteract,
                        feedback = coordinateFeedback,
                        onOriginFile = { originFile = it },
                        onOriginRank = { originRank = it },
                        onDestinationFile = { destinationFile = it },
                        onDestinationRank = { destinationRank = it },
                        onApply = ::applyCoordinateMove
                    )
                }

                AjedrezCard {
                    Text(
                        text = "Registro de la partida",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = lastMoveDescription(match, kingdom) ?: "Aún no hay jugadas registradas.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("last_move_text")
                    )
                    Text(
                        text = "Jugadas: ${match.moveHistory.size} · Capturas propias: " +
                            "${capturedCount(match, Side.WHITE)} · Capturas rivales: " +
                            "${capturedCount(match, Side.BLACK)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Revisión de guardado: ${match.revision} · ID de partida: ${match.matchId}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = "Toca origen y destino para mover. Un toque selecciona la pieza para consultarla; " +
                        "para abrir su ficha usa el botón \"Abrir ficha\" de la tarjeta de información.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.md, vertical = spacing.xs),
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MedievalRoundButton(
                    icon = MedievalIcon.CHEVRON_LEFT,
                    onClick = onBack,
                    contentDescription = "Atrás",
                    modifier = Modifier.testTag("nav_back")
                )
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "ENCUENTRO LOCAL",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = MedievalSerif,
                            letterSpacing = 2.4.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MedievalColors.Gold
                    )
                    Text(
                        text = match.scenario.title,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = MedievalSerif,
                            fontSize = 23.sp
                        ),
                        color = MedievalColors.Cream,
                        textAlign = TextAlign.Center
                    )
                }
                MedievalRoundButton(
                    icon = MedievalIcon.ELLIPSIS,
                    onClick = { showMoreMenu = true },
                    contentDescription = "Más opciones"
                )
            }

            OrnamentalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ElegantIcon(
                    icon = MedievalIcon.SWORD,
                    size = 15.dp,
                    tint = MedievalColors.Gold
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = match.scenario.subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = MedievalSerif,
                        fontStyle = FontStyle.Italic
                    ),
                    color = MedievalColors.Subtext,
                    textAlign = TextAlign.Center
                )
            }

            if (isWide) {
                if (activeNotice != null) {
                    BoardNoticeBanner(notice = activeNotice)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.md),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(modifier = Modifier.weight(1.1f)) {
                        MatchBoardGrid(
                            kingdom = kingdom,
                            position = position,
                            match = match,
                            lastMove = lastMove,
                            lastMoveCapture = lastMoveCapture,
                            selectedSquare = selectedSquare,
                            legalMovesByTarget = legalMovesByTarget,
                            checkSquare = checkSquare,
                            onSquareClick = ::chooseSquare
                        )
                    }
                    Box(modifier = Modifier.weight(0.9f)) {
                        sideContent()
                    }
                }
            } else {
                MatchBoardGrid(
                    kingdom = kingdom,
                    position = position,
                    match = match,
                    lastMove = lastMove,
                    lastMoveCapture = lastMoveCapture,
                    selectedSquare = selectedSquare,
                    legalMovesByTarget = legalMovesByTarget,
                    checkSquare = checkSquare,
                    onSquareClick = ::chooseSquare
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val turnText = when {
                        aiThinking -> "Pensando jugada rival…"
                        outcome !is GameOutcome.Ongoing -> describeOutcome(outcome)?.headline ?: "Partida terminada"
                        position.sideToMove == Side.WHITE -> "Tu turno"
                        else -> "Turno rival"
                    }
                    Text(
                        text = "●  $turnText",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = MedievalSerif,
                            fontStyle = FontStyle.Italic
                        ),
                        color = if (canInteract) Color(0xFF8DB37B) else MedievalColors.Gold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${match.moveHistory.size} jugadas",
                        style = MaterialTheme.typography.bodySmall,
                        color = MedievalColors.Subtext
                    )
                }

                if (activeNotice != null) {
                    BoardNoticeBanner(notice = activeNotice)
                }

                if (outcome !is GameOutcome.Ongoing || errorMessage != null || aiThinking ||
                    (outcome is GameOutcome.Ongoing && canInteract && outcome.claimableDraws.isNotEmpty())
                ) {
                    MatchStatusCard(
                        match = match,
                        position = position,
                        outcome = outcome,
                        aiThinking = aiThinking,
                        reducedMotion = reducedMotion,
                        canInteract = canInteract,
                        errorMessage = errorMessage,
                        onClaimDraw = onClaimDraw,
                        onRetryAi = onRetryAi
                    )
                }

                val selectedSoldier = selectedPiece?.takeIf { it.side == Side.WHITE }
                    ?.let { kingdom.soldierById(it.id.value) }
                if (selectedSoldier != null && selectedSquare != null) {
                    BottomSelectionBar(
                        soldier = selectedSoldier,
                        order = kingdom.order,
                        squareLabel = selectedSquare.algebraic,
                        actionLabel = "Ver ficha →",
                        onClick = { onOpenSoldierDetail(selectedSoldier.id) }
                    )
                } else {
                    PieceInfoCard(
                        kingdom = kingdom,
                        selectedSquare = selectedSquare,
                        selectedPiece = selectedPiece,
                        onOpenSoldierDetail = onOpenSoldierDetail,
                        onClearSelection = {
                            selectedSquareText = null
                            promotionFromText = null
                            promotionToText = null
                        }
                    )
                }

                HorizontalDivider(color = MedievalColors.GoldMuted.copy(alpha = 0.45f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MatchFooterAction(
                        glyph = "▤",
                        label = "Registro",
                        active = showJournal,
                        onClick = { showJournal = !showJournal }
                    )
                    Text("|", color = MedievalColors.GoldMuted.copy(alpha = 0.5f))
                    MatchFooterAction(
                        glyph = "⌖",
                        label = "Coordenadas",
                        active = showCoordinates,
                        onClick = { showCoordinates = !showCoordinates },
                        modifier = Modifier.testTag("toggle_coordinate_picker")
                    )
                    Text("|", color = MedievalColors.GoldMuted.copy(alpha = 0.5f))
                    MatchFooterAction(
                        glyph = "↻",
                        label = "Girar",
                        active = match.boardFlipped,
                        onClick = onToggleFlip,
                        modifier = Modifier.testTag("flip_board")
                    )
                }

                if (showCoordinates) {
                    CoordinatePicker(
                        originFile = originFile,
                        originRank = originRank,
                        destinationFile = destinationFile,
                        destinationRank = destinationRank,
                        canInteract = canInteract,
                        feedback = coordinateFeedback,
                        onOriginFile = { originFile = it },
                        onOriginRank = { originRank = it },
                        onDestinationFile = { destinationFile = it },
                        onDestinationRank = { destinationRank = it },
                        onApply = ::applyCoordinateMove
                    )
                }

                if (showJournal) {
                    AjedrezCard {
                        Text(
                            text = "Registro de la partida",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = lastMoveDescription(match, kingdom) ?: "Aún no hay jugadas registradas.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("last_move_text")
                        )
                        Text(
                            text = "Jugadas: ${match.moveHistory.size} · Capturas propias: " +
                                "${capturedCount(match, Side.WHITE)} · Capturas rivales: " +
                                "${capturedCount(match, Side.BLACK)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(Modifier.height(spacing.sm))
        }
    }

    if (showMoreMenu) {
        AlertDialog(
            onDismissRequest = { showMoreMenu = false },
            title = { Text("Opciones de partida") },
            text = {
                Text(
                    text = lastMoveDescription(match, kingdom) ?: "Aún no hay jugadas registradas.",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                TextButton(onClick = { showMoreMenu = false }) {
                    Text("Cerrar")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showMoreMenu = false
                        onBack()
                    }
                ) {
                    Text("Salir del tablero")
                }
            }
        )
    }

    val promotionFrom = promotionFromText?.let { Square.tryFromAlgebraic(it) }
    val promotionTo = promotionToText?.let { Square.tryFromAlgebraic(it) }
    if (promotionFrom != null && promotionTo != null) {
        val promotionOptions = remember(position, promotionFrom, promotionTo) {
            ChessRules.legalMovesFrom(position, promotionFrom)
                .filter { it.to == promotionTo && it.promotion != null }
                .mapNotNull { it.promotion }
                .distinct()
        }
        if (promotionOptions.isNotEmpty()) {
            PromotionDialog(
                kingdom = kingdom,
                piece = position.board[promotionFrom],
                options = promotionOptions,
                onSelect = { kind ->
                    val move = ChessRules.legalMovesFrom(position, promotionFrom).firstOrNull {
                        it.to == promotionTo && it.promotion == kind
                    }
                    if (move != null) {
                        onPlayerMove(move)
                    }
                    promotionFromText = null
                    promotionToText = null
                    selectedSquareText = null
                },
                onCancel = {
                    promotionFromText = null
                    promotionToText = null
                    selectedSquareText = null
                }
            )
        }
    }
}

@Composable
private fun MatchStatusCard(
    match: MatchState,
    position: Position,
    outcome: GameOutcome,
    aiThinking: Boolean,
    reducedMotion: Boolean,
    canInteract: Boolean,
    errorMessage: String?,
    onClaimDraw: (DrawClaim) -> Unit,
    onRetryAi: () -> Unit
) {
    val spacing = LocalSpacing.current
    val outcomePresentation = describeOutcome(outcome)

    AjedrezCard(highlighted = outcomePresentation != null || aiThinking) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs)
                ) {
                    StatusPill(
                        text = when {
                            outcomePresentation != null -> "Partida terminada"
                            aiThinking -> "Turno rival"
                            position.sideToMove == Side.WHITE -> "Tu turno"
                            else -> "Turno rival"
                        },
                        highlighted = !aiThinking && outcomePresentation == null && position.sideToMove == Side.WHITE
                    )
                    if (outcome is GameOutcome.Ongoing && outcome.inCheck) {
                        StatusPill(text = "Jaque", highlighted = true)
                    }
                }
                if (outcomePresentation != null) {
                    Text(
                        text = outcomePresentation.headline,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = outcomePresentation.detail,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    val turnText = when {
                        aiThinking -> "El rival está calculando una jugada legal…"
                        position.sideToMove == Side.WHITE -> "Selecciona una pieza de tu ejército y elige un destino legal."
                        else -> "El rival debe mover una pieza negra."
                    }
                    Text(
                        text = turnText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (outcome is GameOutcome.Ongoing && outcome.inCheck) {
                        Text(
                            text = if (position.sideToMove == Side.WHITE) {
                                "¡Jaque a tu rey! Solo son legales las jugadas que lo protegen."
                            } else {
                                "¡Jaque al rey rival!"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            if (aiThinking && !reducedMotion) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.dp
                )
            }
        }

        if (outcome is GameOutcome.Ongoing && canInteract && outcome.claimableDraws.isNotEmpty()) {
            outcome.claimableDraws.forEach { claim ->
                AjedrezSecondaryButton(
                    text = drawClaimLabel(claim),
                    onClick = { onClaimDraw(claim) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("claim_draw_${claim.name}")
                )
            }
        }

        if (outcome is GameOutcome.Ongoing && !aiThinking && position.sideToMove == Side.BLACK) {
            if (!errorMessage.isNullOrBlank()) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            AjedrezPrimaryButton(
                text = "Reintentar jugada rival",
                onClick = onRetryAi,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("retry_ai")
            )
        }

        Text(
            text = "Escenario: ${match.scenario.title} · ${match.scenario.subtitle}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
internal fun MatchBoardGrid(
    kingdom: KingdomProfile,
    position: Position,
    match: MatchState,
    lastMove: Move?,
    lastMoveCapture: Boolean,
    selectedSquare: Square?,
    legalMovesByTarget: Map<Square, List<Move>>,
    checkSquare: Square?,
    onSquareClick: (Square) -> Unit,
    blackArmy: KingdomProfile? = null
) {
    val spacing = LocalSpacing.current
    val rows = remember(match.boardFlipped) { displayedBoardRows(match.boardFlipped) }
    val fileLabels = remember(match.boardFlipped) { displayedFileLabels(match.boardFlipped) }
    val rankLabels = remember(match.boardFlipped) { displayedRankLabels(match.boardFlipped) }

    val reduce = LocalReducedMotion.current
    val attackMove = lastMove != null && (lastMoveCapture || checkSquare != null)
    val totalDurationMs = boardMoveAnimationTotalMs(attackMove)
    val attackDirection = remember(lastMove, checkSquare, lastMoveCapture, match.matchId) {
        attackLungeDirection(
            lastMove = lastMove,
            checkSquare = checkSquare,
            isCapture = lastMoveCapture,
            boardFlipped = match.boardFlipped
        )
    }
    val capturedUnit = remember(match.matchId, match.moveHistory.size) {
        if (lastMoveCapture) capturedUnitForLastMove(match) else null
    }
    var previous by remember(match.matchId) { mutableStateOf(match.moveHistory.size) }
    var elapsedMs by remember(match.matchId, match.moveHistory.size, reduce, totalDurationMs) {
        mutableStateOf(
            if (!reduce && lastMove != null && match.moveHistory.size == previous + 1) 0L else totalDurationMs
        )
    }
    // Progreso continuo fotograma a fotograma (60 fps) en lugar de saltos discretos.
    LaunchedEffect(match.matchId, match.moveHistory.size, reduce, totalDurationMs) {
        previous = match.moveHistory.size
        if (elapsedMs >= totalDurationMs) return@LaunchedEffect
        val startFrameNs = withFrameNanos { it }
        while (elapsedMs < totalDurationMs) {
            val frameNs = withFrameNanos { it }
            elapsedMs = ((frameNs - startFrameNs) / 1_000_000L)
                .coerceIn(0L, totalDurationMs)
        }
    }
    val animating = !reduce && lastMove != null && elapsedMs < totalDurationMs
    val moving = if (animating && elapsedMs < BOARD_MOVE_ANIMATION_MS) lastMove else null
    val moveProgress = boardMoveAnimationProgress(elapsedMs)
    val marchFrame = if (moving != null) boardMoveAnimationFrame(elapsedMs) else 0
    val attackProgress = if (animating) {
        boardAttackAnimationProgress(elapsedMs, attackMove)
    } else {
        null
    }
    val attackState = attackProgress?.let {
        UnitAttackState(
            dirX = attackDirection.first,
            dirY = attackDirection.second,
            progress = it
        )
    }
    val ghostProgress = if (animating && capturedUnit != null) {
        boardAttackAnimationProgress(elapsedMs, attack = true) ?: 0f
    } else {
        null
    }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val gridSize = boardGridSizeDp(maxWidth.value).dp
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Column(
                    modifier = Modifier
                        .width(22.dp)
                        .height(gridSize)
                ) {
                    rankLabels.forEach { rank ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = rank,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .size(gridSize)
                        .shadow(10.dp, RoundedCornerShape(4.dp))
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    MedievalColors.GoldLight,
                                    MedievalColors.Gold,
                                    MedievalColors.GoldMuted,
                                    Color(0xFF5A4520)
                                )
                            )
                        )
                        .padding(3.dp)
                        .border(1.2.dp, Color(0xFF2B2115), RoundedCornerShape(2.dp))
                        .padding(1.5.dp)
                        .border(1.dp, MedievalColors.GoldLight.copy(alpha = 0.75f))
                        .padding(1.dp)
                ) {
                    rows.forEachIndexed { rowIndex, rowSquares ->
                        val isMovingRow = animating && lastMove?.to?.rank == rowSquares.first().rank
                        val isSelectedRow = selectedSquare?.rank == rowSquares.first().rank
                        Row(
                            modifier = Modifier
                                .zIndex(
                                    rowIndex.toFloat() +
                                        (if (isMovingRow) 10f else 0f) +
                                        (if (isSelectedRow) 5f else 0f)
                                )
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            rowSquares.forEach { square ->
                                val piece = position.board[square]
                                val legalMoves = legalMovesByTarget[square].orEmpty()
                                val isAnimatedTarget = animating && lastMove?.to == square
                                val ghostDir = if (capturedUnit?.square == square) {
                                    capturedGhostDirection(
                                        capturedSquare = capturedUnit.square,
                                        lastMove = lastMove,
                                        boardFlipped = match.boardFlipped
                                    )
                                } else {
                                    0f to 0f
                                }
                                MatchSquare(
                                    kingdom = if (piece?.side == Side.BLACK && blackArmy != null) blackArmy else kingdom,
                                    square = square,
                                    piece = piece,
                                    isLightSquare = (square.file + square.rank) % 2 == 1,
                                    selected = selectedSquare == square,
                                    isLastMoveSquare = lastMove?.from == square || lastMove?.to == square,
                                    isLastMoveCaptureSquare = lastMoveCapture && lastMove?.to == square,
                                    isLegalTarget = legalMoves.isNotEmpty(),
                                    isLegalCapture = legalMoves.isNotEmpty() &&
                                        (piece != null || legalMoves.any { it.isEnPassant }),
                                    isLegalCastling = legalMoves.any { it.isCastling },
                                    isLegalEnPassant = legalMoves.any { it.isEnPassant },
                                    isCheckSquare = checkSquare == square,
                                    motion = if (moving?.to == square) moving else null,
                                    motionProgress = moveProgress,
                                    attack = if (isAnimatedTarget) attackState else null,
                                    capturedGhostPiece = if (capturedUnit?.square == square) capturedUnit.piece else null,
                                    capturedGhostProgress = if (capturedUnit?.square == square) ghostProgress else null,
                                    capturedGhostDirX = ghostDir.first,
                                    capturedGhostDirY = ghostDir.second,
                                    direction = if (match.boardFlipped) -1 else 1,
                                    frame = if (moving?.to == square) marchFrame else 0,
                                    moveCount = match.moveHistory.size,
                                    onClick = {
                                        if (isBoardMoveAnimationPending(elapsedMs, totalDurationMs, lastMove, reduce)) {
                                            // Asienta la pieza en su casilla real y consume el toque
                                            // para no seleccionar una casilla equivocada a mitad de vuelo.
                                            elapsedMs = totalDurationMs
                                        } else {
                                            onSquareClick(square)
                                        }
                                    },
                                    modifier = Modifier
                                        .zIndex(if (isAnimatedTarget) 1f else 0f)
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(spacing.xxs))
            Row(
                modifier = Modifier
                    .padding(start = 22.dp)
                    .width(gridSize)
            ) {
                fileLabels.forEach { file ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = file,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MatchSquare(
    kingdom: KingdomProfile,
    square: Square,
    piece: ChessPiece?,
    isLightSquare: Boolean,
    selected: Boolean,
    isLastMoveSquare: Boolean,
    isLastMoveCaptureSquare: Boolean,
    isLegalTarget: Boolean,
    isLegalCapture: Boolean,
    isLegalCastling: Boolean,
    isLegalEnPassant: Boolean,
    isCheckSquare: Boolean,
    motion: Move?,
    motionProgress: Float,
    attack: UnitAttackState?,
    capturedGhostPiece: ChessPiece?,
    capturedGhostProgress: Float?,
    capturedGhostDirX: Float,
    capturedGhostDirY: Float,
    direction: Int,
    frame: Int,
    moveCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val highContrast = LocalHighContrast.current
    val reducedMotion = LocalReducedMotion.current
    val baseColor = when {
        isLightSquare && highContrast -> BoardPalette.LightSquareHighContrast
        !isLightSquare && highContrast -> BoardPalette.DarkSquareHighContrast
        isLightSquare -> BoardPalette.LightSquare
        else -> BoardPalette.DarkSquare
    }
    val lastMoveTint = if (isLightSquare) Color(0x33C98B2E) else Color(0x44F2C46B)
    val lastMoveAccent = if (isLightSquare) BoardPalette.SelectionBorderDark else BoardPalette.SelectionBorder
    val selectionColor = if (isLightSquare) BoardPalette.SelectionBorderDark else BoardPalette.SelectionBorder
    val legalColor = when {
        highContrast && isLightSquare -> Color(0xFF0B4D27)
        highContrast -> Color(0xFFB4FFD0)
        isLightSquare -> Color(0xFF1C6B3C)
        else -> Color(0xFF8FE3B0)
    }
    val checkColor = MaterialTheme.colorScheme.error
    val captureColor = if (isLightSquare) Color(0xFFB00020) else Color(0xFFFF8A8A)
    val legalLabel = when {
        isLegalCastling -> "enroque legal"
        isLegalEnPassant -> "captura al paso legal"
        isLegalCapture -> "captura legal"
        else -> "movimiento legal"
    }

    val description = remember(
        kingdom,
        square,
        piece,
        selected,
        isLastMoveSquare,
        isLastMoveCaptureSquare,
        isLegalTarget,
        isLegalCapture,
        isLegalCastling,
        isLegalEnPassant,
        isCheckSquare
    ) {
        buildString {
            append("Casilla ")
            append(square.algebraic)
            append(", ")
            if (piece == null) {
                append("vacía")
            } else {
                val pieceInfo = describePiece(kingdom, piece)
                append(pieceInfo.sideLabel)
                append(", ")
                append(pieceInfo.kindLabel)
                append(", ")
                append(pieceInfo.characterName)
            }
            val flags = mutableListOf<String>()
            if (selected) flags += "seleccionada"
            if (isLastMoveSquare) {
                flags += if (isLastMoveCaptureSquare) "última jugada con captura" else "última jugada"
            }
            if (isLegalTarget) flags += legalLabel
            if (isCheckSquare) flags += "rey en jaque"
            if (flags.isNotEmpty()) {
                append(". ")
                append(flags.joinToString(", "))
            }
        }
    }
    val stateText = buildList {
        if (selected) add("Seleccionada")
        if (isLastMoveSquare) {
            add(if (isLastMoveCaptureSquare) "Última jugada con captura" else "Última jugada")
        }
        if (isLegalTarget) add(legalLabel.replaceFirstChar { it.uppercase() })
        if (isCheckSquare) add("Jaque")
    }.joinToString(", ")

    // Destello breve de captura/jaque; en movimiento reducido queda estático.
    val focusFlash = remember { Animatable(0f) }
    LaunchedEffect(moveCount, isCheckSquare, isLastMoveCaptureSquare, reducedMotion) {
        if (!reducedMotion && (isCheckSquare || isLastMoveCaptureSquare)) {
            focusFlash.snapTo(1f)
            focusFlash.animateTo(0f, tween(durationMillis = 520))
        } else {
            focusFlash.snapTo(0f)
        }
    }
    val flash = focusFlash.value

    Box(
        modifier = modifier
            .background(baseColor)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = description
                this.selected = selected
                if (isCheckSquare) liveRegion = LiveRegionMode.Polite
                if (stateText.isNotEmpty()) stateDescription = stateText
            }
            .testTag("square_${square.algebraic}")
    ) {
        if (isLastMoveSquare) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(lastMoveTint)
            )
        }
        if (selected) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(selectionColor.copy(alpha = 0.22f))
            )
        }

        // Bisel sutil 2.5D de casilla (luz arriba/izquierda, sombra abajo/derecha)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val bevel = 1.dp.toPx()
            drawLine(
                color = Color.White.copy(alpha = if (isLightSquare) 0.24f else 0.08f),
                start = Offset(0f, bevel / 2f),
                end = Offset(w, bevel / 2f),
                strokeWidth = bevel
            )
            drawLine(
                color = Color.Black.copy(alpha = if (isLightSquare) 0.14f else 0.28f),
                start = Offset(0f, h - bevel / 2f),
                end = Offset(w, h - bevel / 2f),
                strokeWidth = bevel
            )
        }

        if (capturedGhostPiece != null && capturedGhostProgress != null) {
            val ghostSpec = remember(kingdom, capturedGhostPiece) {
                spriteSpecForPiece(kingdom, capturedGhostPiece)
            }
            val ghostT = (capturedGhostProgress - 0.15f).coerceIn(0f, 1f)
            val ghostAlpha = (1f - ghostT).coerceIn(0f, 1f)
            val ghostSpecAlpha = ghostAlpha * ghostAlpha
            val ghostScale = (1f - ghostT * 0.24f).coerceAtLeast(0.5f)
            if (ghostSpecAlpha > 0.01f) {
                UnitRenderer(
                    spec = ghostSpec,
                    soldierId = capturedGhostPiece.id.value,
                    side = capturedGhostPiece.side,
                    selected = false,
                    showBadge = false,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = ghostSpecAlpha
                            translationX = capturedGhostDirX * size.width * 0.34f * ghostT
                            translationY = capturedGhostDirY * size.height * 0.28f * ghostT
                            rotationZ = (capturedGhostDirX * 16f + capturedGhostDirY * 8f) * ghostT
                            scaleX = ghostScale
                            scaleY = ghostScale
                        }
                )
            }
        }
        if (piece != null) {
            val spec = remember(kingdom, piece) { spriteSpecForPiece(kingdom, piece) }
            val unitMotion = motion?.let {
                UnitMotionState(
                    fromFile = it.from.file,
                    toFile = it.to.file,
                    fromRank = it.from.rank,
                    toRank = it.to.rank,
                    direction = direction,
                    progress = motionProgress,
                    isKnight = piece.kind == PieceKind.KNIGHT,
                    isRook = piece.kind == PieceKind.ROOK,
                    isPromotion = it.promotion != null
                )
            }
            UnitRenderer(
                spec = spec,
                soldierId = piece.id.value,
                side = piece.side,
                selected = selected,
                frame = frame,
                motion = unitMotion,
                attack = attack,
                modifier = Modifier.fillMaxSize()
            )
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val shortest = minOf(width, height)
            val center = Offset(width / 2f, height / 2f)

            if (isLastMoveSquare) {
                val wedge = shortest * 0.2f
                val topLeftWedge = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(wedge, 0f)
                    lineTo(0f, wedge)
                    close()
                }
                val bottomRightWedge = Path().apply {
                    moveTo(width, height)
                    lineTo(width - wedge, height)
                    lineTo(width, height - wedge)
                    close()
                }
                drawPath(topLeftWedge, lastMoveAccent)
                drawPath(bottomRightWedge, lastMoveAccent)
            }

            if (isLastMoveCaptureSquare) {
                val marker = shortest * 0.16f
                val markerCenter = Offset(width - marker * 1.5f, marker * 1.5f)
                val diamond = Path().apply {
                    moveTo(markerCenter.x, markerCenter.y - marker)
                    lineTo(markerCenter.x + marker, markerCenter.y)
                    lineTo(markerCenter.x, markerCenter.y + marker)
                    lineTo(markerCenter.x - marker, markerCenter.y)
                    close()
                }
                drawPath(diamond, captureColor)
                drawCircle(
                    color = Color.White,
                    radius = marker * 0.3f,
                    center = markerCenter
                )
                if (flash > 0f) {
                    drawCircle(
                        color = Color(0xFFFFE19C).copy(alpha = 0.85f * flash),
                        radius = marker * (1.8f + (1f - flash) * 1.6f),
                        center = markerCenter,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }

            if (selected) {
                drawRect(
                    color = selectionColor,
                    style = Stroke(width = 3.dp.toPx())
                )
            }

            if (isLegalTarget) {
                val markerColor = if (isLegalCapture) captureColor else legalColor
                if (isLegalCapture) {
                    drawRect(color = markerColor.copy(alpha = 0.12f))
                    drawCircle(
                        color = markerColor,
                        radius = shortest * 0.41f,
                        center = center,
                        style = Stroke(width = 3.dp.toPx())
                    )
                    drawCircle(
                        color = markerColor,
                        radius = shortest * 0.12f,
                        center = center
                    )
                } else {
                    drawCircle(
                        color = markerColor.copy(alpha = 0.24f),
                        radius = shortest * 0.30f,
                        center = center
                    )
                    drawCircle(
                        color = markerColor,
                        radius = shortest * 0.17f,
                        center = center
                    )
                }
                if (isLegalCastling) {
                    drawCircle(
                        color = markerColor,
                        radius = shortest * 0.31f,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }

            if (isCheckSquare) {
                drawRect(
                    color = checkColor,
                    style = Stroke(width = 3.dp.toPx())
                )
                if (flash > 0f) {
                    drawCircle(
                        color = checkColor.copy(alpha = 0.60f * flash),
                        radius = shortest * (0.52f + (1f - flash) * 0.26f),
                        center = center,
                        style = Stroke(width = 3.dp.toPx())
                    )
                }
                val triangle = Path().apply {
                    moveTo(width * 0.08f, height * 0.08f)
                    lineTo(width * 0.34f, height * 0.08f)
                    lineTo(width * 0.08f, height * 0.34f)
                    close()
                }
                drawPath(triangle, checkColor)
            }
        }
    }
}

@Composable
internal fun PieceInfoCard(
    kingdom: KingdomProfile,
    selectedSquare: Square?,
    selectedPiece: ChessPiece?,
    onOpenSoldierDetail: (String) -> Unit,
    onClearSelection: () -> Unit
) {
    val spacing = LocalSpacing.current
    if (selectedSquare == null || selectedPiece == null) {
        AjedrezCard {
            Text(
                text = "Consulta de ficha",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Toca una pieza del tablero para ver su nombre, clase, bando y casilla. " +
                    "El toque solo selecciona; abrir el perfil siempre requiere pulsar un botón aparte.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val description = describePiece(kingdom, selectedPiece)
    val spriteSpec = spriteSpecForPiece(kingdom, selectedPiece)
    val ownSoldier = if (selectedPiece.side == Side.WHITE) {
        kingdom.soldierById(selectedPiece.id.value)
    } else {
        null
    }

    AjedrezCard(highlighted = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            SoldierPortrait(
                spec = spriteSpec,
                soldierId = selectedPiece.id.value,
                size = 64.dp,
                isLightSquare = (selectedSquare.file + selectedSquare.rank) % 2 == 1,
                selected = true,
                contentDescription = null
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs)
                ) {
                    StatusPill(text = selectedSquare.algebraic.uppercase(), highlighted = true)
                    StatusPill(text = description.sideLabel)
                }
                Text(
                    text = description.characterName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${description.kindLabel} · ID ${selectedPiece.id.value}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = description.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (ownSoldier != null) {
                    Text(
                        text = "Origen: ${ownSoldier.origin} · Rasgos: ${ownSoldier.traits.joinToString(", ")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.xs)
        ) {
            if (ownSoldier != null) {
                AjedrezPrimaryButton(
                    text = "Abrir ficha de ${ownSoldier.name}",
                    onClick = { onOpenSoldierDetail(ownSoldier.id) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_piece_profile")
                )
            }
            AjedrezSecondaryButton(
                text = "Cancelar selección",
                onClick = onClearSelection,
                modifier = Modifier
                    .weight(1f)
                    .testTag("cancel_selection")
            )
        }
    }
}

@Composable
internal fun CoordinatePicker(
    originFile: String,
    originRank: String,
    destinationFile: String,
    destinationRank: String,
    canInteract: Boolean,
    feedback: String?,
    onOriginFile: (String) -> Unit,
    onOriginRank: (String) -> Unit,
    onDestinationFile: (String) -> Unit,
    onDestinationRank: (String) -> Unit,
    onApply: () -> Unit
) {
    val spacing = LocalSpacing.current
    AjedrezCard {
        SectionHeader(
            title = "Selección por coordenadas",
            subtitle = "Alternativa con botones de 48 dp para pantallas pequeñas o cuando el tablero queda ajustado."
        )
        CoordinateRow(
            label = "Origen: ${originFile.uppercase()}${originRank}",
            selectedFile = originFile,
            selectedRank = originRank,
            onFile = onOriginFile,
            onRank = onOriginRank
        )
        CoordinateRow(
            label = "Destino: ${destinationFile.uppercase()}${destinationRank}",
            selectedFile = destinationFile,
            selectedRank = destinationRank,
            onFile = onDestinationFile,
            onRank = onDestinationRank
        )
        if (!feedback.isNullOrBlank()) {
            Text(
                text = feedback,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
        AjedrezPrimaryButton(
            text = "Mover $originFile$originRank → $destinationFile$destinationRank",
            onClick = onApply,
            enabled = canInteract,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("coordinate_move")
        )
        Text(
            text = "Coordenadas: columnas a–h (horizontal) y filas 1–8 (vertical).",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CoordinateRow(
    label: String,
    selectedFile: String,
    selectedRank: String,
    onFile: (String) -> Unit,
    onRank: (String) -> Unit
) {
    val spacing = LocalSpacing.current
    Column(verticalArrangement = Arrangement.spacedBy(spacing.xxs)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(spacing.xxs)
        ) {
            ('a'..'h').forEach { file ->
                CoordinateChip(
                    text = file.toString(),
                    selected = selectedFile == file.toString(),
                    onClick = { onFile(file.toString()) },
                    modifier = Modifier.testTag("coord_file_${file}")
                )
            }
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(spacing.xxs)
        ) {
            ('1'..'8').forEach { rank ->
                CoordinateChip(
                    text = rank.toString(),
                    selected = selectedRank == rank.toString(),
                    onClick = { onRank(rank.toString()) },
                    modifier = Modifier.testTag("coord_rank_${rank}")
                )
            }
        }
    }
}

@Composable
private fun CoordinateChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.size(width = 48.dp, height = 48.dp),
        contentPadding = PaddingValues(0.dp),
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
            contentColor = if (selected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            }
        )
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
internal fun PromotionDialog(
    kingdom: KingdomProfile,
    piece: ChessPiece?,
    options: List<PieceKind>,
    onSelect: (PieceKind) -> Unit,
    onCancel: () -> Unit
) {
    val spacing = LocalSpacing.current
    val ownerName = piece?.let { describePiece(kingdom, it).characterName } ?: "El soldado"
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("Elegir promoción") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                Text(
                    text = "$ownerName alcanza la última fila. Elige la nueva clase; conservará su ID permanente.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                options.forEach { kind ->
                    val previewPiece = ChessPiece(
                        id = piece?.id ?: com.ajedrezrpg.shared.domain.chess.PieceId("promotion_preview"),
                        side = Side.WHITE,
                        kind = kind
                    )
                    val spec = remember(kingdom, kind) { spriteSpecForPiece(kingdom, previewPiece) }
                    OutlinedButton(
                        onClick = { onSelect(kind) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("promotion_option_${kind.fenChar}"),
                        contentPadding = PaddingValues(horizontal = spacing.sm, vertical = spacing.xxs)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                        ) {
                            PixelSprite(
                                resource = SpriteCatalog.resolve(spec),
                                contentDescription = null,
                                modifier = Modifier.size(40.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = kind.spanishName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = kind.toSoldierClass().soldierTitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onCancel,
                modifier = Modifier.testTag("promotion_cancel")
            ) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
internal fun BoardNoticeBanner(
    notice: BoardNotice,
    modifier: Modifier = Modifier
) {
    val containerColor = if (notice.isWarning) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val contentColor = if (notice.isWarning) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }
    val borderColor = if (notice.isWarning) {
        MaterialTheme.colorScheme.error.copy(alpha = 0.65f)
    } else {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
    }
    androidx.compose.material3.Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("board_notice_banner"),
        shape = RoundedCornerShape(10.dp),
        color = containerColor,
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor)
    ) {
        Text(
            text = notice.message,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun MatchFooterAction(
    glyph: String,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        ElegantGlyph(
            glyph = glyph,
            size = 18.dp,
            tint = if (active) MedievalColors.GoldLight else MedievalColors.Subtext
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontFamily = MedievalSerif),
            color = if (active) MedievalColors.Gold else MedievalColors.Cream
        )
    }
}
