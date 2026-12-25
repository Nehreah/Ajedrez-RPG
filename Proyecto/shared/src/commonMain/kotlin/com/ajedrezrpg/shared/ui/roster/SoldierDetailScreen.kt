package com.ajedrezrpg.shared.ui.roster

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ajedrezrpg.shared.design.AjedrezCard
import com.ajedrezrpg.shared.design.AjedrezPrimaryButton
import com.ajedrezrpg.shared.design.AjedrezSecondaryButton
import com.ajedrezrpg.shared.design.ElegantIcon
import com.ajedrezrpg.shared.design.FounderFace
import com.ajedrezrpg.shared.design.HeroBannerHeader
import com.ajedrezrpg.shared.design.HeroScene
import com.ajedrezrpg.shared.design.LaurelTitle
import com.ajedrezrpg.shared.design.MedievalIcon
import com.ajedrezrpg.shared.design.LocalSpacing
import com.ajedrezrpg.shared.design.MedievalColors
import com.ajedrezrpg.shared.design.MedievalHexButton
import com.ajedrezrpg.shared.design.OrnamentalDivider
import com.ajedrezrpg.shared.design.SoldierPortrait
import com.ajedrezrpg.shared.design.hasFounderFace
import com.ajedrezrpg.shared.domain.army.ArmyFactory
import com.ajedrezrpg.shared.domain.army.SoldierOrder
import com.ajedrezrpg.shared.domain.army.SoldierProfile
import com.ajedrezrpg.shared.design.MedievalSerif

/**
 * Perfil individual de un soldado: identidad, rasgos, origen, emblema, biografía,
 * edición de nombre y acceso directo a la Armería.
 */
@Composable
fun SoldierDetailScreen(
    soldier: SoldierProfile,
    order: SoldierOrder,
    onRename: (String) -> Unit,
    onOpenArmory: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = LocalSpacing.current
    var editingName by rememberSaveable(soldier.id) { mutableStateOf(false) }
    var draftName by remember(soldier.id, soldier.name) { mutableStateOf(soldier.name) }
    val hasUnsavedNameChange = draftName.trim() != soldier.name && draftName.isNotBlank()
    val currentSpec = soldier.spriteSpecFor(order)
    val armorStyle = soldier.appearanceFor(soldier.baseClass).armorStyle

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HeroBannerHeader(
            order = order,
            onBack = onBack,
            rightActionLabel = "✎",
            rightActionTag = "edit_name_icon",
            onRightAction = { editingName = !editingName },
            bannerHeight = 152.dp,
            hero = HeroScene.COMPANY
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.md)
            ) {
                if (hasFounderFace(soldier.id)) {
                    FounderFace(soldier, 118.dp)
                } else {
                    SoldierPortrait(
                        spec = currentSpec,
                        soldierId = soldier.id,
                        size = 118.dp,
                        isLightSquare = true,
                        selected = true,
                        contentDescription = soldier.name
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    LaurelTitle(text = soldier.name, fontSize = 28)
                    Text(
                        text = "${soldier.baseClass.soldierTitle} · ${soldier.startingSquare.uppercase()}",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = MedievalSerif,
                            fontStyle = FontStyle.Italic
                        ),
                        color = MedievalColors.Subtext,
                        textAlign = TextAlign.Center
                    )
                    ElegantIcon(
                        icon = if (soldier.isReferenceCharacter) MedievalIcon.STAR else MedievalIcon.CROWN,
                        size = 22.dp,
                        tint = MedievalColors.Gold
                    )
                    if (soldier.traits.isNotEmpty()) {
                        Text(
                            text = soldier.traits.joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = MedievalSerif,
                                fontStyle = FontStyle.Italic
                            ),
                            color = MedievalColors.Subtext,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            OrnamentalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                InfoBadgePair(label = "Origen", value = soldier.origin)
                Text("|", color = MedievalColors.GoldMuted.copy(alpha = 0.6f))
                InfoBadgePair(label = "Emblema", value = soldier.emblem.displayName)
            }

            Text(
                text = soldier.bioNote,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = MedievalSerif,
                    fontStyle = FontStyle.Italic
                ),
                color = MedievalColors.Cream.copy(alpha = 0.9f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = spacing.sm)
            )

            if (editingName) {
                AjedrezCard {
                    OutlinedTextField(
                        value = draftName,
                        onValueChange = { draftName = it.take(ArmyFactory.MAX_SOLDIER_NAME_LENGTH) },
                        label = { Text("Nombre visible") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("soldier_name_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
                        AjedrezPrimaryButton(
                            text = "Guardar nombre",
                            onClick = {
                                onRename(draftName)
                                editingName = false
                            },
                            enabled = hasUnsavedNameChange,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_soldier_name")
                        )
                        AjedrezSecondaryButton(
                            text = "Cancelar",
                            onClick = {
                                draftName = soldier.name
                                editingName = false
                            }
                        )
                    }
                }
            } else {
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button) { editingName = true }
                        .testTag("open_edit_name"),
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MedievalColors.GoldMuted)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                    ) {
                        ElegantIcon(
                            icon = MedievalIcon.EDIT,
                            size = 17.dp,
                            tint = MedievalColors.Gold
                        )
                        Text(
                            text = "Editar nombre",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = MedievalSerif
                            ),
                            color = MedievalColors.Cream
                        )
                    }
                }
            }

            OrnamentalDivider()

            LaurelTitle(text = "Equipo", fontSize = 22)

            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SoldierPortrait(
                    spec = currentSpec,
                    soldierId = soldier.id,
                    size = 96.dp,
                    isLightSquare = true,
                    selected = false,
                    contentDescription = "Sobre casilla clara: ${currentSpec.accessibleDescription}"
                )
                SoldierPortrait(
                    spec = currentSpec,
                    soldierId = soldier.id,
                    size = 96.dp,
                    isLightSquare = false,
                    selected = false,
                    contentDescription = "Sobre casilla oscura: ${currentSpec.accessibleDescription}"
                )
            }

            Text(
                text = "Uniforme de ${armorStyle.displayName.lowercase()}",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = MedievalSerif,
                    fontStyle = FontStyle.Italic
                ),
                color = MedievalColors.Subtext
            )

            MedievalHexButton(
                text = "Cambiar equipo",
                trailingGlyph = "›",
                onClick = { onOpenArmory(soldier.id) },
                modifier = Modifier.testTag("open_armory")
            )

            Spacer(Modifier.height(spacing.lg))
        }
    }
}

@Composable
private fun InfoBadgePair(
    label: String,
    value: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(4.dp),
            color = MedievalColors.RibbonBg,
            border = BorderStroke(1.dp, MedievalColors.GoldMuted)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = MedievalSerif
                ),
                color = MedievalColors.RibbonText,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = MedievalSerif
            ),
            color = MedievalColors.Cream
        )
    }
}
