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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ajedrezrpg.shared.design.AjedrezCard
import com.ajedrezrpg.shared.design.AjedrezPrimaryButton
import com.ajedrezrpg.shared.design.HeroBannerHeader
import com.ajedrezrpg.shared.design.HeroScene
import com.ajedrezrpg.shared.design.LocalSpacing
import com.ajedrezrpg.shared.design.MedievalColors
import com.ajedrezrpg.shared.design.MedievalHexButton
import com.ajedrezrpg.shared.design.OrderEmblemGlyph
import com.ajedrezrpg.shared.design.OrnamentalDivider
import com.ajedrezrpg.shared.design.RibbonHeader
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
import com.ajedrezrpg.shared.design.MedievalSerif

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
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HeroBannerHeader(
            order = kingdom.order,
            onBack = onBack,
            bannerHeight = 178.dp,
            hero = HeroScene.CAMPAIGN
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            Text(
                text = "Jugar partida",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = MedievalSerif,
                    fontSize = 28.sp
                ),
                color = MedievalColors.Cream,
                textAlign = TextAlign.Center
            )
            Text(
                text = "${kingdom.name} · ${kingdom.order.displayName}",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = MedievalSerif,
                    fontStyle = FontStyle.Italic
                ),
                color = MedievalColors.Subtext,
                textAlign = TextAlign.Center
            )

            OrnamentalDivider()

            if (onNearby != null) {
                MedievalHexButton(
                    text = "Duelo cercano (LAN / BT)",
                    leadingGlyph = "⚔",
                    onClick = onNearby
                )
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

            RibbonHeader(title = "Escenarios")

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
                    text = "Guardado automático",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MedievalSerif),
                    color = MedievalColors.Cream
                )
                Text(
                    text = "Cada jugada guarda posición, historial, identidades y revisión. Si cierras la app en turno rival, al volver se reanuda esa misma jugada.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MedievalColors.Subtext
                )
            }
            Spacer(Modifier.height(spacing.md))
        }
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
                    color = MedievalColors.Gold
                )
                Text(
                    text = match.scenario.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MedievalSerif),
                    color = MedievalColors.Cream
                )
                Text(
                    text = turnSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MedievalColors.Subtext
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
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MedievalSerif),
                    color = MedievalColors.Cream
                )
                Text(
                    text = scenario.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MedievalColors.Subtext
                )
            }
            StatusPill(
                text = if (scenario.variant == GameVariant.CLASSIC) "Jaque mate" else "Sin rey rival",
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
                    color = MedievalColors.Cream
                )
                Text(
                    text = if (scenario == MatchScenario.QUEEN_WITHOUT_CROWN) {
                        "Objetivo: capturar a Isolde (d8) y a sus dos caballeros (b8 y g8)."
                    } else {
                        "Objetivo: jaque mate con la formación clásica completa."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MedievalColors.Subtext
                )
            }
            SoldierPortrait(
                spec = enemyPreview,
                size = 48.dp,
                isLightSquare = false,
                contentDescription = null
            )
        }

        AjedrezPrimaryButton(
            text = if (isActiveScenario) "Reiniciar escenario" else "Empezar partida",
            onClick = onStart,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("start_match_${scenario.id}")
        )
    }
}
