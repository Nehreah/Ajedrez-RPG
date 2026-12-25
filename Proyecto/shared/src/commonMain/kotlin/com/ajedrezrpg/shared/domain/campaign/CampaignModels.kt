package com.ajedrezrpg.shared.domain.campaign

import com.ajedrezrpg.shared.domain.army.KingdomProfile
import com.ajedrezrpg.shared.domain.chess.GameVariant
import com.ajedrezrpg.shared.domain.chess.MatchState
import com.ajedrezrpg.shared.domain.chess.PieceKind

enum class CampaignAiProfile {
    ISOLDE,
    SEVERIN,
    HIJOS,
    OSWALD
}

enum class CampaignChapter(
    val id: String,
    val order: Int,
    val roman: String,
    val title: String,
    val subtitle: String,
    val objective: String,
    val variant: GameVariant,
    val aiProfile: CampaignAiProfile,
    val enemyLeaderName: String
) {
    CHAPTER_I(
        id = "chapter_1",
        order = 1,
        roman = "I",
        title = "La reina sin corona",
        subtitle = "Isolde y sus dos caballeros",
        objective = "Captura a Isolde (d8) y a los caballeros de b8 y g8. Tu rey debe seguir protegido.",
        variant = GameVariant.NO_ENEMY_KING,
        aiProfile = CampaignAiProfile.ISOLDE,
        enemyLeaderName = "Isolde"
    ),
    CHAPTER_II(
        id = "chapter_2",
        order = 2,
        roman = "II",
        title = "Las puertas de piedra",
        subtitle = "Severin, dos torres y un alfil",
        objective = "Captura a Severin y a los defensores de las puertas (a8, h8 y c8).",
        variant = GameVariant.NO_ENEMY_KING,
        aiProfile = CampaignAiProfile.SEVERIN,
        enemyLeaderName = "Severin"
    ),
    CHAPTER_III(
        id = "chapter_3",
        order = 3,
        roman = "III",
        title = "Los hijos del reino",
        subtitle = "El alfil de f8 y ocho peones",
        objective = "Captura al alfil y a los ocho peones, incluidos los que promocionen.",
        variant = GameVariant.NO_ENEMY_KING,
        aiProfile = CampaignAiProfile.HIJOS,
        enemyLeaderName = "Los hijos del reino"
    ),
    CHAPTER_IV(
        id = "chapter_4",
        order = 4,
        roman = "IV",
        title = "El rey de los necios",
        subtitle = "Oswald y su guardia completa",
        objective = "Da jaque mate al rey Oswald en una partida clásica.",
        variant = GameVariant.CLASSIC,
        aiProfile = CampaignAiProfile.OSWALD,
        enemyLeaderName = "Oswald"
    );

    val next: CampaignChapter?
        get() = entries.firstOrNull { it.order == order + 1 }

    companion object {
        fun fromId(id: String): CampaignChapter? = entries.firstOrNull { it.id == id }
    }
}

enum class CampaignStatus {
    ACTIVE,
    VICTORY,
    DEFEAT,
    WITHDRAWN
}

enum class CampaignBattleResolution {
    CHAPTER_CLEARED,
    REPEAT_CHAPTER,
    EXPEDITION_COMPLETED,
    EXPEDITION_DEFEATED,
    EXPEDITION_WITHDRAWN
}

/**
 * Al superar un capítulo con siguiente nivel la campaña debe continuar sola hacia
 * el siguiente capítulo; el cierre final y la repetición mantienen su decisión manual.
 */
fun shouldAutoAdvanceCampaign(
    resolution: CampaignBattleResolution?,
    chapter: CampaignChapter
): Boolean = resolution == CampaignBattleResolution.CHAPTER_CLEARED && chapter.next != null

/**
 * Un soldado dentro de la expedición. El ID y la casilla de origen son estables;
 * la clase puede cambiar por promoción y la baja es definitiva durante la expedición.
 */
data class CampaignSoldier(
    val soldierId: String,
    val originSquare: String,
    val originalKind: PieceKind,
    val currentKind: PieceKind = originalKind,
    val alive: Boolean = true
) {
    val isPromoted: Boolean
        get() = currentKind != originalKind
}

data class CampaignRoster(
    val soldiers: List<CampaignSoldier>
) {
    fun soldierById(soldierId: String): CampaignSoldier? =
        soldiers.firstOrNull { it.soldierId == soldierId }

    val aliveSoldiers: List<CampaignSoldier>
        get() = soldiers.filter { it.alive }

    val aliveCount: Int
        get() = aliveSoldiers.size

    val aliveKingOnly: Boolean
        get() = aliveSoldiers.size == 1 &&
            aliveSoldiers.single().originalKind == PieceKind.KING

    val fallenSoldiers: List<CampaignSoldier>
        get() = soldiers.filter { !it.alive }

    companion object {
        fun fromKingdom(kingdom: KingdomProfile): CampaignRoster = CampaignRoster(
            kingdom.soldiers.map { soldier ->
                val kind = PieceKind.fromSoldierClass(soldier.baseClass)
                CampaignSoldier(
                    soldierId = soldier.id,
                    originSquare = soldier.startingSquare,
                    originalKind = kind,
                    currentKind = kind,
                    alive = true
                )
            }
        )
    }
}

/**
 * Progreso persistible de una expedición de la campaña.
 * `chapterStartRoster` y `chapterStartPrisoners` permiten repetir un capítulo
 * desde su entrada sin conservar bajas, promociones ni capturas del intento anulado.
 */
data class CampaignState(
    val campaignId: String,
    val chapter: CampaignChapter,
    val status: CampaignStatus,
    val roster: CampaignRoster,
    val chapterStartRoster: CampaignRoster? = null,
    val prisoners: Set<String> = emptySet(),
    val chapterStartPrisoners: Set<String> = emptySet(),
    val completedChapters: Set<CampaignChapter> = emptySet(),
    val activeBattle: MatchState? = null,
    val resolution: CampaignBattleResolution? = null,
    val revision: Long = 0L
)

interface CampaignRepository {
    suspend fun loadCampaign(): CampaignState?
    suspend fun saveCampaign(state: CampaignState)
    suspend fun clearCampaign()
}
