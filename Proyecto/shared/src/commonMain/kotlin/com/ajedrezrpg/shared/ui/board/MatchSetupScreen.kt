package com.ajedrezrpg.shared.ui.board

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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ajedrezrpg.shared.design.AjedrezCard
import com.ajedrezrpg.shared.design.AjedrezPrimaryButton
import com.ajedrezrpg.shared.design.AjedrezSecondaryButton
import com.ajedrezrpg.shared.design.LocalSpacing
import com.ajedrezrpg.shared.design.OrderEmblemGlyph
import com.ajedrezrpg.shared.design.ScreenTopBar
import com.ajedrezrpg.shared.design.SectionHeader
import com.ajedrezrpg.shared.design.SoldierPortrait
import com.ajedrezrpg.shared.design.StatusPill
import com.ajedrezrpg.shared.domain.army.ArmorStyle
import com.ajedrezrpg.shared.domain.army.KingdomProfile
import com.ajedrezrpg.shared.domain.army.SoldierClass
import com.ajedrezrpg.shared.domain.army.SoldierSpriteSpec
import com.ajedrezrpg.shared.domain.chess.GameOutcome
import com.ajedrezrpg.shared.domain.chess.GameVariant
import com.ajedrezrpg.shared.domain.chess.MatchFactory
import com.ajedrezrpg.shared.domain.chess.MatchScenario
import com.ajedrezrpg.shared.domain.chess.MatchState
import com.ajedrezrpg.shared.domain.chess.Position
import com.ajedrezrpg.shared.domain.chess.Side

@Composable
fun MatchSetupScreen(
    kingdom: KingdomProfile,
    activeMatch: MatchState?,
    activePosition: Position?,
    activeOutcome: GameOutcome?,
    onStartScenario: (MatchScenario) -> Unit,
    onContinueActive: () -> Unit,
    onBack: () -> Unit,
    onNearby: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val spacing = LocalSpacing.current
    var scenarioToConfirm by remember { mutableStateOf<MatchScenario?>(null) }
    val activeIsOngoing = activeMatch != null && activeOutcome is GameOutcome.Ongoing

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.md, vertical = spacing.sm),
        verticalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        ScreenTopBar(
            title = "Jugar",
            subtitle = "Primer encuentro · ${kingdom.name}",
            onBack = onBack
        )

        if (onNearby != null) {
            AjedrezPrimaryButton("Buscar rivales · Bluetooth o Wi-Fi LAN", onNearby, Modifier.fillMaxWidth())
        }

        if (activeMatch != null) {
            ActiveMatchCard(
                kingdom = kingdom,
                match = activeMatch,
                position = activePosition,
                outcome = activeOutcome,
                onContinue = onContinueActive
            )
        }

        SectionHeader(
            title = "Elegir escenario",
            subtitle = "Dos partidas offline contra el rival inicial; cada jugada se guarda al confirmarse."
        )

        MatchScenario.entries.forEach { scenario ->
            ScenarioCard(
                scenario = scenario,
                kingdom = kingdom,
                isActiveScenario = activeMatch?.scenario == scenario && activeIsOngoing,
                onStart = {
                    if (activeIsOngoing) {
                        scenarioToConfirm = scenario
                    } else {
                        onStartScenario(scenario)
                    }
                }
            )
        }

        AjedrezCard {
            Text(
                text = "Guardado y reanudación",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "La partida activa guarda posición, historial, identidades y revisión. Si cierras " +
                    "la aplicación durante el turno rival, al reabrir se calculará una sola respuesta " +
                    "para esa misma revisión.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(spacing.sm))
    }

    val pending = scenarioToConfirm
    if (pending != null) {
        AlertDialog(
            onDismissRequest = { scenarioToConfirm = null },
            title = { Text("¿Empezar una partida nueva?") },
            text = {
                Text(
                    "Tienes una partida en curso. Si empiezas \"${pending.title}\", " +
                        "se reemplazará la partida activa guardada."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scenarioToConfirm = null
                        onStartScenario(pending)
                    },
                    modifier = Modifier.testTag("confirm_new_match")
                ) {
                    Text("Empezar nueva")
                }
            },
            dismissButton = {
                TextButton(onClick = { scenarioToConfirm = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun ActiveMatchCard(
    kingdom: KingdomProfile,
    match: MatchState,
    position: Position?,
    outcome: GameOutcome?,
    onContinue: () -> Unit
) {
    val spacing = LocalSpacing.current
    val turnSummary = when {
        outcome is GameOutcome.Ongoing && position != null -> {
            val side = if (position.sideToMove == Side.WHITE) "tu turno" else "turno rival"
            "$side · ${match.moveHistory.size} jugadas"
        }
        outcome != null -> describeOutcome(outcome)?.headline ?: "Partida guardada"
        else -> "${match.moveHistory.size} jugadas"
    }

    AjedrezCard(highlighted = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            OrderEmblemGlyph(
                order = MatchFactory.enemyOrderFor(kingdom.order),
                size = 36.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Partida en curso",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = match.scenario.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = turnSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        AjedrezPrimaryButton(
            text = "Continuar partida",
            onClick = onContinue,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("continue_active_match")
        )
    }
}

@Composable
private fun ScenarioCard(
    scenario: MatchScenario,
    kingdom: KingdomProfile,
    isActiveScenario: Boolean,
    onStart: () -> Unit
) {
    val spacing = LocalSpacing.current
    val enemyOrder = MatchFactory.enemyOrderFor(kingdom.order)
    val playerPreview = SoldierSpriteSpec(
        order = kingdom.order,
        soldierClass = SoldierClass.PAWN,
        armorStyle = ArmorStyle.CAMPANA
    )
    val enemyPreview = SoldierSpriteSpec(
        order = enemyOrder,
        soldierClass = if (scenario == MatchScenario.QUEEN_WITHOUT_CROWN) {
            SoldierClass.QUEEN
        } else {
            SoldierClass.KING
        },
        armorStyle = ArmorStyle.CAMPANA
    )

    AjedrezCard(highlighted = isActiveScenario) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            OrderEmblemGlyph(order = enemyOrder, size = 34.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = scenario.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = scenario.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StatusPill(
                text = if (scenario.variant == GameVariant.CLASSIC) {
                    "Jaque mate"
                } else {
                    "Sin rey rival"
                },
                highlighted = isActiveScenario
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            SoldierPortrait(
                spec = playerPreview,
                size = 48.dp,
                isLightSquare = true,
                contentDescription = null
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${kingdom.order.shortName} vs ${enemyOrder.shortName}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (scenario == MatchScenario.QUEEN_WITHOUT_CROWN) {
                        "Objetivo: capturar a Isolde (d8) y a sus dos caballeros (b8 y g8). " +
                            "Tu rey sigue siendo obligatorio."
                    } else {
                        "Objetivo: jaque mate con la formación clásica completa. " +
                            "El rival elige jugadas legales con criterio material simple."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            SoldierPortrait(
                spec = enemyPreview,
                size = 48.dp,
                isLightSquare = false,
                contentDescription = null
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.xs)
        ) {
            AjedrezPrimaryButton(
                text = if (isActiveScenario) "Reiniciar escenario" else "Empezar partida",
                onClick = onStart,
                modifier = Modifier
                    .weight(1f)
                    .testTag("start_match_${scenario.id}")
            )
        }
    }
}
