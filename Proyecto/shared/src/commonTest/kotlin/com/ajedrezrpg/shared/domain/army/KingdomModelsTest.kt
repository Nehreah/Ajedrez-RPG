package com.ajedrezrpg.shared.domain.army

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class KingdomModelsTest {

    @Test
    fun plantillaInicialTiene16SoldadosValidosYConteosExactos() {
        val kingdom = ArmyFactory.createKingdom(
            name = "Nébrya",
            order = SoldierOrder.ONICE,
            foundedAtEpochMs = 1000L
        )

        assertEquals("Nébrya", kingdom.name)
        assertEquals(SoldierOrder.ONICE, kingdom.order)
        assertEquals(16, kingdom.soldiers.size)
        assertTrue(ArmyFactory.validateRoster(kingdom.soldiers).isEmpty())

        val counts = kingdom.soldiers.groupingBy { it.baseClass }.eachCount()
        assertEquals(8, counts[SoldierClass.PAWN])
        assertEquals(2, counts[SoldierClass.KNIGHT])
        assertEquals(2, counts[SoldierClass.ROOK])
        assertEquals(2, counts[SoldierClass.BISHOP])
        assertEquals(1, counts[SoldierClass.QUEEN])
        assertEquals(1, counts[SoldierClass.KING])
    }

    @Test
    fun maraExisteEnE2ComoPersonajeDeReferencia() {
        val kingdom = ArmyFactory.createKingdom("Nébrya", SoldierOrder.ONICE)
        val mara = kingdom.soldierById(ArmyFactory.MARA_ID)

        assertNotNull(mara)
        assertEquals("Mara", mara.name)
        assertEquals("e2", mara.startingSquare)
        assertEquals(SoldierClass.PAWN, mara.baseClass)
        assertTrue(mara.isReferenceCharacter)
        assertTrue(mara.traits.isNotEmpty())
        assertTrue(mara.origin.isNotBlank())
    }

    @Test
    fun renombrarSoldadoYCambiarOrdenConservanLos16Id() {
        val initial = ArmyFactory.createKingdom("Nébrya", SoldierOrder.ONICE)
        val originalIds = initial.soldiers.map { it.id }

        val updated = initial
            .renameSoldier("pawn_e2", "Mara la Valiente")
            .renameSoldier("pawn_d2", "Clara del Muro")
            .updateOrder(SoldierOrder.ALBA)

        assertEquals(originalIds, updated.soldiers.map { it.id })
        assertEquals("Mara la Valiente", updated.soldierById("pawn_e2")?.name)
        assertEquals("Clara del Muro", updated.soldierById("pawn_d2")?.name)
        assertEquals(SoldierOrder.ALBA, updated.order)
    }

    @Test
    fun nombreVacioSeRechaza() {
        val kingdom = ArmyFactory.createKingdom("Nébrya", SoldierOrder.ONICE)
        assertFailsWith<IllegalArgumentException> {
            kingdom.renameSoldier("pawn_e2", "   ")
        }
    }

    @Test
    fun aparienciaPorClaseUsaFallbackSinBorrarPreferenciasDeRaso() {
        val mara = ArmyFactory.createKingdom("Nébrya", SoldierOrder.ONICE)
            .soldierById(ArmyFactory.MARA_ID)!!

        val dressed = mara.withAppearance(
            SoldierClass.PAWN,
            SoldierAppearance(armorStyle = ArmorStyle.GALA, insigniaVariant = "base")
        )

        assertEquals(ArmorStyle.GALA, dressed.appearanceFor(SoldierClass.PAWN).armorStyle)
        assertFalse(dressed.hasSavedAppearanceFor(SoldierClass.BISHOP))
        // Fallback a campaña al consultar clase sin variante guardada
        assertEquals(ArmorStyle.CAMPANA, dressed.appearanceFor(SoldierClass.BISHOP).armorStyle)
        // Preferencia original de raso intacta
        assertEquals(ArmorStyle.GALA, dressed.appearanceFor(SoldierClass.PAWN).armorStyle)
    }

    @Test
    fun compatibilidadDeRanurasRestringeGualdrapaYBlasonGrande() {
        assertTrue(EquipmentSlot.CAPARISON.isCompatibleWith(SoldierClass.KNIGHT))
        assertFalse(EquipmentSlot.CAPARISON.isCompatibleWith(SoldierClass.PAWN))
        assertTrue(
            EquipmentSlot.CAPARISON.statusDescription(SoldierClass.PAWN)
                .contains("Caballo", ignoreCase = true)
        )

        assertTrue(EquipmentSlot.GREAT_BLAZON.isCompatibleWith(SoldierClass.ROOK))
        assertFalse(EquipmentSlot.GREAT_BLAZON.isCompatibleWith(SoldierClass.BISHOP))
        assertTrue(
            EquipmentSlot.GREAT_BLAZON.statusDescription(SoldierClass.BISHOP)
                .contains("Torre", ignoreCase = true)
        )
    }

    @Test
    fun validadorDetectaIdsYCasillasDuplicadas() {
        val base = ArmyFactory.createInitialRoster().toMutableList()
        base[1] = base[0]
        val errors = ArmyFactory.validateRoster(base)
        assertTrue(errors.any { it.contains("duplicados", ignoreCase = true) })
        assertTrue(errors.any { it.contains("Casillas", ignoreCase = true) })
    }
}
