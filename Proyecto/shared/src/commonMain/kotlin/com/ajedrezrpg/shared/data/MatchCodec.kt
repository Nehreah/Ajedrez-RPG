package com.ajedrezrpg.shared.data

import com.ajedrezrpg.shared.domain.chess.PieceKind
import com.ajedrezrpg.shared.domain.chess.RecordedMove

/**
 * Serialización textual estable y sin dependencias externas para la partida activa.
 * Los identificadores y jugadas UCI solo usan caracteres ASCII seguros.
 */
object MatchCodec {

    private const val PAIR_SEPARATOR = ";"
    private const val FIELD_SEPARATOR = "|"

    fun encodeSquareIds(idsBySquare: Map<String, String>): String =
        idsBySquare.entries
            .sortedBy { it.key }
            .joinToString(PAIR_SEPARATOR) { (square, id) -> "$square=$id" }

    fun decodeSquareIds(serialized: String): Map<String, String> {
        if (serialized.isBlank()) return emptyMap()
        return serialized.split(PAIR_SEPARATOR)
            .filter { it.isNotBlank() }
            .associate { entry ->
                val parts = entry.split("=", limit = 2)
                require(parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                    "Mapa de identificadores corrupto: '$entry'"
                }
                parts[0] to parts[1]
            }
    }

    fun encodeMoves(moves: List<RecordedMove>): String =
        moves.joinToString(PAIR_SEPARATOR) { move ->
            listOf(
                move.uci,
                move.movedPieceId,
                move.capturedPieceId.orEmpty(),
                move.promotion?.fenChar?.toString().orEmpty()
            ).joinToString(FIELD_SEPARATOR)
        }

    fun decodeMoves(serialized: String): List<RecordedMove> {
        if (serialized.isBlank()) return emptyList()
        return serialized.split(PAIR_SEPARATOR)
            .filter { it.isNotBlank() }
            .map { entry ->
                val fields = entry.split(FIELD_SEPARATOR)
                require(fields.size == 4) { "Jugada persistida corrupta: '$entry'" }
                val uci = fields[0]
                val movedId = fields[1]
                require(uci.isNotBlank() && movedId.isNotBlank()) {
                    "Jugada persistida incompleta: '$entry'"
                }
                val captured = fields[2].ifBlank { null }
                val promotion = fields[3].ifBlank { null }?.let { raw ->
                    require(raw.length == 1) { "Promoción persistida inválida: '$raw'" }
                    PieceKind.fromFenChar(raw[0])
                        ?: throw IllegalArgumentException("Promoción persistida inválida: '$raw'")
                }
                RecordedMove(
                    uci = uci,
                    movedPieceId = movedId,
                    capturedPieceId = captured,
                    promotion = promotion
                )
            }
    }
}
