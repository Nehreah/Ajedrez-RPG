package com.ajedrezrpg.shared.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import ajedrezrpg.shared.generated.resources.Res
import ajedrezrpg.shared.generated.resources.backdrop_forest
import org.jetbrains.compose.resources.painterResource
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import com.ajedrezrpg.shared.design.LocalSoundController
import com.ajedrezrpg.shared.design.NoOpSoundController
import com.ajedrezrpg.shared.design.SoundController
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.ajedrezrpg.shared.data.InMemoryCampaignRepository
import com.ajedrezrpg.shared.data.InMemoryKingdomRepository
import com.ajedrezrpg.shared.data.InMemoryMatchRepository
import com.ajedrezrpg.shared.data.InMemoryPreferencesRepository
import com.ajedrezrpg.shared.data.InMemoryProgressionRepository
import com.ajedrezrpg.shared.design.AjedrezRpgTheme
import com.ajedrezrpg.shared.design.LocalSpacing
import com.ajedrezrpg.shared.design.ScreenTopBar
import com.ajedrezrpg.shared.domain.army.KingdomRepository
import com.ajedrezrpg.shared.domain.army.PreferencesRepository
import com.ajedrezrpg.shared.domain.campaign.CampaignRepository
import com.ajedrezrpg.shared.domain.chess.MatchRepository
import com.ajedrezrpg.shared.domain.progression.ProgressionEngine
import com.ajedrezrpg.shared.domain.progression.ProgressionRepository
import com.ajedrezrpg.shared.ui.barracks.BarracksScreen
import com.ajedrezrpg.shared.ui.barracks.TrainingScreen
import com.ajedrezrpg.shared.ui.board.MatchBoardScreen
import com.ajedrezrpg.shared.ui.board.MatchSetupScreen
import com.ajedrezrpg.shared.ui.campaign.CampaignBoardScreen
import com.ajedrezrpg.shared.ui.campaign.CampaignOverviewScreen
import com.ajedrezrpg.shared.ui.kingdom.FoundationScreen
import com.ajedrezrpg.shared.ui.kingdom.OrderSelectionScreen
import com.ajedrezrpg.shared.ui.roster.ArmoryScreen
import com.ajedrezrpg.shared.ui.roster.ArmyScreen
import com.ajedrezrpg.shared.ui.roster.CompanyScreen
import com.ajedrezrpg.shared.ui.roster.SoldierDetailScreen
import com.ajedrezrpg.shared.ui.settings.SettingsScreen

/**
 * Raíz compartida de la aplicación (Fase 1).
 * Recibe repositorios por inyección manual para usar Room en Android
 * e implementaciones en memoria en pruebas o JVM.
 */
@Composable
fun AjedrezRpgApp(
    kingdomRepository: KingdomRepository = remember { InMemoryKingdomRepository() },
    preferencesRepository: PreferencesRepository = remember { InMemoryPreferencesRepository() },
    matchRepository: MatchRepository = remember { InMemoryMatchRepository() },
    campaignRepository: CampaignRepository = remember { InMemoryCampaignRepository() },
    progressionRepository: ProgressionRepository = remember { InMemoryProgressionRepository() },
    soundController: SoundController = NoOpSoundController,
    onRequestExportBackup: ((String) -> Unit)? = null,
    onRequestImportBackup: (((String) -> Unit) -> Unit)? = null,
    handleBack: @Composable (() -> Unit) -> Unit = { _ -> },
    duelScreen: (@Composable (com.ajedrezrpg.shared.domain.army.KingdomProfile, () -> Unit) -> Unit)? = null,
    clockMs: () -> Long = { 0L }
) {
    val scope = rememberCoroutineScope()
    val stateHolder = remember(
        kingdomRepository,
        preferencesRepository,
        matchRepository,
        campaignRepository,
        progressionRepository
    ) {
        AppStateHolder(
            kingdomRepository = kingdomRepository,
            preferencesRepository = preferencesRepository,
            scope = scope,
            clockMs = clockMs,
            matchRepository = matchRepository,
            campaignRepository = campaignRepository,
            progressionRepository = progressionRepository
        )
    }

    LaunchedEffect(stateHolder) {
        stateHolder.initialize()
    }

    val state by stateHolder.state.collectAsState()

    if (state.canNavigateBack && state.route != AppRoute.Dungeon) {
        handleBack { stateHolder.navigateBack() }
    }

    LaunchedEffect(soundController, state.preferences.sfxVolume, state.preferences.musicVolume) {
        soundController.updateVolumes(
            sfxVolume = state.preferences.sfxVolume,
            musicVolume = state.preferences.musicVolume
        )
    }

    CompositionLocalProvider(LocalSoundController provides soundController) {
    AjedrezRpgTheme(
        darkTheme = state.preferences.darkTheme,
        order = state.activeOrder,
        highContrast = state.preferences.highContrast,
        reducedMotion = state.preferences.reducedMotion
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(Res.drawable.backdrop_forest),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    alpha = if (state.preferences.darkTheme) 1f else 0.88f
                )
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(
                                Color(0xFF020A07).copy(alpha = 0.5f),
                                Color.Transparent,
                                Color(0xFF020A07).copy(alpha = 0.42f)
                            )
                        )
                    )
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.Transparent, Color(0xFF020A07).copy(alpha = 0.58f)),
                            center = Offset(size.width / 2f, size.height * 0.42f),
                            radius = size.maxDimension * 0.78f
                        )
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding()
                ) {
                val feedbackText = state.errorMessage ?: state.statusMessage
                if (!feedbackText.isNullOrBlank()) {
                    FeedbackBanner(
                        text = feedbackText,
                        isError = state.errorMessage != null,
                        onDismiss = stateHolder::dismissMessages
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    if (state.isLoading) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    } else {
                        when (val route = state.route) {
                            AppRoute.Foundation -> FoundationScreen(
                                kingdomName = state.draftKingdomName,
                                previewOrder = state.draftOrder,
                                onKingdomNameChange = stateHolder::updateDraftKingdomName,
                                onSelectSuggestedName = stateHolder::selectSuggestedKingdomName,
                                onContinueToOrder = { stateHolder.continueToOrderSelection() },
                                onQuickCreate = { stateHolder.quickCreateKingdom() },
                                onOpenSettings = stateHolder::openSettings
                            )

                            is AppRoute.OrderSelection -> OrderSelectionScreen(
                                kingdomName = state.kingdom?.name ?: state.draftKingdomName,
                                selectedOrder = state.draftOrder,
                                isInitialSetup = route.isInitialSetup,
                                onSelectOrder = stateHolder::selectDraftOrder,
                                onConfirm = stateHolder::confirmOrderSelection,
                                onBack = { stateHolder.navigateBack() }
                            )

                            AppRoute.Army -> {
                                val kingdom = state.kingdom
                                if (kingdom != null) {
                                    val cases = campaignRepository as? com.ajedrezrpg.shared.domain.words.CaptiveStore
                                    ArmyScreen(
                                        onOpenDungeon = if (cases == null) null else stateHolder::openDungeon,
                                        kingdom = kingdom,
                                        selectedSoldierId = state.selectedArmySoldierId,
                                        onSelectSoldier = stateHolder::selectArmySoldier,
                                        onOpenSoldierDetail = stateHolder::openSoldierDetail,
                                        onOpenCompany = stateHolder::openCompany,
                                        onChangeOrder = stateHolder::openOrderChange,
                                        onOpenSettings = stateHolder::openSettings,
                                        onOpenFase0Sampler = stateHolder::openFase0Sampler,
                                        onOpenMatchSetup = stateHolder::openMatchSetup,
                                        onOpenCampaign = stateHolder::openCampaignOverview,
                                        onOpenBarracks = stateHolder::openBarracks
                                    )
                                } else {
                                    FoundationScreen(
                                        kingdomName = state.draftKingdomName,
                                        previewOrder = state.draftOrder,
                                        onKingdomNameChange = stateHolder::updateDraftKingdomName,
                                        onSelectSuggestedName = stateHolder::selectSuggestedKingdomName,
                                        onContinueToOrder = { stateHolder.continueToOrderSelection() },
                                        onQuickCreate = { stateHolder.quickCreateKingdom() },
                                        onOpenSettings = stateHolder::openSettings
                                    )
                                }
                            }

                            AppRoute.Company -> {
                                val kingdom = state.kingdom
                                if (kingdom != null) {
                                    CompanyScreen(
                                        kingdom = kingdom,
                                        selectedSoldierId = state.selectedArmySoldierId,
                                        onSelectSoldier = stateHolder::selectArmySoldier,
                                        onOpenSoldierDetail = stateHolder::openSoldierDetail,
                                        onBack = { stateHolder.navigateBack() }
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        TextButton(onClick = { stateHolder.navigateBack() }) {
                                            Text("Volver")
                                        }
                                    }
                                }
                            }

                            is AppRoute.SoldierDetail -> {
                                val kingdom = state.kingdom
                                val soldier = kingdom?.soldierById(route.soldierId)
                                if (kingdom != null && soldier != null) {
                                    SoldierDetailScreen(
                                        soldier = soldier,
                                        order = kingdom.order,
                                        onRename = { newName ->
                                            stateHolder.renameSoldier(soldier.id, newName)
                                        },
                                        onOpenArmory = stateHolder::openArmory,
                                        onBack = { stateHolder.navigateBack() }
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        TextButton(onClick = { stateHolder.navigateBack() }) {
                                            Text("Volver al ejército")
                                        }
                                    }
                                }
                            }

                            is AppRoute.Armory -> {
                                val kingdom = state.kingdom
                                val soldier = kingdom?.soldierById(route.soldierId)
                                if (kingdom != null && soldier != null) {
                                    ArmoryScreen(
                                        soldier = soldier,
                                        order = kingdom.order,
                                        onSaveAppearance = { cls, appearance ->
                                            stateHolder.saveSoldierAppearance(soldier.id, cls, appearance)
                                        },
                                        onBack = { stateHolder.navigateBack() }
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        TextButton(onClick = { stateHolder.navigateBack() }) {
                                            Text("Volver")
                                        }
                                    }
                                }
                            }

                            AppRoute.Dungeon -> {
                                val cases = campaignRepository as? com.ajedrezrpg.shared.domain.words.CaptiveStore
                                if (cases != null) {
                                    com.ajedrezrpg.shared.ui.captives.DungeonScreen(
                                        store = cases,
                                        back = { stateHolder.navigateBack() },
                                        handleBack = handleBack
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        TextButton(onClick = { stateHolder.navigateBack() }) {
                                            Text("Volver")
                                        }
                                    }
                                }
                            }

                            AppRoute.NearbyDuel -> {
                                val kingdom = state.kingdom
                                if (kingdom != null && duelScreen != null) {
                                    duelScreen(kingdom) { stateHolder.navigateBack() }
                                } else {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        TextButton(onClick = { stateHolder.navigateBack() }) {
                                            Text("Volver")
                                        }
                                    }
                                }
                            }

                            AppRoute.Settings -> SettingsScreen(
                                preferences = state.preferences,
                                hasKingdom = state.kingdom != null,
                                onDarkThemeChange = stateHolder::setDarkTheme,
                                onReducedMotionChange = stateHolder::setReducedMotion,
                                onHighContrastChange = stateHolder::setHighContrast,
                                onSfxVolumeChange = stateHolder::setSfxVolume,
                                onMusicVolumeChange = stateHolder::setMusicVolume,
                                onExportBackup = if (onRequestExportBackup != null) {
                                    {
                                        val payload = stateHolder.exportBackupText()
                                        if (payload != null) {
                                            onRequestExportBackup(payload)
                                        }
                                    }
                                } else {
                                    null
                                },
                                onImportBackup = if (onRequestImportBackup != null) {
                                    {
                                        onRequestImportBackup { raw ->
                                            stateHolder.importBackupText(raw)
                                        }
                                    }
                                } else {
                                    null
                                },
                                onOpenOrderChange = stateHolder::openOrderChange,
                                onOpenFase0Sampler = stateHolder::openFase0Sampler,
                                onResetKingdom = stateHolder::resetKingdom,
                                onBack = { stateHolder.navigateBack() }
                            )

                            AppRoute.Fase0Sampler -> Column(modifier = Modifier.fillMaxSize()) {
                                ScreenTopBar(
                                    title = "Muestrario Fase 0",
                                    subtitle = "Vista técnica de los 48 sprites 32 × 32",
                                    onBack = { stateHolder.navigateBack() },
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                                Box(modifier = Modifier.weight(1f)) {
                                    Fase0SamplerApp()
                                }
                            }

                            AppRoute.MatchSetup -> {
                                val kingdom = state.kingdom
                                if (kingdom != null) {
                                    MatchSetupScreen(
                                        onNearby = if (duelScreen == null) null else stateHolder::openNearbyDuel,
                                        kingdom = kingdom,
                                        activeMatch = state.activeMatch,
                                        activePosition = state.matchPosition,
                                        activeOutcome = state.matchOutcome,
                                        onStartScenario = stateHolder::startNewMatch,
                                        onContinueActive = stateHolder::openActiveMatch,
                                        onBack = { stateHolder.navigateBack() }
                                    )
                                } else {
                                    FoundationScreen(
                                        kingdomName = state.draftKingdomName,
                                        previewOrder = state.draftOrder,
                                        onKingdomNameChange = stateHolder::updateDraftKingdomName,
                                        onSelectSuggestedName = stateHolder::selectSuggestedKingdomName,
                                        onContinueToOrder = { stateHolder.continueToOrderSelection() },
                                        onQuickCreate = { stateHolder.quickCreateKingdom() },
                                        onOpenSettings = stateHolder::openSettings
                                    )
                                }
                            }

                            AppRoute.CampaignOverview -> {
                                val kingdom = state.kingdom
                                if (kingdom != null) {
                                    CampaignOverviewScreen(
                                        kingdom = kingdom,
                                        campaign = state.campaign,
                                        onStartCampaign = stateHolder::startCampaign,
                                        onContinueCampaign = stateHolder::continueCampaign,
                                        onBack = { stateHolder.navigateBack() },
                                        progression = state.progression,
                                        onPrepareCompany = stateHolder::prepareCampaignCompany,
                                        onOpenBarracks = stateHolder::openBarracks
                                    )
                                } else {
                                    FoundationScreen(
                                        kingdomName = state.draftKingdomName,
                                        previewOrder = state.draftOrder,
                                        onKingdomNameChange = stateHolder::updateDraftKingdomName,
                                        onSelectSuggestedName = stateHolder::selectSuggestedKingdomName,
                                        onContinueToOrder = { stateHolder.continueToOrderSelection() },
                                        onQuickCreate = { stateHolder.quickCreateKingdom() },
                                        onOpenSettings = stateHolder::openSettings
                                    )
                                }
                            }

                            AppRoute.CampaignBoard -> {
                                val kingdom = state.kingdom
                                val campaign = state.campaign
                                val position = state.campaignPosition
                                val outcome = state.campaignOutcome
                                if (kingdom != null && campaign != null && position != null && outcome != null) {
                                    CampaignBoardScreen(
                                        kingdom = kingdom,
                                        campaign = campaign,
                                        position = position,
                                        outcome = outcome,
                                        aiThinking = state.campaignAiThinking,
                                        errorMessage = state.errorMessage,
                                        onPlayerMove = stateHolder::playCampaignMove,
                                        onToggleFlip = stateHolder::toggleCampaignFlip,
                                        onOpenSoldierDetail = stateHolder::openSoldierDetail,
                                        onClaimDraw = stateHolder::claimCampaignDraw,
                                        onRetryAi = stateHolder::retryCampaignAiResponse,
                                        onNextChapter = stateHolder::nextCampaignChapter,
                                        onRetryChapter = stateHolder::retryCampaignChapter,
                                        onBack = { stateHolder.navigateBack() },
                                        seenStoryIds = state.seenCampaignStoryIds,
                                        onMarkStorySeen = stateHolder::markCampaignStorySeen
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        TextButton(onClick = { stateHolder.navigateBack() }) {
                                            Text("Volver a la campaña")
                                        }
                                    }
                                }
                            }

                            AppRoute.Barracks -> {
                                val kingdom = state.kingdom
                                val progression = state.progression
                                if (kingdom != null && progression != null) {
                                    BarracksScreen(
                                        kingdom = kingdom,
                                        progression = progression,
                                        campaign = state.campaign,
                                        reproduction = state.reproduction,
                                        onPrepareCompany = stateHolder::prepareCampaignCompany,
                                        onRecruitSuccessor = stateHolder::recruitSuccessor,
                                        onReinstateVeteran = stateHolder::reinstateVeteran,
                                        onPurchaseSpecialization = stateHolder::purchaseSpecialization,
                                        onOpenTraining = stateHolder::openTraining,
                                        onReproduceTitle = stateHolder::reproduceTitle,
                                        onBack = { stateHolder.navigateBack() },
                                        onOpenCampaign = { stateHolder.openCampaignOverview() }
                                    )
                                } else if (kingdom != null) {
                                    val fallback = ProgressionEngine.initialProgression(kingdom)
                                    BarracksScreen(
                                        kingdom = kingdom,
                                        progression = fallback,
                                        campaign = state.campaign,
                                        reproduction = state.reproduction,
                                        onPrepareCompany = stateHolder::prepareCampaignCompany,
                                        onRecruitSuccessor = stateHolder::recruitSuccessor,
                                        onReinstateVeteran = stateHolder::reinstateVeteran,
                                        onPurchaseSpecialization = stateHolder::purchaseSpecialization,
                                        onOpenTraining = stateHolder::openTraining,
                                        onReproduceTitle = stateHolder::reproduceTitle,
                                        onBack = { stateHolder.navigateBack() },
                                        onOpenCampaign = { stateHolder.openCampaignOverview() }
                                    )
                                } else {
                                    FoundationScreen(
                                        kingdomName = state.draftKingdomName,
                                        previewOrder = state.draftOrder,
                                        onKingdomNameChange = stateHolder::updateDraftKingdomName,
                                        onSelectSuggestedName = stateHolder::selectSuggestedKingdomName,
                                        onContinueToOrder = { stateHolder.continueToOrderSelection() },
                                        onQuickCreate = { stateHolder.quickCreateKingdom() },
                                        onOpenSettings = stateHolder::openSettings
                                    )
                                }
                            }

                            is AppRoute.Training -> {
                                val kingdom = state.kingdom
                                if (kingdom != null) {
                                    TrainingScreen(
                                        kingdom = kingdom,
                                        problemId = route.problemId,
                                        progression = state.progression,
                                        onSolve = { solvedId, move ->
                                            stateHolder.solveTrainingProblem(solvedId, move)
                                        },
                                        onBack = { stateHolder.navigateBack() }
                                    )
                                } else {
                                    FoundationScreen(
                                        kingdomName = state.draftKingdomName,
                                        previewOrder = state.draftOrder,
                                        onKingdomNameChange = stateHolder::updateDraftKingdomName,
                                        onSelectSuggestedName = stateHolder::selectSuggestedKingdomName,
                                        onContinueToOrder = { stateHolder.continueToOrderSelection() },
                                        onQuickCreate = { stateHolder.quickCreateKingdom() },
                                        onOpenSettings = stateHolder::openSettings
                                    )
                                }
                            }

                            AppRoute.MatchBoard -> {
                                val kingdom = state.kingdom
                                val match = state.activeMatch
                                val position = state.matchPosition
                                val outcome = state.matchOutcome
                                if (kingdom != null && match != null && position != null && outcome != null) {
                                    MatchBoardScreen(
                                        kingdom = kingdom,
                                        match = match,
                                        position = position,
                                        outcome = outcome,
                                        aiThinking = state.aiThinking,
                                        errorMessage = state.errorMessage,
                                        onPlayerMove = stateHolder::playPlayerMove,
                                        onToggleFlip = stateHolder::toggleBoardFlip,
                                        onOpenSoldierDetail = stateHolder::openSoldierDetail,
                                        onClaimDraw = stateHolder::claimDraw,
                                        onRetryAi = stateHolder::retryAiResponse,
                                        onBack = { stateHolder.navigateBack() }
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        TextButton(onClick = { stateHolder.navigateBack() }) {
                                            Text("Volver a las partidas")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                }
            }
        }
        val pendingResume = state.pendingResume
        if (!state.isLoading && pendingResume != null) {
            AlertDialog(
                onDismissRequest = stateHolder::dismissPendingResume,
                modifier = Modifier.testTag("continue_saved_game_dialog"),
                title = { Text("Continuar partida: Sí o no") },
                text = {
                    Text(
                        when (pendingResume) {
                            is PendingResume.Campaign ->
                                "Hay una expedición en curso guardada. Si eliges No, seguirás en el ejército " +
                                    "y podrás retomarla desde Campaña sin perderla."
                            is PendingResume.Match ->
                                "Hay una partida guardada. Si eliges No, seguirás en el ejército " +
                                    "y podrás retomarla desde Jugar partida sin perderla."
                        }
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = stateHolder::confirmPendingResume,
                        modifier = Modifier.testTag("continue_saved_game_yes")
                    ) {
                        Text("Sí")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = stateHolder::dismissPendingResume,
                        modifier = Modifier.testTag("continue_saved_game_no")
                    ) {
                        Text("No")
                    }
                }
            )
        }
    }
    }
}

@Composable
private fun FeedbackBanner(
    text: String,
    isError: Boolean,
    onDismiss: () -> Unit
) {
    val spacing = LocalSpacing.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.md, vertical = spacing.xs),
        shape = RoundedCornerShape(10.dp),
        color = if (isError) {
            MaterialTheme.colorScheme.error
        } else {
            MaterialTheme.colorScheme.primaryContainer
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.sm, vertical = spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.xs)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = if (isError) {
                    MaterialTheme.colorScheme.onError
                } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                },
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Cerrar",
                    color = if (isError) {
                        MaterialTheme.colorScheme.onError
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                )
            }
        }
    }
}
