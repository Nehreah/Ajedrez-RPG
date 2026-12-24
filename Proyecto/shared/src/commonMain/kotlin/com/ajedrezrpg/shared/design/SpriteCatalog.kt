package com.ajedrezrpg.shared.design

import ajedrezrpg.shared.generated.resources.Res
import ajedrezrpg.shared.generated.resources.alba_jinete_campana
import ajedrezrpg.shared.generated.resources.alba_jinete_gala
import ajedrezrpg.shared.generated.resources.alba_lancero_campana
import ajedrezrpg.shared.generated.resources.alba_lancero_gala
import ajedrezrpg.shared.generated.resources.alba_pesado_campana
import ajedrezrpg.shared.generated.resources.alba_pesado_gala
import ajedrezrpg.shared.generated.resources.alba_raso_campana
import ajedrezrpg.shared.generated.resources.alba_raso_gala
import ajedrezrpg.shared.generated.resources.alba_reina_campana
import ajedrezrpg.shared.generated.resources.alba_reina_gala
import ajedrezrpg.shared.generated.resources.alba_rey_campana
import ajedrezrpg.shared.generated.resources.alba_rey_gala
import ajedrezrpg.shared.generated.resources.astro_jinete_campana
import ajedrezrpg.shared.generated.resources.astro_jinete_gala
import ajedrezrpg.shared.generated.resources.astro_lancero_campana
import ajedrezrpg.shared.generated.resources.astro_lancero_gala
import ajedrezrpg.shared.generated.resources.astro_pesado_campana
import ajedrezrpg.shared.generated.resources.astro_pesado_gala
import ajedrezrpg.shared.generated.resources.astro_raso_campana
import ajedrezrpg.shared.generated.resources.astro_raso_gala
import ajedrezrpg.shared.generated.resources.astro_reina_campana
import ajedrezrpg.shared.generated.resources.astro_reina_gala
import ajedrezrpg.shared.generated.resources.astro_rey_campana
import ajedrezrpg.shared.generated.resources.astro_rey_gala
import ajedrezrpg.shared.generated.resources.onice_jinete_campana
import ajedrezrpg.shared.generated.resources.onice_jinete_gala
import ajedrezrpg.shared.generated.resources.onice_lancero_campana
import ajedrezrpg.shared.generated.resources.onice_lancero_gala
import ajedrezrpg.shared.generated.resources.onice_pesado_campana
import ajedrezrpg.shared.generated.resources.onice_pesado_gala
import ajedrezrpg.shared.generated.resources.onice_raso_campana
import ajedrezrpg.shared.generated.resources.onice_raso_gala
import ajedrezrpg.shared.generated.resources.onice_reina_campana
import ajedrezrpg.shared.generated.resources.onice_reina_gala
import ajedrezrpg.shared.generated.resources.onice_rey_campana
import ajedrezrpg.shared.generated.resources.onice_rey_gala
import ajedrezrpg.shared.generated.resources.raiz_jinete_campana
import ajedrezrpg.shared.generated.resources.raiz_jinete_gala
import ajedrezrpg.shared.generated.resources.raiz_lancero_campana
import ajedrezrpg.shared.generated.resources.raiz_lancero_gala
import ajedrezrpg.shared.generated.resources.raiz_pesado_campana
import ajedrezrpg.shared.generated.resources.raiz_pesado_gala
import ajedrezrpg.shared.generated.resources.raiz_raso_campana
import ajedrezrpg.shared.generated.resources.raiz_raso_gala
import ajedrezrpg.shared.generated.resources.raiz_reina_campana
import ajedrezrpg.shared.generated.resources.raiz_reina_gala
import ajedrezrpg.shared.generated.resources.raiz_rey_campana
import ajedrezrpg.shared.generated.resources.raiz_rey_gala
import com.ajedrezrpg.shared.domain.army.ArmorStyle
import com.ajedrezrpg.shared.domain.army.SoldierClass
import com.ajedrezrpg.shared.domain.army.SoldierOrder
import com.ajedrezrpg.shared.domain.army.SoldierSpriteSpec
import org.jetbrains.compose.resources.DrawableResource

/**
 * Catálogo explícito de los 48 sprites de referencia (32×32) para el muestrario de Fase 0.
 */
object SpriteCatalog {
    private val sprites: Map<String, DrawableResource> = mapOf(
        "onice_raso_campana" to Res.drawable.onice_raso_campana,
        "onice_raso_gala" to Res.drawable.onice_raso_gala,
        "onice_jinete_campana" to Res.drawable.onice_jinete_campana,
        "onice_jinete_gala" to Res.drawable.onice_jinete_gala,
        "onice_pesado_campana" to Res.drawable.onice_pesado_campana,
        "onice_pesado_gala" to Res.drawable.onice_pesado_gala,
        "onice_lancero_campana" to Res.drawable.onice_lancero_campana,
        "onice_lancero_gala" to Res.drawable.onice_lancero_gala,
        "onice_reina_campana" to Res.drawable.onice_reina_campana,
        "onice_reina_gala" to Res.drawable.onice_reina_gala,
        "onice_rey_campana" to Res.drawable.onice_rey_campana,
        "onice_rey_gala" to Res.drawable.onice_rey_gala,

        "alba_raso_campana" to Res.drawable.alba_raso_campana,
        "alba_raso_gala" to Res.drawable.alba_raso_gala,
        "alba_jinete_campana" to Res.drawable.alba_jinete_campana,
        "alba_jinete_gala" to Res.drawable.alba_jinete_gala,
        "alba_pesado_campana" to Res.drawable.alba_pesado_campana,
        "alba_pesado_gala" to Res.drawable.alba_pesado_gala,
        "alba_lancero_campana" to Res.drawable.alba_lancero_campana,
        "alba_lancero_gala" to Res.drawable.alba_lancero_gala,
        "alba_reina_campana" to Res.drawable.alba_reina_campana,
        "alba_reina_gala" to Res.drawable.alba_reina_gala,
        "alba_rey_campana" to Res.drawable.alba_rey_campana,
        "alba_rey_gala" to Res.drawable.alba_rey_gala,

        "raiz_raso_campana" to Res.drawable.raiz_raso_campana,
        "raiz_raso_gala" to Res.drawable.raiz_raso_gala,
        "raiz_jinete_campana" to Res.drawable.raiz_jinete_campana,
        "raiz_jinete_gala" to Res.drawable.raiz_jinete_gala,
        "raiz_pesado_campana" to Res.drawable.raiz_pesado_campana,
        "raiz_pesado_gala" to Res.drawable.raiz_pesado_gala,
        "raiz_lancero_campana" to Res.drawable.raiz_lancero_campana,
        "raiz_lancero_gala" to Res.drawable.raiz_lancero_gala,
        "raiz_reina_campana" to Res.drawable.raiz_reina_campana,
        "raiz_reina_gala" to Res.drawable.raiz_reina_gala,
        "raiz_rey_campana" to Res.drawable.raiz_rey_campana,
        "raiz_rey_gala" to Res.drawable.raiz_rey_gala,

        "astro_raso_campana" to Res.drawable.astro_raso_campana,
        "astro_raso_gala" to Res.drawable.astro_raso_gala,
        "astro_jinete_campana" to Res.drawable.astro_jinete_campana,
        "astro_jinete_gala" to Res.drawable.astro_jinete_gala,
        "astro_pesado_campana" to Res.drawable.astro_pesado_campana,
        "astro_pesado_gala" to Res.drawable.astro_pesado_gala,
        "astro_lancero_campana" to Res.drawable.astro_lancero_campana,
        "astro_lancero_gala" to Res.drawable.astro_lancero_gala,
        "astro_reina_campana" to Res.drawable.astro_reina_campana,
        "astro_reina_gala" to Res.drawable.astro_reina_gala,
        "astro_rey_campana" to Res.drawable.astro_rey_campana,
        "astro_rey_gala" to Res.drawable.astro_rey_gala
    )

    fun resolve(spec: SoldierSpriteSpec): DrawableResource {
        val key = fallbackKey(spec, sprites.keys)
            ?: error("Falta el recurso de sprite para ${spec.resourceId}")
        return sprites.getValue(key)
    }

    /**
     * Respaldo automático si falta una variante (p. ej. gala o una orden futura):
     * primero el uniforme de campaña de la misma orden/clase y después cualquier
     * sprite base de la misma clase disponible en el catálogo.
     */
    internal fun fallbackKey(spec: SoldierSpriteSpec, available: Set<String>): String? {
        if (spec.resourceId in available) return spec.resourceId
        val campaign = spec.copy(armorStyle = ArmorStyle.CAMPANA).resourceId
        if (campaign in available) return campaign
        return SoldierOrder.entries.firstNotNullOfOrNull { order ->
            val candidate = spec.copy(order = order, armorStyle = ArmorStyle.CAMPANA).resourceId
            candidate.takeIf { it in available }
        }
    }

    fun allSpecs(): List<SoldierSpriteSpec> =
        SoldierOrder.entries.flatMap { order ->
            SoldierClass.entries.flatMap { soldierClass ->
                ArmorStyle.entries.map { armorStyle ->
                    SoldierSpriteSpec(order, soldierClass, armorStyle)
                }
            }
        }
}
