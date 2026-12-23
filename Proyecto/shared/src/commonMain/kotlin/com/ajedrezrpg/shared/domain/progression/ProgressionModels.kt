package com.ajedrezrpg.shared.domain.progression

import com.ajedrezrpg.shared.domain.army.SoldierProfile
import com.ajedrezrpg.shared.domain.chess.GameVariant
import com.ajedrezrpg.shared.domain.chess.Move
import com.ajedrezrpg.shared.domain.chess.PieceKind
import com.ajedrezrpg.shared.domain.chess.Square

/**
 * Saldo de recursos del cuartel. Nunca puede ser negativo.
 */
data class ResourceAmount(
    val gold: Int = 0,
    val supplies: Int = 0,
    val knowledge: Int = 0
) {
    init {
        require(gold >= 0) { "El oro no puede ser negativo." }
        require(supplies >= 0) { "Las provisiones no pueden ser negativas." }
        require(knowledge >= 0) { "El conocimiento no puede ser negativo." }
    }

    val total: Int get() = gold + supplies + knowledge

    fun canAfford(cost: ResourceAmount): Boolean =
        gold >= cost.gold && supplies >= cost.supplies && knowledge >= cost.knowledge

    operator fun plus(other: ResourceAmount): ResourceAmount = ResourceAmount(
        gold = gold + other.gold,
        supplies = supplies + other.supplies,
        knowledge = knowledge + other.knowledge
    )

    fun minusOrNull(other: ResourceAmount): ResourceAmount? =
        if (canAfford(other)) {
            ResourceAmount(
                gold = gold - other.gold,
                supplies = supplies - other.supplies,
                knowledge = knowledge - other.knowledge
            )
        } else {
            null
        }

    fun describe(): String = "$gold oro · $supplies provisiones · $knowledge conocimiento"
}

/**
 * Catálogo editable de costes y premios de la Fase 5.
 * Las pantallas lo muestran y las pruebas pueden sustituirlo sin tocar las reglas.
 */
data class ProgressionCatalog(
    val recruitCost: ResourceAmount = ResourceAmount(gold = 6, supplies = 1),
    val companyPreparationCost: ResourceAmount = ResourceAmount(supplies = 1),
    val specializationCost: ResourceAmount = ResourceAmount(knowledge = 2),
    val chapterClearReward: ResourceAmount = ResourceAmount(gold = 5, supplies = 1, knowledge = 1),
    val victoryReward: ResourceAmount = ResourceAmount(gold = 20, supplies = 4, knowledge = 3),
    val defeatReward: ResourceAmount = ResourceAmount(gold = 8, supplies = 2, knowledge = 1),
    val withdrawalReward: ResourceAmount = ResourceAmount(gold = 3, supplies = 1, knowledge = 0),
    val trainingReward: ResourceAmount = ResourceAmount(gold = 3, supplies = 1, knowledge = 1)
)

/**
 * Especializaciones compradas con conocimiento. Son memoria y prestigio:
 * nunca alteran el alcance, las capturas, los turnos ni la IA de los duelos.
 */
enum class SoldierSpecialization(
    val id: String,
    val displayName: String,
    val description: String
) {
    VANGUARD(
        id = "vanguardia",
        displayName = "Vanguardia",
        description = "Especialista en coronación y avance protegido."
    ),
    TACTICIAN(
        id = "tactica",
        displayName = "Táctica",
        description = "Estudiosa de tenedores, clavadas y coordinación."
    ),
    STRATEGIST(
        id = "estrategia",
        displayName = "Estrategia",
        description = "Veterana de la memoria de Eryndor y la defensa del reino."
    );

    companion object {
        fun fromId(id: String): SoldierSpecialization? =
            entries.firstOrNull { it.id == id }
    }
}

enum class TrainingKind(
    val id: String,
    val title: String,
    val summary: String
) {
    CORONATION("coronacion", "Coronación", "Lleva un peón hasta la octava fila."),
    FORK("tenedor", "Tenedor", "Amenaza dos piezas rivales con un solo movimiento."),
    PIN("clavada", "Clavada", "Explota una pieza inmovilizada contra su rey."),
    MATE("mate", "Mate", "Encuentra el jaque mate en una jugada.")
}

/**
 * Problema propio de entrenamiento. La solución es una jugada UCI legal.
 */
data class TrainingProblem(
    val id: String,
    val kind: TrainingKind,
    val title: String,
    val prompt: String,
    val fen: String,
    val solutionUci: String,
    val hint: String
) {
    fun solutionMove(): Move {
        val clean = solutionUci.trim().lowercase()
        require(clean.length >= 4) { "Solución de entrenamiento inválida: '$solutionUci'" }
        val from = Square.fromAlgebraic(clean.substring(0, 2))
        val to = Square.fromAlgebraic(clean.substring(2, 4))
        val promotion = clean.getOrNull(4)?.let { PieceKind.fromFenChar(it) }
        return Move(from = from, to = to, promotion = promotion)
    }
}

object TrainingCatalog {
    val problems: List<TrainingProblem> = listOf(
        TrainingProblem(
            id = "training_coronation",
            kind = TrainingKind.CORONATION,
            title = "La octava fila",
            prompt = "Mueve el peón de a7 y corona. ¿Qué jugada asegura una dama?",
            fen = "7k/P7/8/8/8/8/8/4K3 w - - 0 1",
            solutionUci = "a7a8q",
            hint = "Avanza a a8 y elige la dama como promoción."
        ),
        TrainingProblem(
            id = "training_fork",
            kind = TrainingKind.FORK,
            title = "Doble amenaza",
            prompt = "El caballo de b5 puede atacar al rey y a la torre a la vez. Encuentra el tenedor.",
            fen = "2r1k3/8/8/1N6/8/8/8/4K3 w - - 0 1",
            solutionUci = "b5d6",
            hint = "Busca la casilla d6: desde allí el caballo ataca c8 y e8."
        ),
        TrainingProblem(
            id = "training_pin",
            kind = TrainingKind.PIN,
            title = "La pieza clavada",
            prompt = "La dama negra de f7 está clavada al rey de g8. Captúrala sin perder al alfil.",
            fen = "6k1/5q2/3N4/8/2B5/8/8/4K3 w - - 0 1",
            solutionUci = "c4f7",
            hint = "El caballo de d6 protege f7; el alfil puede capturar allí."
        ),
        TrainingProblem(
            id = "training_mate",
            kind = TrainingKind.MATE,
            title = "Mate en una",
            prompt = "El rey negro está en h8 y tu rey en f7. ¿Dónde debe ir la dama?",
            fen = "7k/5K2/8/8/8/8/8/6Q1 w - - 0 1",
            solutionUci = "g1g7",
            hint = "Sube la dama a g7, protegida por tu rey."
        )
    )

    fun byId(id: String): TrainingProblem? = problems.firstOrNull { it.id == id }
}

enum class TitleId(
    val id: String,
    val displayName: String,
    val description: String
) {
    FOUNDER(
        id = "fundador",
        displayName = "Fundador",
        description = "Registró la fundación del reino y sus dieciséis soldados."
    ),
    GIANT_SLAYER(
        id = "matagigantes",
        displayName = "Matagigantes",
        description = "Capturó una dama rival en una partida verificable."
    ),
    ASCENDED(
        id = "ascendido",
        displayName = "Ascendido",
        description = "Promovió un peón conservando su identidad."
    );

    companion object {
        fun fromId(id: String): TitleId? = entries.firstOrNull { it.id == id }
    }
}

/**
 * Título desbloqueado por un evento verificable. Guarda rival, turno y la
 * repetición mínima necesaria para reproducir la captura o promoción.
 */
data class TitleAward(
    val title: TitleId,
    val eventId: String,
    val campaignId: String? = null,
    val rival: String,
    val turn: Int,
    val replayInitialFen: String,
    val replayVariant: GameVariant,
    val replayMoves: List<String> = emptyList(),
    val capturedPieceId: String? = null,
    val capturedKind: PieceKind? = null,
    val moverId: String? = null,
    val chronicleText: String
)

data class ArmyProgression(
    val resources: ResourceAmount = ResourceAmount(),
    val historicalProfiles: List<SoldierProfile> = emptyList(),
    val titles: List<TitleAward> = emptyList(),
    val completedTrainingProblemIds: Set<String> = emptySet(),
    val specializations: Map<String, SoldierSpecialization> = emptyMap(),
    val appliedRewardKeys: Set<String> = emptySet(),
    val nextRecruitNumber: Int = 1,
    val companyPrepared: Boolean = true
) {
    fun titleAward(title: TitleId): TitleAward? = titles.firstOrNull { it.title == title }

    fun specializationFor(soldierId: String): SoldierSpecialization? = specializations[soldierId]
}

data class ProgressionAction<T>(
    val value: T? = null,
    val error: String? = null,
    val message: String? = null
) {
    val isSuccess: Boolean get() = value != null && error == null

    companion object {
        fun <T> success(value: T, message: String? = null): ProgressionAction<T> =
            ProgressionAction(value = value, message = message)

        fun <T> failure(error: String): ProgressionAction<T> =
            ProgressionAction(value = null, error = error)
    }
}

data class ArmyChangeOutcome(
    val kingdom: com.ajedrezrpg.shared.domain.army.KingdomProfile,
    val progression: ArmyProgression,
    val addedSoldier: SoldierProfile,
    val archivedSoldier: SoldierProfile,
    val isVeteranReturn: Boolean
)

data class TrainingSolveOutcome(
    val progression: ArmyProgression,
    val problem: TrainingProblem,
    val reward: ResourceAmount
)

data class CampaignProgressionUpdate(
    val progression: ArmyProgression,
    val rewardApplied: ResourceAmount,
    val unlockedTitles: List<TitleId>,
    val messages: List<String>
)

data class CaptureReproduction(
    val award: TitleAward,
    val verified: Boolean,
    val description: String
)

interface ProgressionRepository {
    suspend fun loadProgression(): ArmyProgression?
    suspend fun saveProgression(progression: ArmyProgression)
    suspend fun clearProgression()
}
