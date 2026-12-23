package com.ajedrezrpg.shared.domain.army

/**
 * Órdenes disponibles en el reino.
 */
enum class SoldierOrder(
    val id: String,
    val shortName: String,
    val displayName: String,
    val shortDescription: String
) {
    ONICE(
        id = "onice",
        shortName = "Ónice",
        displayName = "Vigilia de Ónice",
        shortDescription = "Acero negro, plumas recortadas y creciente plateada"
    ),
    ALBA(
        id = "alba",
        shortName = "Alba",
        displayName = "Caballeros del Alba",
        shortDescription = "Marfil, oro, paño azul y disco solar"
    ),
    RAIZ(
        id = "raiz",
        shortName = "Raíz",
        displayName = "Guardia de la Raíz",
        shortDescription = "Cuero, cobre y hojas escalonadas"
    ),
    ASTROLABIO(
        id = "astro",
        shortName = "Astrolabio",
        displayName = "Jinetes del Astrolabio",
        shortDescription = "Bronce, índigo y estrella de ocho puntas"
    )
}

/**
 * Las seis clases de soldados del tablero de ajedrez.
 */
enum class SoldierClass(
    val id: String,
    val chessName: String,
    val soldierTitle: String,
    val roleSummary: String
) {
    PAWN(
        id = "raso",
        chessName = "Peón",
        soldierTitle = "Soldado raso",
        roleSummary = "Escudo redondo pequeño y equipo sencillo"
    ),
    KNIGHT(
        id = "jinete",
        chessName = "Caballo",
        soldierTitle = "Caballero montado",
        roleSummary = "Montura completa con salto en L"
    ),
    ROOK(
        id = "pesado",
        chessName = "Torre",
        soldierTitle = "Guardia superpesado",
        roleSummary = "Hombrera ancha y escudo rectangular de cuerpo entero"
    ),
    BISHOP(
        id = "lancero",
        chessName = "Alfil",
        soldierTitle = "Lancero",
        roleSummary = "Silueta esbelta con asta larga y punta clara"
    ),
    QUEEN(
        id = "reina",
        chessName = "Dama",
        soldierTitle = "Reina estratega",
        roleSummary = "Diadema de pico largo y manto abierto"
    ),
    KING(
        id = "rey",
        chessName = "Rey",
        soldierTitle = "Rey comandante",
        roleSummary = "Corona ancha y bastón de mando"
    )
}

/**
 * Estilo de armadura inicial en el muestrario.
 */
enum class ArmorStyle(
    val id: String,
    val displayName: String
) {
    CAMPANA("campana", "Campaña"),
    GALA("gala", "Gala")
}

/**
 * Identificador lógico de un candidato de sprite en el muestrario de Fase 0.
 */
data class SoldierSpriteSpec(
    val order: SoldierOrder,
    val soldierClass: SoldierClass,
    val armorStyle: ArmorStyle
) {
    val resourceId: String
        get() = "${order.id}_${soldierClass.id}_${armorStyle.id}"

    val accessibleDescription: String
        get() = "${soldierClass.soldierTitle} (${soldierClass.chessName}), ${order.displayName}, equipo de ${armorStyle.displayName.lowercase()}"
}
