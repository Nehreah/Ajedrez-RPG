package com.ajedrezrpg.shared.domain.army

/**
 * Emblemas heráldicos individuales que identifican a cada soldado.
 */
enum class SoldierEmblem(
    val id: String,
    val displayName: String,
    val shortCode: String
) {
    CRESCENT("creciente", "Creciente", "CR"),
    SUN("sol", "Disco solar", "SL"),
    LEAF("hoja", "Hoja", "HJ"),
    STAR("estrella", "Estrella", "ES"),
    SHIELD("escudo", "Escudo", "EC"),
    LANCE("lanza", "Punta de lanza", "LZ"),
    MOUNT("montura", "Herradura", "HR"),
    TOWER("torreon", "Torreón", "TR"),
    CROWN("corona", "Corona", "CO"),
    DIADEM("diadema", "Diadema", "DI"),
    COMPASS("brujula", "Brújula", "BR"),
    KEY("llave", "Llave", "LL")
}

/**
 * Ranuras de equipo planificadas. En Fase 1 se cambian conjuntos completos
 * (campaña y gala); las piezas por separado se desbloquean tras validar
 * compatibilidad fotograma a fotograma.
 */
enum class EquipmentSlot(
    val id: String,
    val displayName: String,
    val availableInPhase1: Boolean,
    val allowedClasses: Set<SoldierClass>? = null,
    val lockedReason: String
) {
    HELMET(
        id = "casco",
        displayName = "Casco",
        availableInPhase1 = false,
        lockedReason = "Pendiente de validar compatibilidad de silueta por clase."
    ),
    CHEST(
        id = "peto",
        displayName = "Peto",
        availableInPhase1 = false,
        lockedReason = "Pendiente de validar capas sobre los fotogramas base."
    ),
    CAPE(
        id = "capa",
        displayName = "Capa",
        availableInPhase1 = false,
        lockedReason = "Pendiente de validar superposición en reposo y captura."
    ),
    INSIGNIA(
        id = "insignia",
        displayName = "Insignia",
        availableInPhase1 = false,
        lockedReason = "Se desbloqueará con hazañas verificables de campaña."
    ),
    CAPARISON(
        id = "gualdrapa",
        displayName = "Gualdrapa",
        availableInPhase1 = false,
        allowedClasses = setOf(SoldierClass.KNIGHT),
        lockedReason = "Reservada exclusivamente para el Caballero montado (Caballo)."
    ),
    GREAT_BLAZON(
        id = "blason_grande",
        displayName = "Blasón grande",
        availableInPhase1 = false,
        allowedClasses = setOf(SoldierClass.ROOK),
        lockedReason = "Reservado exclusivamente para el Guardia superpesado (Torre)."
    );

    fun isCompatibleWith(soldierClass: SoldierClass): Boolean =
        allowedClasses == null || soldierClass in allowedClasses

    fun statusDescription(soldierClass: SoldierClass): String =
        if (!isCompatibleWith(soldierClass)) {
            "Incompatible con ${soldierClass.soldierTitle}. $lockedReason"
        } else if (!availableInPhase1) {
            "Próximamente · $lockedReason"
        } else {
            "Disponible"
        }
}

/**
 * Apariencia cosmética guardada por soldado y clase.
 * No afecta reglas, alcance, capturas, turnos ni comportamiento de la IA.
 */
data class SoldierAppearance(
    val armorStyle: ArmorStyle = ArmorStyle.CAMPANA,
    val insigniaVariant: String = "base"
)

/**
 * Registro persistente de un soldado del reino.
 */
data class SoldierProfile(
    val id: String,
    val name: String,
    val baseClass: SoldierClass,
    val startingSquare: String,
    val traits: List<String>,
    val origin: String,
    val emblem: SoldierEmblem,
    val bioNote: String,
    val isReferenceCharacter: Boolean = false,
    val appearancesByClass: Map<SoldierClass, SoldierAppearance> = mapOf(
        baseClass to SoldierAppearance(ArmorStyle.CAMPANA)
    )
) {
    /**
     * Resuelve la apariencia para la clase indicada.
     * Si no existe una variante guardada para esa clase (por ejemplo, tras promoción),
     * recurre al conjunto base de campaña sin borrar las preferencias de otras clases.
     */
    fun appearanceFor(soldierClass: SoldierClass): SoldierAppearance =
        appearancesByClass[soldierClass] ?: SoldierAppearance(ArmorStyle.CAMPANA)

    fun hasSavedAppearanceFor(soldierClass: SoldierClass): Boolean =
        appearancesByClass.containsKey(soldierClass)

    fun withAppearance(
        soldierClass: SoldierClass,
        appearance: SoldierAppearance
    ): SoldierProfile = copy(
        appearancesByClass = appearancesByClass + (soldierClass to appearance)
    )

    fun withName(newName: String): SoldierProfile {
        val trimmed = newName.trim()
        require(trimmed.isNotEmpty()) { "El nombre del soldado no puede estar vacío." }
        return copy(name = trimmed)
    }

    fun spriteSpecFor(
        order: SoldierOrder,
        soldierClass: SoldierClass = baseClass
    ): SoldierSpriteSpec = SoldierSpriteSpec(
        order = order,
        soldierClass = soldierClass,
        armorStyle = appearanceFor(soldierClass).armorStyle
    )
}

/**
 * Reino fundado por la persona jugadora y su plantilla de 16 soldados.
 */
data class KingdomProfile(
    val id: String,
    val name: String,
    val order: SoldierOrder,
    val foundedAtEpochMs: Long,
    val soldiers: List<SoldierProfile>
) {
    fun soldierById(soldierId: String): SoldierProfile? =
        soldiers.firstOrNull { it.id == soldierId }

    fun updateOrder(newOrder: SoldierOrder): KingdomProfile =
        copy(order = newOrder)

    fun renameSoldier(soldierId: String, newName: String): KingdomProfile {
        require(soldiers.any { it.id == soldierId }) { "Soldado no encontrado: $soldierId" }
        return copy(
            soldiers = soldiers.map { soldier ->
                if (soldier.id == soldierId) soldier.withName(newName) else soldier
            }
        )
    }

    fun updateSoldierAppearance(
        soldierId: String,
        soldierClass: SoldierClass,
        appearance: SoldierAppearance
    ): KingdomProfile {
        require(soldiers.any { it.id == soldierId }) { "Soldado no encontrado: $soldierId" }
        return copy(
            soldiers = soldiers.map { soldier ->
                if (soldier.id == soldierId) {
                    soldier.withAppearance(soldierClass, appearance)
                } else {
                    soldier
                }
            }
        )
    }
}

/**
 * Generador determinista y validador de la plantilla inicial de 16 soldados.
 */
object ArmyFactory {
    const val DEFAULT_KINGDOM_ID = "kingdom_main"
    const val MARA_ID = "pawn_e2"
    const val MAX_KINGDOM_NAME_LENGTH = 28
    const val MAX_SOLDIER_NAME_LENGTH = 22

    val suggestedKingdomNames: List<String> = listOf(
        "Nébrya",
        "Solen",
        "Valverde",
        "Almenara",
        "Brumaire"
    )

    val expectedClassCounts: Map<SoldierClass, Int> = mapOf(
        SoldierClass.PAWN to 8,
        SoldierClass.KNIGHT to 2,
        SoldierClass.ROOK to 2,
        SoldierClass.BISHOP to 2,
        SoldierClass.QUEEN to 1,
        SoldierClass.KING to 1
    )

    fun createKingdom(
        name: String,
        order: SoldierOrder,
        foundedAtEpochMs: Long = 0L,
        id: String = DEFAULT_KINGDOM_ID
    ): KingdomProfile {
        val cleanName = name.trim().ifEmpty { suggestedKingdomNames.first() }
            .take(MAX_KINGDOM_NAME_LENGTH)
        return KingdomProfile(
            id = id,
            name = cleanName,
            order = order,
            foundedAtEpochMs = foundedAtEpochMs,
            soldiers = createInitialRoster()
        )
    }

    fun createInitialRoster(): List<SoldierProfile> = listOf(
        // Primera fila (oficiales)
        soldier(
            id = "king_e1",
            name = "Alder",
            baseClass = SoldierClass.KING,
            square = "e1",
            traits = listOf("Sereno", "Protector"),
            origin = "Ciudadela del Norte",
            emblem = SoldierEmblem.CROWN,
            bio = "Guía la formación desde el centro y recuerda el nombre de cada recluta."
        ),
        soldier(
            id = "queen_d1",
            name = "Iria",
            baseClass = SoldierClass.QUEEN,
            square = "d1",
            traits = listOf("Estratega", "Resuelta"),
            origin = "Puente de Cal",
            emblem = SoldierEmblem.DIADEM,
            bio = "Lee los huecos del tablero antes que el resto y ordena las cargas."
        ),
        soldier(
            id = "rook_a1",
            name = "Bram",
            baseClass = SoldierClass.ROOK,
            square = "a1",
            traits = listOf("Firme", "Paciente"),
            origin = "Canteras Bajas",
            emblem = SoldierEmblem.TOWER,
            bio = "Sostiene el flanco izquierdo con escudo rectangular de cuerpo entero."
        ),
        soldier(
            id = "rook_h1",
            name = "Tessa",
            baseClass = SoldierClass.ROOK,
            square = "h1",
            traits = listOf("Precisa", "Leal"),
            origin = "Torre del Farol",
            emblem = SoldierEmblem.TOWER,
            bio = "Vigila las columnas abiertas y coordina el enroque con Alder."
        ),
        soldier(
            id = "bishop_c1",
            name = "Nilo",
            baseClass = SoldierClass.BISHOP,
            square = "c1",
            traits = listOf("Observador", "Ágil"),
            origin = "Claustro Gris",
            emblem = SoldierEmblem.LANCE,
            bio = "Controla las diagonales oscuras con su asta larga equilibrada."
        ),
        soldier(
            id = "bishop_f1",
            name = "Sora",
            baseClass = SoldierClass.BISHOP,
            square = "f1",
            traits = listOf("Directa", "Valiente"),
            origin = "Mirador del Alba",
            emblem = SoldierEmblem.LANCE,
            bio = "Cubre las líneas claras y protege el avance del centro."
        ),
        soldier(
            id = "knight_b1",
            name = "Gael",
            baseClass = SoldierClass.KNIGHT,
            square = "b1",
            traits = listOf("Audaz", "Impulsivo"),
            origin = "Prados de Ceniza",
            emblem = SoldierEmblem.MOUNT,
            bio = "Conduce a su montura por saltos inesperados tras las líneas enemigas."
        ),
        soldier(
            id = "knight_g1",
            name = "Lina",
            baseClass = SoldierClass.KNIGHT,
            square = "g1",
            traits = listOf("Astuta", "Constante"),
            origin = "Senda de Piedra",
            emblem = SoldierEmblem.MOUNT,
            bio = "Explora flancos cerrados y prepara ataques dobles junto a los lanceros."
        ),
        // Segunda fila (ocho peones)
        soldier(
            id = "pawn_a2",
            name = "Teo",
            baseClass = SoldierClass.PAWN,
            square = "a2",
            traits = listOf("Tenaz", "Callado"),
            origin = "Molino Viejo",
            emblem = SoldierEmblem.SHIELD,
            bio = "Guarda el extremo oeste y avanza paso a paso sin perder la línea."
        ),
        soldier(
            id = "pawn_b2",
            name = "Vera",
            baseClass = SoldierClass.PAWN,
            square = "b2",
            traits = listOf("Prudente", "Fiable"),
            origin = "Aldea del Arroyo",
            emblem = SoldierEmblem.LEAF,
            bio = "Prefiere cubrir a sus compañeros antes que arriesgar un flanco."
        ),
        soldier(
            id = "pawn_c2",
            name = "Roco",
            baseClass = SoldierClass.PAWN,
            square = "c2",
            traits = listOf("Terco", "Bromista"),
            origin = "Herrería Alta",
            emblem = SoldierEmblem.KEY,
            bio = "Mantiene alto el ánimo de la guardia en las marchas largas."
        ),
        soldier(
            id = "pawn_d2",
            name = "Clara",
            baseClass = SoldierClass.PAWN,
            square = "d2",
            traits = listOf("Atenta", "Disciplinada"),
            origin = "Jardín de Pizarra",
            emblem = SoldierEmblem.SUN,
            bio = "Forma el muro central junto a Mara desde el primer turno."
        ),
        soldier(
            id = MARA_ID,
            name = "Mara",
            baseClass = SoldierClass.PAWN,
            square = "e2",
            traits = listOf("Decidida", "Curiosa"),
            origin = "Barrio de los Talleres",
            emblem = SoldierEmblem.CRESCENT,
            bio = "Soldado raso de referencia del reino. Sueña con ganar una insignia en la línea del frente.",
            isReferenceCharacter = true
        ),
        soldier(
            id = "pawn_f2",
            name = "Hugo",
            baseClass = SoldierClass.PAWN,
            square = "f2",
            traits = listOf("Cauteloso", "Servicial"),
            origin = "Ribera Sur",
            emblem = SoldierEmblem.COMPASS,
            bio = "Revisa correas, hebillas y provisiones antes de cada formación."
        ),
        soldier(
            id = "pawn_g2",
            name = "Noa",
            baseClass = SoldierClass.PAWN,
            square = "g2",
            traits = listOf("Rápida", "Curiosa"),
            origin = "Mercado del Viento",
            emblem = SoldierEmblem.STAR,
            bio = "Observa cómo luchan las órdenes rivales para aprender nuevas posturas."
        ),
        soldier(
            id = "pawn_h2",
            name = "Dario",
            baseClass = SoldierClass.PAWN,
            square = "h2",
            traits = listOf("Fiel", "Obstinado"),
            origin = "Puesto del Este",
            emblem = SoldierEmblem.SHIELD,
            bio = "Cierra la fila en el ala derecha y no retrocede ni un paso."
        )
    )

    fun validateRoster(soldiers: List<SoldierProfile>): List<String> {
        val errors = mutableListOf<String>()
        if (soldiers.size != 16) {
            errors += "La plantilla debe tener exactamente 16 soldados (hay ${soldiers.size})."
        }
        val duplicateIds = soldiers.groupingBy { it.id }.eachCount().filterValues { it > 1 }.keys
        if (duplicateIds.isNotEmpty()) {
            errors += "ID de soldado duplicados: ${duplicateIds.joinToString()}."
        }
        val duplicateSquares = soldiers.groupingBy { it.startingSquare }.eachCount().filterValues { it > 1 }.keys
        if (duplicateSquares.isNotEmpty()) {
            errors += "Casillas iniciales duplicadas: ${duplicateSquares.joinToString()}."
        }
        val blankNames = soldiers.filter { it.name.isBlank() }
        if (blankNames.isNotEmpty()) {
            errors += "Hay soldados sin nombre: ${blankNames.joinToString { it.id }}."
        }
        val actualCounts = soldiers.groupingBy { it.baseClass }.eachCount()
        for ((soldierClass, expected) in expectedClassCounts) {
            val actual = actualCounts[soldierClass] ?: 0
            if (actual != expected) {
                errors += "Clase ${soldierClass.chessName}: esperados $expected, encontrados $actual."
            }
        }
        return errors
    }

    private fun soldier(
        id: String,
        name: String,
        baseClass: SoldierClass,
        square: String,
        traits: List<String>,
        origin: String,
        emblem: SoldierEmblem,
        bio: String,
        isReferenceCharacter: Boolean = false
    ): SoldierProfile = SoldierProfile(
        id = id,
        name = name,
        baseClass = baseClass,
        startingSquare = square,
        traits = traits,
        origin = origin,
        emblem = emblem,
        bioNote = bio,
        isReferenceCharacter = isReferenceCharacter,
        appearancesByClass = mapOf(baseClass to SoldierAppearance(ArmorStyle.CAMPANA))
    )
}
