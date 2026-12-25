package com.ajedrezrpg.shared.ui.kingdom

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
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
import com.ajedrezrpg.shared.design.HeroBannerHeader
import com.ajedrezrpg.shared.design.HeroScene
import com.ajedrezrpg.shared.design.LocalSpacing
import com.ajedrezrpg.shared.design.MedievalColors
import com.ajedrezrpg.shared.design.MedievalHexButton
import com.ajedrezrpg.shared.design.OrderEmblemGlyph
import com.ajedrezrpg.shared.design.OrderOptionCard
import com.ajedrezrpg.shared.design.OrnamentalDivider
import com.ajedrezrpg.shared.design.RibbonHeader
import com.ajedrezrpg.shared.design.SoldierPortrait
import com.ajedrezrpg.shared.domain.army.ArmorStyle
import com.ajedrezrpg.shared.domain.army.SoldierClass
import com.ajedrezrpg.shared.domain.army.SoldierOrder
import com.ajedrezrpg.shared.domain.army.SoldierSpriteSpec
import com.ajedrezrpg.shared.design.MedievalSerif

@Composable
fun OrderSelectionScreen(
    kingdomName: String,
    selectedOrder: SoldierOrder,
    isInitialSetup: Boolean,
    onSelectOrder: (SoldierOrder) -> Unit,
    onConfirm: () -> Unit,
    onBack: () -> Unit,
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
            order = selectedOrder,
            onBack = onBack,
            bannerHeight = 178.dp,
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
                text = if (isInitialSetup) "Elige tu orden" else "Cambiar orden",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = MedievalSerif,
                    fontSize = 28.sp
                ),
                color = MedievalColors.Cream,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (isInitialSetup) {
                    "Reino de $kingdomName · Paso 2 de 3"
                } else {
                    "Reino de $kingdomName · Los 16 ID y nombres se conservan"
                },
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
                    OrderEmblemGlyph(order = selectedOrder, size = 40.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedOrder.displayName,
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = MedievalSerif),
                            color = MedievalColors.Cream
                        )
                        Text(
                            text = selectedOrder.shortDescription,
                            style = MaterialTheme.typography.bodySmall,
                            color = MedievalColors.Subtext
                        )
                    }
                }
                Spacer(Modifier.height(spacing.xxs))
                Text(
                    text = "Vista previa de clases (${selectedOrder.shortName}):",
                    style = MaterialTheme.typography.labelMedium,
                    color = MedievalColors.Subtext
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf(
                        SoldierClass.PAWN,
                        SoldierClass.KNIGHT,
                        SoldierClass.ROOK,
                        SoldierClass.BISHOP,
                        SoldierClass.QUEEN,
                        SoldierClass.KING
                    ).forEachIndexed { index, soldierClass ->
                        SoldierPortrait(
                            spec = SoldierSpriteSpec(
                                order = selectedOrder,
                                soldierClass = soldierClass,
                                armorStyle = ArmorStyle.CAMPANA
                            ),
                            size = 46.dp,
                            isLightSquare = index % 2 == 0,
                            contentDescription = "${soldierClass.soldierTitle} de ${selectedOrder.displayName}"
                        )
                    }
                }
            }

            RibbonHeader(title = "Órdenes disponibles")

            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                SoldierOrder.entries.forEach { order ->
                    OrderOptionCard(
                        order = order,
                        selected = order == selectedOrder,
                        previewSpec = SoldierSpriteSpec(
                            order = order,
                            soldierClass = SoldierClass.PAWN,
                            armorStyle = ArmorStyle.CAMPANA
                        ),
                        onClick = { onSelectOrder(order) }
                    )
                }
            }

            MedievalHexButton(
                text = if (isInitialSetup) {
                    "Fundar reino"
                } else {
                    "Aplicar ${selectedOrder.shortName}"
                },
                trailingGlyph = "→",
                onClick = onConfirm,
                modifier = Modifier.testTag("confirm_order")
            )

            Spacer(Modifier.height(spacing.md))
        }
    }
}
