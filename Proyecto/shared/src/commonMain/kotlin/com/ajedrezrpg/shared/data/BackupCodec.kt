package com.ajedrezrpg.shared.data

import com.ajedrezrpg.shared.domain.army.ArmorStyle
import com.ajedrezrpg.shared.domain.army.ArmyFactory
import com.ajedrezrpg.shared.domain.army.KingdomProfile
import com.ajedrezrpg.shared.domain.army.PreferencesState
import com.ajedrezrpg.shared.domain.army.SoldierAppearance
import com.ajedrezrpg.shared.domain.army.SoldierClass
import com.ajedrezrpg.shared.domain.army.SoldierEmblem
import com.ajedrezrpg.shared.domain.army.SoldierOrder
import com.ajedrezrpg.shared.domain.army.SoldierProfile

/**
 * Copia de seguridad local versionada (Fase 9).
 *
 * Incluye reino, los 16 soldados con sus apariencias por clase y preferencias locales.
 * Se valida íntegramente antes de permitir cualquier restauración para nunca
 * sobrescribir datos válidos con una copia corrupta o incompleta.
 */
data class BackupSnapshot(
    val formatVersion: Int,
    val kingdom: KingdomProfile,
    val preferences: PreferencesState
)

sealed interface BackupRestoreResult {
    data class Valid(val snapshot: BackupSnapshot) : BackupRestoreResult
    data class Invalid(val errors: List<String>) : BackupRestoreResult
}

object BackupCodec {
    const val CURRENT_VERSION = 1
    const val MAX_BACKUP_BYTES = 128 * 1024
    private const val HEADER = "AJEDREZ_RPG_BACKUP"
    private const val LINE_SEP = "\n"

    fun encode(kingdom: KingdomProfile, preferences: PreferencesState): String {
        val rosterErrors = ArmyFactory.validateRoster(kingdom.soldiers)
        require(rosterErrors.isEmpty()) {
            "No se puede exportar una plantilla inválida: ${rosterErrors.joinToString(" ")}"
        }
        return buildString {
            append(HEADER).append('|').append(CURRENT_VERSION).append(LINE_SEP)
            append("K").append('|')
                .append(esc(kingdom.id)).append('|')
                .append(esc(kingdom.name)).append('|')
                .append(kingdom.order.id).append('|')
                .append(kingdom.foundedAtEpochMs).append(LINE_SEP)
            append("P").append('|')
                .append(preferences.darkTheme).append('|')
                .append(preferences.reducedMotion).append('|')
                .append(preferences.highContrast).append('|')
                .append(preferences.sfxVolume.coerceIn(0, 100)).append('|')
                .append(preferences.musicVolume.coerceIn(0, 100)).append(LINE_SEP)
            for (soldier in kingdom.soldiers) {
                val traits = soldier.traits.joinToString(",") { esc(it) }
                val apps = soldier.appearancesByClass.entries.joinToString(";") { (cls, app) ->
                    "${cls.id}:${app.armorStyle.id}:${esc(app.insigniaVariant)}"
                }
                append("S").append('|')
                    .append(esc(soldier.id)).append('|')
                    .append(esc(soldier.name)).append('|')
                    .append(soldier.baseClass.id).append('|')
                    .append(soldier.startingSquare).append('|')
                    .append(traits).append('|')
                    .append(esc(soldier.origin)).append('|')
                    .append(soldier.emblem.id).append('|')
                    .append(esc(soldier.bioNote)).append('|')
                    .append(soldier.isReferenceCharacter).append('|')
                    .append(apps)
                    .append(LINE_SEP)
            }
        }
    }

    /**
     * Valida y decodifica una copia antes de reemplazar cualquier dato existente.
     */
    fun decodeAndValidate(raw: String): BackupRestoreResult {
        if (raw.encodeToByteArray().size > MAX_BACKUP_BYTES) {
            return BackupRestoreResult.Invalid(listOf("La copia supera el tamaño máximo permitido."))
        }
        val lines = raw.lineSequence()
            .map { it.trimEnd('\r') }
            .filter { it.isNotBlank() }
            .toList()
        if (lines.isEmpty()) {
            return BackupRestoreResult.Invalid(listOf("La copia está vacía."))
        }

        val headerParts = lines.first().split('|')
        if (headerParts.size != 2 || headerParts[0] != HEADER) {
            return BackupRestoreResult.Invalid(listOf("Cabecera de copia desconocida."))
        }
        val version = headerParts[1].toIntOrNull()
            ?: return BackupRestoreResult.Invalid(listOf("Versión de copia inválida."))
        if (version != CURRENT_VERSION) {
            return BackupRestoreResult.Invalid(listOf("Versión de copia no soportada: $version."))
        }

        val errors = mutableListOf<String>()
        var kingdom: KingdomProfile? = null
        var preferences: PreferencesState? = null
        val soldiers = mutableListOf<SoldierProfile>()

        for (line in lines.drop(1)) {
            val parts = line.split('|')
            when (parts.firstOrNull()) {
                "K" -> {
                    if (parts.size != 5) {
                        errors += "Registro de reino malformado."
                    } else {
                        val order = SoldierOrder.entries.firstOrNull { it.id == parts[3] }
                        val founded = parts[4].toLongOrNull()
                        val name = unesc(parts[2]).trim()
                        val id = unesc(parts[1]).trim()
                        if (order == null) errors += "Orden desconocida: ${parts[3]}."
                        if (founded == null) errors += "Fecha de fundación inválida."
                        if (id.isEmpty() || name.isEmpty()) errors += "Reino sin ID o nombre."
                        if (order != null && founded != null && id.isNotEmpty() && name.isNotEmpty()) {
                            kingdom = KingdomProfile(id, name, order, founded, emptyList())
                        }
                    }
                }
                "P" -> {
                    if (parts.size != 6) {
                        errors += "Registro de preferencias malformado."
                    } else {
                        val dark = parts[1].toBooleanStrictOrNull()
                        val reduced = parts[2].toBooleanStrictOrNull()
                        val contrast = parts[3].toBooleanStrictOrNull()
                        val sfx = parts[4].toIntOrNull()?.takeIf { it in 0..100 }
                        val music = parts[5].toIntOrNull()?.takeIf { it in 0..100 }
                        if (dark == null || reduced == null || contrast == null || sfx == null || music == null) {
                            errors += "Valores de preferencias inválidos."
                        } else {
                            preferences = PreferencesState(dark, reduced, contrast, sfx, music)
                        }
                    }
                }
                "S" -> {
                    if (parts.size != 11) {
                        errors += "Registro de soldado malformado."
                    } else {
                        val cls = SoldierClass.entries.firstOrNull { it.id == parts[3] }
                        val emblem = SoldierEmblem.entries.firstOrNull { it.id == parts[7] }
                        val isRef = parts[9].toBooleanStrictOrNull()
                        if (cls == null || emblem == null || isRef == null) {
                            errors += "Datos de soldado inválidos en ${parts[1]}."
                        } else {
                            val appearances = parseAppearances(parts[10], cls)
                            soldiers += SoldierProfile(
                                id = unesc(parts[1]),
                                name = unesc(parts[2]),
                                baseClass = cls,
                                startingSquare = parts[4],
                                traits = parts[5].split(',').filter { it.isNotEmpty() }.map(::unesc),
                                origin = unesc(parts[6]),
                                emblem = emblem,
                                bioNote = unesc(parts[8]),
                                isReferenceCharacter = isRef,
                                appearancesByClass = appearances
                            )
                        }
                    }
                }
                else -> errors += "Tipo de registro no permitido: ${parts.firstOrNull()}."
            }
        }

        if (kingdom == null) errors += "Falta el registro del reino."
        if (preferences == null) errors += "Faltan las preferencias locales."
        errors += ArmyFactory.validateRoster(soldiers)

        return if (errors.isEmpty()) {
            BackupRestoreResult.Valid(
                BackupSnapshot(
                    formatVersion = version,
                    kingdom = kingdom!!.copy(soldiers = soldiers),
                    preferences = preferences!!
                )
            )
        } else {
            BackupRestoreResult.Invalid(errors)
        }
    }

    private fun parseAppearances(
        raw: String,
        fallbackClass: SoldierClass
    ): Map<SoldierClass, SoldierAppearance> {
        val parsed = raw.split(';')
            .filter { it.isNotBlank() }
            .mapNotNull { entry ->
                val p = entry.split(':')
                if (p.size != 3) return@mapNotNull null
                val cls = SoldierClass.entries.firstOrNull { it.id == p[0] } ?: return@mapNotNull null
                val armor = ArmorStyle.entries.firstOrNull { it.id == p[1] } ?: return@mapNotNull null
                cls to SoldierAppearance(armor, unesc(p[2]))
            }
            .toMap()
        return parsed.ifEmpty { mapOf(fallbackClass to SoldierAppearance(ArmorStyle.CAMPANA)) }
    }

    private fun esc(value: String): String =
        value
            .replace("%", "%25")
            .replace("|", "%7C")
            .replace("\n", "%0A")
            .replace("\r", "%0D")
            .replace(";", "%3B")
            .replace(":", "%3A")
            .replace(",", "%2C")

    private fun unesc(value: String): String =
        value
            .replace("%2C", ",")
            .replace("%3A", ":")
            .replace("%3B", ";")
            .replace("%0D", "\r")
            .replace("%0A", "\n")
            .replace("%7C", "|")
            .replace("%25", "%")
}
