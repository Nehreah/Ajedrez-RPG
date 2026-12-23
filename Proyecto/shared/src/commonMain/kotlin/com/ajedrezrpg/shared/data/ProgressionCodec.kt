package com.ajedrezrpg.shared.data

import com.ajedrezrpg.shared.domain.army.ArmorStyle
import com.ajedrezrpg.shared.domain.army.SoldierAppearance
import com.ajedrezrpg.shared.domain.army.SoldierClass
import com.ajedrezrpg.shared.domain.army.SoldierEmblem
import com.ajedrezrpg.shared.domain.army.SoldierProfile
import com.ajedrezrpg.shared.domain.chess.GameVariant
import com.ajedrezrpg.shared.domain.chess.PieceKind
import com.ajedrezrpg.shared.domain.progression.ArmyProgression
import com.ajedrezrpg.shared.domain.progression.ProgressionEngine
import com.ajedrezrpg.shared.domain.progression.ResourceAmount
import com.ajedrezrpg.shared.domain.progression.SoldierSpecialization
import com.ajedrezrpg.shared.domain.progression.TitleAward
import com.ajedrezrpg.shared.domain.progression.TitleId

/**
 * Serialización textual estable del cuartel y la memoria del ejército.
 * Sin dependencias externas; escapa separadores para conservar nombres y textos.
 */
object ProgressionCodec {

    private const val VERSION = "PROGRESSION_V1"
    private const val FIELD = "|"
    private const val LIST = ";"

    fun encode(progression: ArmyProgression): String = buildString {
        appendLine(VERSION)
        appendLine(
            listOf(
                progression.resources.gold.toString(),
                progression.resources.supplies.toString(),
                progression.resources.knowledge.toString(),
                if (progression.companyPrepared) "1" else "0",
                progression.nextRecruitNumber.toString()
            ).joinToString(FIELD)
        )
        appendLine(encodeList(progression.appliedRewardKeys.sorted()))
        appendLine(encodeList(progression.completedTrainingProblemIds.sorted()))
        appendLine(
            progression.specializations.entries
                .sortedBy { it.key }
                .joinToString(LIST) { (soldierId, spec) ->
                    "${esc(soldierId)}=${esc(spec.id)}"
                }
        )
        progression.historicalProfiles.forEach { profile ->
            val appearances = profile.appearancesByClass.entries
                .sortedBy { it.key.id }
                .joinToString(LIST) { (cls, appearance) ->
                    "${esc(cls.id)}=${esc(appearance.armorStyle.id)}=${esc(appearance.insigniaVariant)}"
                }
            appendLine(
                listOf(
                    "H",
                    esc(profile.id),
                    esc(profile.name),
                    esc(profile.baseClass.id),
                    esc(profile.startingSquare),
                    encodeList(profile.traits),
                    esc(profile.origin),
                    esc(profile.emblem.id),
                    esc(profile.bioNote),
                    if (profile.isReferenceCharacter) "1" else "0",
                    appearances
                ).joinToString(FIELD)
            )
        }
        progression.titles.forEach { award ->
            appendLine(
                listOf(
                    "T",
                    esc(award.title.id),
                    esc(award.eventId),
                    esc(award.campaignId.orEmpty()),
                    esc(award.rival),
                    award.turn.toString(),
                    esc(award.replayInitialFen),
                    esc(award.replayVariant.name),
                    encodeList(award.replayMoves),
                    esc(award.capturedPieceId.orEmpty()),
                    esc(award.capturedKind?.name.orEmpty()),
                    esc(award.moverId.orEmpty()),
                    esc(award.chronicleText)
                ).joinToString(FIELD)
            )
        }
    }

    fun decode(serialized: String): ArmyProgression {
        val allLines = serialized.split('\n').map { it.trimEnd('\r') }
        require(allLines.isNotEmpty() && allLines.first() == VERSION) {
            "Datos de cuartel corruptos: versión desconocida."
        }
        require(allLines.size >= 5) { "Datos de cuartel incompletos." }
        val lines = allLines
        val resourceFields = lines[1].split(FIELD)
        require(resourceFields.size == 5) { "Recursos de cuartel corruptos." }
        val resources = ResourceAmount(
            gold = resourceFields[0].toIntOrNull()?.takeIf { it >= 0 }
                ?: throw IllegalArgumentException("Oro corrupto: '${resourceFields[0]}'"),
            supplies = resourceFields[1].toIntOrNull()?.takeIf { it >= 0 }
                ?: throw IllegalArgumentException("Provisiones corruptas: '${resourceFields[1]}'"),
            knowledge = resourceFields[2].toIntOrNull()?.takeIf { it >= 0 }
                ?: throw IllegalArgumentException("Conocimiento corrupto: '${resourceFields[2]}'")
        )
        val prepared = when (resourceFields[3]) {
            "1" -> true
            "0" -> false
            else -> throw IllegalArgumentException("Estado de compañía corrupto: '${resourceFields[3]}'")
        }
        val nextRecruit = resourceFields[4].toIntOrNull()?.takeIf { it >= 1 }
            ?: throw IllegalArgumentException("Contador de reclutas corrupto: '${resourceFields[4]}'")

        val appliedKeys = decodeList(lines[2]).toSet()
        val completedTraining = decodeList(lines[3]).toSet()
        val specializations = if (lines[4].isBlank()) {
            emptyMap()
        } else {
            lines[4].split(LIST).filter { it.isNotBlank() }.associate { entry ->
                val parts = entry.split('=', limit = 2)
                require(parts.size == 2) { "Especialización corrupta: '$entry'" }
                val soldierId = unesc(parts[0])
                val spec = SoldierSpecialization.fromId(unesc(parts[1]))
                    ?: throw IllegalArgumentException("Especialización desconocida: '${unesc(parts[1])}'")
                soldierId to spec
            }
        }

        val historical = mutableListOf<SoldierProfile>()
        val titles = mutableListOf<TitleAward>()
        lines.drop(5).forEach { line ->
            if (line.isBlank()) return@forEach
            val fields = line.split(FIELD)
            when (fields.first()) {
                "H" -> {
                    require(fields.size == 11) { "Perfil histórico corrupto: '$line'" }
                    val baseClass = SoldierClass.entries.firstOrNull { it.id == unesc(fields[3]) }
                        ?: throw IllegalArgumentException("Clase histórica corrupta: '${fields[3]}'")
                    val emblem = SoldierEmblem.entries.firstOrNull { it.id == unesc(fields[7]) }
                        ?: throw IllegalArgumentException("Emblema histórico corrupto: '${fields[7]}'")
                    val appearances = if (fields[10].isBlank()) {
                        emptyMap()
                    } else {
                        fields[10].split(LIST).filter { it.isNotBlank() }.associate { entry ->
                            val parts = entry.split('=')
                            require(parts.size == 3) { "Apariencia histórica corrupta: '$entry'" }
                            val cls = SoldierClass.entries.firstOrNull { it.id == unesc(parts[0]) }
                                ?: throw IllegalArgumentException("Clase de apariencia corrupta: '${parts[0]}'")
                            val armor = ArmorStyle.entries.firstOrNull { it.id == unesc(parts[1]) }
                                ?: throw IllegalArgumentException("Armadura corrupta: '${parts[1]}'")
                            cls to SoldierAppearance(
                                armorStyle = armor,
                                insigniaVariant = unesc(parts[2])
                            )
                        }
                    }
                    historical += SoldierProfile(
                        id = unesc(fields[1]),
                        name = unesc(fields[2]),
                        baseClass = baseClass,
                        startingSquare = unesc(fields[4]),
                        traits = decodeList(fields[5]),
                        origin = unesc(fields[6]),
                        emblem = emblem,
                        bioNote = unesc(fields[8]),
                        isReferenceCharacter = fields[9] == "1",
                        appearancesByClass = appearances.ifEmpty {
                            mapOf(baseClass to SoldierAppearance(ArmorStyle.CAMPANA))
                        }
                    )
                }
                "T" -> {
                    require(fields.size == 13) { "Título corrupto: '$line'" }
                    val title = TitleId.fromId(unesc(fields[1]))
                        ?: throw IllegalArgumentException("Título desconocido: '${fields[1]}'")
                    val turn = fields[5].toIntOrNull()?.takeIf { it >= 0 }
                        ?: throw IllegalArgumentException("Turno corrupto: '${fields[5]}'")
                    val variant = GameVariant.entries.firstOrNull { it.name == unesc(fields[7]) }
                        ?: throw IllegalArgumentException("Variante corrupta: '${fields[7]}'")
                    val capturedKind = fields[10].ifBlank { null }?.let { raw ->
                        PieceKind.entries.firstOrNull { it.name == unesc(raw) }
                            ?: throw IllegalArgumentException("Pieza capturada corrupta: '$raw'")
                    }
                    titles += TitleAward(
                        title = title,
                        eventId = unesc(fields[2]),
                        campaignId = fields[3].ifBlank { null }?.let(::unesc),
                        rival = unesc(fields[4]),
                        turn = turn,
                        replayInitialFen = unesc(fields[6]),
                        replayVariant = variant,
                        replayMoves = decodeList(fields[8]),
                        capturedPieceId = fields[9].ifBlank { null }?.let(::unesc),
                        capturedKind = capturedKind,
                        moverId = fields[11].ifBlank { null }?.let(::unesc),
                        chronicleText = unesc(fields[12])
                    )
                }
                else -> throw IllegalArgumentException("Línea de cuartel desconocida: '${fields.first()}'")
            }
        }
        val progression = ArmyProgression(
            resources = resources,
            historicalProfiles = historical,
            titles = titles,
            completedTrainingProblemIds = completedTraining,
            specializations = specializations,
            appliedRewardKeys = appliedKeys,
            nextRecruitNumber = nextRecruit,
            companyPrepared = prepared
        )
        val errors = ProgressionEngine.validateProgression(progression)
        require(errors.isEmpty()) { errors.joinToString(" ") }
        return progression
    }

    private fun encodeList(items: List<String>): String =
        items.joinToString(LIST) { esc(it) }

    private fun decodeList(serialized: String): List<String> =
        if (serialized.isBlank()) emptyList()
        else serialized.split(LIST).map(::unesc)

    private fun esc(value: String): String = buildString {
        for (ch in value) {
            when (ch) {
                '\\' -> append("\\\\")
                '|' -> append("\\p")
                ';' -> append("\\s")
                '=' -> append("\\e")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                else -> append(ch)
            }
        }
    }

    private fun unesc(value: String): String = buildString {
        var index = 0
        while (index < value.length) {
            val ch = value[index]
            if (ch != '\\') {
                append(ch)
                index++
                continue
            }
            require(index + 1 < value.length) { "Secuencia de escape incompleta." }
            when (val next = value[index + 1]) {
                '\\' -> append('\\')
                'p' -> append('|')
                's' -> append(';')
                'e' -> append('=')
                'n' -> append('\n')
                'r' -> append('\r')
                else -> throw IllegalArgumentException("Secuencia de escape desconocida: \\$next")
            }
            index += 2
        }
    }
}
