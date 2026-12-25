package com.ajedrezrpg.shared.design

import ajedrezrpg.shared.generated.resources.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.*
import com.ajedrezrpg.shared.domain.army.*
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.imageResource

internal fun founderIndex(id: String?): Int? {
    val token = id?.removePrefix("pawn_")?.removePrefix("WHITE")?.removePrefix("BLACK") ?: return null
    if (token.length != 2 || token[0] !in 'a'..'h' || token[1] != '2') return null
    return token[0] - 'a'
}

// Atlas order follows the starting files, independent of the current square or name.
private val officers = listOf(
    "rook_a1", "knight_b1", "bishop_c1", "queen_d1",
    "king_e1", "bishop_f1", "knight_g1", "rook_h1"
)

internal fun officerIndex(id: String): Int? = officers.indexOf(id).takeIf { it >= 0 }

internal fun hasFounderFace(id: String) = founderIndex(id) != null || officerIndex(id) != null

private fun SoldierOrder.row() = when (this) {
    SoldierOrder.ONICE -> 0
    SoldierOrder.ALBA -> 1
    SoldierOrder.RAIZ -> 2
    SoldierOrder.ASTROLABIO -> 3
}

@Composable
private fun AtlasTile(resource: DrawableResource, columns: Int, rows: Int, slot: Int,
                      inset: Int, label: String?, modifier: Modifier, fallback: (@Composable () -> Unit)? = null) {
    val image = imageResource(resource)
    // Compose can supply a 1 px placeholder while a resource is loading.
    val w = image.width / columns
    val h = image.height / rows
    if (minOf(w,h) <= inset * 2) {
        if (fallback != null) fallback() else Spacer(modifier)
        return
    }
    val tile = remember(image, slot, columns, rows, inset) {
        BitmapPainter(image, srcOffset = IntOffset(slot % columns * w + inset, slot / columns * h + inset),
            srcSize = IntSize(w - inset * 2, h - inset * 2), filterQuality = FilterQuality.None)
    }
    Image(tile, label, modifier, contentScale = ContentScale.Crop)
}

@Composable
internal fun RealmBanner(order: SoldierOrder, modifier: Modifier = Modifier) {
    AtlasTile(Res.drawable.realm_views, 1, 4, order.row(), 3, null,
        modifier.fillMaxWidth().aspectRatio(5.2f).clip(RoundedCornerShape(10.dp)))
}

@Composable
internal fun FounderFace(soldier: SoldierProfile, size: Dp, modifier: Modifier = Modifier) {
    val officer = officerIndex(soldier.id)
    val index = officer ?: founderIndex(soldier.id) ?: return
    val atlas = if (officer == null) Res.drawable.line_faces else Res.drawable.officer_faces
    AtlasTile(atlas, 4, 2, index, 6, "Retrato de ${soldier.name}",
        modifier.size(size).clip(CircleShape))
}

// Five poses between the two static endpoints. Keep this order in sync with march.cjs.
internal fun marchSlot(spec: SoldierSpriteSpec, id: String?, frame: Int): Int? {
    if (frame !in 1..5) return null
    val column = when (spec.soldierClass) {
        SoldierClass.PAWN -> founderIndex(id)?.let { it + 6 } ?: 0
        SoldierClass.KNIGHT -> 1
        SoldierClass.ROOK -> 2
        SoldierClass.BISHOP -> 3
        SoldierClass.QUEEN -> 4
        SoldierClass.KING -> 5
    }
    val uniform = spec.order.row() * 2 + if (spec.armorStyle == ArmorStyle.GALA) 1 else 0
    return (uniform * 5 + frame - 1) * 14 + column
}

@Composable
internal fun UnitImage(spec: SoldierSpriteSpec, id: String?, label: String?, modifier: Modifier,
                       frame: Int = 0) {
    val slot = marchSlot(spec, id, frame)
    if (slot == null) {
        RestingUnit(spec, id, label, modifier)
    } else {
        AtlasTile(Res.drawable.march_units, 14, 40, slot, 0, label, modifier) {
            RestingUnit(spec, id, label, modifier)
        }
    }
}

@Composable
private fun RestingUnit(spec: SoldierSpriteSpec, id: String?, label: String?, modifier: Modifier) {
    val index = founderIndex(id)
    if (index == null || spec.soldierClass != SoldierClass.PAWN) {
        PixelSprite(SpriteCatalog.resolve(spec), label, modifier)
    } else {
        val row = spec.order.row() * 2 + if (spec.armorStyle == ArmorStyle.GALA) 1 else 0
        AtlasTile(Res.drawable.line_units, 8, 8, row * 8 + index, 0, label, modifier)
    }
}
