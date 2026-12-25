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
    fun los48SpritesSeCarganDesdeComposeResourcesComoPng64x64ConTransparencia() = runBlocking {
        val specs = SpriteCatalog.allSpecs()
        assertEquals(48, specs.size)

        for (spec in specs) {
            val bytes = Res.readBytes("drawable/${spec.resourceId}.png")
            assertTrue(bytes.size > 100, "Recurso vacío o sospechoso: ${spec.resourceId}")

            val image = ImageIO.read(ByteArrayInputStream(bytes))
            assertNotNull(image, "No se pudo decodificar el PNG ${spec.resourceId}")
            assertEquals(64, image.width, "Ancho incorrecto en ${spec.resourceId}")
            assertEquals(64, image.height, "Alto incorrecto en ${spec.resourceId}")
            assertTrue(image.colorModel.hasAlpha(), "El PNG ${spec.resourceId} perdió el canal alfa")

            for ((x, y) in listOf(0 to 0, 63 to 0, 0 to 63, 63 to 63)) {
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
    fun recursosDeProduccionSonCopiaExactaDeLosMaestrosPixelArt() {
        val masterDir = findDirectory("art-source/pixel-masters")
        val referenceDir = findDirectory("art-source/referencia/arte")
        val drawableDir = findDirectory("shared/src/commonMain/composeResources/drawable")
        val expectedNames = SpriteCatalog.allSpecs().map { "${it.resourceId}.png" }.toSet()
        val atlasNames = setOf("line_units.png", "march_units.png")

        val referenceFiles = referenceDir.listFiles { file -> file.extension == "png" }.orEmpty()
        assertEquals(expectedNames, referenceFiles.map { it.name }.toSet())
        referenceFiles.forEach { file ->
            val image = ImageIO.read(file)
            assertEquals(32, image.width, "El maestro original ${file.name} debe seguir en 32x32")
            assertEquals(32, image.height, "El maestro original ${file.name} debe seguir en 32x32")
        }

        val masterFiles = masterDir.listFiles { file -> file.extension == "png" }.orEmpty()
        assertEquals(expectedNames + atlasNames, masterFiles.map { it.name }.toSet())
        val uiArtNames = setOf(
            "hero_tree.png",
            "hero_barracks.png",
            "hero_campaign.png",
            "hero_armory.png",
            "hero_company.png",
            "backdrop_forest.png"
        )
        val drawableFiles = drawableDir.listFiles { file -> file.extension == "png" }.orEmpty()
        assertEquals(
            expectedNames + atlasNames + setOf("line_faces.png", "officer_faces.png", "realm_views.png") + uiArtNames,
            drawableFiles.map { it.name }.toSet()
        )
        uiArtNames.forEach { name ->
            val image = ImageIO.read(File(drawableDir, name))
            assertNotNull(image, "No se pudo decodificar el recurso de interfaz $name")
            assertTrue(image.width >= 512 && image.height >= 512, "Recurso de interfaz demasiado pequeño: $name")
        }

        for (name in expectedNames + atlasNames) {
            val masterBytes = File(masterDir, name).readBytes()
            val productionBytes = File(drawableDir, name).readBytes()
            assertTrue(
                masterBytes.contentEquals(productionBytes),
                "$name difiere del maestro pixel art"
            )
        }
    }

    @Test
    fun catalogoPixelArtSePublicaEnComposeResources() = runBlocking {
        val raw = Res.readBytes("files/catalog.json").decodeToString()
        assertTrue("\"schemaVersion\": 2" in raw)
        assertTrue("pixel-art-2.5d-sin-blender" in raw)
        assertTrue("\"unitSize\": {\n    \"width\": 64," in raw)
        assertEquals(48, Regex("\"id\": \"[a-z]+_[a-z]+_(campana|gala)\"").findAll(raw).count())
        for (spec in SpriteCatalog.allSpecs()) {
            assertTrue("\"id\": \"${spec.resourceId}\"" in raw, "Falta ${spec.resourceId} en el catálogo")
        }
    }

    @Test
    fun atlasAndFounders() {
        val folder = findDirectory("shared/src/commonMain/composeResources/drawable")
        val atlas = ImageIO.read(File(folder, "line_units.png"))
        assertEquals(512, atlas.width)
        assertEquals(512, atlas.height)
        val identities = mutableSetOf<List<Int>>()
        for (i in 0 until 64) {
            val pixels = atlas.getRGB(i%8*64, i/8*64, 64, 64, null, 0, 64)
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
