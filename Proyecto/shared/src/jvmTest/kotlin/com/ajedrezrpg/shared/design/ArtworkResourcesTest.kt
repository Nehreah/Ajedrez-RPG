package com.ajedrezrpg.shared.design

import ajedrezrpg.shared.generated.resources.Res
import kotlinx.coroutines.runBlocking
import java.io.ByteArrayInputStream
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ArtworkResourcesTest {

    @Test
    fun los48SpritesSeCarganDesdeComposeResourcesComoPng32x32ConTransparencia() = runBlocking {
        val specs = SpriteCatalog.allSpecs()
        assertEquals(48, specs.size)

        for (spec in specs) {
            val bytes = Res.readBytes("drawable/${spec.resourceId}.png")
            assertTrue(bytes.size > 100, "Recurso vacío o sospechoso: ${spec.resourceId}")

            val image = ImageIO.read(ByteArrayInputStream(bytes))
            assertNotNull(image, "No se pudo decodificar el PNG ${spec.resourceId}")
            assertEquals(32, image.width, "Ancho incorrecto en ${spec.resourceId}")
            assertEquals(32, image.height, "Alto incorrecto en ${spec.resourceId}")
            assertTrue(image.colorModel.hasAlpha(), "El PNG ${spec.resourceId} perdió el canal alfa")

            for ((x, y) in listOf(0 to 0, 31 to 0, 0 to 31, 31 to 31)) {
                val alpha = image.getRGB(x, y) ushr 24
                assertEquals(0, alpha, "La esquina ($x,$y) de ${spec.resourceId} debería ser transparente")
            }

            var hasOpaquePixel = false
            for (y in 0 until image.height) {
                for (x in 0 until image.width) {
                    if ((image.getRGB(x, y) ushr 24) == 0xFF) {
                        hasOpaquePixel = true
                        break
                    }
                }
                if (hasOpaquePixel) break
            }
            assertTrue(hasOpaquePixel, "El PNG ${spec.resourceId} no tiene píxeles opacos")
        }
    }

    @Test
    fun recursosDeProduccionSonCopiaExactaDeLosOriginalesDeReferencia() {
        val referenceDir = findDirectory("art-source/referencia/arte")
        val drawableDir = findDirectory("shared/src/commonMain/composeResources/drawable")
        val expectedNames = SpriteCatalog.allSpecs().map { "${it.resourceId}.png" }.toSet()

        val referenceFiles = referenceDir.listFiles { file -> file.extension == "png" }.orEmpty()
        val drawableFiles = drawableDir.listFiles { file -> file.extension == "png" }.orEmpty()
        assertEquals(expectedNames, referenceFiles.map { it.name }.toSet())
        assertEquals(expectedNames + setOf("march_units.png", "line_units.png", "line_faces.png", "officer_faces.png", "realm_views.png"), drawableFiles.map { it.name }.toSet())

        for (name in expectedNames) {
            val referenceBytes = File(referenceDir, name).readBytes()
            val productionBytes = File(drawableDir, name).readBytes()
            assertTrue(
                referenceBytes.contentEquals(productionBytes),
                "$name difiere del original de referencia"
            )
        }
    }

    @Test
    fun atlasAndFounders() {
        val folder = findDirectory("shared/src/commonMain/composeResources/drawable")
        val atlas = ImageIO.read(File(folder, "line_units.png"))
        assertEquals(256, atlas.width)
        assertEquals(256, atlas.height)
        val identities = mutableSetOf<List<Int>>()
        for (i in 0 until 64) {
            val pixels = atlas.getRGB(i%8*32, i/8*32, 32, 32, null, 0, 32)
            assertTrue(pixels.any { it ushr 24 > 0 })
            assertEquals(0, pixels.first() ushr 24)
            identities.add(pixels.toList())
        }
        assertEquals(64, identities.size)
        for ((index, file) in ('a'..'h').withIndex()) {
            assertEquals(index, founderIndex("pawn_" + file + "2"))
            assertEquals(index, founderIndex("BLACK" + file + "2"))
        }
        assertEquals(null, founderIndex("recruit_a2"))
        assertEquals(null, founderIndex("queen_d1"))
    }

    @Test
    fun officerPortraitsFollowStartingFiles() {
        val ids = listOf("rook_a1", "knight_b1", "bishop_c1", "queen_d1",
            "king_e1", "bishop_f1", "knight_g1", "rook_h1")
        ids.forEachIndexed { index, id ->
            assertEquals(index, officerIndex(id))
            assertTrue(hasFounderFace(id))
            assertEquals(null, founderIndex(id))
        }
        assertTrue(!hasFounderFace("recruit_a1"))
        val dir = findDirectory("shared/src/commonMain/composeResources/drawable")
        val faces = ImageIO.read(File(dir, "officer_faces.png"))
        assertTrue(faces.width / 4 > 12 && faces.height / 2 > 12)
    }

    @Test
    fun marchCoversEveryPoseWithoutAnimatingRestOrRecruitsAsFounders() {
        val slots = mutableSetOf<Int>()
        for (spec in SpriteCatalog.allSpecs()) {
            assertEquals(null, marchSlot(spec, null, 0))
            assertEquals(null, marchSlot(spec, null, 6))
            for (frame in 1..5) {
                val generic = assertNotNull(marchSlot(spec, "recruit_a2", frame))
                slots.add(generic)
                for (file in 'a'..'h') {
                    val pose = assertNotNull(marchSlot(spec, "pawn_${file}2", frame))
                    if (spec.soldierClass.id != "raso") assertEquals(generic, pose)
                    slots.add(pose)
                }
            }
        }
        assertEquals((0 until 560).toSet(), slots)
    }

    private fun findDirectory(relativePath: String): File {
        val candidates = listOf(
            File(relativePath),
            File("../$relativePath"),
            File("Proyecto/$relativePath")
        )
        return candidates.firstOrNull { it.isDirectory }
            ?: error("No se encontró la carpeta $relativePath desde ${File(".").absolutePath}")
    }
}
