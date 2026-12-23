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
import androidx.compose.ui.unit.dp
import com.ajedrezrpg.shared.design.AjedrezCard
import com.ajedrezrpg.shared.design.AjedrezPrimaryButton
import com.ajedrezrpg.shared.design.LocalSpacing
import com.ajedrezrpg.shared.design.OrderEmblemGlyph
import com.ajedrezrpg.shared.design.OrderOptionCard
import com.ajedrezrpg.shared.design.ScreenTopBar
import com.ajedrezrpg.shared.design.SectionHeader
import com.ajedrezrpg.shared.design.SoldierPortrait
import com.ajedrezrpg.shared.domain.army.ArmorStyle
import com.ajedrezrpg.shared.domain.army.SoldierClass
import com.ajedrezrpg.shared.domain.army.SoldierOrder
import com.ajedrezrpg.shared.domain.army.SoldierSpriteSpec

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
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.md, vertical = spacing.sm),
        verticalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        ScreenTopBar(
            title = if (isInitialSetup) "Elige tu orden" else "Cambiar orden",
            subtitle = if (isInitialSetup) {
                "Paso 2 de 3 · Reino de $kingdomName"
            } else {
                "Reino de $kingdomName · Los 16 ID y nombres se conservan"
            },
            onBack = onBack
        )

        AjedrezCard(highlighted = true) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.sm)
            ) {
                OrderEmblemGlyph(order = selectedOrder, size = 40.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selectedOrder.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = selectedOrder.shortDescription,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(spacing.xxs))
            Text(
                text = "Vista previa de clases con la paleta de ${selectedOrder.shortName}:",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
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

        SectionHeader(
            title = "Órdenes disponibles",
            subtitle = "La orden aporta la paleta y los emblemas. No altera las reglas del ajedrez."
        )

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

        AjedrezPrimaryButton(
            text = if (isInitialSetup) {
                "Fundar reino y ver ejército"
            } else {
                "Aplicar ${selectedOrder.shortName} al reino"
            },
            onClick = onConfirm,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("confirm_order")
        )
        Spacer(Modifier.height(spacing.sm))
    }
}
