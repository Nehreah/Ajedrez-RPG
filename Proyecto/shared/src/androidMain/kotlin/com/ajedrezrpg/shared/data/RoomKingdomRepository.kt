package com.ajedrezrpg.shared.data

import com.ajedrezrpg.shared.domain.army.ArmorStyle
import com.ajedrezrpg.shared.domain.army.ArmyFactory
import com.ajedrezrpg.shared.domain.army.KingdomProfile
import com.ajedrezrpg.shared.domain.army.KingdomRepository
import com.ajedrezrpg.shared.domain.army.SoldierAppearance
import com.ajedrezrpg.shared.domain.army.SoldierClass
import com.ajedrezrpg.shared.domain.army.SoldierEmblem
import com.ajedrezrpg.shared.domain.army.SoldierOrder
import com.ajedrezrpg.shared.domain.army.SoldierProfile

/**
 * Implementación Room de [KingdomRepository] para Android.
 * Guarda el reino, los 16 soldados y sus apariencias por clase en transacciones atómicas.
 */
class RoomKingdomRepository(
    private val dao: KingdomDao
) : KingdomRepository {

    override suspend fun loadKingdom(): KingdomProfile? {
        val kingdomEntity = dao.getKingdom() ?: return null
        val soldierEntities = dao.getSoldiers(kingdomEntity.id)
        if (soldierEntities.isEmpty()) return null

        val appearancesBySoldier = dao.getAppearancesForKingdom(kingdomEntity.id)
            .groupBy { it.soldierId }

        val order = SoldierOrder.entries.firstOrNull { it.id == kingdomEntity.orderId }
            ?: SoldierOrder.ONICE

        val soldiers = soldierEntities.map { entity ->
            val baseClass = SoldierClass.entries.firstOrNull { it.id == entity.baseClassId }
                ?: SoldierClass.PAWN
            val emblem = SoldierEmblem.entries.firstOrNull { it.id == entity.emblemId }
                ?: SoldierEmblem.SHIELD
            val savedAppearances = appearancesBySoldier[entity.id]
                .orEmpty()
                .mapNotNull { row ->
                    val cls = SoldierClass.entries.firstOrNull { it.id == row.soldierClassId }
                        ?: return@mapNotNull null
                    val armor = ArmorStyle.entries.firstOrNull { it.id == row.armorStyleId }
                        ?: ArmorStyle.CAMPANA
                    cls to SoldierAppearance(
                        armorStyle = armor,
                        insigniaVariant = row.insigniaVariant
                    )
                }
                .toMap()
                .ifEmpty { mapOf(baseClass to SoldierAppearance(ArmorStyle.CAMPANA)) }

            SoldierProfile(
                id = entity.id,
                name = entity.name,
                baseClass = baseClass,
                startingSquare = entity.startingSquare,
                traits = entity.traitsSerialized
                    .split(TRAIT_SEPARATOR)
                    .map { it.trim() }
                    .filter { it.isNotEmpty() },
                origin = entity.origin,
                emblem = emblem,
                bioNote = entity.bioNote,
                isReferenceCharacter = entity.isReferenceCharacter,
                appearancesByClass = savedAppearances
            )
        }

        return KingdomProfile(
            id = kingdomEntity.id,
            name = kingdomEntity.name,
            order = order,
            foundedAtEpochMs = kingdomEntity.foundedAtEpochMs,
            soldiers = soldiers
        )
    }

    override suspend fun saveKingdom(kingdom: KingdomProfile) {
        val errors = ArmyFactory.validateRoster(kingdom.soldiers)
        require(errors.isEmpty()) {
            "Plantilla de reino inválida: ${errors.joinToString(" ")}"
        }
        val kingdomEntity = KingdomEntity(
            id = kingdom.id,
            name = kingdom.name,
            orderId = kingdom.order.id,
            foundedAtEpochMs = kingdom.foundedAtEpochMs
        )
        val soldierEntities = kingdom.soldiers.mapIndexed { index, soldier ->
            SoldierEntity(
                id = soldier.id,
                kingdomId = kingdom.id,
                name = soldier.name,
                baseClassId = soldier.baseClass.id,
                startingSquare = soldier.startingSquare,
                traitsSerialized = soldier.traits.joinToString(TRAIT_SEPARATOR),
                origin = soldier.origin,
                emblemId = soldier.emblem.id,
                bioNote = soldier.bioNote,
                isReferenceCharacter = soldier.isReferenceCharacter,
                sortOrder = index
            )
        }
        val appearanceEntities = kingdom.soldiers.flatMap { soldier ->
            soldier.appearancesByClass.map { (soldierClass, appearance) ->
                SoldierAppearanceEntity(
                    soldierId = soldier.id,
                    soldierClassId = soldierClass.id,
                    armorStyleId = appearance.armorStyle.id,
                    insigniaVariant = appearance.insigniaVariant
                )
            }
        }
        dao.replaceKingdomAtomically(kingdomEntity, soldierEntities, appearanceEntities)
    }

    override suspend fun updateOrder(order: SoldierOrder): KingdomProfile? {
        val existing = dao.getKingdom() ?: return null
        dao.updateOrder(existing.id, order.id)
        return loadKingdom()
    }

    override suspend fun renameSoldier(soldierId: String, newName: String): KingdomProfile? {
        val trimmed = newName.trim()
        require(trimmed.isNotEmpty()) { "El nombre del soldado no puede estar vacío." }
        dao.renameSoldier(soldierId, trimmed)
        return loadKingdom()
    }

    override suspend fun updateSoldierAppearance(
        soldierId: String,
        soldierClass: SoldierClass,
        appearance: SoldierAppearance
    ): KingdomProfile? {
        dao.upsertAppearance(
            SoldierAppearanceEntity(
                soldierId = soldierId,
                soldierClassId = soldierClass.id,
                armorStyleId = appearance.armorStyle.id,
                insigniaVariant = appearance.insigniaVariant
            )
        )
        return loadKingdom()
    }

    override suspend fun clear() {
        dao.deleteAllKingdoms()
    }

    private companion object {
        const val TRAIT_SEPARATOR = "|"
    }
}
