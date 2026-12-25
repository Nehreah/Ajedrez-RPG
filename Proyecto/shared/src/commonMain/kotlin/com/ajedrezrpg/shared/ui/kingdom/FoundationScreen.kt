package com.ajedrezrpg.shared.ui.kingdom

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ajedrezrpg.shared.design.AjedrezCard
import com.ajedrezrpg.shared.design.AjedrezSecondaryButton
import com.ajedrezrpg.shared.design.HeroBannerHeader
import com.ajedrezrpg.shared.design.HeroScene
import com.ajedrezrpg.shared.design.LocalSpacing
import com.ajedrezrpg.shared.design.MedievalColors
import com.ajedrezrpg.shared.design.MedievalHexButton
import com.ajedrezrpg.shared.design.OrnamentalDivider
import com.ajedrezrpg.shared.design.RibbonHeader
import com.ajedrezrpg.shared.design.SoldierPortrait
import com.ajedrezrpg.shared.domain.army.ArmorStyle
import com.ajedrezrpg.shared.domain.army.ArmyFactory
import com.ajedrezrpg.shared.domain.army.SoldierClass
import com.ajedrezrpg.shared.domain.army.SoldierOrder
import com.ajedrezrpg.shared.domain.army.SoldierSpriteSpec
import com.ajedrezrpg.shared.design.MedievalSerif

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FoundationScreen(
    kingdomName: String,
    previewOrder: SoldierOrder,
    onKingdomNameChange: (String) -> Unit,
    onSelectSuggestedName: (String) -> Unit,
    onContinueToOrder: () -> Unit,
    onQuickCreate: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = LocalSpacing.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HeroBannerHeader(
            order = previewOrder,
            rightActionLabel = "⚙",
            rightActionTag = "topbar_action",
            onRightAction = onOpenSettings,
            bannerHeight = 195.dp,
            hero = HeroScene.TREE
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            Text(
                text = "Ajedrez RPG",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = MedievalSerif,
                    fontSize = 30.sp
                ),
                color = MedievalColors.Cream,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Fundación del reino · Sin conexión ni cuentas",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = MedievalSerif,
                    fontStyle = FontStyle.Italic
                ),
                color = MedievalColors.Subtext,
                textAlign = TextAlign.Center
            )

            OrnamentalDivider()

            AjedrezCard(highlighted = true) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                ) {
                    SoldierPortrait(
                        spec = SoldierSpriteSpec(
                            order = previewOrder,
                            soldierClass = SoldierClass.PAWN,
                            armorStyle = ArmorStyle.CAMPANA
                        ),
                        soldierId = ArmyFactory.MARA_ID,
                        size = 72.dp,
                        isLightSquare = true,
                        selected = true,
                        contentDescription = "Mara, soldado raso de referencia del reino"
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Funda tu reino y conoce a tus 16 soldados",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = MedievalSerif),
                            color = MedievalColors.Cream
                        )
                        Text(
                            text = "Tu plantilla (con Mara en e2) conserva su identidad aunque cambies nombres u orden.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MedievalColors.Subtext
                        )
                    }
                }
            }

            RibbonHeader(title = "Nombre del reino")

            AjedrezCard {
                OutlinedTextField(
                    value = kingdomName,
                    onValueChange = onKingdomNameChange,
                    label = { Text("Nombre (máx. ${ArmyFactory.MAX_KINGDOM_NAME_LENGTH} caracteres)") },
                    placeholder = { Text("Por ejemplo, Nébrya") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kingdom_name_input")
                )
                Text(
                    text = "Sugerencias rápidas:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MedievalColors.Subtext
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalArrangement = Arrangement.spacedBy(spacing.xxs)
                ) {
                    ArmyFactory.suggestedKingdomNames.forEach { suggested ->
                        FilterChip(
                            selected = kingdomName.trim().equals(suggested, ignoreCase = true),
                            onClick = { onSelectSuggestedName(suggested) },
                            label = { Text(suggested) },
                            modifier = Modifier.testTag("suggest_${suggested.lowercase()}")
                        )
                    }
                }
            }

            AjedrezCard {
                Text(
                    text = "Formación inicial de 16 soldados",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MedievalSerif),
                    color = MedievalColors.Cream
                )
                Text(
                    text = "8 soldados rasos (peones, con Mara en e2), 2 caballeros montados (caballos), 2 guardias superpesados (torres), 2 lanceros (alfiles), 1 reina estratega (dama) y 1 rey comandante (rey).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MedievalColors.Subtext
                )
            }

            MedievalHexButton(
                text = "Elegir orden",
                trailingGlyph = "→",
                onClick = onContinueToOrder,
                modifier = Modifier.testTag("continue_to_order")
            )

            AjedrezSecondaryButton(
                text = "Creación rápida (${kingdomName.trim().ifEmpty { ArmyFactory.suggestedKingdomNames.first() }} · ${previewOrder.shortName})",
                onClick = onQuickCreate,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_create_kingdom")
            )

            Spacer(Modifier.height(spacing.md))
        }
    }
}
