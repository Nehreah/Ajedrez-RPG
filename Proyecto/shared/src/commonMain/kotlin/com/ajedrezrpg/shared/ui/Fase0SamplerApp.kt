package com.ajedrezrpg.shared.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ajedrezrpg.shared.design.AjedrezRpgTheme
import com.ajedrezrpg.shared.design.BoardPalette
import com.ajedrezrpg.shared.design.PixelSprite
import com.ajedrezrpg.shared.design.SpriteCatalog
import com.ajedrezrpg.shared.domain.army.ArmorStyle
import com.ajedrezrpg.shared.domain.army.SoldierClass
import com.ajedrezrpg.shared.domain.army.SoldierOrder
import com.ajedrezrpg.shared.domain.army.SoldierSpriteSpec
import kotlin.math.roundToInt

/**
 * Pantalla de prueba de la Fase 0: muestra las seis clases de soldados en una
 * cuadrícula 3 × 2 de casillas reales de un tablero de ocho columnas.
 */
@Composable
fun Fase0SamplerApp() {
    var darkTheme by rememberSaveable { mutableStateOf(true) }
    var selectedOrder by rememberSaveable { mutableStateOf(SoldierOrder.ONICE) }
    var selectedArmor by rememberSaveable { mutableStateOf(ArmorStyle.CAMPANA) }
    var selectedClass by rememberSaveable { mutableStateOf(SoldierClass.PAWN) }

    AjedrezRpgTheme(darkTheme = darkTheme) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Header(
                    darkTheme = darkTheme,
                    onDarkThemeChange = { darkTheme = it }
                )

                SelectorSection(
                    selectedOrder = selectedOrder,
                    onOrderSelected = { selectedOrder = it },
                    selectedArmor = selectedArmor,
                    onArmorSelected = { selectedArmor = it }
                )

                BoardSampler(
                    order = selectedOrder,
                    armor = selectedArmor,
                    selectedClass = selectedClass,
                    onClassSelected = { selectedClass = it }
                )

                SelectedSoldierCard(
                    order = selectedOrder,
                    armor = selectedArmor,
                    soldierClass = selectedClass
                )

                Text(
                    text = "48 candidatos de referencia · PNG 32 × 32 · recursos en drawable/",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun Header(
    darkTheme: Boolean,
    onDarkThemeChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Ajedrez RPG simple",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Fase 0 · Muestrario de soldados",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 8.dp)
        ) {
            Text(
                text = "Tema oscuro",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.width(4.dp))
            Switch(
                checked = darkTheme,
                onCheckedChange = onDarkThemeChange,
                modifier = Modifier.semantics {
                    contentDescription = "Cambiar tema oscuro"
                    stateDescription = if (darkTheme) "Activado" else "Desactivado"
                }
            )
        }
    }
}

@Composable
private fun SelectorSection(
    selectedOrder: SoldierOrder,
    onOrderSelected: (SoldierOrder) -> Unit,
    selectedArmor: ArmorStyle,
    onArmorSelected: (ArmorStyle) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = "Orden",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SoldierOrder.entries.forEach { order ->
                FilterChip(
                    selected = order == selectedOrder,
                    onClick = { onOrderSelected(order) },
                    label = { Text(order.shortName) },
                    modifier = Modifier.testTag("order_${order.id}")
                )
            }
        }
        Text(
            text = selectedOrder.shortDescription,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Armadura",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ArmorStyle.entries.forEach { armor ->
                FilterChip(
                    selected = armor == selectedArmor,
                    onClick = { onArmorSelected(armor) },
                    label = { Text(armor.displayName) },
                    modifier = Modifier.testTag("armor_${armor.id}")
                )
            }
        }
    }
}

@Composable
private fun BoardSampler(
    order: SoldierOrder,
    armor: ArmorStyle,
    selectedClass: SoldierClass,
    onClassSelected: (SoldierClass) -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val density = LocalDensity.current
        // Una casilla real de un tablero de ocho columnas que ocupa el ancho útil.
        val squareSize = maxWidth / 8f
        val squarePx = with(density) { squareSize.roundToPx() }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Muestrario 3 × 2 · casilla de ${formatDp(squareSize)} dp (${squarePx} px)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outline,
                        shape = RoundedCornerShape(4.dp)
                    )
            ) {
                repeat(2) { row ->
                    Row {
                        repeat(3) { column ->
                            val soldierClass = SoldierClass.entries[row * 3 + column]
                            val isLightSquare = (row + column) % 2 == 0
                            SamplerSquare(
                                soldierClass = soldierClass,
                                order = order,
                                armor = armor,
                                isLightSquare = isLightSquare,
                                selected = soldierClass == selectedClass,
                                size = squareSize,
                                onClick = { onClassSelected(soldierClass) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SamplerSquare(
    soldierClass: SoldierClass,
    order: SoldierOrder,
    armor: ArmorStyle,
    isLightSquare: Boolean,
    selected: Boolean,
    size: Dp,
    onClick: () -> Unit
) {
    val spec = SoldierSpriteSpec(order, soldierClass, armor)
    val tileColor = if (isLightSquare) BoardPalette.LightSquare else BoardPalette.DarkSquare
    val selectionColor = if (isLightSquare) BoardPalette.SelectionBorderDark else BoardPalette.SelectionBorder
    val squareDescription = buildString {
        append(spec.accessibleDescription)
        append(", casilla ")
        append(if (isLightSquare) "clara" else "oscura")
    }

    Box(
        modifier = Modifier
            .size(size)
            .background(tileColor)
            .then(
                if (selected) {
                    Modifier.border(width = 3.dp, color = selectionColor)
                } else {
                    Modifier
                }
            )
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.RadioButton
            )
            .semantics {
                contentDescription = squareDescription
                stateDescription = if (selected) "Seleccionado" else "No seleccionado"
            }
            .testTag("sampler_${spec.resourceId}")
    ) {
        PixelSprite(
            resource = SpriteCatalog.resolve(spec),
            contentDescription = null,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun SelectedSoldierCard(
    order: SoldierOrder,
    armor: ArmorStyle,
    soldierClass: SoldierClass
) {
    val spec = SoldierSpriteSpec(order, soldierClass, armor)
    val resource = SpriteCatalog.resolve(spec)
    val density = LocalDensity.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Soldado seleccionado",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = soldierClass.soldierTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${soldierClass.chessName} · ${order.displayName} · ${armor.displayName}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = soldierClass.roleSummary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val densityLocal = LocalDensity.current
                val previewSize = minOf((maxWidth / 2f) - 6.dp, 144.dp)
                val previewPx = with(densityLocal) { previewSize.roundToPx() }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PreviewTile(
                            resource = resource,
                            isLightSquare = true,
                            size = previewSize,
                            description = "${spec.accessibleDescription}, vista ampliada sobre casilla clara"
                        )
                        Spacer(Modifier.width(12.dp))
                        PreviewTile(
                            resource = resource,
                            isLightSquare = false,
                            size = previewSize,
                            description = "${spec.accessibleDescription}, vista ampliada sobre casilla oscura"
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Vista ampliada: ${formatDp(previewSize)} dp · ${previewPx} px",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Densidad de pantalla: ${formatDensity(density.density)}× · casilla base: ${resourcePath(spec)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PreviewTile(
    resource: org.jetbrains.compose.resources.DrawableResource,
    isLightSquare: Boolean,
    size: Dp,
    description: String
) {
    val tileColor = if (isLightSquare) BoardPalette.LightSquare else BoardPalette.DarkSquare
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(4.dp))
            .background(tileColor)
            .semantics { contentDescription = description }
            .testTag(if (isLightSquare) "preview_light" else "preview_dark")
    ) {
        PixelSprite(
            resource = resource,
            contentDescription = null,
            modifier = Modifier.fillMaxSize()
        )
    }
}

private fun formatDp(value: Dp): String {
    val rounded = (value.value * 10f).roundToInt() / 10f
    return if (rounded % 1f == 0f) rounded.toInt().toString() else rounded.toString()
}

private fun formatDensity(value: Float): String {
    val rounded = (value * 100f).roundToInt() / 100f
    return rounded.toString()
}

private fun resourcePath(spec: SoldierSpriteSpec): String =
    "drawable/${spec.resourceId}.png"
