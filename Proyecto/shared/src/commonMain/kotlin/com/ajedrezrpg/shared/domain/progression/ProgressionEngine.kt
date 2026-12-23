package com.ajedrezrpg.shared.domain.progression

import com.ajedrezrpg.shared.domain.army.ArmorStyle
import com.ajedrezrpg.shared.domain.army.ArmyFactory
import com.ajedrezrpg.shared.domain.army.KingdomProfile
import com.ajedrezrpg.shared.domain.army.SoldierAppearance
import com.ajedrezrpg.shared.domain.army.SoldierProfile
import com.ajedrezrpg.shared.domain.campaign.CampaignState
import com.ajedrezrpg.shared.domain.campaign.CampaignStatus
import com.ajedrezrpg.shared.domain.chess.ChessRules
import com.ajedrezrpg.shared.domain.chess.GameVariant
import com.ajedrezrpg.shared.domain.chess.MatchEngine
import com.ajedrezrpg.shared.domain.chess.MatchState
import com.ajedrezrpg.shared.domain.chess.Move
import com.ajedrezrpg.shared.domain.chess.PieceKind
import com.ajedrezrpg.shared.domain.chess.RecordedMove
import com.ajedrezrpg.shared.domain.chess.Side
import com.ajedrezrpg.shared.domain.chess.Square

/**
 * Reglas puras de la Fase 5: cuartel, recursos, reclutamiento, entrenamiento,
 * títulos verificables, crónicas y reproducción sin recompensas.
 */
object ProgressionEngine {

    fun initialProgression(
        kingdom: KingdomProfile,
        catalog: ProgressionCatalog = ProgressionCatalog()
    ): ArmyProgression {
        val founder = TitleAward(
            title = TitleId.FOUNDER,
            eventId = "founder:${kingdom.id}",
            campaignId = null,
            rival = "—",
            turn = 0,
            replayInitialFen = ChessRules.STANDARD_START_FEN,
            replayVariant = GameVariant.CLASSIC,
            replayMoves = emptyList(),
            chronicleText = ChronicleGenerator.founderChronicle(kingdom)
        )
        return ArmyProgression(
            resources = ResourceAmount(),
            titles = listOf(founder),
            nextRecruitNumber = 1,
            companyPrepared = true
        )
    }

    fun hasActiveCampaign(campaign: CampaignState?): Boolean =
        campaign?.status == CampaignStatus.ACTIVE

    private fun activeCampaignError(): String =
        "No se pueden gastar recursos durante una expedición activa. Termina o retira la campaña primero."

    fun validateProgression(progression: ArmyProgression): List<String> {
        val errors = mutableListOf<String>()
        if (progression.nextRecruitNumber < 1) {
            errors += "El contador de reclutas debe ser al menos 1."
        }
        val duplicateHistory = progression.historicalProfiles
            .groupingBy { it.id }
            .eachCount()
            .filterValues { it > 1 }
            .keys
        if (duplicateHistory.isNotEmpty()) {
            errors += "Perfiles históricos duplicados: ${duplicateHistory.joinToString()}."
        }
        val duplicateTitles = progression.titles
            .groupingBy { it.title }
            .eachCount()
            .filterValues { it > 1 }
            .keys
        if (duplicateTitles.isNotEmpty()) {
            errors += "Títulos duplicados: ${duplicateTitles.joinToString { it.id }}."
        }
        val duplicateEvents = progression.titles
            .groupingBy { it.eventId }
            .eachCount()
            .filterValues { it > 1 }
            .keys
        if (duplicateEvents.isNotEmpty()) {
            errors += "Eventos de título duplicados: ${duplicateEvents.joinToString()}."
        }
        val unknownTraining = progression.completedTrainingProblemIds
            .filter { TrainingCatalog.byId(it) == null }
        if (unknownTraining.isNotEmpty()) {
            errors += "Problemas de entrenamiento desconocidos: ${unknownTraining.joinToString()}."
        }
        return errors
    }

    fun prepareCompany(
        progression: ArmyProgression,
        campaign: CampaignState?,
        catalog: ProgressionCatalog = ProgressionCatalog()
    ): ProgressionAction<ArmyProgression> {
        if (hasActiveCampaign(campaign)) return ProgressionAction.failure(activeCampaignError())
        if (progression.companyPrepared) {
            return ProgressionAction.success(
                progression,
                "La compañía ya está preparada para la próxima expedición."
            )
        }
        val remaining = progression.resources.minusOrNull(catalog.companyPreparationCost)
            ?: return ProgressionAction.failure(
                "Provisiones insuficientes para preparar la compañía: " +
                    "se necesitan ${catalog.companyPreparationCost.describe()} y hay " +
                    "${progression.resources.describe()}. Entrena para obtener provisiones sin esperas."
            )
        val updated = progression.copy(
            resources = remaining,
            companyPrepared = true
        )
        return ProgressionAction.success(
            updated,
            "Compañía preparada. Provisiones restantes: ${remaining.describe()}."
        )
    }

    fun recruitSuccessor(
        kingdom: KingdomProfile,
        progression: ArmyProgression,
        slotSoldierId: String,
        campaign: CampaignState?,
        catalog: ProgressionCatalog = ProgressionCatalog()
    ): ProgressionAction<ArmyChangeOutcome> {
        if (hasActiveCampaign(campaign)) return ProgressionAction.failure(activeCampaignError())
        val slot = kingdom.soldierById(slotSoldierId)
            ?: return ProgressionAction.failure("Titular no encontrado: $slotSoldierId.")
        val remaining = progression.resources.minusOrNull(catalog.recruitCost)
            ?: return ProgressionAction.failure(
                "Saldo insuficiente para reclutar: cuesta ${catalog.recruitCost.describe()} y hay " +
                    "${progression.resources.describe()}. Entrena para conseguir recursos sin esperas."
            )
        val number = progression.nextRecruitNumber
        val existingNames = (kingdom.soldiers + progression.historicalProfiles).map { it.name }.toSet()
        val recruitName = uniqueRecruitName(number, existingNames)
        val traitPair = RECRUIT_TRAITS[(number - 1) % RECRUIT_TRAITS.size]
        val recruit = SoldierProfile(
            id = uniqueRecruitId(number, slot.startingSquare, kingdom, progression),
            name = recruitName,
            baseClass = slot.baseClass,
            startingSquare = slot.startingSquare,
            traits = traitPair,
            origin = "Cuartel de ${kingdom.name}",
            emblem = slot.emblem,
            bioNote = "Sucesor con ID nuevo incorporado al Cuartel de ${kingdom.name} para " +
                "cubrir la casilla ${slot.startingSquare}. Su biografía empieza en esta leva; " +
                "la del titular anterior se conserva en la memoria del ejército.",
            isReferenceCharacter = false,
            appearancesByClass = mapOf(slot.baseClass to SoldierAppearance(ArmorStyle.CAMPANA))
        )
        val updatedKingdom = kingdom.copy(
            soldiers = kingdom.soldiers.map { if (it.id == slotSoldierId) recruit else it }
        )
        val rosterErrors = ArmyFactory.validateRoster(updatedKingdom.soldiers)
        if (rosterErrors.isNotEmpty()) {
            return ProgressionAction.failure("La formación resultante no es reglamentaria: ${rosterErrors.joinToString(" ")}")
        }
        val updatedProgression = progression.copy(
            resources = remaining,
            historicalProfiles = (progression.historicalProfiles.filterNot { it.id == slot.id } + slot),
            nextRecruitNumber = number + 1
        )
        return ProgressionAction.success(
            ArmyChangeOutcome(
                kingdom = updatedKingdom,
                progression = updatedProgression,
                addedSoldier = recruit,
                archivedSoldier = slot,
                isVeteranReturn = false
            ),
            "Recluta sucesor ${recruit.name} (${recruit.id}) incorporado en ${slot.startingSquare}. " +
                "La biografía de ${slot.name} queda en la memoria del ejército."
        )
    }

    fun reinstateVeteran(
        kingdom: KingdomProfile,
        progression: ArmyProgression,
        historicalSoldierId: String,
        slotSoldierId: String,
        campaign: CampaignState?
    ): ProgressionAction<ArmyChangeOutcome> {
        if (hasActiveCampaign(campaign)) return ProgressionAction.failure(activeCampaignError())
        val slot = kingdom.soldierById(slotSoldierId)
            ?: return ProgressionAction.failure("Titular no encontrado: $slotSoldierId.")
        val veteran = progression.historicalProfiles.firstOrNull { it.id == historicalSoldierId }
            ?: return ProgressionAction.failure("Veterano no disponible: $historicalSoldierId.")
        if (veteran.baseClass != slot.baseClass || veteran.startingSquare != slot.startingSquare) {
            return ProgressionAction.failure(
                "El veterano ${veteran.name} no es compatible con la casilla ${slot.startingSquare} " +
                    "y la clase ${slot.baseClass.soldierTitle}."
            )
        }
        val updatedKingdom = kingdom.copy(
            soldiers = kingdom.soldiers.map { if (it.id == slotSoldierId) veteran else it }
        )
        val rosterErrors = ArmyFactory.validateRoster(updatedKingdom.soldiers)
        if (rosterErrors.isNotEmpty()) {
            return ProgressionAction.failure("La formación resultante no es reglamentaria: ${rosterErrors.joinToString(" ")}")
        }
        val updatedProgression = progression.copy(
            historicalProfiles = progression.historicalProfiles.filterNot { it.id == veteran.id } + slot
        )
        return ProgressionAction.success(
            ArmyChangeOutcome(
                kingdom = updatedKingdom,
                progression = updatedProgression,
                addedSoldier = veteran,
                archivedSoldier = slot,
                isVeteranReturn = true
            ),
            "Veterano ${veteran.name} (${veteran.id}) recuperado en ${slot.startingSquare} con su " +
                "biografía original. ${slot.name} pasa a la memoria del ejército."
        )
    }

    fun solveTraining(
        progression: ArmyProgression,
        problemId: String,
        move: Move,
        catalog: ProgressionCatalog = ProgressionCatalog()
    ): ProgressionAction<TrainingSolveOutcome> {
        val problem = TrainingCatalog.byId(problemId)
            ?: return ProgressionAction.failure("Problema de entrenamiento desconocido: $problemId.")
        val position = runCatching { ChessRules.fromFen(problem.fen) }.getOrElse { error ->
            return ProgressionAction.failure("Problema inválido: ${error.message ?: "posición corrupta"}")
        }
        val legalMove = ChessRules.legalMovesFrom(position, move.from).firstOrNull {
            it.to == move.to && it.promotion == move.promotion
        } ?: return ProgressionAction.failure(
            "Movimiento no legal: ${move.uci}."
        )
        val solution = problem.solutionMove()
        if (legalMove.to != solution.to || legalMove.from != solution.from || legalMove.promotion != solution.promotion) {
            return ProgressionAction.failure(
                "La jugada ${move.uci} es legal, pero no resuelve el problema de ${problem.kind.title.lowercase()}."
            )
        }
        val updated = progression.copy(
            resources = progression.resources + catalog.trainingReward,
            completedTrainingProblemIds = progression.completedTrainingProblemIds + problem.id
        )
        return ProgressionAction.success(
            TrainingSolveOutcome(progression = updated, problem = problem, reward = catalog.trainingReward),
            "Problema resuelto: ${problem.title}. Recompensa: ${catalog.trainingReward.describe()}."
        )
    }

    fun purchaseSpecialization(
        progression: ArmyProgression,
        soldierId: String,
        specialization: SoldierSpecialization,
        campaign: CampaignState?,
        catalog: ProgressionCatalog = ProgressionCatalog()
    ): ProgressionAction<ArmyProgression> {
        if (hasActiveCampaign(campaign)) return ProgressionAction.failure(activeCampaignError())
        if (progression.specializations[soldierId] == specialization) {
            return ProgressionAction.success(
                progression,
                "El soldado ya tiene la especialización ${specialization.displayName}."
            )
        }
        val remaining = progression.resources.minusOrNull(catalog.specializationCost)
            ?: return ProgressionAction.failure(
                "Conocimiento insuficiente: cuesta ${catalog.specializationCost.describe()} y hay " +
                    "${progression.resources.describe()}. Entrena para obtener conocimiento sin esperas."
            )
        val updated = progression.copy(
            resources = remaining,
            specializations = progression.specializations + (soldierId to specialization)
        )
        return ProgressionAction.success(
            updated,
            "Especialización ${specialization.displayName} registrada. Es memoria del ejército: " +
                "no cambia reglas ni ventajas en duelos."
        )
    }

    /**
     * Reconcilia una campaña con el cuartel: premios idempotentes, títulos
     * verificables y preparación de la siguiente compañía al cerrar la expedición.
     */
    fun reconcileCampaign(
        progression: ArmyProgression,
        campaign: CampaignState,
        kingdom: KingdomProfile?,
        catalog: ProgressionCatalog = ProgressionCatalog()
    ): ProgressionAction<CampaignProgressionUpdate> {
        val validationErrors = validateProgression(progression)
        if (validationErrors.isNotEmpty()) {
            return ProgressionAction.failure(validationErrors.joinToString(" "))
        }
        var resources = progression.resources
        var totalReward = ResourceAmount()
        val appliedKeys = progression.appliedRewardKeys.toMutableSet()
        val messages = mutableListOf<String>()
        val previouslyClosedCampaign = progression.appliedRewardKeys.any { key ->
            key == "victory:${campaign.campaignId}" ||
                key == "defeat:${campaign.campaignId}" ||
                key == "withdrawal:${campaign.campaignId}"
        }

        fun applyReward(key: String, reward: ResourceAmount, label: String) {
            if (appliedKeys.add(key)) {
                resources += reward
                totalReward += reward
                messages += "$label: +${reward.describe()}."
            }
        }

        campaign.completedChapters.sortedBy { it.order }.forEach { chapter ->
            applyReward(
                key = "chapter:${campaign.campaignId}:${chapter.id}",
                reward = catalog.chapterClearReward,
                label = "Capítulo ${chapter.roman} superado"
            )
        }
        when (campaign.status) {
            CampaignStatus.VICTORY -> applyReward(
                key = "victory:${campaign.campaignId}",
                reward = catalog.victoryReward,
                label = "Campaña completada"
            )
            CampaignStatus.DEFEAT -> applyReward(
                key = "defeat:${campaign.campaignId}",
                reward = catalog.defeatReward,
                label = "Expedición derrotada"
            )
            CampaignStatus.WITHDRAWN -> applyReward(
                key = "withdrawal:${campaign.campaignId}",
                reward = catalog.withdrawalReward,
                label = "Retirada registrada"
            )
            CampaignStatus.ACTIVE -> Unit
        }

        val closureKey = "closure:${campaign.campaignId}"
        val isNewClosure = campaign.status != CampaignStatus.ACTIVE &&
            !previouslyClosedCampaign &&
            appliedKeys.add(closureKey)
        val awardedTitles = mutableListOf<TitleId>()
        var updated = progression.copy(
            resources = resources,
            appliedRewardKeys = appliedKeys,
            companyPrepared = if (isNewClosure) false else progression.companyPrepared
        )
        campaign.activeBattle?.let { battle ->
            val titleResult = collectBattleTitles(
                progression = updated,
                battle = battle,
                campaignId = campaign.campaignId,
                rival = campaign.chapter.enemyLeaderName,
                kingdom = kingdom
            )
            updated = titleResult.progression
            awardedTitles += titleResult.unlocked
        }
        val finalProgression = updated.copy(resources = resources)
        val update = CampaignProgressionUpdate(
            progression = finalProgression,
            rewardApplied = totalReward,
            unlockedTitles = awardedTitles,
            messages = messages
        )
        return ProgressionAction.success(update)
    }

    /**
     * Observa una partida local (duelo) para títulos verificables.
     * Nunca concede recursos ni ventajas de juego.
     */
    fun reconcileMatch(
        progression: ArmyProgression,
        match: MatchState,
        rival: String,
        kingdom: KingdomProfile?
    ): ProgressionAction<CampaignProgressionUpdate> {
        val validationErrors = validateProgression(progression)
        if (validationErrors.isNotEmpty()) {
            return ProgressionAction.failure(validationErrors.joinToString(" "))
        }
        val titleResult = collectBattleTitles(
            progression = progression,
            battle = match,
            campaignId = null,
            rival = rival,
            kingdom = kingdom
        )
        return ProgressionAction.success(
            CampaignProgressionUpdate(
                progression = titleResult.progression,
                rewardApplied = ResourceAmount(),
                unlockedTitles = titleResult.unlocked,
                messages = titleResult.messages
            )
        )
    }

    private data class TitleCollection(
        val progression: ArmyProgression,
        val unlocked: List<TitleId>,
        val messages: List<String> = emptyList()
    )

    private fun collectBattleTitles(
        progression: ArmyProgression,
        battle: MatchState,
        campaignId: String?,
        rival: String,
        kingdom: KingdomProfile?
    ): TitleCollection {
        if (battle.moveHistory.isEmpty()) return TitleCollection(progression, emptyList())
        var position = runCatching {
            ChessRules.fromFen(battle.initialFen, battle.variant)
        }.getOrNull() ?: return TitleCollection(progression, emptyList())
        val titles = progression.titles.toMutableList()
        val unlocked = mutableListOf<TitleId>()
        val messages = mutableListOf<String>()

        fun alreadyAwarded(title: TitleId) = titles.any { it.title == title }

        battle.moveHistory.forEachIndexed { index, recorded ->
            val move = runCatching { recorded.toMove() }.getOrNull()
                ?: return TitleCollection(progression.copy(titles = titles), unlocked, messages)
            val legal = ChessRules.legalMovesFrom(position, move.from).firstOrNull {
                it.to == move.to && it.promotion == move.promotion
            } ?: return TitleCollection(progression.copy(titles = titles), unlocked, messages)
            val movingPiece = position.board[legal.from]
            val capturedPiece = MatchEngine.capturedPieceAt(position, legal)
            val turn = index / 2 + 1
            val replayMoves = battle.moveHistory.take(index + 1).map { it.uci }
            val soldierProfile = recorded.movedPieceId.let { id ->
                kingdom?.soldierById(id)
                    ?: progression.historicalProfiles.firstOrNull { it.id == id }
            }
            val soldierName = soldierProfile?.name ?: recorded.movedPieceId
            val traits = soldierProfile?.traits.orEmpty()

            if (movingPiece?.side == Side.WHITE && capturedPiece?.kind == PieceKind.QUEEN &&
                !alreadyAwarded(TitleId.GIANT_SLAYER)
            ) {
                val eventId = "${campaignId ?: battle.matchId}:${battle.matchId}:$index:${recorded.uci}:giant"
                titles += TitleAward(
                    title = TitleId.GIANT_SLAYER,
                    eventId = eventId,
                    campaignId = campaignId,
                    rival = rival,
                    turn = turn,
                    replayInitialFen = battle.initialFen,
                    replayVariant = battle.variant,
                    replayMoves = replayMoves,
                    capturedPieceId = recorded.capturedPieceId ?: capturedPiece.id.value,
                    capturedKind = capturedPiece.kind,
                    moverId = recorded.movedPieceId,
                    chronicleText = ChronicleGenerator.titleChronicle(
                        title = TitleId.GIANT_SLAYER,
                        soldierName = soldierName,
                        traits = traits,
                        rival = rival,
                        turn = turn,
                        capturedKind = capturedPiece.kind
                    )
                )
                unlocked += TitleId.GIANT_SLAYER
                messages += "Título desbloqueado: Matagigantes."
            }
            if (movingPiece?.side == Side.WHITE && movingPiece.kind == PieceKind.PAWN &&
                legal.promotion != null && !alreadyAwarded(TitleId.ASCENDED)
            ) {
                val eventId = "${campaignId ?: battle.matchId}:${battle.matchId}:$index:${recorded.uci}:ascend"
                titles += TitleAward(
                    title = TitleId.ASCENDED,
                    eventId = eventId,
                    campaignId = campaignId,
                    rival = rival,
                    turn = turn,
                    replayInitialFen = battle.initialFen,
                    replayVariant = battle.variant,
                    replayMoves = replayMoves,
                    capturedPieceId = recorded.capturedPieceId,
                    capturedKind = capturedPiece?.kind,
                    moverId = recorded.movedPieceId,
                    chronicleText = ChronicleGenerator.titleChronicle(
                        title = TitleId.ASCENDED,
                        soldierName = soldierName,
                        traits = traits,
                        rival = rival,
                        turn = turn,
                        capturedKind = capturedPiece?.kind
                    )
                )
                unlocked += TitleId.ASCENDED
                messages += "Título desbloqueado: Ascendido."
            }
            position = ChessRules.applyMoveUnchecked(position, legal)
        }
        return TitleCollection(
            progression = progression.copy(titles = titles),
            unlocked = unlocked,
            messages = messages
        )
    }

    /**
     * Reproduce una captura o promoción que originó un título comprobando
     * la repetición guardada. No modifica recursos, títulos ni eventos.
     */
    fun reproduceCapture(
        progression: ArmyProgression,
        title: TitleId
    ): CaptureReproduction {
        val award = progression.titleAward(title)
            ?: return CaptureReproduction(
                award = TitleAward(
                    title = title,
                    eventId = "",
                    rival = "—",
                    turn = 0,
                    replayInitialFen = ChessRules.STANDARD_START_FEN,
                    replayVariant = GameVariant.CLASSIC,
                    chronicleText = ""
                ),
                verified = false,
                description = "Todavía no has desbloqueado el título ${title.displayName}."
            )
        if (title == TitleId.FOUNDER) {
            return CaptureReproduction(
                award = award,
                verified = true,
                description = "Crónica de fundación verificada. No concede recursos ni ventajas."
            )
        }
        if (award.replayMoves.isEmpty()) {
            return CaptureReproduction(
                award = award,
                verified = false,
                description = "El título no tiene una repetición guardada."
            )
        }
        var position = runCatching {
            ChessRules.fromFen(award.replayInitialFen, award.replayVariant)
        }.getOrNull() ?: return CaptureReproduction(
            award = award,
            verified = false,
            description = "La posición inicial guardada no es válida."
        )
        var lastLegal: Move? = null
        var lastMoverKind: PieceKind? = null
        var lastCapturedKind: PieceKind? = null
        for ((index, uci) in award.replayMoves.withIndex()) {
            val move = runCatching { RecordedMove(uci, "").toMove() }.getOrNull()
                ?: return CaptureReproduction(award, false, "La repetición contiene una jugada corrupta.")
            val legal = ChessRules.legalMovesFrom(position, move.from).firstOrNull {
                it.to == move.to && it.promotion == move.promotion
            } ?: return CaptureReproduction(award, false, "La jugada ${move.uci} no es legal en la repetición.")
            if (index == award.replayMoves.lastIndex) {
                lastLegal = legal
                lastMoverKind = position.board[legal.from]?.kind
                lastCapturedKind = MatchEngine.capturedPieceAt(position, legal)?.kind
            }
            position = ChessRules.applyMoveUnchecked(position, legal)
        }
        val verified = when (title) {
            TitleId.GIANT_SLAYER -> lastCapturedKind == PieceKind.QUEEN
            TitleId.ASCENDED -> lastMoverKind == PieceKind.PAWN && lastLegal?.promotion != null
            TitleId.FOUNDER -> true
        }
        val description = if (verified) {
            "Repetición verificada: ${award.chronicleText} " +
                "No se concedieron recursos ni títulos adicionales."
        } else {
            "La repetición guardada no coincide con el evento del título."
        }
        return CaptureReproduction(
            award = award,
            verified = verified,
            description = description
        )
    }

    private fun uniqueRecruitId(
        number: Int,
        square: String,
        kingdom: KingdomProfile,
        progression: ArmyProgression
    ): String {
        val used = (kingdom.soldiers.map { it.id } + progression.historicalProfiles.map { it.id }).toSet()
        var candidateNumber = number
        var candidate = "recruit_${candidateNumber}_$square"
        while (candidate in used) {
            candidateNumber++
            candidate = "recruit_${candidateNumber}_$square"
        }
        return candidate
    }

    private fun uniqueRecruitName(number: Int, existing: Set<String>): String {
        val base = RECRUIT_NAMES[(number - 1) % RECRUIT_NAMES.size]
        if (base !in existing) return base
        var suffix = number
        while ("$base $suffix" in existing) suffix++
        return "$base $suffix"
    }

    private val RECRUIT_NAMES = listOf(
        "Lucan", "Elna", "Tobías", "Mireia", "Fer", "Nara",
        "Oriol", "Selva", "Bruno", "Alma", "Ciro", "Vera II"
    )

    private val RECRUIT_TRAITS = listOf(
        listOf("Leal", "Curioso"),
        listOf("Firme", "Prudente"),
        listOf("Audaz", "Servicial"),
        listOf("Paciente", "Observador")
    )
}

object ChronicleGenerator {
    fun founderChronicle(kingdom: KingdomProfile): String =
        "Crónica de fundación: ${kingdom.name} nació bajo ${kingdom.order.displayName} con " +
            "dieciséis soldados reconocidos por nombre, emblema y casilla de origen. " +
            "Cada caída en campaña quedará escrita en esta memoria."

    fun titleChronicle(
        title: TitleId,
        soldierName: String,
        traits: List<String>,
        rival: String,
        turn: Int,
        capturedKind: PieceKind? = null
    ): String {
        val traitSummary = traits.take(2).joinToString(" y ").ifBlank { "sin rasgos registrados" }
        return when (title) {
            TitleId.FOUNDER -> "La fundación del reino abrió la crónica del ejército."
            TitleId.GIANT_SLAYER -> {
                val kindLabel = capturedKind?.spanishName?.lowercase() ?: "pieza"
                "En el turno $turn, $soldierName ($traitSummary) derribó a $rival, " +
                    "$kindLabel rival, y firmó la hazaña de Matagigantes."
            }
            TitleId.ASCENDED -> "En el turno $turn, $soldierName ($traitSummary) coronó su " +
                "ascenso frente a $rival y quedó inscrito como Ascendido."
        }
    }
}
