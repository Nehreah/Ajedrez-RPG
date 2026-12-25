package com.ajedrezrpg.shared.ui

import com.ajedrezrpg.shared.data.BackupCodec
import com.ajedrezrpg.shared.data.BackupRestoreResult
import com.ajedrezrpg.shared.data.InMemoryCampaignRepository
import com.ajedrezrpg.shared.data.InMemoryMatchRepository
import com.ajedrezrpg.shared.data.InMemoryProgressionRepository
import com.ajedrezrpg.shared.domain.army.ArmyFactory
import com.ajedrezrpg.shared.domain.army.KingdomProfile
import com.ajedrezrpg.shared.domain.army.KingdomRepository
import com.ajedrezrpg.shared.domain.army.PreferencesRepository
import com.ajedrezrpg.shared.domain.army.PreferencesState
import com.ajedrezrpg.shared.domain.army.SoldierAppearance
import com.ajedrezrpg.shared.domain.army.SoldierClass
import com.ajedrezrpg.shared.domain.army.SoldierOrder
import com.ajedrezrpg.shared.domain.campaign.CampaignAi
import com.ajedrezrpg.shared.domain.campaign.CampaignAiRequest
import com.ajedrezrpg.shared.domain.campaign.CampaignAiResult
import com.ajedrezrpg.shared.domain.campaign.CampaignBattleResolution
import com.ajedrezrpg.shared.domain.campaign.CampaignEngine
import com.ajedrezrpg.shared.domain.campaign.CampaignRepository
import com.ajedrezrpg.shared.domain.campaign.CampaignState
import com.ajedrezrpg.shared.domain.campaign.CampaignStatus
import com.ajedrezrpg.shared.domain.campaign.shouldAutoAdvanceCampaign
import com.ajedrezrpg.shared.domain.chess.AiEvaluationRequest
import com.ajedrezrpg.shared.domain.chess.AiEvaluationResult
import com.ajedrezrpg.shared.domain.chess.ChessRules
import com.ajedrezrpg.shared.domain.chess.DrawClaim
import com.ajedrezrpg.shared.domain.chess.GameOutcome
import com.ajedrezrpg.shared.domain.chess.MatchEngine
import com.ajedrezrpg.shared.domain.chess.MatchFactory
import com.ajedrezrpg.shared.domain.chess.MatchRepository
import com.ajedrezrpg.shared.domain.chess.MatchScenario
import com.ajedrezrpg.shared.domain.chess.MatchState
import com.ajedrezrpg.shared.domain.chess.Move
import com.ajedrezrpg.shared.domain.chess.Position
import com.ajedrezrpg.shared.domain.chess.Side
import com.ajedrezrpg.shared.domain.chess.SimpleChessAi
import com.ajedrezrpg.shared.domain.progression.ArmyChangeOutcome
import com.ajedrezrpg.shared.domain.progression.ArmyProgression
import com.ajedrezrpg.shared.domain.progression.CaptureReproduction
import com.ajedrezrpg.shared.domain.progression.ProgressionAction
import com.ajedrezrpg.shared.domain.progression.ProgressionCatalog
import com.ajedrezrpg.shared.domain.progression.ProgressionEngine
import com.ajedrezrpg.shared.domain.progression.ProgressionRepository
import com.ajedrezrpg.shared.domain.progression.SoldierSpecialization
import com.ajedrezrpg.shared.domain.progression.TitleId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

sealed interface AppRoute {
    data object Foundation : AppRoute
    data class OrderSelection(val isInitialSetup: Boolean) : AppRoute
    data object Army : AppRoute
    data object Company : AppRoute
    data class SoldierDetail(val soldierId: String) : AppRoute
    data class Armory(val soldierId: String) : AppRoute
    data object Dungeon : AppRoute
    data object NearbyDuel : AppRoute
    data object Settings : AppRoute
    data object Fase0Sampler : AppRoute
    data object MatchSetup : AppRoute
    data object MatchBoard : AppRoute
    data object CampaignOverview : AppRoute
    data object CampaignBoard : AppRoute
    data object Barracks : AppRoute
    data class Training(val problemId: String) : AppRoute
}

sealed interface PendingResume {
    data class Match(val matchId: String) : PendingResume
    data class Campaign(val campaignId: String) : PendingResume
}

data class AppUiState(
    val isLoading: Boolean = true,
    val kingdom: KingdomProfile? = null,
    val draftKingdomName: String = "",
    val draftOrder: SoldierOrder = SoldierOrder.ONICE,
    val preferences: PreferencesState = PreferencesState(),
    val route: AppRoute = AppRoute.Foundation,
    val backStack: List<AppRoute> = emptyList(),
    val pendingResume: PendingResume? = null,
    val selectedArmySoldierId: String = ArmyFactory.MARA_ID,
    val activeMatch: MatchState? = null,
    val matchPosition: Position? = null,
    val matchOutcome: GameOutcome? = null,
    val aiThinking: Boolean = false,
    val campaign: CampaignState? = null,
    val campaignPosition: Position? = null,
    val campaignOutcome: GameOutcome? = null,
    val campaignAiThinking: Boolean = false,
    val progression: ArmyProgression? = null,
    val reproduction: CaptureReproduction? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null
) {
    val activeOrder: SoldierOrder
        get() = when (route) {
            is AppRoute.OrderSelection -> draftOrder
            else -> kingdom?.order ?: draftOrder
        }

    val canNavigateBack: Boolean
        get() = backStack.isNotEmpty()
}

private data class InitialLoad(
    val preferences: PreferencesState,
    val kingdom: KingdomProfile?,
    val match: MatchState?,
    val campaign: CampaignState?,
    val progression: ArmyProgression?
)

/** Espera mínima antes de responder para que la animación de la jugada se vea completa. */
private const val AI_RESPONSE_DELAY_MS = 780L

/** Margen para leer la victoria antes de abrir automáticamente el siguiente capítulo. */
private const val CAMPAIGN_AUTO_ADVANCE_DELAY_MS = 1200L

/**
 * Contenedor de estado de la aplicación con inyección manual de repositorios.
 * Toda mutación persistente pasa primero por el repositorio antes de confirmar
 * el nuevo estado.
 */
class AppStateHolder(
    private val kingdomRepository: KingdomRepository,
    private val preferencesRepository: PreferencesRepository,
    private val scope: CoroutineScope,
    private val clockMs: () -> Long = { 0L },
    private val matchRepository: MatchRepository = InMemoryMatchRepository(),
    private val evaluateAi: suspend (AiEvaluationRequest) -> AiEvaluationResult? = { request ->
        delay(AI_RESPONSE_DELAY_MS)
        withContext(Dispatchers.Default) { SimpleChessAi.chooseMove(request) }
    },
    private val campaignRepository: CampaignRepository = InMemoryCampaignRepository(),
    private val evaluateCampaignAi: suspend (CampaignAiRequest) -> CampaignAiResult? = { request ->
        delay(AI_RESPONSE_DELAY_MS)
        withContext(Dispatchers.Default) { CampaignAi.chooseMove(request) }
    },
    private val progressionRepository: ProgressionRepository = InMemoryProgressionRepository(),
    private val progressionCatalog: ProgressionCatalog = ProgressionCatalog(),
    private val campaignAutoAdvanceDelayMs: Long = CAMPAIGN_AUTO_ADVANCE_DELAY_MS
) {
    private val _state = MutableStateFlow(AppUiState())
    val state: StateFlow<AppUiState> = _state.asStateFlow()

    private val matchMutex = Mutex()
    private val campaignMutex = Mutex()
    private val progressionMutex = Mutex()
    private var aiJob: Job? = null
    private var campaignAiJob: Job? = null
    private var campaignAutoAdvanceJob: Job? = null
    private var matchSequence: Long = 0L
    private var campaignSequence: Long = 0L

    fun initialize() {
        scope.launch {
            runCatching {
                val prefs = preferencesRepository.loadPreferences()
                val kingdom = kingdomRepository.loadKingdom()
                val candidateMatch = if (kingdom != null) {
                    runCatching { matchRepository.loadActiveMatch() }.getOrNull()
                } else {
                    null
                }
                val validMatch = candidateMatch?.takeIf { candidate ->
                    runCatching { MatchEngine.position(candidate) }.isSuccess
                }
                val candidateCampaign = if (kingdom != null) {
                    runCatching { campaignRepository.loadCampaign() }.getOrNull()
                } else {
                    null
                }
                val validCampaign = candidateCampaign?.takeIf { candidate ->
                    campaignIsValidForKingdom(candidate, kingdom)
                }
                val loadedProgression = if (kingdom != null) {
                    val candidate = runCatching { progressionRepository.loadProgression() }.getOrNull()
                        ?.takeIf { ProgressionEngine.validateProgression(it).isEmpty() }
                    val base = candidate ?: ProgressionEngine.initialProgression(kingdom, progressionCatalog)
                    val reconciled = if (validCampaign != null) {
                        ProgressionEngine.reconcileCampaign(
                            progression = base,
                            campaign = validCampaign,
                            kingdom = kingdom,
                            catalog = progressionCatalog
                        ).value?.progression ?: base
                    } else {
                        base
                    }
                    if (reconciled != candidate) {
                        progressionRepository.saveProgression(reconciled)
                    }
                    reconciled
                } else {
                    null
                }
                InitialLoad(prefs, kingdom, validMatch, validCampaign, loadedProgression)
            }.onSuccess { loaded ->
                val prefs = loaded.preferences
                val kingdom = loaded.kingdom
                val match = loaded.match
                val campaign = loaded.campaign
                val progression = loaded.progression
                val restoreCampaign = kingdom != null && campaign?.activeBattle != null
                val restoreMatch = !restoreCampaign && kingdom != null && match != null
                val matchPosition = match?.let { candidate ->
                    runCatching { MatchEngine.position(candidate) }.getOrNull()
                }
                val matchOutcome = if (match != null && matchPosition != null) {
                    MatchEngine.outcome(match, matchPosition)
                } else {
                    null
                }
                val campaignPosition = if (campaign != null && campaign.activeBattle != null) {
                    runCatching { CampaignEngine.position(campaign) }.getOrNull()
                } else {
                    null
                }
                val campaignOutcome = if (campaign != null && campaignPosition != null) {
                    runCatching { CampaignEngine.outcome(campaign, campaignPosition) }.getOrNull()
                } else {
                    null
                }
                _state.update {
                    it.copy(
                        isLoading = false,
                        preferences = prefs,
                        kingdom = kingdom,
                        draftKingdomName = kingdom?.name.orEmpty(),
                        draftOrder = kingdom?.order ?: SoldierOrder.ONICE,
                        route = if (kingdom != null) AppRoute.Army else AppRoute.Foundation,
                        backStack = emptyList(),
                        pendingResume = when {
                            restoreCampaign -> PendingResume.Campaign(campaign!!.campaignId)
                            restoreMatch -> PendingResume.Match(match!!.matchId)
                            else -> null
                        },
                        selectedArmySoldierId = kingdom
                            ?.soldierById(ArmyFactory.MARA_ID)?.id
                            ?: kingdom?.soldiers?.firstOrNull()?.id
                            ?: ArmyFactory.MARA_ID,
                        activeMatch = if (restoreMatch) match else null,
                        matchPosition = if (restoreMatch) matchPosition else null,
                        matchOutcome = if (restoreMatch) matchOutcome else null,
                        campaign = campaign,
                        campaignPosition = if (restoreCampaign) campaignPosition else null,
                        campaignOutcome = if (restoreCampaign) campaignOutcome else null,
                        progression = progression,
                        reproduction = null,
                        aiThinking = false,
                        campaignAiThinking = false,
                        errorMessage = null
                    )
                }
            }.onFailure { error ->
                _state.update {
                    it.copy(
                        isLoading = false,
                        route = AppRoute.Foundation,
                        errorMessage = "No se pudieron cargar los datos guardados: ${error.message ?: "error desconocido"}"
                    )
                }
            }
        }
    }

    /**
     * Confirma la continuación propuesta al abrir la app: entra al tablero guardado
     * (partida o capítulo de campaña) y solo entonces arranca la respuesta rival.
     */
    fun confirmPendingResume() {
        val current = _state.value
        if (current.kingdom == null) return
        when (val pending = current.pendingResume) {
            is PendingResume.Match -> {
                cancelCampaignAutoAdvanceJob()
                val match = current.activeMatch ?: return
                if (match.matchId != pending.matchId) return
                val position = runCatching { MatchEngine.position(match) }.getOrNull() ?: run {
                    _state.update {
                        it.copy(errorMessage = "La partida guardada no es válida.")
                    }
                    return
                }
                val outcome = MatchEngine.outcome(match, position)
                _state.update {
                    it.copy(
                        route = AppRoute.MatchBoard,
                        backStack = listOf(AppRoute.Army, AppRoute.MatchSetup),
                        pendingResume = null,
                        matchPosition = position,
                        matchOutcome = outcome,
                        aiThinking = false,
                        statusMessage = null,
                        errorMessage = null
                    )
                }
                scheduleAiIfNeeded(match)
            }
            is PendingResume.Campaign -> {
                val campaign = current.campaign ?: return
                if (campaign.campaignId != pending.campaignId) return
                if (campaign.activeBattle == null) {
                    _state.update {
                        it.copy(errorMessage = "La expedición guardada no tiene batalla activa.")
                    }
                    return
                }
                val position = runCatching { CampaignEngine.position(campaign) }.getOrNull() ?: run {
                    _state.update {
                        it.copy(errorMessage = "La batalla de campaña guardada no es válida.")
                    }
                    return
                }
                val outcome = CampaignEngine.outcome(campaign, position)
                _state.update {
                    it.copy(
                        route = AppRoute.CampaignBoard,
                        backStack = listOf(AppRoute.Army, AppRoute.CampaignOverview),
                        pendingResume = null,
                        campaignPosition = position,
                        campaignOutcome = outcome,
                        campaignAiThinking = false,
                        statusMessage = null,
                        errorMessage = null
                    )
                }
                scheduleCampaignAiIfNeeded(campaign)
                scheduleCampaignAutoAdvanceIfNeeded(campaign)
            }
            null -> Unit
        }
    }

    /**
     * Descarta la propuesta de continuar sin borrar la partida o expedición guardada.
     * El jugador permanece en el ejército y puede retomarla desde Campaña o Jugar partida.
     */
    fun dismissPendingResume() {
        _state.update { it.copy(pendingResume = null) }
    }

    private fun campaignIsValidForKingdom(campaign: CampaignState, kingdom: KingdomProfile?): Boolean {
        if (kingdom == null) return false
        val errors = CampaignEngine.validateState(campaign)
        if (errors.isNotEmpty()) return false
        val kingdomIds = kingdom.soldiers.map { it.id }.toSet()
        val campaignIds = campaign.roster.soldiers.map { it.soldierId }.toSet()
        if (kingdomIds != campaignIds) return false
        val kingdomOrigins = kingdom.soldiers.associate { it.id to it.startingSquare }
        if (campaign.roster.soldiers.any { kingdomOrigins[it.soldierId] != it.originSquare }) return false
        return campaign.activeBattle == null ||
            runCatching { CampaignEngine.position(campaign) }.isSuccess
    }

    fun updateDraftKingdomName(name: String) {
        val clipped = name.take(ArmyFactory.MAX_KINGDOM_NAME_LENGTH)
        _state.update { it.copy(draftKingdomName = clipped, errorMessage = null) }
    }

    fun selectSuggestedKingdomName(name: String) {
        _state.update { it.copy(draftKingdomName = name, errorMessage = null) }
    }

    fun continueToOrderSelection(useQuickDefaultIfBlank: Boolean = false) {
        val current = _state.value
        val candidate = current.draftKingdomName.trim().ifEmpty {
            if (useQuickDefaultIfBlank) ArmyFactory.suggestedKingdomNames.first() else ""
        }
        if (candidate.isEmpty()) {
            _state.update {
                it.copy(errorMessage = "Escribe un nombre para tu reino o elige una sugerencia.")
            }
            return
        }
        _state.update {
            it.copy(
                draftKingdomName = candidate,
                draftOrder = it.kingdom?.order ?: it.draftOrder,
                backStack = it.backStack + it.route,
                route = AppRoute.OrderSelection(isInitialSetup = true),
                errorMessage = null,
                statusMessage = null
            )
        }
    }

    fun quickCreateKingdom(order: SoldierOrder = _state.value.draftOrder) {
        val name = _state.value.draftKingdomName.trim()
            .ifEmpty { ArmyFactory.suggestedKingdomNames.first() }
        createAndSaveKingdom(name = name, order = order)
    }

    fun selectDraftOrder(order: SoldierOrder) {
        _state.update { it.copy(draftOrder = order, errorMessage = null) }
    }

    fun confirmOrderSelection() {
        val current = _state.value
        val route = current.route as? AppRoute.OrderSelection ?: return
        if (route.isInitialSetup || current.kingdom == null) {
            val name = current.draftKingdomName.trim()
                .ifEmpty { ArmyFactory.suggestedKingdomNames.first() }
            createAndSaveKingdom(name = name, order = current.draftOrder)
        } else {
            scope.launch {
                runCatching {
                    kingdomRepository.updateOrder(current.draftOrder)
                }.onSuccess { updated ->
                    if (updated != null) {
                        _state.update {
                            it.copy(
                                kingdom = updated,
                                draftOrder = updated.order,
                                route = AppRoute.Army,
                                backStack = emptyList(),
                                statusMessage = "Orden cambiada a ${updated.order.displayName}. Los 16 ID se conservan.",
                                errorMessage = null
                            )
                        }
                    }
                }.onFailure { error ->
                    _state.update {
                        it.copy(errorMessage = "No se pudo cambiar la orden: ${error.message ?: "error desconocido"}")
                    }
                }
            }
        }
    }

    private fun createAndSaveKingdom(name: String, order: SoldierOrder) {
        val kingdom = ArmyFactory.createKingdom(
            name = name,
            order = order,
            foundedAtEpochMs = clockMs()
        )
        val progression = ProgressionEngine.initialProgression(kingdom, progressionCatalog)
        scope.launch {
            runCatching {
                kingdomRepository.saveKingdom(kingdom)
                progressionRepository.saveProgression(progression)
            }.onSuccess {
                _state.update {
                    it.copy(
                        kingdom = kingdom,
                        draftKingdomName = kingdom.name,
                        draftOrder = kingdom.order,
                        route = AppRoute.Army,
                        backStack = emptyList(),
                        selectedArmySoldierId = ArmyFactory.MARA_ID,
                        progression = progression,
                        statusMessage = "Reino ${kingdom.name} fundado con 16 soldados.",
                        errorMessage = null
                    )
                }
            }.onFailure { error ->
                _state.update {
                    it.copy(errorMessage = "No se pudo guardar el reino: ${error.message ?: "error desconocido"}")
                }
            }
        }
    }

    fun openOrderChange() {
        val existingOrder = _state.value.kingdom?.order ?: SoldierOrder.ONICE
        _state.update {
            it.copy(
                draftOrder = existingOrder,
                backStack = it.backStack + it.route,
                route = AppRoute.OrderSelection(isInitialSetup = false),
                statusMessage = null,
                errorMessage = null
            )
        }
    }

    fun selectArmySoldier(soldierId: String) {
        _state.update { it.copy(selectedArmySoldierId = soldierId) }
    }

    fun openCompany() {
        _state.update {
            it.copy(
                backStack = it.backStack + it.route,
                route = AppRoute.Company,
                statusMessage = null,
                errorMessage = null
            )
        }
    }

    fun openSoldierDetail(soldierId: String) {
        _state.update {
            it.copy(
                selectedArmySoldierId = soldierId,
                backStack = it.backStack + it.route,
                route = AppRoute.SoldierDetail(soldierId),
                statusMessage = null,
                errorMessage = null
            )
        }
    }

    fun openArmory(soldierId: String) {
        _state.update {
            it.copy(
                selectedArmySoldierId = soldierId,
                backStack = it.backStack + it.route,
                route = AppRoute.Armory(soldierId),
                statusMessage = null,
                errorMessage = null
            )
        }
    }

    fun openDungeon() {
        _state.update {
            it.copy(
                backStack = it.backStack + it.route,
                route = AppRoute.Dungeon,
                statusMessage = null,
                errorMessage = null
            )
        }
    }

    fun openNearbyDuel() {
        _state.update {
            it.copy(
                backStack = it.backStack + it.route,
                route = AppRoute.NearbyDuel,
                statusMessage = null,
                errorMessage = null
            )
        }
    }

    fun renameSoldier(soldierId: String, newName: String) {
        val trimmed = newName.trim().take(ArmyFactory.MAX_SOLDIER_NAME_LENGTH)
        if (trimmed.isEmpty()) {
            _state.update { it.copy(errorMessage = "El nombre del soldado no puede estar vacío.") }
            return
        }
        scope.launch {
            runCatching {
                kingdomRepository.renameSoldier(soldierId, trimmed)
            }.onSuccess { updated ->
                if (updated != null) {
                    _state.update {
                        it.copy(
                            kingdom = updated,
                            statusMessage = "Nombre guardado: $trimmed (ID $soldierId).",
                            errorMessage = null
                        )
                    }
                }
            }.onFailure { error ->
                _state.update {
                    it.copy(errorMessage = "No se pudo renombrar al soldado: ${error.message ?: "error desconocido"}")
                }
            }
        }
    }

    fun saveSoldierAppearance(
        soldierId: String,
        soldierClass: SoldierClass,
        appearance: SoldierAppearance
    ) {
        scope.launch {
            runCatching {
                kingdomRepository.updateSoldierAppearance(soldierId, soldierClass, appearance)
            }.onSuccess { updated ->
                if (updated != null) {
                    val soldierName = updated.soldierById(soldierId)?.name ?: soldierId
                    _state.update {
                        it.copy(
                            kingdom = updated,
                            statusMessage = "Equipo de ${soldierClass.soldierTitle} guardado para $soldierName.",
                            errorMessage = null
                        )
                    }
                }
            }.onFailure { error ->
                _state.update {
                    it.copy(errorMessage = "No se pudo guardar el equipo: ${error.message ?: "error desconocido"}")
                }
            }
        }
    }

    fun openMatchSetup() {
        val current = _state.value
        if (current.kingdom == null) return
        if (current.route == AppRoute.MatchBoard) {
            cancelAiJob()
            _state.update { it.copy(aiThinking = false) }
        }
        _state.update {
            it.copy(
                backStack = it.backStack + it.route,
                route = AppRoute.MatchSetup,
                pendingResume = null,
                statusMessage = null,
                errorMessage = null
            )
        }
    }

    fun startNewMatch(scenario: MatchScenario) {
        val kingdom = _state.value.kingdom
        if (kingdom == null) {
            _state.update { it.copy(errorMessage = "Funda un reino antes de iniciar una partida.") }
            return
        }
        cancelAiJob()
        val match = runCatching {
            MatchFactory.createMatch(
                scenario = scenario,
                kingdom = kingdom,
                matchId = "match_${scenario.id}_${clockMs()}_${matchSequence++}"
            )
        }.getOrElse { error ->
            _state.update {
                it.copy(
                    aiThinking = false,
                    errorMessage = "No se pudo preparar la partida: ${error.message ?: "error desconocido"}"
                )
            }
            return
        }
        scope.launch {
            matchMutex.withLock {
                try {
                    matchRepository.saveActiveMatch(match)
                } catch (error: Throwable) {
                    if (error is CancellationException) throw error
                    _state.update {
                        it.copy(
                            aiThinking = false,
                            errorMessage = "No se pudo guardar la nueva partida: ${error.message ?: "error desconocido"}"
                        )
                    }
                    return@withLock
                }
                val position = MatchEngine.position(match)
                val outcome = MatchEngine.outcome(match, position)
                _state.update { current ->
                    current.copy(
                        activeMatch = match,
                        matchPosition = position,
                        matchOutcome = outcome,
                        aiThinking = false,
                        backStack = if (current.route == AppRoute.MatchBoard) {
                            current.backStack
                        } else {
                            current.backStack + current.route
                        },
                        route = AppRoute.MatchBoard,
                        pendingResume = null,
                        statusMessage = "Nueva partida: ${scenario.title}.",
                        errorMessage = null
                    )
                }
            }
        }
    }

    fun openActiveMatch() {
        val current = _state.value
        val match = current.activeMatch ?: return
        if (current.kingdom == null) return
        val position = runCatching { MatchEngine.position(match) }.getOrNull() ?: run {
            _state.update { it.copy(errorMessage = "La partida guardada no es válida.") }
            return
        }
        val outcome = MatchEngine.outcome(match, position)
        _state.update {
            it.copy(
                backStack = it.backStack + it.route,
                route = AppRoute.MatchBoard,
                pendingResume = null,
                matchPosition = position,
                matchOutcome = outcome,
                aiThinking = false,
                statusMessage = null,
                errorMessage = null
            )
        }
        scheduleAiIfNeeded(match)
    }

    fun playPlayerMove(move: Move) {
        val snapshot = _state.value
        val match = snapshot.activeMatch ?: return
        if (snapshot.aiThinking) return
        if (snapshot.matchOutcome !is GameOutcome.Ongoing) return
        val matchPosition = snapshot.matchPosition ?: MatchEngine.position(match)
        if (matchPosition.sideToMove != Side.WHITE) return
        val legalMove = MatchEngine.legalMovesFrom(match, move.from).firstOrNull {
            it.to == move.to && it.promotion == move.promotion
        }
        if (legalMove == null) {
            _state.update { it.copy(errorMessage = "Movimiento no legal: ${move.uci}.") }
            return
        }
        scope.launch {
            var accepted: MatchState? = null
            matchMutex.withLock {
                val currentState = _state.value
                val latest = currentState.activeMatch ?: return@withLock
                if (currentState.aiThinking) return@withLock
                if (latest.matchId != match.matchId || latest.revision != match.revision) return@withLock
                val latestPosition = MatchEngine.position(latest)
                if (latestPosition.sideToMove != Side.WHITE) return@withLock
                val latestLegal = MatchEngine.legalMovesFrom(latest, legalMove.from).firstOrNull {
                    it.to == legalMove.to && it.promotion == legalMove.promotion
                } ?: return@withLock
                val next = MatchEngine.applyLegalMove(latest, latestPosition, latestLegal)
                try {
                    matchRepository.saveActiveMatch(next)
                } catch (error: Throwable) {
                    if (error is CancellationException) throw error
                    _state.update {
                        it.copy(
                            aiThinking = false,
                            errorMessage = "No se pudo guardar la jugada. Se conserva el último estado confirmado: ${error.message ?: "error desconocido"}"
                        )
                    }
                    return@withLock
                }
                val position = MatchEngine.position(next)
                val outcome = MatchEngine.outcome(next, position)
                val updatedProgression = currentState.kingdom?.let { currentKingdom ->
                    reconcileMatchProgression(next, outcome, currentKingdom)
                }
                _state.update {
                    it.copy(
                        activeMatch = next,
                        matchPosition = position,
                        matchOutcome = outcome,
                        aiThinking = false,
                        progression = updatedProgression ?: it.progression,
                        statusMessage = null,
                        errorMessage = null
                    )
                }
                accepted = next
            }
            accepted?.let { scheduleAiIfNeeded(it) }
        }
    }

    fun claimDraw(claim: DrawClaim) {
        val snapshot = _state.value
        val match = snapshot.activeMatch ?: return
        if (snapshot.aiThinking) return
        if (snapshot.matchOutcome !is GameOutcome.Ongoing) return
        val matchPosition = snapshot.matchPosition ?: MatchEngine.position(match)
        if (matchPosition.sideToMove != Side.WHITE) return
        scope.launch {
            matchMutex.withLock {
                val currentState = _state.value
                val latest = currentState.activeMatch ?: return@withLock
                if (latest.matchId != match.matchId || latest.revision != match.revision) return@withLock
                val next = MatchEngine.claimDraw(latest, claim) ?: return@withLock
                try {
                    matchRepository.saveActiveMatch(next)
                } catch (error: Throwable) {
                    if (error is CancellationException) throw error
                    _state.update {
                        it.copy(
                            errorMessage = "No se pudo guardar la reclamación de tablas: ${error.message ?: "error desconocido"}"
                        )
                    }
                    return@withLock
                }
                val position = MatchEngine.position(next)
                val outcome = MatchEngine.outcome(next, position)
                _state.update {
                    it.copy(
                        activeMatch = next,
                        matchPosition = position,
                        matchOutcome = outcome,
                        statusMessage = "Tablas reclamadas.",
                        errorMessage = null
                    )
                }
            }
        }
    }

    fun toggleBoardFlip() {
        val snapshot = _state.value
        val match = snapshot.activeMatch ?: return
        scope.launch {
            matchMutex.withLock {
                val latest = _state.value.activeMatch ?: return@withLock
                if (latest.matchId != match.matchId) return@withLock
                val updated = latest.copy(boardFlipped = !latest.boardFlipped)
                try {
                    matchRepository.saveActiveMatch(updated)
                } catch (error: Throwable) {
                    if (error is CancellationException) throw error
                    _state.update {
                        it.copy(
                            errorMessage = "No se pudo guardar la orientación del tablero: ${error.message ?: "error desconocido"}"
                        )
                    }
                    return@withLock
                }
                _state.update { current ->
                    if (current.activeMatch?.matchId == updated.matchId) {
                        current.copy(activeMatch = updated, errorMessage = null)
                    } else {
                        current
                    }
                }
            }
        }
    }

    fun retryAiResponse() {
        val match = _state.value.activeMatch ?: return
        scheduleAiIfNeeded(match)
    }

    internal suspend fun applyAiResult(result: AiEvaluationResult) {
        matchMutex.withLock {
            val state = _state.value
            val current = state.activeMatch ?: return@withLock
            if (current.matchId != result.matchId || current.revision != result.revision) return@withLock
            val position = MatchEngine.position(current)
            if (position.sideToMove != Side.BLACK) return@withLock
            val outcome = MatchEngine.outcome(current, position)
            if (outcome !is GameOutcome.Ongoing) return@withLock
            val legalMove = MatchEngine.legalMovesFrom(current, result.move.from).firstOrNull {
                it.to == result.move.to && it.promotion == result.move.promotion
            }
            if (legalMove == null) {
                _state.update { latest ->
                    val active = latest.activeMatch
                    if (active?.matchId == current.matchId && active.revision == current.revision) {
                        latest.copy(
                            aiThinking = false,
                            errorMessage = "El rival propuso un movimiento no legal. Puedes reintentar."
                        )
                    } else {
                        latest
                    }
                }
                return@withLock
            }
            val next = MatchEngine.applyLegalMove(current, position, legalMove)
            try {
                matchRepository.saveActiveMatch(next)
            } catch (error: Throwable) {
                if (error is CancellationException) throw error
                _state.update { latest ->
                    val active = latest.activeMatch
                    if (active?.matchId == current.matchId && active.revision == current.revision) {
                        latest.copy(
                            aiThinking = false,
                            errorMessage = "No se pudo guardar la jugada rival. Se conserva el último estado confirmado: ${error.message ?: "error desconocido"}"
                        )
                    } else {
                        latest
                    }
                }
                return@withLock
            }
            val nextPosition = MatchEngine.position(next)
            val nextOutcome = MatchEngine.outcome(next, nextPosition)
            val updatedProgression = state.kingdom?.let { currentKingdom ->
                reconcileMatchProgression(next, nextOutcome, currentKingdom)
            }
            _state.update {
                it.copy(
                    activeMatch = next,
                    matchPosition = nextPosition,
                    matchOutcome = nextOutcome,
                    aiThinking = false,
                    progression = updatedProgression ?: it.progression,
                    errorMessage = null
                )
            }
        }
    }

    private fun scheduleAiIfNeeded(match: MatchState) {
        val state = _state.value
        if (state.aiThinking) return
        val activeMatch = state.activeMatch ?: return
        if (activeMatch.matchId != match.matchId) return
        if (activeMatch.revision != match.revision) return
        val position = state.matchPosition ?: return
        val outcome = state.matchOutcome
        if (outcome !is GameOutcome.Ongoing) return
        if (position.sideToMove != Side.BLACK) return

        val request = AiEvaluationRequest(
            matchId = match.matchId,
            revision = match.revision,
            position = position
        )
        cancelAiJob()
        _state.update { current ->
            if (current.activeMatch?.matchId == match.matchId && current.activeMatch.revision == match.revision) {
                current.copy(aiThinking = true, errorMessage = null)
            } else {
                current
            }
        }
        aiJob = scope.launch {
            val result = try {
                evaluateAi(request)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                markAiFailure(
                    matchId = request.matchId,
                    revision = request.revision,
                    message = "No se pudo calcular la jugada rival: ${error.message ?: "error desconocido"}"
                )
                return@launch
            }
            if (result == null) {
                markAiFailure(
                    matchId = request.matchId,
                    revision = request.revision,
                    message = "El rival no devolvió una jugada legal. Puedes reintentar."
                )
                return@launch
            }
            applyAiResult(result)
        }
    }

    private fun markAiFailure(matchId: String, revision: Long, message: String) {
        _state.update { current ->
            val active = current.activeMatch
            if (active?.matchId == matchId && active.revision == revision) {
                current.copy(aiThinking = false, errorMessage = message)
            } else {
                current
            }
        }
    }

    private fun cancelAiJob() {
        aiJob?.cancel()
        aiJob = null
    }

    fun openCampaignOverview() {
        val current = _state.value
        if (current.kingdom == null) return
        if (current.route == AppRoute.CampaignOverview) return
        if (current.route == AppRoute.CampaignBoard) {
            cancelCampaignAiJob()
            cancelCampaignAutoAdvanceJob()
        }
        _state.update {
            it.copy(
                backStack = it.backStack + it.route,
                route = AppRoute.CampaignOverview,
                pendingResume = null,
                campaignAiThinking = false,
                statusMessage = null,
                errorMessage = null
            )
        }
    }

    fun startCampaign() {
        val current = _state.value
        val kingdom = current.kingdom
        if (kingdom == null) {
            _state.update { it.copy(errorMessage = "Funda un reino antes de iniciar la campaña.") }
            return
        }
        val progression = current.progression
        if (progression != null && !progression.companyPrepared) {
            _state.update {
                it.copy(
                    errorMessage = "Prepara la próxima compañía en el Cuartel antes de iniciar otra expedición."
                )
            }
            return
        }
        cancelCampaignAiJob()
        cancelCampaignAutoAdvanceJob()
        val campaign = runCatching {
            CampaignEngine.startCampaign(
                kingdom = kingdom,
                campaignId = "campaign_${clockMs()}_${campaignSequence++}"
            )
        }.getOrElse { error ->
            _state.update {
                it.copy(
                    campaignAiThinking = false,
                    errorMessage = "No se pudo preparar la campaña: ${error.message ?: "error desconocido"}"
                )
            }
            return
        }
        val position = CampaignEngine.position(campaign)
        val outcome = CampaignEngine.outcome(campaign, position)
        scope.launch {
            campaignMutex.withLock {
                try {
                    campaignRepository.saveCampaign(campaign)
                } catch (error: Throwable) {
                    if (error is CancellationException) throw error
                    _state.update {
                        it.copy(
                            campaignAiThinking = false,
                            errorMessage = "No se pudo guardar la nueva expedición: ${error.message ?: "error desconocido"}"
                        )
                    }
                    return@withLock
                }
                _state.update { current ->
                    current.copy(
                        campaign = campaign,
                        campaignPosition = position,
                        campaignOutcome = outcome,
                        campaignAiThinking = false,
                        backStack = if (current.route == AppRoute.CampaignBoard) {
                            current.backStack
                        } else {
                            current.backStack + current.route
                        },
                        route = AppRoute.CampaignBoard,
                        pendingResume = null,
                        statusMessage = "Nueva expedición: capítulo I · ${campaign.chapter.title}.",
                        errorMessage = null
                    )
                }
            }
        }
    }

    fun continueCampaign() {
        val current = _state.value
        val campaign = current.campaign ?: return
        if (current.kingdom == null) return
        if (campaign.activeBattle == null) {
            _state.update { it.copy(errorMessage = "La expedición guardada no tiene batalla activa.") }
            return
        }
        val position = runCatching { CampaignEngine.position(campaign) }.getOrNull() ?: run {
            _state.update { it.copy(errorMessage = "La batalla de campaña guardada no es válida.") }
            return
        }
        val outcome = CampaignEngine.outcome(campaign, position)
        _state.update {
            it.copy(
                backStack = it.backStack + it.route,
                route = AppRoute.CampaignBoard,
                pendingResume = null,
                campaignPosition = position,
                campaignOutcome = outcome,
                campaignAiThinking = false,
                statusMessage = null,
                errorMessage = null
            )
        }
        scheduleCampaignAiIfNeeded(campaign)
        scheduleCampaignAutoAdvanceIfNeeded(campaign)
    }

    fun playCampaignMove(move: Move) {
        val snapshot = _state.value
        val campaign = snapshot.campaign ?: return
        if (snapshot.campaignAiThinking) return
        if (campaign.status != CampaignStatus.ACTIVE || campaign.resolution != null) return
        val battle = campaign.activeBattle ?: return
        val position = snapshot.campaignPosition ?: CampaignEngine.position(campaign)
        if (position.sideToMove != Side.WHITE) return
        val outcome = snapshot.campaignOutcome ?: CampaignEngine.outcome(campaign, position)
        if (outcome !is GameOutcome.Ongoing) return
        val legalMove = ChessRules.legalMovesFrom(position, move.from).firstOrNull {
            it.to == move.to && it.promotion == move.promotion
        }
        if (legalMove == null) {
            _state.update { it.copy(errorMessage = "Movimiento no legal: ${move.uci}.") }
            return
        }
        scope.launch {
            var accepted: CampaignState? = null
            campaignMutex.withLock {
                val currentState = _state.value
                val latest = currentState.campaign ?: return@withLock
                if (currentState.campaignAiThinking) return@withLock
                if (latest.campaignId != campaign.campaignId || latest.revision != campaign.revision) {
                    return@withLock
                }
                if (latest.status != CampaignStatus.ACTIVE || latest.resolution != null) return@withLock
                val latestBattle = latest.activeBattle ?: return@withLock
                if (latestBattle.matchId != battle.matchId) return@withLock
                val latestPosition = CampaignEngine.position(latest)
                if (latestPosition.sideToMove != Side.WHITE) return@withLock
                val latestLegal = ChessRules.legalMovesFrom(latestPosition, legalMove.from).firstOrNull {
                    it.to == legalMove.to && it.promotion == legalMove.promotion
                } ?: return@withLock
                val next = CampaignEngine.applyLegalMove(latest, latestPosition, latestLegal)
                try {
                    campaignRepository.saveCampaign(next)
                } catch (error: Throwable) {
                    if (error is CancellationException) throw error
                    _state.update {
                        it.copy(
                            campaignAiThinking = false,
                            errorMessage = "No se pudo guardar la jugada de campaña. Se conserva el último estado confirmado: ${error.message ?: "error desconocido"}"
                        )
                    }
                    return@withLock
                }
                val nextPosition = CampaignEngine.position(next)
                val nextOutcome = CampaignEngine.outcome(next, nextPosition)
                val updatedProgression = currentState.kingdom?.let { currentKingdom ->
                    reconcileCampaignProgression(next, currentKingdom)
                }
                _state.update {
                    it.copy(
                        campaign = next,
                        campaignPosition = nextPosition,
                        campaignOutcome = nextOutcome,
                        campaignAiThinking = false,
                        progression = updatedProgression ?: it.progression,
                        statusMessage = null,
                        errorMessage = null
                    )
                }
                accepted = next
            }
            accepted?.let {
                scheduleCampaignAutoAdvanceIfNeeded(it)
                scheduleCampaignAiIfNeeded(it)
            }
        }
    }

    fun claimCampaignDraw(claim: DrawClaim) {
        val snapshot = _state.value
        val campaign = snapshot.campaign ?: return
        if (snapshot.campaignAiThinking) return
        if (campaign.status != CampaignStatus.ACTIVE || campaign.resolution != null) return
        val position = snapshot.campaignPosition ?: CampaignEngine.position(campaign)
        if (position.sideToMove != Side.WHITE) return
        val outcome = snapshot.campaignOutcome ?: CampaignEngine.outcome(campaign, position)
        if (outcome !is GameOutcome.Ongoing) return
        scope.launch {
            campaignMutex.withLock {
                val currentState = _state.value
                val latest = currentState.campaign ?: return@withLock
                if (latest.campaignId != campaign.campaignId || latest.revision != campaign.revision) {
                    return@withLock
                }
                val next = CampaignEngine.claimDraw(latest, claim) ?: return@withLock
                try {
                    campaignRepository.saveCampaign(next)
                } catch (error: Throwable) {
                    if (error is CancellationException) throw error
                    _state.update {
                        it.copy(
                            errorMessage = "No se pudo guardar la reclamación de tablas de campaña: ${error.message ?: "error desconocido"}"
                        )
                    }
                    return@withLock
                }
                val nextPosition = CampaignEngine.position(next)
                val nextOutcome = CampaignEngine.outcome(next, nextPosition)
                val updatedProgression = currentState.kingdom?.let { currentKingdom ->
                    reconcileCampaignProgression(next, currentKingdom)
                }
                _state.update {
                    it.copy(
                        campaign = next,
                        campaignPosition = nextPosition,
                        campaignOutcome = nextOutcome,
                        campaignAiThinking = false,
                        progression = updatedProgression ?: it.progression,
                        statusMessage = "Tablas reclamadas: puedes repetir el capítulo.",
                        errorMessage = null
                    )
                }
                scheduleCampaignAutoAdvanceIfNeeded(next)
            }
        }
    }

    fun toggleCampaignFlip() {
        val snapshot = _state.value
        val campaign = snapshot.campaign ?: return
        val battle = campaign.activeBattle ?: return
        scope.launch {
            campaignMutex.withLock {
                val latest = _state.value.campaign ?: return@withLock
                val latestBattle = latest.activeBattle ?: return@withLock
                if (latest.campaignId != campaign.campaignId || latestBattle.matchId != battle.matchId) {
                    return@withLock
                }
                val updated = latest.copy(
                    activeBattle = latestBattle.copy(boardFlipped = !latestBattle.boardFlipped)
                )
                try {
                    campaignRepository.saveCampaign(updated)
                } catch (error: Throwable) {
                    if (error is CancellationException) throw error
                    _state.update {
                        it.copy(
                            errorMessage = "No se pudo guardar la orientación del tablero: ${error.message ?: "error desconocido"}"
                        )
                    }
                    return@withLock
                }
                _state.update { current ->
                    if (current.campaign?.campaignId == updated.campaignId &&
                        current.campaign.revision == updated.revision
                    ) {
                        current.copy(campaign = updated, errorMessage = null)
                    } else {
                        current
                    }
                }
            }
        }
    }

    fun retryCampaignAiResponse() {
        val campaign = _state.value.campaign ?: return
        scheduleCampaignAiIfNeeded(campaign)
    }

    internal suspend fun applyCampaignAiResult(result: CampaignAiResult) {
        campaignMutex.withLock {
            val state = _state.value
            val current = state.campaign ?: return@withLock
            if (current.campaignId != result.matchId || current.revision != result.revision) return@withLock
            if (current.status != CampaignStatus.ACTIVE || current.resolution != null) return@withLock
            val battle = current.activeBattle ?: return@withLock
            val position = CampaignEngine.position(current)
            if (position.sideToMove != Side.BLACK) return@withLock
            val outcome = CampaignEngine.outcome(current, position)
            if (outcome !is GameOutcome.Ongoing) return@withLock
            val legalMove = ChessRules.legalMovesFrom(position, result.move.from).firstOrNull {
                it.to == result.move.to && it.promotion == result.move.promotion
            }
            if (legalMove == null) {
                _state.update { latest ->
                    val active = latest.campaign
                    if (active?.campaignId == current.campaignId && active.revision == current.revision) {
                        latest.copy(
                            campaignAiThinking = false,
                            errorMessage = "El rival propuso un movimiento no legal. Puedes reintentar."
                        )
                    } else {
                        latest
                    }
                }
                return@withLock
            }
            val next = CampaignEngine.applyLegalMove(current, position, legalMove)
            try {
                campaignRepository.saveCampaign(next)
            } catch (error: Throwable) {
                if (error is CancellationException) throw error
                _state.update { latest ->
                    val active = latest.campaign
                    if (active?.campaignId == current.campaignId && active.revision == current.revision) {
                        latest.copy(
                            campaignAiThinking = false,
                            errorMessage = "No se pudo guardar la jugada rival. Se conserva el último estado confirmado: ${error.message ?: "error desconocido"}"
                        )
                    } else {
                        latest
                    }
                }
                return@withLock
            }
            val nextPosition = CampaignEngine.position(next)
            val nextOutcome = CampaignEngine.outcome(next, nextPosition)
            val updatedProgression = state.kingdom?.let { currentKingdom ->
                reconcileCampaignProgression(next, currentKingdom)
            }
            _state.update { latest ->
                val active = latest.campaign
                if (active?.campaignId == current.campaignId && active.revision == current.revision) {
                    latest.copy(
                        campaign = next,
                        campaignPosition = nextPosition,
                        campaignOutcome = nextOutcome,
                        campaignAiThinking = false,
                        progression = updatedProgression ?: latest.progression,
                        errorMessage = null
                    )
                } else {
                    latest
                }
            }
            scheduleCampaignAutoAdvanceIfNeeded(next)
        }
    }

    fun nextCampaignChapter() {
        val snapshot = _state.value
        val campaign = snapshot.campaign ?: return
        if (campaign.resolution != CampaignBattleResolution.CHAPTER_CLEARED) return
        cancelCampaignAiJob()
        cancelCampaignAutoAdvanceJob()
        scope.launch {
            campaignMutex.withLock {
                val latest = _state.value.campaign ?: return@withLock
                if (latest.campaignId != campaign.campaignId || latest.revision != campaign.revision) {
                    return@withLock
                }
                val next = CampaignEngine.nextChapter(
                    latest,
                    matchId = "${latest.campaignId}_${latest.chapter.next?.id ?: "end"}_${clockMs()}_${campaignSequence++}"
                ) ?: return@withLock
                try {
                    campaignRepository.saveCampaign(next)
                } catch (error: Throwable) {
                    if (error is CancellationException) throw error
                    _state.update {
                        it.copy(
                            errorMessage = "No se pudo guardar el siguiente capítulo: ${error.message ?: "error desconocido"}"
                        )
                    }
                    return@withLock
                }
                val nextPosition = CampaignEngine.position(next)
                val nextOutcome = CampaignEngine.outcome(next, nextPosition)
                val updatedProgression = _state.value.kingdom?.let { currentKingdom ->
                    reconcileCampaignProgression(next, currentKingdom)
                }
                _state.update {
                    it.copy(
                        campaign = next,
                        campaignPosition = nextPosition,
                        campaignOutcome = nextOutcome,
                        campaignAiThinking = false,
                        progression = updatedProgression ?: it.progression,
                        statusMessage = "Capítulo ${next.chapter.roman} iniciado con ${next.roster.aliveCount} supervivientes.",
                        errorMessage = null
                    )
                }
            }
        }
    }

    fun retryCampaignChapter() {
        val snapshot = _state.value
        val campaign = snapshot.campaign ?: return
        if (campaign.resolution != CampaignBattleResolution.REPEAT_CHAPTER) return
        cancelCampaignAiJob()
        cancelCampaignAutoAdvanceJob()
        scope.launch {
            campaignMutex.withLock {
                val latest = _state.value.campaign ?: return@withLock
                if (latest.campaignId != campaign.campaignId || latest.revision != campaign.revision) {
                    return@withLock
                }
                val retried = CampaignEngine.retryChapter(
                    latest,
                    matchId = "${latest.campaignId}_${latest.chapter.id}_retry_${clockMs()}_${campaignSequence++}"
                ) ?: return@withLock
                try {
                    campaignRepository.saveCampaign(retried)
                } catch (error: Throwable) {
                    if (error is CancellationException) throw error
                    _state.update {
                        it.copy(
                            errorMessage = "No se pudo guardar la repetición del capítulo: ${error.message ?: "error desconocido"}"
                        )
                    }
                    return@withLock
                }
                val nextPosition = CampaignEngine.position(retried)
                val nextOutcome = CampaignEngine.outcome(retried, nextPosition)
                val updatedProgression = _state.value.kingdom?.let { currentKingdom ->
                    reconcileCampaignProgression(retried, currentKingdom)
                }
                _state.update {
                    it.copy(
                        campaign = retried,
                        campaignPosition = nextPosition,
                        campaignOutcome = nextOutcome,
                        campaignAiThinking = false,
                        progression = updatedProgression ?: it.progression,
                        statusMessage = "Capítulo ${retried.chapter.roman} repetido desde su entrada sin acumular recursos.",
                        errorMessage = null
                    )
                }
            }
        }
    }

    private fun scheduleCampaignAiIfNeeded(campaign: CampaignState) {
        val current = _state.value
        if (current.campaignAiThinking) return
        val active = current.campaign ?: return
        if (active.campaignId != campaign.campaignId || active.revision != campaign.revision) return
        if (active.status != CampaignStatus.ACTIVE || active.resolution != null) return
        val battle = active.activeBattle ?: return
        val position = current.campaignPosition ?: return
        val outcome = current.campaignOutcome
        if (outcome !is GameOutcome.Ongoing) return
        if (position.sideToMove != Side.BLACK) return

        val request = CampaignAiRequest(
            matchId = active.campaignId,
            revision = active.revision,
            chapter = active.chapter,
            position = position,
            seed = 20260404L + active.revision + active.chapter.order * 101L,
            timeLimitMs = 350L,
            maxDepth = 3
        )
        cancelCampaignAiJob()
        _state.update { latest ->
            if (latest.campaign?.campaignId == active.campaignId && latest.campaign.revision == active.revision) {
                latest.copy(campaignAiThinking = true, errorMessage = null)
            } else {
                latest
            }
        }
        campaignAiJob = scope.launch {
            val result = try {
                evaluateCampaignAi(request)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                markCampaignAiFailure(
                    campaignId = request.matchId,
                    revision = request.revision,
                    message = "No se pudo calcular la jugada rival: ${error.message ?: "error desconocido"}"
                )
                return@launch
            }
            if (result == null) {
                markCampaignAiFailure(
                    campaignId = request.matchId,
                    revision = request.revision,
                    message = "El rival no devolvió una jugada legal. Puedes reintentar."
                )
                return@launch
            }
            applyCampaignAiResult(result)
        }
    }

    private fun markCampaignAiFailure(campaignId: String, revision: Long, message: String) {
        _state.update { current ->
            val active = current.campaign
            if (active?.campaignId == campaignId && active.revision == revision) {
                current.copy(campaignAiThinking = false, errorMessage = message)
            } else {
                current
            }
        }
    }

    private fun cancelCampaignAiJob() {
        campaignAiJob?.cancel()
        campaignAiJob = null
    }

    /**
     * Programa el salto automático al siguiente capítulo cuando la victoria deja
     * la campaña en `CHAPTER_CLEARED`. Vive en el contenedor de estado para no
     * depender de la composición y sobrevivir a recomposiciones o cambios de pantalla.
     */
    private fun scheduleCampaignAutoAdvanceIfNeeded(campaign: CampaignState) {
        cancelCampaignAutoAdvanceJob()
        if (!shouldAutoAdvanceCampaign(campaign.resolution, campaign.chapter)) return
        val campaignId = campaign.campaignId
        val revision = campaign.revision
        campaignAutoAdvanceJob = scope.launch {
            delay(campaignAutoAdvanceDelayMs)
            campaignAutoAdvanceJob = null
            val latest = _state.value.campaign ?: return@launch
            if (latest.campaignId != campaignId || latest.revision != revision) return@launch
            if (!shouldAutoAdvanceCampaign(latest.resolution, latest.chapter)) return@launch
            nextCampaignChapter()
        }
    }

    private fun cancelCampaignAutoAdvanceJob() {
        campaignAutoAdvanceJob?.cancel()
        campaignAutoAdvanceJob = null
    }

    fun openBarracks() {
        val current = _state.value
        if (current.kingdom == null) return
        if (current.route == AppRoute.Barracks) return
        _state.update {
            it.copy(
                backStack = it.backStack + it.route,
                route = AppRoute.Barracks,
                reproduction = null,
                statusMessage = null,
                errorMessage = null
            )
        }
    }

    fun openTraining(problemId: String) {
        if (_state.value.kingdom == null) return
        _state.update {
            it.copy(
                backStack = it.backStack + it.route,
                route = AppRoute.Training(problemId),
                statusMessage = null,
                errorMessage = null
            )
        }
    }

    fun solveTrainingProblem(problemId: String, move: Move) {
        val current = _state.value
        val kingdom = current.kingdom ?: return
        val baseProgression = current.progression
            ?: ProgressionEngine.initialProgression(kingdom, progressionCatalog)
        scope.launch {
            progressionMutex.withLock {
                val latestState = _state.value
                val latestKingdom = latestState.kingdom ?: return@withLock
                val latestProgression = latestState.progression
                    ?: ProgressionEngine.initialProgression(latestKingdom, progressionCatalog)
                val result = ProgressionEngine.solveTraining(
                    progression = latestProgression,
                    problemId = problemId,
                    move = move,
                    catalog = progressionCatalog
                )
                val outcome = result.value
                if (outcome == null) {
                    _state.update { it.copy(errorMessage = result.error ?: "No se pudo resolver el problema.") }
                    return@withLock
                }
                try {
                    progressionRepository.saveProgression(outcome.progression)
                } catch (error: Throwable) {
                    if (error is CancellationException) throw error
                    _state.update {
                        it.copy(errorMessage = "No se pudo guardar el entrenamiento: ${error.message ?: "error desconocido"}")
                    }
                    return@withLock
                }
                _state.update {
                    it.copy(
                        progression = outcome.progression,
                        statusMessage = result.message,
                        errorMessage = null
                    )
                }
            }
        }
    }

    fun prepareCampaignCompany() {
        val current = _state.value
        val kingdom = current.kingdom ?: return
        val baseProgression = current.progression
            ?: ProgressionEngine.initialProgression(kingdom, progressionCatalog)
        scope.launch {
            progressionMutex.withLock {
                val latestState = _state.value
                val latestProgression = latestState.progression ?: baseProgression
                val result = ProgressionEngine.prepareCompany(
                    progression = latestProgression,
                    campaign = latestState.campaign,
                    catalog = progressionCatalog
                )
                val updated = result.value
                if (updated == null) {
                    _state.update { it.copy(errorMessage = result.error ?: "No se pudo preparar la compañía.") }
                    return@withLock
                }
                if (updated != latestProgression) {
                    try {
                        progressionRepository.saveProgression(updated)
                    } catch (error: Throwable) {
                        if (error is CancellationException) throw error
                        _state.update {
                            it.copy(errorMessage = "No se pudo guardar la preparación: ${error.message ?: "error desconocido"}")
                        }
                        return@withLock
                    }
                }
                _state.update {
                    it.copy(
                        progression = updated,
                        statusMessage = result.message,
                        errorMessage = null
                    )
                }
            }
        }
    }

    fun recruitSuccessor(slotSoldierId: String) {
        changeFormation { kingdom, progression, campaign ->
            ProgressionEngine.recruitSuccessor(
                kingdom = kingdom,
                progression = progression,
                slotSoldierId = slotSoldierId,
                campaign = campaign,
                catalog = progressionCatalog
            )
        }
    }

    fun reinstateVeteran(historicalSoldierId: String, slotSoldierId: String) {
        changeFormation { kingdom, progression, campaign ->
            ProgressionEngine.reinstateVeteran(
                kingdom = kingdom,
                progression = progression,
                historicalSoldierId = historicalSoldierId,
                slotSoldierId = slotSoldierId,
                campaign = campaign
            )
        }
    }

    private fun changeFormation(
        action: (KingdomProfile, ArmyProgression, CampaignState?) -> ProgressionAction<ArmyChangeOutcome>
    ) {
        val current = _state.value
        val kingdom = current.kingdom ?: return
        val baseProgression = current.progression
            ?: ProgressionEngine.initialProgression(kingdom, progressionCatalog)
        scope.launch {
            progressionMutex.withLock {
                val latestState = _state.value
                val latestKingdom = latestState.kingdom ?: return@withLock
                val latestProgression = latestState.progression ?: baseProgression
                val result = action(latestKingdom, latestProgression, latestState.campaign)
                val outcome = result.value
                if (outcome == null) {
                    _state.update { it.copy(errorMessage = result.error ?: "No se pudo cambiar la formación.") }
                    return@withLock
                }
                try {
                    kingdomRepository.saveKingdom(outcome.kingdom)
                    progressionRepository.saveProgression(outcome.progression)
                } catch (error: Throwable) {
                    if (error is CancellationException) throw error
                    _state.update {
                        it.copy(errorMessage = "No se pudo guardar el cambio de formación: ${error.message ?: "error desconocido"}")
                    }
                    return@withLock
                }
                _state.update {
                    it.copy(
                        kingdom = outcome.kingdom,
                        progression = outcome.progression,
                        selectedArmySoldierId = outcome.addedSoldier.id,
                        statusMessage = result.message,
                        errorMessage = null
                    )
                }
            }
        }
    }

    fun purchaseSpecialization(soldierId: String, specialization: SoldierSpecialization) {
        val current = _state.value
        val kingdom = current.kingdom ?: return
        if (kingdom.soldierById(soldierId) == null) {
            _state.update { it.copy(errorMessage = "Soldado no encontrado: $soldierId.") }
            return
        }
        val baseProgression = current.progression
            ?: ProgressionEngine.initialProgression(kingdom, progressionCatalog)
        scope.launch {
            progressionMutex.withLock {
                val latestState = _state.value
                val latestProgression = latestState.progression ?: baseProgression
                val result = ProgressionEngine.purchaseSpecialization(
                    progression = latestProgression,
                    soldierId = soldierId,
                    specialization = specialization,
                    campaign = latestState.campaign,
                    catalog = progressionCatalog
                )
                val updated = result.value
                if (updated == null) {
                    _state.update { it.copy(errorMessage = result.error ?: "No se pudo comprar la especialización.") }
                    return@withLock
                }
                if (updated != latestProgression) {
                    try {
                        progressionRepository.saveProgression(updated)
                    } catch (error: Throwable) {
                        if (error is CancellationException) throw error
                        _state.update {
                            it.copy(errorMessage = "No se pudo guardar la especialización: ${error.message ?: "error desconocido"}")
                        }
                        return@withLock
                    }
                }
                _state.update {
                    it.copy(
                        progression = updated,
                        statusMessage = result.message,
                        errorMessage = null
                    )
                }
            }
        }
    }

    fun reproduceTitle(title: TitleId) {
        val current = _state.value
        val progression = current.progression ?: return
        val reproduction = ProgressionEngine.reproduceCapture(progression, title)
        _state.update {
            it.copy(
                reproduction = reproduction,
                statusMessage = reproduction.description,
                errorMessage = null
            )
        }
    }

    private suspend fun reconcileCampaignProgression(
        campaign: CampaignState,
        kingdom: KingdomProfile
    ): ArmyProgression? {
        val progression = _state.value.progression ?: return null
        val update = ProgressionEngine.reconcileCampaign(
            progression = progression,
            campaign = campaign,
            kingdom = kingdom,
            catalog = progressionCatalog
        ).value ?: return null
        if (update.progression == progression) return progression
        return runCatching {
            progressionRepository.saveProgression(update.progression)
            update.progression
        }.getOrElse { error ->
            if (error is CancellationException) throw error
            _state.update {
                it.copy(errorMessage = "No se pudo guardar la memoria del cuartel: ${error.message ?: "error desconocido"}")
            }
            progression
        }
    }

    private suspend fun reconcileMatchProgression(
        match: MatchState,
        outcome: GameOutcome,
        kingdom: KingdomProfile
    ): ArmyProgression? {
        val progression = _state.value.progression ?: return null
        val update = ProgressionEngine.reconcileMatch(
            progression = progression,
            match = match,
            rival = match.scenario.enemyLeaderName,
            kingdom = kingdom
        ).value ?: return null
        if (update.progression == progression) return progression
        return runCatching {
            progressionRepository.saveProgression(update.progression)
            update.progression
        }.getOrElse { error ->
            if (error is CancellationException) throw error
            progression
        }
    }

    fun openSettings() {
        _state.update {
            it.copy(
                backStack = it.backStack + it.route,
                route = AppRoute.Settings,
                statusMessage = null,
                errorMessage = null
            )
        }
    }

    fun openFase0Sampler() {
        _state.update {
            it.copy(
                backStack = it.backStack + it.route,
                route = AppRoute.Fase0Sampler,
                statusMessage = null,
                errorMessage = null
            )
        }
    }

    fun navigateBack(): Boolean {
        val current = _state.value
        val previous = current.backStack.lastOrNull() ?: return false
        if (current.route == AppRoute.MatchBoard) {
            cancelAiJob()
        }
        if (current.route == AppRoute.CampaignBoard) {
            cancelCampaignAiJob()
            cancelCampaignAutoAdvanceJob()
        }
        _state.update {
            it.copy(
                route = previous,
                backStack = it.backStack.dropLast(1),
                aiThinking = if (current.route == AppRoute.MatchBoard) false else it.aiThinking,
                campaignAiThinking = if (current.route == AppRoute.CampaignBoard) false else it.campaignAiThinking,
                statusMessage = null,
                errorMessage = null
            )
        }
        if (previous == AppRoute.MatchBoard) {
            _state.value.activeMatch?.let { scheduleAiIfNeeded(it) }
        }
        if (previous == AppRoute.CampaignBoard) {
            _state.value.campaign?.let {
                scheduleCampaignAiIfNeeded(it)
                scheduleCampaignAutoAdvanceIfNeeded(it)
            }
        }
        return true
    }

    fun setDarkTheme(enabled: Boolean) {
        updatePreferences { it.copy(darkTheme = enabled) }
    }

    fun setReducedMotion(enabled: Boolean) {
        updatePreferences { it.copy(reducedMotion = enabled) }
    }

    fun setHighContrast(enabled: Boolean) {
        updatePreferences { it.copy(highContrast = enabled) }
    }

    fun setSfxVolume(volume: Int) {
        updatePreferences { it.copy(sfxVolume = volume.coerceIn(0, 100)) }
    }

    fun setMusicVolume(volume: Int) {
        updatePreferences { it.copy(musicVolume = volume.coerceIn(0, 100)) }
    }

    fun resetKingdom() {
        cancelAiJob()
        cancelCampaignAiJob()
        cancelCampaignAutoAdvanceJob()
        scope.launch {
            runCatching {
                kingdomRepository.clear()
                matchRepository.clearActiveMatch()
                campaignRepository.clearCampaign()
                progressionRepository.clearProgression()
            }.onSuccess {
                _state.update {
                    it.copy(
                        kingdom = null,
                        draftKingdomName = "",
                        draftOrder = SoldierOrder.ONICE,
                        route = AppRoute.Foundation,
                        backStack = emptyList(),
                        activeMatch = null,
                        matchPosition = null,
                        matchOutcome = null,
                        aiThinking = false,
                        campaign = null,
                        campaignPosition = null,
                        campaignOutcome = null,
                        campaignAiThinking = false,
                        progression = null,
                        reproduction = null,
                        statusMessage = "Reino reiniciado. Puedes fundar uno nuevo.",
                        errorMessage = null
                    )
                }
            }.onFailure { error ->
                _state.update {
                    it.copy(
                        aiThinking = false,
                        campaignAiThinking = false,
                        errorMessage = "No se pudo reiniciar el reino: ${error.message ?: "error desconocido"}"
                    )
                }
            }
        }
    }

    fun exportBackupText(): String? {
        val kingdom = _state.value.kingdom ?: return null
        return runCatching {
            BackupCodec.encode(kingdom, _state.value.preferences)
        }.onFailure { error ->
            _state.update {
                it.copy(errorMessage = "No se pudo preparar la copia: ${error.message ?: "error desconocido"}")
            }
        }.getOrNull()
    }

    /**
     * Valida la copia íntegramente antes de sobrescribir el reino o las preferencias.
     * Si la copia es inválida o falla la escritura, conserva intacto el estado anterior.
     */
    fun importBackupText(raw: String) {
        when (val result = BackupCodec.decodeAndValidate(raw)) {
            is BackupRestoreResult.Invalid -> {
                _state.update {
                    it.copy(
                        errorMessage = "Copia rechazada (no se modificaron tus datos): ${result.errors.joinToString(" ")}",
                        statusMessage = null
                    )
                }
            }
            is BackupRestoreResult.Valid -> {
                val snapshot = result.snapshot
                val previousKingdom = _state.value.kingdom
                val previousPrefs = _state.value.preferences
                cancelAiJob()
                cancelCampaignAiJob()
                cancelCampaignAutoAdvanceJob()
                scope.launch {
                    runCatching {
                        kingdomRepository.saveKingdom(snapshot.kingdom)
                        preferencesRepository.savePreferences(snapshot.preferences)
                    }.onSuccess {
                        _state.update {
                            it.copy(
                                kingdom = snapshot.kingdom,
                                draftKingdomName = snapshot.kingdom.name,
                                draftOrder = snapshot.kingdom.order,
                                preferences = snapshot.preferences,
                                route = AppRoute.Army,
                                backStack = emptyList(),
                                selectedArmySoldierId = snapshot.kingdom
                                    .soldierById(ArmyFactory.MARA_ID)?.id
                                    ?: snapshot.kingdom.soldiers.first().id,
                                statusMessage = "Copia restaurada: ${snapshot.kingdom.name} (${snapshot.kingdom.soldiers.size} soldados).",
                                errorMessage = null
                            )
                        }
                    }.onFailure { error ->
                        runCatching {
                            if (previousKingdom != null) kingdomRepository.saveKingdom(previousKingdom)
                            preferencesRepository.savePreferences(previousPrefs)
                        }
                        _state.update {
                            it.copy(
                                errorMessage = "Error al restaurar (datos anteriores conservados): ${error.message ?: "error desconocido"}",
                                statusMessage = null
                            )
                        }
                    }
                }
            }
        }
    }

    fun reportBackupError(message: String) {
        _state.update { it.copy(errorMessage = message, statusMessage = null) }
    }

    fun reportBackupStatus(message: String) {
        _state.update { it.copy(statusMessage = message, errorMessage = null) }
    }

    fun dismissMessages() {
        _state.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    private fun updatePreferences(transform: (PreferencesState) -> PreferencesState) {
        val updated = transform(_state.value.preferences)
        _state.update { it.copy(preferences = updated) }
        scope.launch {
            runCatching {
                preferencesRepository.savePreferences(updated)
            }.onFailure { error ->
                _state.update {
                    it.copy(errorMessage = "No se pudieron guardar los ajustes: ${error.message ?: "error desconocido"}")
                }
            }
        }
    }
}
