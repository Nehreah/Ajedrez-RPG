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
        assertEquals(expectedNames, drawableFiles.map { it.name }.toSet())

        for (name in expectedNames) {
            val referenceBytes = File(referenceDir, name).readBytes()
            val productionBytes = File(drawableDir, name).readBytes()
            assertTrue(
                referenceBytes.contentEquals(productionBytes),
                "$name difiere del original de referencia"
            )
        }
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
