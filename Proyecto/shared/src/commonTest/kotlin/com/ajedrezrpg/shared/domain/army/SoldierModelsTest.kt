package com.ajedrezrpg.shared.domain.army

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SoldierModelsTest {

    @Test
    fun catalogoContieneLas48CombinacionesSinDuplicados() {
        val specs = SoldierOrder.entries.flatMap { order ->
            SoldierClass.entries.flatMap { soldierClass ->
                ArmorStyle.entries.map { armor ->
                    SoldierSpriteSpec(order, soldierClass, armor)
                }
            }
        }

        assertEquals(48, specs.size)
        assertEquals(48, specs.map { it.resourceId }.toSet().size)
        assertEquals(4, SoldierOrder.entries.size)
        assertEquals(6, SoldierClass.entries.size)
        assertEquals(2, ArmorStyle.entries.size)
    }

    @Test
    fun identificadorDeRecursoSigueConvencionOrdenClaseArmadura() {
        val spec = SoldierSpriteSpec(
            order = SoldierOrder.ASTROLABIO,
            soldierClass = SoldierClass.KNIGHT,
            armorStyle = ArmorStyle.GALA
        )

        assertEquals("astro_jinete_gala", spec.resourceId)
    }

    @Test
    fun descripcionAccesibleDistingueClaseAjedrezOrdenYArmadura() {
        val spec = SoldierSpriteSpec(
            order = SoldierOrder.ALBA,
            soldierClass = SoldierClass.ROOK,
            armorStyle = ArmorStyle.CAMPANA
        )
        val description = spec.accessibleDescription

        for (fragment in listOf("Guardia superpesado", "Torre", "Caballeros del Alba", "campaña")) {
            assertTrue(
                description.contains(fragment, ignoreCase = true),
                "La descripción '$description' debería contener '$fragment'"
            )
        }
    }

    @Test
    fun cadaClaseTieneNombreDeAjedrezYTituloDeSoldadoPropios() {
        assertEquals(6, SoldierClass.entries.map { it.chessName }.toSet().size)
        assertEquals(6, SoldierClass.entries.map { it.soldierTitle }.toSet().size)
        assertEquals(6, SoldierClass.entries.map { it.id }.toSet().size)
    }

    @Test
    fun nombresCortosDeOrdenSonUnicos() {
        val shortNames = SoldierOrder.entries.map { it.shortName }
        assertEquals(shortNames.size, shortNames.toSet().size)
        assertTrue(shortNames.none { it.isBlank() })
    }
}
