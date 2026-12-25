package com.ajedrezrpg.shared.ui.campaign

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ajedrezrpg.shared.design.AjedrezCard
import com.ajedrezrpg.shared.design.AjedrezPrimaryButton
import com.ajedrezrpg.shared.design.AjedrezSecondaryButton
import com.ajedrezrpg.shared.design.BottomSelectionBar
import com.ajedrezrpg.shared.design.ElegantGlyph
import com.ajedrezrpg.shared.design.ElegantIcon
import com.ajedrezrpg.shared.design.MedievalIcon
import com.ajedrezrpg.shared.design.MedievalRoundButton
import com.ajedrezrpg.shared.design.LocalReducedMotion
import com.ajedrezrpg.shared.design.LocalSpacing
import com.ajedrezrpg.shared.design.MedievalColors
import com.ajedrezrpg.shared.design.OrnamentalDivider
import com.ajedrezrpg.shared.design.ScreenTopBar
import com.ajedrezrpg.shared.design.StatusPill
import com.ajedrezrpg.shared.domain.army.KingdomProfile
import com.ajedrezrpg.shared.domain.campaign.CampaignBattleResolution
import com.ajedrezrpg.shared.domain.campaign.CampaignChapter
import com.ajedrezrpg.shared.domain.campaign.CampaignState
import com.ajedrezrpg.shared.domain.campaign.CampaignStatus
import com.ajedrezrpg.shared.domain.campaign.CampaignStory
import com.ajedrezrpg.shared.domain.chess.ChessRules
import com.ajedrezrpg.shared.domain.chess.DrawClaim
import com.ajedrezrpg.shared.domain.chess.GameOutcome
import com.ajedrezrpg.shared.domain.chess.Move
import com.ajedrezrpg.shared.domain.chess.Position
import com.ajedrezrpg.shared.domain.chess.Side
import com.ajedrezrpg.shared.domain.chess.Square
import com.ajedrezrpg.shared.ui.board.BoardNotice
import com.ajedrezrpg.shared.ui.board.BoardNoticeBanner
import com.ajedrezrpg.shared.ui.board.BoardTapResult
import com.ajedrezrpg.shared.ui.board.CoordinatePicker
import com.ajedrezrpg.shared.ui.board.MatchBoardGrid
import com.ajedrezrpg.shared.ui.board.PieceInfoCard
import com.ajedrezrpg.shared.ui.board.PromotionDialog
import com.ajedrezrpg.shared.ui.board.capturedCount
import com.ajedrezrpg.shared.ui.board.checkedKingSquare
import com.ajedrezrpg.shared.ui.board.describeOutcome
import com.ajedrezrpg.shared.ui.board.drawClaimLabel
import com.ajedrezrpg.shared.ui.board.explainBoardSelection
import com.ajedrezrpg.shared.ui.board.handleBoardSquareTap
import com.ajedrezrpg.shared.ui.board.lastMoveDescription
import com.ajedrezrpg.shared.ui.board.lastMoveWasCapture
import com.ajedrezrpg.shared.design.MedievalSerif

@Composable
fun CampaignBoardScreen(
    kingdom: KingdomProfile,
    campaign: CampaignState,
    position: Position,
    outcome: GameOutcome,
    aiThinking: Boolean,
    errorMessage: String?,
    onPlayerMove: (Move) -> Unit,
    onToggleFlip: () -> Unit,
    onOpenSoldierDetail: (String) -> Unit,
    onClaimDraw: (DrawClaim) -> Unit,
    onRetryAi: () -> Unit,
    onNextChapter: () -> Unit,
    onRetryChapter: () -> Unit,
    onBack: () -> Unit,
    seenStoryIds: Set<String> = emptySet(),
    onMarkStorySeen: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val spacing = LocalSpacing.current
    val reducedMotion = LocalReducedMotion.current
    val battle = campaign.activeBattle ?: return
    val chapter = campaign.chapter
    val canInteract = !aiThinking &&
        campaign.status == CampaignStatus.ACTIVE &&
        campaign.resolution == null &&
        outcome is GameOutcome.Ongoing &&
        position.sideToMove == Side.WHITE

    var selectedSquareText by rememberSaveable(campaign.campaignId, battle.matchId) {
        mutableStateOf<String?>(null)
    }
    var promotionFromText by rememberSaveable(campaign.campaignId, battle.matchId) {
        mutableStateOf<String?>(null)
    }
    var promotionToText by rememberSaveable(campaign.campaignId, battle.matchId) {
        mutableStateOf<String?>(null)
    }
    var showCoordinates by rememberSaveable { mutableStateOf(false) }
    var showJournal by rememberSaveable { mutableStateOf(false) }
    var showObjective by rememberSaveable { mutableStateOf(false) }
    var showMoreMenu by rememberSaveable { mutableStateOf(false) }
    var originFile by rememberSaveable { mutableStateOf("e") }
    var originRank by rememberSaveable { mutableStateOf("2") }
    var destinationFile by rememberSaveable { mutableStateOf("e") }
    var destinationRank by rememberSaveable { mutableStateOf("4") }
    var coordinateFeedback by rememberSaveable { mutableStateOf<String?>(null) }
    var tapFeedbackMessage by rememberSaveable(campaign.campaignId, battle.matchId) {
        mutableStateOf<String?>(null)
    }
    var tapFeedbackWarning by rememberSaveable(campaign.campaignId, battle.matchId) {
        mutableStateOf(false)
    }

    LaunchedEffect(battle.matchId, battle.revision, campaign.resolution) {
        selectedSquareText = null
        promotionFromText = null
        promotionToText = null
        coordinateFeedback = null
        tapFeedbackMessage = null
        tapFeedbackWarning = false
    }

    val selectedSquare = selectedSquareText?.let { Square.tryFromAlgebraic(it) }
    val selectedPiece = selectedSquare?.let { position.board[it] }
    val legalMovesByTarget: Map<Square, List<Move>> = remember(battle.revision, selectedSquareText, position) {
        if (selectedSquare != null && selectedPiece?.side == Side.WHITE) {
            ChessRules.legalMovesFrom(position, selectedSquare).groupBy { it.to }
        } else {
            emptyMap()
        }
    }
    val checkSquare = remember(position, outcome) { checkedKingSquare(position, outcome) }
    val lastMove = battle.lastMove
    val lastMoveCapture = lastMoveWasCapture(battle)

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
                outcome !is GameOutcome.Ongoing || campaign.resolution != null -> "La batalla ha terminado o está pendiente de resolución."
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
                CampaignStatusCard(
                    campaign = campaign,
                    position = position,
                    outcome = outcome,
                    aiThinking = aiThinking,
                    reducedMotion = reducedMotion,
                    canInteract = canInteract,
                    errorMessage = errorMessage,
                    onClaimDraw = onClaimDraw,
                    onRetryAi = onRetryAi,
                    onNextChapter = onNextChapter,
                    onRetryChapter = onRetryChapter,
                    onBack = onBack
                )

                CampaignProgressCard(campaign = campaign)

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
                            .testTag("campaign_flip_board")
                    )
                    AjedrezSecondaryButton(
                        text = if (showCoordinates) "Ocultar coordenadas" else "Selección por coordenadas",
                        onClick = { showCoordinates = !showCoordinates },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("campaign_toggle_coordinate_picker")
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
                        text = "Diario de la expedición",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = lastMoveDescription(battle, kingdom) ?: "Aún no hay jugadas en este capítulo.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("campaign_last_move_text")
                    )
                    Text(
                        text = "Jugadas del capítulo: ${battle.moveHistory.size} · Capturas propias: " +
                            "${capturedCount(battle, Side.WHITE)} · Capturas rivales: " +
                            "${capturedCount(battle, Side.BLACK)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Capítulo superado: ${campaign.completedChapters.size}/4 · " +
                            "Prisioneros totales: ${campaign.prisoners.size} · " +
                            "Revisión: ${campaign.revision} · Batalla: ${battle.matchId}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = "Toca origen y destino para mover. Cada jugada se guarda antes de confirmar el " +
                        "estado en pantalla; si cierras la app durante el turno rival, se reanudará el cálculo " +
                        "de esa misma revisión.",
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
                        text = "CAPÍTULO ${chapter.roman}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = MedievalSerif,
                            letterSpacing = 2.4.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MedievalColors.Gold
                    )
                    Text(
                        text = chapter.title,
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
                    icon = MedievalIcon.BOOK,
                    size = 15.dp,
                    tint = MedievalColors.Gold
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = chapter.subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = MedievalSerif,
                        fontStyle = FontStyle.Italic
                    ),
                    color = MedievalColors.Subtext,
                    textAlign = TextAlign.Center
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ElegantIcon(
                    icon = MedievalIcon.FLAG,
                    size = 16.dp,
                    tint = MedievalColors.Gold
                )
                Text("|", color = MedievalColors.GoldMuted.copy(alpha = 0.5f))
                Text(
                    text = chapter.enemyLeaderName,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MedievalSerif),
                    color = MedievalColors.Cream
                )
                Spacer(Modifier.weight(1f))
                val enemyAlive = position.board.piecesOf(Side.BLACK).size
                Text(
                    text = "$enemyAlive piezas activas",
                    style = MaterialTheme.typography.labelSmall,
                    color = MedievalColors.Subtext
                )
            }

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.md),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(modifier = Modifier.weight(1.1f)) {
                        MatchBoardGrid(
                            kingdom = kingdom,
                            position = position,
                            match = battle,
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
                    match = battle,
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
                        campaign.resolution != null -> "Capítulo resuelto"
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
                        text = "${campaign.roster.aliveCount}/16 soldados · ${campaign.prisoners.size} cautivos",
                        style = MaterialTheme.typography.bodySmall,
                        color = MedievalColors.Subtext
                    )
                }

                if (activeNotice != null) {
                    BoardNoticeBanner(notice = activeNotice)
                }

                if (campaign.resolution != null || outcome !is GameOutcome.Ongoing || errorMessage != null || aiThinking) {
                    CampaignStatusCard(
                        campaign = campaign,
                        position = position,
                        outcome = outcome,
                        aiThinking = aiThinking,
                        reducedMotion = reducedMotion,
                        canInteract = canInteract,
                        errorMessage = errorMessage,
                        onClaimDraw = onClaimDraw,
                        onRetryAi = onRetryAi,
                        onNextChapter = onNextChapter,
                        onRetryChapter = onRetryChapter,
                        onBack = onBack
                    )
                }

                val selectedSoldier = selectedPiece?.takeIf { it.side == Side.WHITE }
                    ?.let { kingdom.soldierById(it.id.value) }
                if (selectedSoldier != null) {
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
                    BoardFooterAction(
                        glyph = "▤",
                        label = "Diario",
                        active = showJournal,
                        onClick = { showJournal = !showJournal }
                    )
                    Text("|", color = MedievalColors.GoldMuted.copy(alpha = 0.5f))
                    BoardFooterAction(
                        glyph = "⌖",
                        label = "Objetivo",
                        active = showObjective,
                        onClick = { showObjective = !showObjective },
                        modifier = Modifier.testTag("campaign_toggle_objective")
                    )
                    Text("|", color = MedievalColors.GoldMuted.copy(alpha = 0.5f))
                    BoardFooterAction(
                        glyph = "↻",
                        label = "Girar",
                        active = battle.boardFlipped,
                        onClick = onToggleFlip,
                        modifier = Modifier.testTag("campaign_flip_board")
                    )
                }

                if (showObjective) {
                    CampaignBriefingCard(chapter = chapter)
                }

                if (showCoordinates) {
                    AjedrezCard {
                        Text(
                            text = "Selección por coordenadas",
                            style = MaterialTheme.typography.titleSmall,
                            color = MedievalColors.Gold
                        )
                    }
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
                            text = "Diario de la expedición",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = lastMoveDescription(battle, kingdom) ?: "Aún no hay jugadas en este capítulo.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("campaign_last_move_text")
                        )
                        Text(
                            text = "Jugadas del capítulo: ${battle.moveHistory.size} · Capturas propias: " +
                                "${capturedCount(battle, Side.WHITE)} · Capturas rivales: " +
                                "${capturedCount(battle, Side.BLACK)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    CampaignProgressCard(campaign = campaign)
                }
            }
            Spacer(Modifier.height(spacing.sm))
        }
    }

    if (showMoreMenu) {
        AlertDialog(
            onDismissRequest = { showMoreMenu = false },
            title = { Text("Opciones de batalla") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Última jugada: ${lastMoveDescription(battle, kingdom) ?: "ninguna"}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Objetivo: ${chapter.objective}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    TextButton(
                        onClick = {
                            showMoreMenu = false
                            showCoordinates = true
                        },
                        modifier = Modifier.testTag("campaign_open_coordinates")
                    ) {
                        Text("Abrir selección por coordenadas")
                    }
                }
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

    val introKey = "intro:${campaign.campaignId}:${battle.matchId}"
    val showIntroDialogue = campaign.resolution == null &&
        outcome is GameOutcome.Ongoing &&
        battle.moveHistory.isEmpty() &&
        introKey !in seenStoryIds
    if (showIntroDialogue) {
        val dialogue = CampaignStory.introDialogue(chapter, kingdom.name)
            .copy(id = introKey)
        CampaignStoryDialog(
            dialogue = dialogue,
            onComplete = {
                onMarkStorySeen(introKey)
                showObjective = true
            },
            onDismiss = { onMarkStorySeen(introKey) }
        )
    }

    val currentResolution = campaign.resolution
    val resolutionKey = currentResolution?.let { resolution ->
        "result:${campaign.campaignId}:${battle.matchId}:${campaign.revision}:${resolution.name}"
    }
    if (currentResolution != null && resolutionKey != null && resolutionKey !in seenStoryIds) {
        val dialogue = when (currentResolution) {
            CampaignBattleResolution.CHAPTER_CLEARED -> CampaignStory.victoryDialogue(
                chapter = chapter,
                kingdomName = kingdom.name,
                aliveCount = campaign.roster.aliveCount,
                prisoners = campaign.prisoners.size,
                nextChapter = chapter.next
            )
            CampaignBattleResolution.EXPEDITION_COMPLETED -> CampaignStory.finalVictoryDialogue(
                kingdomName = kingdom.name,
                aliveCount = campaign.roster.aliveCount,
                prisoners = campaign.prisoners.size
            )
            CampaignBattleResolution.REPEAT_CHAPTER -> CampaignStory.repeatDialogue(chapter, kingdom.name)
            CampaignBattleResolution.EXPEDITION_DEFEATED -> CampaignStory.defeatDialogue(chapter, kingdom.name)
            CampaignBattleResolution.EXPEDITION_WITHDRAWN -> CampaignStory.withdrawalDialogue(kingdom.name)
        }
        CampaignStoryDialog(
            dialogue = dialogue.copy(id = resolutionKey),
            onComplete = {
                onMarkStorySeen(resolutionKey)
                when (currentResolution) {
                    CampaignBattleResolution.CHAPTER_CLEARED -> onNextChapter()
                    CampaignBattleResolution.REPEAT_CHAPTER -> onRetryChapter()
                    CampaignBattleResolution.EXPEDITION_COMPLETED,
                    CampaignBattleResolution.EXPEDITION_DEFEATED,
                    CampaignBattleResolution.EXPEDITION_WITHDRAWN -> onBack()
                }
            },
            onDismiss = if (currentResolution == CampaignBattleResolution.REPEAT_CHAPTER) {
                { onMarkStorySeen(resolutionKey) }
            } else {
                null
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
private fun CampaignStatusCard(
    campaign: CampaignState,
    position: Position,
    outcome: GameOutcome,
    aiThinking: Boolean,
    reducedMotion: Boolean,
    canInteract: Boolean,
    errorMessage: String?,
    onClaimDraw: (DrawClaim) -> Unit,
    onRetryAi: () -> Unit,
    onNextChapter: () -> Unit,
    onRetryChapter: () -> Unit,
    onBack: () -> Unit
) {
    val spacing = LocalSpacing.current
    val chapter = campaign.chapter
    val resolution = campaign.resolution
    val outcomePresentation = describeOutcome(outcome)

    AjedrezCard(highlighted = resolution != null || aiThinking) {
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
                            resolution != null -> "Capítulo resuelto"
                            outcomePresentation != null -> "Partida terminada"
                            aiThinking -> "Turno rival"
                            position.sideToMove == Side.WHITE -> "Tu turno"
                            else -> "Turno rival"
                        },
                        highlighted = resolution == null &&
                            !aiThinking &&
                            outcome is GameOutcome.Ongoing &&
                            position.sideToMove == Side.WHITE
                    )
                    if (outcome is GameOutcome.Ongoing && outcome.inCheck) {
                        StatusPill(text = "Jaque", highlighted = true)
                    }
                }
                CampaignResolutionText(
                    campaign = campaign,
                    position = position,
                    outcome = outcome,
                    aiThinking = aiThinking,
                    resolution = resolution,
                    outcomePresentation = outcomePresentation
                )
                Text(
                    text = "Objetivo: ${chapter.objective}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (aiThinking && !reducedMotion) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.dp
                )
            }
        }

        when (resolution) {
            CampaignBattleResolution.CHAPTER_CLEARED -> {
                val next = chapter.next
                if (next != null) {
                    AjedrezPrimaryButton(
                        text = "Avanzar al capítulo ${next.roman} · ${next.title}",
                        onClick = onNextChapter,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("next_campaign_chapter")
                    )
                }
            }
            CampaignBattleResolution.REPEAT_CHAPTER -> {
                AjedrezPrimaryButton(
                    text = "Repetir capítulo ${chapter.roman} desde su entrada",
                    onClick = onRetryChapter,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("retry_campaign_chapter")
                )
            }
            CampaignBattleResolution.EXPEDITION_COMPLETED,
            CampaignBattleResolution.EXPEDITION_DEFEATED,
            CampaignBattleResolution.EXPEDITION_WITHDRAWN -> {
                AjedrezSecondaryButton(
                    text = "Volver al resumen de la campaña",
                    onClick = onBack,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("campaign_result_back")
                )
            }
            null -> Unit
        }

        if (resolution == null && outcome is GameOutcome.Ongoing && canInteract &&
            outcome.claimableDraws.isNotEmpty()
        ) {
            outcome.claimableDraws.forEach { claim ->
                AjedrezSecondaryButton(
                    text = drawClaimLabel(claim),
                    onClick = { onClaimDraw(claim) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("campaign_claim_draw_${claim.name}")
                )
            }
        }

        if (resolution == null && outcome is GameOutcome.Ongoing && !aiThinking &&
            position.sideToMove == Side.BLACK
        ) {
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
                    .testTag("campaign_retry_ai")
            )
        }
    }
}

@Composable
private fun CampaignResolutionText(
    campaign: CampaignState,
    position: Position,
    outcome: GameOutcome,
    aiThinking: Boolean,
    resolution: CampaignBattleResolution?,
    outcomePresentation: com.ajedrezrpg.shared.ui.board.OutcomePresentation?
) {
    val chapter = campaign.chapter
    if (resolution != null) {
        val headline: String
        val detail: String
        when (resolution) {
            CampaignBattleResolution.CHAPTER_CLEARED -> {
                headline = "Capítulo ${chapter.roman} superado"
                detail = "La expedición avanza con ${campaign.roster.aliveCount} supervivientes y " +
                    "${campaign.prisoners.size} prisioneros registrados. Lee el interludio y continúa al siguiente capítulo."
            }
            CampaignBattleResolution.REPEAT_CHAPTER -> {
                headline = "Capítulo ${chapter.roman} sin resolver"
                detail = "Tablas en la batalla. Al repetir se restaura la expedición al inicio del " +
                    "capítulo, sin conservar bajas, promociones ni prisioneros de este intento."
            }
            CampaignBattleResolution.EXPEDITION_COMPLETED -> {
                headline = "¡Expedición completada!"
                detail = "Has superado los cuatro capítulos. El registro final conserva los 16 " +
                    "personajes del reino con sus bajas, promociones y cautivos."
            }
            CampaignBattleResolution.EXPEDITION_DEFEATED -> {
                headline = "Expedición derrotada"
                detail = "Tu rey ha caído en jaque mate. Puedes iniciar una nueva expedición desde el resumen."
            }
            CampaignBattleResolution.EXPEDITION_WITHDRAWN -> {
                headline = "Expedición cerrada por retirada"
                detail = "Solo queda tu rey antes del capítulo IV. La retirada cierra la expedición " +
                    "y recupera la capacidad de reclutamiento para una nueva."
            }
        }
        Text(
            text = headline,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.testTag("campaign_resolution_headline")
        )
        Text(
            text = detail,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("campaign_resolution_detail")
        )
    } else if (outcomePresentation != null) {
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
            outcome is GameOutcome.Ongoing && outcome.inCheck && campaign.activeBattle != null &&
                position.sideToMove == Side.WHITE ->
                "¡Jaque a tu rey! Solo son legales las jugadas que lo protegen."
            position.sideToMove == Side.WHITE ->
                "Selecciona una pieza de tu ejército y elige un destino legal."
            else -> "El rival debe mover una pieza negra."
        }
        Text(
            text = turnText,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
internal fun CampaignBriefingCard(chapter: CampaignChapter) {
    val lore = CampaignStory.loreFor(chapter)
    AjedrezCard(highlighted = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ElegantGlyph(glyph = lore.leadGlyph, size = 22.dp, tint = MedievalColors.GoldLight)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Objetivo del capítulo ${chapter.roman}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MedievalColors.Cream
                )
                Text(
                    text = lore.leaderTitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = MedievalSerif,
                        fontStyle = FontStyle.Italic
                    ),
                    color = MedievalColors.Gold
                )
            }
            StatusPill(text = chapter.enemyLeaderName, highlighted = true)
        }
        Text(
            text = chapter.objective,
            style = MaterialTheme.typography.bodySmall,
            color = MedievalColors.Cream
        )
        Text(
            text = "Cómo actúa: ${lore.conduct}",
            style = MaterialTheme.typography.bodySmall,
            color = MedievalColors.Subtext
        )
        Text(
            text = lore.dossier,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = MedievalSerif,
                fontStyle = FontStyle.Italic
            ),
            color = MedievalColors.Subtext
        )
    }
}

@Composable
private fun CampaignProgressCard(campaign: CampaignState) {
    val spacing = LocalSpacing.current
    val promoted = campaign.roster.aliveSoldiers.count { it.isPromoted }
    AjedrezCard {
        Text(
            text = "Expedición",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.xs)
        ) {
            StatusPill(text = "Vivos ${campaign.roster.aliveCount}/16", highlighted = true)
            StatusPill(text = "Bajas ${campaign.roster.fallenSoldiers.size}")
            StatusPill(text = "Cautivos ${campaign.prisoners.size}")
        }
        if (promoted > 0) {
            StatusPill(text = "Promociones $promoted")
        }
    }
}

@Composable
private fun BoardFooterAction(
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
