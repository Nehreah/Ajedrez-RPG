package com.ajedrezrpg.shared.ui.roster

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ajedrezrpg.shared.design.CircularFounderPortrait
import com.ajedrezrpg.shared.design.HeroBannerHeader
import com.ajedrezrpg.shared.design.HeroScene
import com.ajedrezrpg.shared.design.LocalSpacing
import com.ajedrezrpg.shared.design.MedievalColors
import com.ajedrezrpg.shared.design.MedievalHexButton
import com.ajedrezrpg.shared.design.MedievalMenuRow
import com.ajedrezrpg.shared.design.OrderEmblemGlyph
import com.ajedrezrpg.shared.design.OrnamentalDivider
import com.ajedrezrpg.shared.design.SoldierPortrait
import com.ajedrezrpg.shared.design.UnitImage
import com.ajedrezrpg.shared.design.hasFounderFace
import com.ajedrezrpg.shared.domain.army.KingdomProfile
import com.ajedrezrpg.shared.design.MedievalSerif

/**
 * Hub principal del Reino (pantalla inicial tras fundar el reino).
 */
@Composable
fun ArmyScreen(
    kingdom: KingdomProfile,
    selectedSoldierId: String,
    onSelectSoldier: (String) -> Unit,
    onOpenSoldierDetail: (String) -> Unit,
    onOpenCompany: () -> Unit,
    onChangeOrder: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenFase0Sampler: () -> Unit,
    onOpenMatchSetup: () -> Unit,
    onOpenCampaign: () -> Unit,
    onOpenBarracks: () -> Unit,
    onOpenDungeon: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val spacing = LocalSpacing.current
    val selectedSoldier = kingdom.soldierById(selectedSoldierId)
        ?: kingdom.soldiers.first()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HeroBannerHeader(
            order = kingdom.order,
            rightActionLabel = "⚙",
            rightActionTag = "topbar_action",
            onRightAction = onOpenSettings,
            bannerHeight = 230.dp,
            hero = HeroScene.TREE
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OrderEmblemGlyph(order = kingdom.order, size = 34.dp)
                Column(horizontalAlignment = Alignment.Start) {
                    Text(
                        text = kingdom.name,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = MedievalSerif,
                            fontSize = 30.sp
                        ),
                        color = MedievalColors.Cream,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${kingdom.order.displayName} · ${kingdom.soldiers.size} soldados",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MedievalColors.Subtext
                        )
                        Text(
                            text = "Cambiar",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = MedievalSerif,
                                fontStyle = FontStyle.Italic
                            ),
                            color = MedievalColors.Gold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .clickable(role = Role.Button, onClick = onChangeOrder)
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                .testTag("army_change_order")
                        )
                    }
                }
            }

            OrnamentalDivider()

            MedievalHexButton(
                text = "Jugar partida",
                leadingGlyph = "⚔",
                onClick = onOpenMatchSetup,
                modifier = Modifier.testTag("open_match_setup")
            )

            Column(modifier = Modifier.fillMaxWidth()) {
                MedievalMenuRow(
                    title = "Campaña",
                    subtitle = "La caída de Eryndor",
                    leadingGlyph = "⚑",
                    onClick = onOpenCampaign,
                    modifier = Modifier.testTag("open_campaign")
                )
                if (onOpenDungeon != null) {
                    MedievalMenuRow(
                        title = "Mazmorras",
                        subtitle = "Desafíos de palabras",
                        leadingGlyph = "⛩",
                        onClick = onOpenDungeon,
                        modifier = Modifier.testTag("open_dungeon")
                    )
                }
                MedievalMenuRow(
                    title = "Cuartel",
                    subtitle = "Recursos y memoria",
                    leadingGlyph = "⛺",
                    onClick = onOpenBarracks,
                    modifier = Modifier.testTag("open_barracks")
                )
            }

            OrnamentalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Mi compañía",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = MedievalSerif,
                        fontSize = 22.sp
                    ),
                    color = MedievalColors.Cream,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Ver ejército →",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = MedievalSerif,
                        fontStyle = FontStyle.Italic
                    ),
                    color = MedievalColors.Gold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(role = Role.Button, onClick = onOpenCompany)
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                        .testTag("open_company")
                )
            }

            val cardShape = RoundedCornerShape(14.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(5.dp, cardShape)
                    .clip(cardShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF1E352A), Color(0xFF11221A))
                        )
                    )
                    .border(1.dp, MedievalColors.CardBorder, cardShape)
                    .clickable(role = Role.Button) { onOpenSoldierDetail(selectedSoldier.id) }
                    .padding(horizontal = 12.dp, vertical = 12.dp)
                    .testTag("open_soldier_detail"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularFounderPortrait(
                    soldier = selectedSoldier,
                    order = kingdom.order,
                    size = 88.dp,
                    selected = true
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = selectedSoldier.name,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = MedievalSerif,
                                fontSize = 23.sp
                            ),
                            color = MedievalColors.Cream,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(Color(0xFF253B30))
                                .border(1.dp, MedievalColors.GoldMuted, RoundedCornerShape(5.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = selectedSoldier.startingSquare.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MedievalColors.Cream
                            )
                        }
                    }
                    Text(
                        text = buildString {
                            append(selectedSoldier.baseClass.chessName)
                            if (selectedSoldier.isReferenceCharacter) append(" · Fundadora")
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = MedievalSerif),
                        color = MedievalColors.Subtext
                    )
                    Text(
                        text = "Editar soldado →",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = MedievalSerif,
                            fontStyle = FontStyle.Italic
                        ),
                        color = MedievalColors.Gold
                    )
                }

                Box(
                    modifier = Modifier
                        .size(66.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(
                            Brush.radialGradient(
                                listOf(Color(0xFF2D493A), Color(0xFF13241C))
                            )
                        )
                        .border(1.dp, MedievalColors.GoldMuted.copy(alpha = 0.7f), RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    UnitImage(
                        spec = selectedSoldier.spriteSpecFor(kingdom.order),
                        id = selectedSoldier.id,
                        label = null,
                        modifier = Modifier.size(58.dp)
                    )
                }
            }

            TextButton(
                onClick = onOpenFase0Sampler,
                modifier = Modifier.testTag("open_fase0_sampler")
            ) {
                Text(
                    text = "Muestrario técnico Fase 0",
                    style = MaterialTheme.typography.labelMedium,
                    color = MedievalColors.Subtext
                )
            }
            Spacer(Modifier.height(spacing.sm))
        }
    }
}
