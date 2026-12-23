package com.ajedrezrpg.shared.data

import com.ajedrezrpg.shared.domain.campaign.CampaignBattleResolution
import com.ajedrezrpg.shared.domain.campaign.CampaignChapter
import com.ajedrezrpg.shared.domain.campaign.CampaignRoster
import com.ajedrezrpg.shared.domain.campaign.CampaignSoldier
import com.ajedrezrpg.shared.domain.campaign.CampaignState
import com.ajedrezrpg.shared.domain.campaign.CampaignStatus
import com.ajedrezrpg.shared.domain.chess.DrawReason
import com.ajedrezrpg.shared.domain.chess.MatchScenario
import com.ajedrezrpg.shared.domain.chess.MatchState
import com.ajedrezrpg.shared.domain.chess.PieceKind

/**
 * Serialización textual estable de la expedición de campaña.
 * Mantiene identidades, bajas, promociones, prisioneros y la batalla activa.
 */
object CampaignCodec {

    fun encodeRoster(roster: CampaignRoster): String =
        roster.soldiers.joinToString(";") { soldier ->
            listOf(
                soldier.soldierId,
                soldier.originSquare,
                soldier.originalKind.name,
                soldier.currentKind.name,
                if (soldier.alive) "1" else "0"
            ).joinToString("|")
        }

    fun decodeRoster(serialized: String): CampaignRoster {
        require(serialized.isNotBlank()) { "Expedición sin soldados." }
        val soldiers = serialized.split(";").map { entry ->
            val fields = entry.split("|")
            require(fields.size == 5) { "Soldado de campaña corrupto: '$entry'" }
            val original = runCatching { PieceKind.valueOf(fields[2]) }.getOrNull()
                ?: throw IllegalArgumentException("Clase original corrupta: '${fields[2]}'")
            val current = runCatching { PieceKind.valueOf(fields[3]) }.getOrNull()
                ?: throw IllegalArgumentException("Clase actual corrupta: '${fields[3]}'")
            val alive = when (fields[4]) {
                "1" -> true
                "0" -> false
                else -> throw IllegalArgumentException("Estado de vida corrupto: '${fields[4]}'")
            }
            CampaignSoldier(
                soldierId = fields[0],
                originSquare = fields[1],
                originalKind = original,
                currentKind = current,
                alive = alive
            )
        }
        return CampaignRoster(soldiers)
    }

    fun encodeIds(ids: Set<String>): String =
        ids.sorted().joinToString(";")

    fun decodeIds(serialized: String): Set<String> =
        if (serialized.isBlank()) emptySet() else serialized.split(";").toSet()

    fun encodeChapters(chapters: Set<CampaignChapter>): String =
        chapters.sortedBy { it.order }.joinToString(";") { it.id }

    fun decodeChapters(serialized: String): Set<CampaignChapter> =
        if (serialized.isBlank()) {
            emptySet()
        } else {
            serialized.split(";").map { id ->
                CampaignChapter.fromId(id)
                    ?: throw IllegalArgumentException("Capítulo corrupto: '$id'")
            }.toSet()
        }

    fun encodeBattle(match: MatchState?): String? {
        if (match == null) return null
        return listOf(
            match.matchId,
            match.scenario.id,
            match.variant.name,
            match.initialFen,
            MatchCodec.encodeSquareIds(match.initialWhiteIdsBySquare),
            MatchCodec.encodeSquareIds(match.initialBlackIdsBySquare),
            MatchCodec.encodeMoves(match.moveHistory),
            match.revision.toString(),
            match.lastMoveUci.orEmpty(),
            if (match.boardFlipped) "1" else "0",
            match.claimedDrawReason?.name.orEmpty()
        ).joinToString("\n")
    }

    fun decodeBattle(serialized: String?): MatchState? {
        if (serialized.isNullOrBlank()) return null
        val fields = serialized.split("\n")
        require(fields.size == 11) { "Batalla de campaña corrupta." }
        val scenario = MatchScenario.entries.firstOrNull { it.id == fields[1] }
            ?: throw IllegalArgumentException("Escenario de campaña desconocido: '${fields[1]}'")
        val drawReason = fields[10].ifBlank { null }?.let { raw ->
            DrawReason.entries.firstOrNull { it.name == raw }
                ?: throw IllegalArgumentException("Motivo de tablas corrupto: '$raw'")
        }
        return MatchState(
            matchId = fields[0],
            scenario = scenario,
            variant = scenario.variant,
            initialFen = fields[3],
            initialWhiteIdsBySquare = MatchCodec.decodeSquareIds(fields[4]),
            initialBlackIdsBySquare = MatchCodec.decodeSquareIds(fields[5]),
            moveHistory = MatchCodec.decodeMoves(fields[6]),
            revision = fields[7].toLong(),
            lastMoveUci = fields[8].ifBlank { null },
            boardFlipped = fields[9] == "1",
            claimedDrawReason = drawReason
        )
    }

    fun encodeCampaign(state: CampaignState) = EncodedCampaign(
        campaignId = state.campaignId,
        chapterId = state.chapter.id,
        status = state.status.name,
        resolution = state.resolution?.name,
        rosterSerialized = encodeRoster(state.roster),
        chapterStartRosterSerialized = state.chapterStartRoster?.let(::encodeRoster),
        prisonersSerialized = encodeIds(state.prisoners),
        chapterStartPrisonersSerialized = encodeIds(state.chapterStartPrisoners),
        completedChaptersSerialized = encodeChapters(state.completedChapters),
        battleSerialized = encodeBattle(state.activeBattle),
        revision = state.revision
    )

    data class EncodedCampaign(
        val campaignId: String,
        val chapterId: String,
        val status: String,
        val resolution: String?,
        val rosterSerialized: String,
        val chapterStartRosterSerialized: String?,
        val prisonersSerialized: String,
        val chapterStartPrisonersSerialized: String,
        val completedChaptersSerialized: String,
        val battleSerialized: String?,
        val revision: Long
    )

    fun decodeCampaign(encoded: EncodedCampaign): CampaignState {
        val chapter = CampaignChapter.fromId(encoded.chapterId)
            ?: throw IllegalArgumentException("Capítulo de campaña desconocido: '${encoded.chapterId}'")
        val status = CampaignStatus.entries.firstOrNull { it.name == encoded.status }
            ?: throw IllegalArgumentException("Estado de campaña desconocido: '${encoded.status}'")
        val resolution = encoded.resolution?.let { raw ->
            CampaignBattleResolution.entries.firstOrNull { it.name == raw }
                ?: throw IllegalArgumentException("Resolución de campaña desconocida: '$raw'")
        }
        return CampaignState(
            campaignId = encoded.campaignId,
            chapter = chapter,
            status = status,
            roster = decodeRoster(encoded.rosterSerialized),
            chapterStartRoster = encoded.chapterStartRosterSerialized?.let(::decodeRoster),
            prisoners = decodeIds(encoded.prisonersSerialized),
            chapterStartPrisoners = decodeIds(encoded.chapterStartPrisonersSerialized),
            completedChapters = decodeChapters(encoded.completedChaptersSerialized),
            activeBattle = decodeBattle(encoded.battleSerialized),
            resolution = resolution,
            revision = encoded.revision
        )
    }
}
