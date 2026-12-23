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
import androidx.compose.ui.unit.dp
import com.ajedrezrpg.shared.design.AjedrezCard
import com.ajedrezrpg.shared.design.AjedrezPrimaryButton
import com.ajedrezrpg.shared.design.AjedrezSecondaryButton
import com.ajedrezrpg.shared.design.LocalSpacing
import com.ajedrezrpg.shared.design.ScreenTopBar
import com.ajedrezrpg.shared.design.SectionHeader
import com.ajedrezrpg.shared.design.SoldierPortrait
import com.ajedrezrpg.shared.design.StatusPill
import com.ajedrezrpg.shared.domain.army.ArmorStyle
import com.ajedrezrpg.shared.domain.army.ArmyFactory
import com.ajedrezrpg.shared.domain.army.SoldierClass
import com.ajedrezrpg.shared.domain.army.SoldierOrder
import com.ajedrezrpg.shared.domain.army.SoldierSpriteSpec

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
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.md, vertical = spacing.sm),
        verticalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        ScreenTopBar(
            title = "Ajedrez RPG simple",
            subtitle = "Paso 1 de 3 · Fundación del reino",
            actionLabel = "Ajustes",
            onAction = onOpenSettings
        )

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
                    size = 64.dp,
                    isLightSquare = true,
                    contentDescription = "Mara, soldado raso de referencia del reino"
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StatusPill(text = "Sin conexión · Sin cuentas")
                    Text(
                        text = "Funda tu reino y conoce a tus 16 soldados",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tu plantilla (incluyendo a Mara en e2) existe antes de entrar a la campaña y conserva su ID aunque cambies nombres u orden.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        AjedrezCard {
            SectionHeader(
                title = "Nombre del reino",
                subtitle = "Máximo ${ArmyFactory.MAX_KINGDOM_NAME_LENGTH} caracteres."
            )
            OutlinedTextField(
                value = kingdomName,
                onValueChange = onKingdomNameChange,
                label = { Text("Nombre") },
                placeholder = { Text("Por ejemplo, Nébrya") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("kingdom_name_input")
            )
            Text(
                text = "Sugerencias rápidas:",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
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
            SectionHeader(
                title = "Tu ejército inicial",
                subtitle = "Se creará al confirmar la orden."
            )
            Text(
                text = "8 soldados rasos (peones, con Mara en e2), 2 caballeros montados (caballos), 2 guardias superpesados (torres), 2 lanceros (alfiles), 1 reina estratega (dama) y 1 rey comandante (rey).",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
            AjedrezPrimaryButton(
                text = "Elegir orden",
                onClick = onContinueToOrder,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("continue_to_order")
            )
            AjedrezSecondaryButton(
                text = "Creación rápida (${kingdomName.trim().ifEmpty { ArmyFactory.suggestedKingdomNames.first() }} · ${previewOrder.shortName})",
                onClick = onQuickCreate,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_create_kingdom")
            )
        }
        Spacer(Modifier.height(spacing.sm))
    }
}
