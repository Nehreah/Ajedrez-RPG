package com.ajedrezrpg.shared.domain.words

import com.ajedrezrpg.shared.domain.campaign.*
import com.ajedrezrpg.shared.domain.chess.MatchFactory

enum class Verdict(val label: String) {
    OPEN("Pendiente"), PARDON("Indulto"), SENTENCE("Sentencia de ejecución")
}

data class Captive(
    val id: String, val chapter: String, val battle: String, val enemy: String,
    val captor: String?, val ply: Int, val answer: String, val clue: String,
    val letters: String = ""
) {
    val name: String get() = when {
        "_pawn_" in enemy -> {
            val names = if (enemy.startsWith("cap3")) listOf("Elian","Mara","Tobin","Nerea","Silas","Greta","Oren","Lian")
                else listOf("Alba","Nadir","Bera","Dalia","Yago","Bruno","Inés","Teo")
            names.getOrNull(enemy.substringAfterLast('_').first() - 'a') ?: "Infante"
        }
        else -> MatchFactory.enemyDisplayName(enemy)
    }
    private fun fold(c: Char): Char = when(val upper = c.uppercaseChar()) {
        'Á' -> 'A'
        'É' -> 'E'
        'Í' -> 'I'
        'Ó' -> 'O'
        'Ü','Ú' -> 'U'
        else -> upper
    }
    private val required get() = answer.map(::fold).filter { it in alphabet }.toSet()
    val remaining get() = (6 - letters.count { it !in required }).coerceAtLeast(0)
    val verdict get() = when {
        required.all { it in letters } -> Verdict.PARDON
        remaining == 0 -> Verdict.SENTENCE
        else -> Verdict.OPEN
    }
    val mask get() = answer.map { if (fold(it) !in alphabet || fold(it) in letters) it else '_' }
        .joinToString(" ")
    fun guess(letter: Char): Captive {
        val c = fold(letter)
        if (verdict != Verdict.OPEN || c !in alphabet || c in letters) return this
        return copy(letters = letters + c)
    }
    companion object { const val alphabet = "ABCDEFGHIJKLMNÑOPQRSTUVWXYZ" }
}

interface CaptiveStore {
    suspend fun cases(): List<Captive>
    suspend fun guess(id: String, letter: Char): Captive
}

object Dungeon {
    private val village = listOf(
        "PANADERÍA" to "El aprendiz madrugaba para amasar el pan en este lugar.",
        "MENSAJERA" to "Oficio de quien llevaba cartas entre aldeas.",
        "CARPINTERO" to "Artesano que trabajaba la madera.",
        "BOTIQUÍN" to "Caja de suministros para cuidar a sus compañeros.",
        "COSECHA" to "Lo que recoge una familia de agricultores al final de la temporada.",
        "BIBLIOTECA" to "Greta ordenaba los libros en este lugar.",
        "REBAÑO" to "Conjunto de ovejas que cuidaba el pastor.",
        "CABALLERO" to "Título que soñaba alcanzar el escudero."
    )
    private val guard = listOf(
        "ESTANDARTE" to "Bandera que identifica a la compañía.",
        "ALMENA" to "Saliente en la parte superior de una muralla.",
        "PERGAMINO" to "Soporte donde se escribían los decretos.",
        "CAMPANA" to "Su sonido reunía a la guardia en la plaza.",
        "ARMADURA" to "Prenda de metal que viste un soldado.",
        "COMPAÑÍA" to "Grupo de soldados bajo un mismo mando.",
        "TORREÓN" to "Torre grande que protege el castillo.",
        "ESCUDERO" to "Ayudante que acompaña a un caballero."
    )
    private fun puzzle(id: String): Pair<String,String> = when {
        "_pawn_" in id -> (if (id.startsWith("cap3")) village else guard)[id.substringAfterLast('_').first() - 'a']
        id == "cap1_isolde" -> "LUNA NUEVA" to "Fase lunar en la que el disco deja de verse desde la Tierra."
        id == "cap2_severin" -> "PUENTE LEVADIZO" to "Paso móvil sobre el foso de la fortaleza."
        "_knight_b" in id -> "RIENDA" to "Correa que usa el jinete para guiar al caballo."
        "_knight_" in id -> "MONTURA" to "Asiento del jinete."
        "_bishop_c" in id -> "DIAGONAL" to "Trayectoria del lancero en el tablero."
        "_bishop_" in id -> "LANZA" to "Asta larga que distingue a este soldado."
        "_rook_a" in id -> "MURALLA" to "Defensa de piedra que rodea la ciudad."
        "_rook_" in id -> "ESCUDO" to "Protección que el guardia lleva en el brazo."
        else -> "CORONA" to "Insignia de la monarquía."
    }

    fun confirmed(state: CampaignState): List<Captive> {
        // Un intento abierto o repetible nunca crea expedientes nuevos del capítulo actual.
        val ids = if (state.resolution == null || state.resolution == CampaignBattleResolution.REPEAT_CHAPTER)
            state.chapterStartPrisoners else state.prisoners
        val battle = state.activeBattle
        return ids.filter { it != "cap4_oswald" }.mapNotNull { enemy ->
            val chapter = CampaignChapter.entries.firstOrNull { enemy.startsWith("cap${it.order}_") }
                ?: return@mapNotNull null
            val move = battle?.moveHistory?.withIndex()?.firstOrNull { it.value.capturedPieceId == enemy }
            val (word, hint) = puzzle(enemy)
            Captive("${state.campaignId}:$enemy", chapter.roman,
                if (move != null) battle.matchId else state.campaignId,
                enemy, move?.value?.movedPieceId, move?.index?.plus(1) ?: 0, word, hint)
        }
    }
}
