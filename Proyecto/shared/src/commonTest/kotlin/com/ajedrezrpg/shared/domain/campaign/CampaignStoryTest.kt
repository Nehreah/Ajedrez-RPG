package com.ajedrezrpg.shared.domain.campaign

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class CampaignStoryTest {

    @Test
    fun cadaCapituloTieneFichaDeLoreYDialogoDeEntradaCompleto() {
        assertEquals(CampaignChapter.entries.size, CampaignStory.chapters.size)
        CampaignChapter.entries.forEach { chapter ->
            val lore = CampaignStory.loreFor(chapter)
            assertEquals(chapter, lore.chapter)
            assertTrue(lore.leaderTitle.isNotBlank())
            assertTrue(lore.dossier.isNotBlank())
            assertTrue(lore.battlefield.isNotBlank())
            assertTrue(lore.conduct.isNotBlank())
            assertTrue(lore.lore.isNotBlank())
            assertTrue(lore.leadGlyph.isNotBlank())

            val intro = CampaignStory.introDialogue(chapter, "Nébrya")
            assertEquals("intro_${chapter.id}", intro.id)
            assertTrue(intro.lines.size >= 3, "El capítulo ${chapter.roman} necesita un interludio de al menos 3 líneas.")
            assertTrue(intro.lines.all { it.speaker.isNotBlank() && it.text.isNotBlank() })
            assertTrue(intro.closingLabel.isNotBlank())
            assertEquals(chapter.title, intro.title)
            assertTrue(intro.lines.any { it.speaker == "Narrador" })
            assertTrue(
                intro.lines.any { line ->
                    line.text.contains("Nébrya", ignoreCase = true) ||
                        line.role.contains("Nébrya", ignoreCase = true)
                }
            )
        }
    }

    @Test
    fun victoriaDeCapituloConectaConElSiguienteNivelYElFinalConElResumen() {
        CampaignChapter.entries.forEach { chapter ->
            if (chapter.next != null) {
                val victory = CampaignStory.victoryDialogue(
                    chapter = chapter,
                    kingdomName = "Nébrya",
                    aliveCount = 12,
                    prisoners = 3,
                    nextChapter = chapter.next
                )
                assertEquals("victory_${chapter.id}", victory.id)
                assertTrue(victory.lines.isNotEmpty())
                assertTrue(
                    victory.closingLabel.contains(chapter.next!!.roman),
                    "El cierre debe indicar el siguiente capítulo."
                )
                assertTrue(victory.lines.any { it.text.contains("12") })
            }
        }
        val final = CampaignStory.finalVictoryDialogue("Nébrya", aliveCount = 9, prisoners = 7)
        assertEquals("final_victory", final.id)
        assertTrue(final.lines.isNotEmpty())
        assertTrue(final.closingLabel.isNotBlank())
        assertTrue(final.lines.any { it.text.contains("9") && it.text.contains("7") })
    }

    @Test
    fun derrotaRetiradaYRepeticionTienenInterludioSinLineasVacias() {
        val dialogues = listOf(
            CampaignStory.defeatDialogue(CampaignChapter.CHAPTER_II, "Nébrya"),
            CampaignStory.withdrawalDialogue("Nébrya"),
            CampaignStory.repeatDialogue(CampaignChapter.CHAPTER_IV, "Nébrya")
        )
        val ids = dialogues.map { it.id }
        assertEquals(ids.size, ids.toSet().size, "Los IDs de interludio deben ser únicos.")
        dialogues.forEach { dialogue ->
            assertNotNull(dialogue.closingLabel.takeIf { it.isNotBlank() })
            assertTrue(dialogue.lines.isNotEmpty())
            assertTrue(dialogue.lines.all { it.speaker.isNotBlank() && it.text.isNotBlank() })
        }
    }
}
