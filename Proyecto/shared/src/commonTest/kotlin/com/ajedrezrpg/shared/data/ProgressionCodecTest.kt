package com.ajedrezrpg.shared.data

import com.ajedrezrpg.shared.domain.army.ArmyFactory
import com.ajedrezrpg.shared.domain.army.SoldierOrder
import com.ajedrezrpg.shared.domain.chess.GameVariant
import com.ajedrezrpg.shared.domain.chess.PieceKind
import com.ajedrezrpg.shared.domain.progression.ArmyProgression
import com.ajedrezrpg.shared.domain.progression.ProgressionCatalog
import com.ajedrezrpg.shared.domain.progression.ProgressionEngine
import com.ajedrezrpg.shared.domain.progression.ResourceAmount
import com.ajedrezrpg.shared.domain.progression.SoldierSpecialization
import com.ajedrezrpg.shared.domain.progression.TitleAward
import com.ajedrezrpg.shared.domain.progression.TitleId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ProgressionCodecTest {

    private val kingdom = ArmyFactory.createKingdom("Nébrya", SoldierOrder.ONICE, foundedAtEpochMs = 1L)

    private fun richProgression(): ArmyProgression {
        val base = ProgressionEngine.initialProgression(kingdom, ProgressionCatalog())
            .copy(
                resources = ResourceAmount(gold = 17, supplies = 6, knowledge = 4),
                completedTrainingProblemIds = setOf("training_coronation", "training_pin"),
                specializations = mapOf("pawn_e2" to SoldierSpecialization.TACTICIAN),
                appliedRewardKeys = setOf("chapter:campaign_x:chapter_1", "defeat:campaign_x"),
                nextRecruitNumber = 4,
                companyPrepared = false
            )
        val recruited = ProgressionEngine.recruitSuccessor(
            kingdom = kingdom,
            progression = base,
            slotSoldierId = "pawn_e2",
            campaign = null
        ).value
        assertNotNull(recruited)
        val weirdAward = TitleAward(
            title = TitleId.GIANT_SLAYER,
            eventId = "event|with;separators=and\\slashes",
            campaignId = "campaign|1",
            rival = "Rival; con = signos | y \\ barra",
            turn = 12,
            replayInitialFen = "3q3k/8/8/8/8/8/8/3QK3 w - - 0 1",
            replayVariant = GameVariant.CLASSIC,
            replayMoves = listOf("d1d8"),
            capturedPieceId = "enemy_queen_d8",
            capturedKind = PieceKind.QUEEN,
            moverId = "queen_d1",
            chronicleText = "Línea 1\nLínea | 2; crónica = con \\escape"
        )
        val weirdProfile = recruited.archivedSoldier.copy(
            name = "Nombre|con;raros=signos",
            bioNote = "Biografía\ncon | separadores; y = signos \\ finales"
        )
        return recruited.progression.copy(
            historicalProfiles = listOf(weirdProfile) + recruited.progression.historicalProfiles.drop(1),
            titles = recruited.progression.titles + weirdAward
        )
    }

    @Test
    fun idaYVueltaConservaRecursosMemoriaTitulosYEntrenamiento() {
        val original = richProgression()
        val encoded = ProgressionCodec.encode(original)
        val decoded = ProgressionCodec.decode(encoded)
        assertEquals(original, decoded)
        assertEquals(original.resources, decoded.resources)
        assertEquals(original.historicalProfiles, decoded.historicalProfiles)
        assertEquals(original.titles, decoded.titles)
        assertEquals(original.specializations, decoded.specializations)
        assertEquals(original.completedTrainingProblemIds, decoded.completedTrainingProblemIds)
        assertEquals(original.appliedRewardKeys, decoded.appliedRewardKeys)
        assertEquals(original.nextRecruitNumber, decoded.nextRecruitNumber)
        assertEquals(original.companyPrepared, decoded.companyPrepared)
        assertTrue(decoded.historicalProfiles.first().bioNote.contains("\n"))
        assertTrue(decoded.titleAward(TitleId.GIANT_SLAYER)!!.chronicleText.contains("|"))
        assertTrue(ProgressionEngine.validateProgression(decoded).isEmpty())
    }

    @Test
    fun datosCorruptosSeRechazan() {
        val encoded = ProgressionCodec.encode(richProgression())
        assertFailsWith<IllegalArgumentException> {
            ProgressionCodec.decode("OTRA_VERSION\n1|2|3|1|1")
        }
        val lines = encoded.split('\n').toMutableList()
        lines[1] = "-1|0|0|1|1"
        assertFailsWith<IllegalArgumentException> {
            ProgressionCodec.decode(lines.joinToString("\n"))
        }
        val unknownTitle = encoded.replace("fundador", "titulo_falso")
        assertFailsWith<IllegalArgumentException> {
            ProgressionCodec.decode(unknownTitle)
        }
        val corruptedProfile = encoded.replace("H|", "X|", ignoreCase = false)
        assertFailsWith<IllegalArgumentException> {
            ProgressionCodec.decode(corruptedProfile)
        }
    }
}
