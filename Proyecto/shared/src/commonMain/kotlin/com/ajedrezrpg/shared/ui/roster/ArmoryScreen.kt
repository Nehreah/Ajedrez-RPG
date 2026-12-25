package com.ajedrezrpg.shared.ui.roster

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ajedrezrpg.shared.design.ElegantIcon
import com.ajedrezrpg.shared.design.HeroBannerHeader
import com.ajedrezrpg.shared.design.HeroScene
import com.ajedrezrpg.shared.design.MedievalIcon
import com.ajedrezrpg.shared.design.LocalSpacing
import com.ajedrezrpg.shared.design.MedievalColors
import com.ajedrezrpg.shared.design.MedievalHexButton
import com.ajedrezrpg.shared.design.OrnamentalDivider
import com.ajedrezrpg.shared.design.SoldierPortrait
import com.ajedrezrpg.shared.domain.army.ArmorStyle
import com.ajedrezrpg.shared.domain.army.EquipmentSlot
import com.ajedrezrpg.shared.domain.army.SoldierAppearance
import com.ajedrezrpg.shared.domain.army.SoldierClass
import com.ajedrezrpg.shared.domain.army.SoldierOrder
import com.ajedrezrpg.shared.domain.army.SoldierProfile
import com.ajedrezrpg.shared.domain.army.SoldierSpriteSpec
import com.ajedrezrpg.shared.design.MedievalSerif

/**
 * Pantalla "Armería de <soldado>": selector visual de uniforme (Campaña / Gala),
 * vista previa sobre casilla clara y oscura, piezas individuales futuras e incompatibilidades.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ArmoryScreen(
    soldier: SoldierProfile,
    order: SoldierOrder,
    onSaveAppearance: (SoldierClass, SoldierAppearance) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = LocalSpacing.current
    var previewClass by rememberSaveable(soldier.id) { mutableStateOf(soldier.baseClass) }
    val savedAppearanceForClass = soldier.appearanceFor(previewClass)
    var draftArmor by remember(soldier.id, previewClass, savedAppearanceForClass) {
        mutableStateOf(savedAppearanceForClass.armorStyle)
    }
    var showIncompatibles by rememberSaveable(soldier.id) { mutableStateOf(false) }

    LaunchedEffect(soldier.id, previewClass, savedAppearanceForClass.armorStyle) {
        draftArmor = savedAppearanceForClass.armorStyle
    }

    val hasUnsavedEquipmentChange = draftArmor != savedAppearanceForClass.armorStyle
    val previewSpec = SoldierSpriteSpec(
        order = order,
        soldierClass = previewClass,
        armorStyle = draftArmor
    )
    val previewClasses = if (soldier.baseClass == SoldierClass.PAWN) {
        listOf(SoldierClass.PAWN, SoldierClass.BISHOP, SoldierClass.KNIGHT, SoldierClass.ROOK, SoldierClass.QUEEN)
    } else {
        listOf(soldier.baseClass)
    }
    val compatibleSlots = EquipmentSlot.entries.filter { it.isCompatibleWith(previewClass) }
    val incompatibleSlots = EquipmentSlot.entries.filter { !it.isCompatibleWith(previewClass) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HeroBannerHeader(
            order = order,
            onBack = onBack,
            bannerHeight = 152.dp,
            hero = HeroScene.ARMORY
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            Text(
                text = "Armería de ${soldier.name}",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = MedievalSerif,
                    fontSize = 27.sp
                ),
                color = MedievalColors.Cream,
                textAlign = TextAlign.Center
            )
            Text(
                text = "${previewClass.soldierTitle} · ${soldier.startingSquare.uppercase()}",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = MedievalSerif,
                    fontStyle = FontStyle.Italic
                ),
                color = MedievalColors.Subtext
            )

            OrnamentalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    SoldierPortrait(
                        spec = previewSpec,
                        soldierId = soldier.id,
                        size = 116.dp,
                        isLightSquare = true,
                        selected = hasUnsavedEquipmentChange,
                        contentDescription = "Vista previa sobre casilla clara: ${previewSpec.accessibleDescription}"
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Casilla clara",
                        style = MaterialTheme.typography.bodySmall,
                        color = MedievalColors.Subtext
                    )
                }
                Spacer(Modifier.padding(horizontal = 12.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    SoldierPortrait(
                        spec = previewSpec,
                        soldierId = soldier.id,
                        size = 116.dp,
                        isLightSquare = false,
                        selected = hasUnsavedEquipmentChange,
                        contentDescription = "Vista previa sobre casilla oscura: ${previewSpec.accessibleDescription}"
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Casilla oscura",
                        style = MaterialTheme.typography.bodySmall,
                        color = MedievalColors.Subtext
                    )
                }
            }

            if (previewClasses.size > 1) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalArrangement = Arrangement.spacedBy(spacing.xxs)
                ) {
                    previewClasses.forEach { cls ->
                        FilterChip(
                            selected = previewClass == cls,
                            onClick = { previewClass = cls },
                            label = {
                                Text(
                                    if (cls == soldier.baseClass) "${cls.soldierTitle} (base)" else cls.soldierTitle
                                )
                            },
                            modifier = Modifier.testTag("preview_class_${cls.id}")
                        )
                    }
                }
                if (!soldier.hasSavedAppearanceFor(previewClass)) {
                    Text(
                        text = "Sin variante guardada para ${previewClass.soldierTitle}: se muestra el conjunto base sin borrar tus preferencias de ${soldier.baseClass.soldierTitle}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MedievalColors.Subtext,
                        textAlign = TextAlign.Center
                    )
                }
            }

            ArmorySectionHeading(title = "Uniforme", subtitle = "Solo apariencia")

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ArmorStyle.entries.forEachIndexed { index, armor ->
                    val selected = draftArmor == armor
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(role = Role.RadioButton) { draftArmor = armor }
                            .padding(horizontal = 24.dp, vertical = 8.dp)
                            .testTag("select_armor_${armor.id}"),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = armor.displayName,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = MedievalSerif
                            ),
                            color = if (selected) MedievalColors.Cream else MedievalColors.Subtext
                        )
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .height(2.dp)
                                .fillMaxWidth(0.28f)
                        )
                        if (selected) {
                            HorizontalDivider(
                                modifier = Modifier.fillMaxWidth(0.25f),
                                thickness = 2.dp,
                                color = MedievalColors.Gold
                            )
                        }
                    }
                    if (index == 0) {
                        Text(
                            text = "|",
                            color = MedievalColors.GoldMuted.copy(alpha = 0.6f),
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }
            }

            MedievalHexButton(
                text = "Confirmar equipo",
                onClick = {
                    onSaveAppearance(
                        previewClass,
                        savedAppearanceForClass.copy(armorStyle = draftArmor)
                    )
                },
                enabled = hasUnsavedEquipmentChange,
                modifier = Modifier.testTag("confirm_equipment")
            )

            Text(
                text = "Cancelar",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = MedievalSerif,
                    fontStyle = FontStyle.Italic,
                    textDecoration = TextDecoration.Underline
                ),
                color = if (hasUnsavedEquipmentChange) MedievalColors.Cream else MedievalColors.Subtext,
                modifier = Modifier
                    .clickable(enabled = hasUnsavedEquipmentChange) {
                        draftArmor = savedAppearanceForClass.armorStyle
                    }
                    .padding(vertical = 4.dp)
                    .testTag("cancel_equipment")
            )

            OrnamentalDivider()

            ArmorySectionHeading(title = "Piezas individuales", subtitle = "Próximamente")

            Column(modifier = Modifier.fillMaxWidth()) {
                compatibleSlots.forEach { slot ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ElegantIcon(
                            icon = slotIcon(slot),
                            size = 21.dp,
                            tint = MedievalColors.Gold
                        )
                        Text(
                            text = slot.displayName,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = MedievalSerif
                            ),
                            color = MedievalColors.Cream,
                            modifier = Modifier.weight(1f)
                        )
                        ElegantIcon(
                            icon = MedievalIcon.HOURGLASS,
                            size = 16.dp,
                            tint = MedievalColors.Subtext
                        )
                    }
                    HorizontalDivider(
                        thickness = 0.8.dp,
                        color = MedievalColors.GoldMuted.copy(alpha = 0.45f)
                    )
                }
            }

            if (incompatibleSlots.isNotEmpty()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showIncompatibles = !showIncompatibles },
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, MedievalColors.GoldMuted.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Incompatibles (${incompatibleSlots.size})",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = MedievalSerif
                                    ),
                                    color = MedievalColors.Cream
                                )
                                Text(
                                    text = incompatibleSlots.joinToString(" y ") { it.displayName },
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = MedievalSerif,
                                        fontStyle = FontStyle.Italic
                                    ),
                                    color = MedievalColors.Subtext
                                )
                            }
                            ElegantIcon(
                                icon = if (showIncompatibles) MedievalIcon.CHEVRON_UP else MedievalIcon.CHEVRON_DOWN,
                                size = 18.dp,
                                tint = MedievalColors.Gold
                            )
                        }
                        if (showIncompatibles) {
                            HorizontalDivider(color = MedievalColors.GoldMuted.copy(alpha = 0.35f))
                            incompatibleSlots.forEach { slot ->
                                Text(
                                    text = "• ${slot.displayName}: ${slot.statusDescription(previewClass)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MedievalColors.Subtext
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(spacing.lg))
        }
    }
}

@Composable
private fun ArmorySectionHeading(
    title: String,
    subtitle: String
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HorizontalDivider(
                modifier = Modifier.weight(1f),
                thickness = 0.8.dp,
                color = MedievalColors.GoldMuted.copy(alpha = 0.6f)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = MedievalSerif
                ),
                color = MedievalColors.Cream
            )
            HorizontalDivider(
                modifier = Modifier.weight(1f),
                thickness = 0.8.dp,
                color = MedievalColors.GoldMuted.copy(alpha = 0.6f)
            )
        }
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = MedievalSerif,
                fontStyle = FontStyle.Italic
            ),
            color = MedievalColors.Subtext
        )
    }
}

private fun slotIcon(slot: EquipmentSlot): MedievalIcon = when (slot) {
    EquipmentSlot.HELMET -> MedievalIcon.HELMET
    EquipmentSlot.CHEST -> MedievalIcon.SHIELD
    EquipmentSlot.CAPE -> MedievalIcon.FLAG
    EquipmentSlot.INSIGNIA -> MedievalIcon.STAR
    EquipmentSlot.CAPARISON -> MedievalIcon.KNIGHT
    EquipmentSlot.GREAT_BLAZON -> MedievalIcon.CREST
}
