package com.ajedrezrpg.shared.ui.roster

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ajedrezrpg.shared.design.BottomSelectionBar
import com.ajedrezrpg.shared.design.CircularFounderPortrait
import com.ajedrezrpg.shared.design.HeroBannerHeader
import com.ajedrezrpg.shared.design.LocalSpacing
import com.ajedrezrpg.shared.design.MedievalColors
import com.ajedrezrpg.shared.design.OrnamentalDivider
import com.ajedrezrpg.shared.design.RibbonHeader
import com.ajedrezrpg.shared.domain.army.KingdomProfile
import com.ajedrezrpg.shared.domain.army.SoldierClass
import com.ajedrezrpg.shared.domain.army.SoldierOrder
import com.ajedrezrpg.shared.domain.army.SoldierProfile

/**
 * Pantalla "Mi compañía": vista de registro completa de los 16 soldados agrupados en
 * Mando (Rey y Dama), Guardia (Torres, Alfiles, Caballos) y Soldados rasos (Peones).
 */
@Composable
fun CompanyScreen(
    kingdom: KingdomProfile,
    selectedSoldierId: String,
    onSelectSoldier: (String) -> Unit,
    onOpenSoldierDetail: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = LocalSpacing.current
    val selectedSoldier = kingdom.soldierById(selectedSoldierId) ?: kingdom.soldiers.first()
    val command = kingdom.soldiers.filter {
        it.baseClass == SoldierClass.KING || it.baseClass == SoldierClass.QUEEN
    }.sortedByDescending { it.baseClass == SoldierClass.KING }
    val guard = kingdom.soldiers.filter {
        it.baseClass == SoldierClass.ROOK ||
            it.baseClass == SoldierClass.BISHOP ||
            it.baseClass == SoldierClass.KNIGHT
    }
    val pawns = kingdom.soldiers.filter { it.baseClass == SoldierClass.PAWN }

    Column(
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            HeroBannerHeader(
                order = kingdom.order,
                onBack = onBack,
                bannerHeight = 148.dp
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.md),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(spacing.sm)
            ) {
                Text(
                    text = "❧  Mi compañía  ❧",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = FontFamily.Serif,
                        fontSize = 28.sp
                    ),
                    color = MedievalColors.Cream,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "${kingdom.order.displayName} · ${kingdom.soldiers.size} soldados",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = FontFamily.Serif,
                        fontStyle = FontStyle.Italic
                    ),
                    color = MedievalColors.Subtext,
                    textAlign = TextAlign.Center
                )

                OrnamentalDivider()

                RibbonHeader(title = "Mando")
                PortraitGroupGrid(
                    soldiers = command,
                    columns = 2,
                    portraitSize = 92.dp,
                    showClassName = true,
                    order = kingdom.order,
                    selectedSoldierId = selectedSoldier.id,
                    onSelect = onSelectSoldier,
                    onOpen = onOpenSoldierDetail
                )

                Spacer(Modifier.height(4.dp))
                RibbonHeader(title = "Guardia")
                PortraitGroupGrid(
                    soldiers = guard,
                    columns = 3,
                    portraitSize = 76.dp,
                    showClassName = true,
                    order = kingdom.order,
                    selectedSoldierId = selectedSoldier.id,
                    onSelect = onSelectSoldier,
                    onOpen = onOpenSoldierDetail
                )

                Spacer(Modifier.height(4.dp))
                RibbonHeader(title = "Soldados rasos")
                PortraitGroupGrid(
                    soldiers = pawns,
                    columns = 4,
                    portraitSize = 66.dp,
                    showClassName = false,
                    order = kingdom.order,
                    selectedSoldierId = selectedSoldier.id,
                    onSelect = onSelectSoldier,
                    onOpen = onOpenSoldierDetail
                )

                Spacer(Modifier.height(spacing.md))
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.md, vertical = spacing.sm)
        ) {
            BottomSelectionBar(
                soldier = selectedSoldier,
                order = kingdom.order,
                actionLabel = "Ver ficha →",
                onClick = { onOpenSoldierDetail(selectedSoldier.id) },
                modifier = Modifier.testTag("company_open_detail")
            )
        }
    }
}

@Composable
private fun PortraitGroupGrid(
    soldiers: List<SoldierProfile>,
    columns: Int,
    portraitSize: androidx.compose.ui.unit.Dp,
    showClassName: Boolean,
    order: SoldierOrder,
    selectedSoldierId: String,
    onSelect: (String) -> Unit,
    onOpen: (String) -> Unit
) {
    val spacing = LocalSpacing.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
        soldiers.chunked(columns).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.xs)
            ) {
                rowItems.forEach { soldier ->
                    val selected = soldier.id == selectedSoldierId
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("soldier_card_${soldier.id}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        CircularFounderPortrait(
                            soldier = soldier,
                            order = order,
                            size = portraitSize,
                            selected = selected,
                            onClick = {
                                if (selected) onOpen(soldier.id) else onSelect(soldier.id)
                            }
                        )
                        Text(
                            text = "${soldier.name} · ${soldier.startingSquare.uppercase()}",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = FontFamily.Serif
                            ),
                            color = if (selected) MedievalColors.Gold else MedievalColors.Cream,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        if (showClassName) {
                            Text(
                                text = soldier.baseClass.chessName,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Serif,
                                    fontStyle = FontStyle.Italic
                                ),
                                color = MedievalColors.Subtext,
                                maxLines = 1,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                repeat(columns - rowItems.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}
