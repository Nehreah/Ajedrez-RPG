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
    val summary: String,
    val glyph: String
) {
    FUNDAMENTALS(
        "fundamentos",
        "Fundamentos",
        "Cómo se mueven las piezas, cómo capturan y cómo se controla el tablero.",
        "♙"
    ),
    OPENING(
        "apertura",
        "Apertura y enroque",
        "Desarrolla piezas, ocupa el centro y pon tu rey a salvo.",
        "♖"
    ),
    CHECK(
        "jaque",
        "Jaque y defensa",
        "Reconoce un jaque y responde moviendo, capturando o bloqueando.",
        "♔"
    ),
    CORONATION("coronacion", "Coronación", "Lleva un peón hasta la octava fila.", "♙"),
    FORK("tenedor", "Tenedor", "Amenaza dos piezas rivales con un solo movimiento.", "♘"),
    PIN("clavada", "Clavada", "Explota una pieza inmovilizada contra su rey.", "♗"),
    MATE("mate", "Mate", "Encuentra el jaque mate en una jugada.", "♕")
}

/**
 * Problema propio de entrenamiento. La solución es una jugada UCI legal.
 * [lesson] enseña el concepto antes de jugar y [explanation] lo refuerza al acertar.
 */
data class TrainingProblem(
    val id: String,
    val kind: TrainingKind,
    val title: String,
    val prompt: String,
    val fen: String,
    val solutionUci: String,
    val hint: String,
    val lesson: String = "",
    val explanation: String = ""
) {
    fun solutionMove(): Move {
        val clean = solutionUci.trim().lowercase()
        require(clean.length >= 4) { "Solución de entrenamiento inválida: '$solutionUci'" }
        val from = Square.fromAlgebraic(clean.substring(0, 2))
        val to = Square.fromAlgebraic(clean.substring(2, 4))
        val promotion = clean.getOrNull(4)?.let { PieceKind.fromFenChar(it) }
        return Move(from = from, to = to, promotion = promotion)
    }

    fun isSolution(move: Move): Boolean {
        val expected = solutionMove()
        return move.from == expected.from &&
            move.to == expected.to &&
            move.promotion == expected.promotion
    }
}

object TrainingCatalog {
    /**
     * Ruta ordenada de menos a más: fundamentos, apertura, defensa, coronación,
     * táctica y mate. Los IDs históricos se conservan para no romper guardados.
     */
    val problems: List<TrainingProblem> = listOf(
        TrainingProblem(
            id = "training_pawn_step",
            kind = TrainingKind.FUNDAMENTALS,
            title = "La salida del peón",
            prompt = "Tu peón de e2 está en su casilla inicial. Avanza dos casillas hasta e4.",
            fen = "7k/8/8/8/8/8/4P3/4K3 w - - 0 1",
            solutionUci = "e2e4",
            hint = "Desde e2 el peón puede avanzar una casilla a e3 o dos a e4 si el camino está libre.",
            lesson = "El peón avanza en línea recta hacia adelante y no retrocede. Desde su casilla inicial puede dar un primer paso doble.",
            explanation = "e2-e4 aprovecha la salida doble: el peón gana el centro en un solo turno y abre paso a la dama y al alfil."
        ),
        TrainingProblem(
            id = "training_knight_center",
            kind = TrainingKind.FUNDAMENTALS,
            title = "El salto del caballo",
            prompt = "Lleva el caballo de g1 a f3, una casilla central y segura.",
            fen = "7k/8/8/8/8/8/8/4K1N1 w - - 0 1",
            solutionUci = "g1f3",
            hint = "El caballo salta en forma de L: dos casillas en una dirección y una perpendicular.",
            lesson = "El caballo es la única pieza que salta por encima de otras. Su movimiento dibuja una L de tres casillas.",
            explanation = "g1-f3 desarrolla el caballo hacia el centro. Desde f3 controla e5, d4, d2, e1, g1, h2 y h4."
        ),
        TrainingProblem(
            id = "training_pawn_capture",
            kind = TrainingKind.FUNDAMENTALS,
            title = "Captura en diagonal",
            prompt = "Captura el peón negro de d4 con tu peón de e3.",
            fen = "7k/8/8/8/3p4/4P3/8/4K3 w - - 0 1",
            solutionUci = "e3d4",
            hint = "Aunque el peón avanza recto, captura en diagonal una casilla hacia adelante.",
            lesson = "El peón no captura hacia adelante: captura en diagonal. Para quitar una pieza rival necesita tenerla en una de sus dos diagonales delanteras.",
            explanation = "e3xd4 es una captura legal: el peón sale de e3 y ocupa d4 eliminando la pieza rival. Después la captura se registra en la crónica."
        ),
        TrainingProblem(
            id = "training_castling",
            kind = TrainingKind.OPENING,
            title = "Enroque corto",
            prompt = "Pon tu rey a salvo: ejecuta el enroque corto desde la posición inicial.",
            fen = "r3k2r/pppppppp/8/8/8/8/PPPPPPPP/R3K2R w KQkq - 0 1",
            solutionUci = "e1g1",
            hint = "Toca el rey de e1 y luego g1, o toca el rey y después la torre de h1.",
            lesson = "El enroque mueve el rey dos casillas hacia una torre y coloca esa torre al otro lado. Requiere derechos, camino libre y que el rey no esté en jaque ni cruce casillas atacadas.",
            explanation = "e1-g1 es el enroque corto: el rey queda en g1 y la torre de h1 salta a f1. Es la forma más rápida de proteger al rey y activar la torre."
        ),
        TrainingProblem(
            id = "training_opening_center",
            kind = TrainingKind.OPENING,
            title = "Ocupa el centro",
            prompt = "Desde la posición inicial, reclama el centro con el peón de e2 hasta e4.",
            fen = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1",
            solutionUci = "e2e4",
            hint = "El peón de e2 puede avanzar dos casillas a e4 en su primera jugada.",
            lesson = "Las casillas centrales (d4, e4, d5, e5) son valiosas porque las piezas que las ocupan o controlan tienen más movilidad.",
            explanation = "1.e4 ocupa el centro y libera a la dama y al alfil de f1. Es una de las aperturas más sólidas para principiantes."
        ),
        TrainingProblem(
            id = "training_opening_develop",
            kind = TrainingKind.OPENING,
            title = "Desarrolla una pieza",
            prompt = "Después de 1.e4 e5, saca el caballo de g1 a f3 para atacar el peón de e5.",
            fen = "rnbqkbnr/pppp1ppp/8/4p3/4P3/8/PPPP1PPP/RNBQKBNR w KQkq - 0 2",
            solutionUci = "g1f3",
            hint = "Desde g1 el caballo llega a f3 en L; allí ataca e5 y prepara el enroque.",
            lesson = "En la apertura desarrolla caballos y alfiles antes de mover la dama o repetir piezas. Cada turno de apertura debe sumar una pieza activa.",
            explanation = "2.Cf3 desarrolla el caballo y presiona e5. También despeja el camino para enrocar corto en cuanto sea posible."
        ),
        TrainingProblem(
            id = "training_check_block",
            kind = TrainingKind.CHECK,
            title = "Bloquea el jaque",
            prompt = "La torre negra de e8 da jaque a tu rey de e1. Tapa la línea con tu alfil de f1 hacia e2.",
            fen = "4r2k/8/8/8/8/8/8/4KB2 w - - 0 1",
            solutionUci = "f1e2",
            hint = "Interponer una pieza entre la torre y tu rey detiene el jaque.",
            lesson = "Ante un jaque solo vale: mover al rey a una casilla segura, capturar la pieza atacante o bloquear la línea de ataque. El jaque nunca se ignora.",
            explanation = "f1-e2 coloca el alfil entre la torre de e8 y tu rey de e1. El jaque queda bloqueado sin regalar el rey."
        ),
        TrainingProblem(
            id = "training_coronation",
            kind = TrainingKind.CORONATION,
            title = "La octava fila",
            prompt = "Mueve el peón de a7 y corona. ¿Qué jugada asegura una dama?",
            fen = "7k/P7/8/8/8/8/8/4K3 w - - 0 1",
            solutionUci = "a7a8q",
            hint = "Avanza a a8 y elige la dama como promoción.",
            lesson = "Cuando un peón alcanza la octava fila se transforma en la pieza que elijas (normalmente dama). El peón conserva su identidad de soldado.",
            explanation = "a7-a8=D corona a la pieza más fuerte. Si coronas alfil o caballo suele ser para evitar ahogar al rival; una torre o una dama dan más potencia."
        ),
        TrainingProblem(
            id = "training_fork",
            kind = TrainingKind.FORK,
            title = "Doble amenaza",
            prompt = "El caballo de b5 puede atacar al rey y a la torre a la vez. Encuentra el tenedor.",
            fen = "2r1k3/8/8/1N6/8/8/8/4K3 w - - 0 1",
            solutionUci = "b5d6",
            hint = "Busca la casilla d6: desde allí el caballo ataca c8 y e8.",
            lesson = "Un tenedor es un ataque doble. Con el caballo funciona muy bien porque el rival no puede defender dos piezas a la vez cuando una es el rey.",
            explanation = "b5-d6 da jaque al rey de e8 y ataca la torre de c8. El rival debe responder al jaque y después perderás la torre."
        ),
        TrainingProblem(
            id = "training_pin",
            kind = TrainingKind.PIN,
            title = "La pieza clavada",
            prompt = "La dama negra de f7 está clavada al rey de g8. Captúrala sin perder al alfil.",
            fen = "6k1/5q2/3N4/8/2B5/8/8/4K3 w - - 0 1",
            solutionUci = "c4f7",
            hint = "El caballo de d6 protege f7; el alfil puede capturar allí.",
            lesson = "Una pieza clavada no puede apartarse porque expondría a su rey. Si la atacas, el rival no puede escapar de la línea sin perder al rey.",
            explanation = "c4xf7 captura la dama. El caballo de d6 protege al alfil y la dama no podía moverse sin dejar en jaque al rey de g8."
        ),
        TrainingProblem(
            id = "training_mate",
            kind = TrainingKind.MATE,
            title = "Mate en una",
            prompt = "El rey negro está en h8 y tu rey en f7. ¿Dónde debe ir la dama?",
            fen = "7k/5K2/8/8/8/8/8/6Q1 w - - 0 1",
            solutionUci = "g1g7",
            hint = "Sube la dama a g7, protegida por tu rey.",
            lesson = "El jaque mate es un jaque del que no existe defensa legal: el rey no puede huir, no se puede capturar la pieza atacante y no se puede bloquear.",
            explanation = "g1-g7 es jaque mate: la dama está protegida por tu rey de f7, cubre h8 y deja al rey negro sin escapatoria."
        )
    )

    fun byId(id: String): TrainingProblem? = problems.firstOrNull { it.id == id }

    fun indexOf(id: String): Int = problems.indexOfFirst { it.id == id }

    fun nextProblem(id: String): TrainingProblem? {
        val index = indexOf(id)
        return if (index in problems.indices) problems.getOrNull(index + 1) else null
    }

    fun previousProblem(id: String): TrainingProblem? {
        val index = indexOf(id)
        return if (index > 0) problems.getOrNull(index - 1) else null
    }

    fun nextUnsolved(completedIds: Set<String>): TrainingProblem? =
        problems.firstOrNull { it.id !in completedIds }

    fun solvedCount(completedIds: Set<String>): Int =
        problems.count { it.id in completedIds }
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
