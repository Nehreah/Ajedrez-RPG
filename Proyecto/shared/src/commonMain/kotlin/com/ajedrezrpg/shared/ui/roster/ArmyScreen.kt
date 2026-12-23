package com.ajedrezrpg.shared.ui.roster

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.ajedrezrpg.shared.design.RealmBanner
import com.ajedrezrpg.shared.design.FounderFace
import com.ajedrezrpg.shared.design.hasFounderFace
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ajedrezrpg.shared.design.AjedrezCard
import com.ajedrezrpg.shared.design.AjedrezPrimaryButton
import com.ajedrezrpg.shared.design.AjedrezSecondaryButton
import com.ajedrezrpg.shared.design.LocalSpacing
import com.ajedrezrpg.shared.design.OrderEmblemGlyph
import com.ajedrezrpg.shared.design.ScreenTopBar
import com.ajedrezrpg.shared.design.SectionHeader
import com.ajedrezrpg.shared.design.SoldierEmblemBadge
import com.ajedrezrpg.shared.design.SoldierPortrait
import com.ajedrezrpg.shared.design.StatusPill
import com.ajedrezrpg.shared.domain.army.KingdomProfile
import com.ajedrezrpg.shared.domain.army.SoldierClass
import com.ajedrezrpg.shared.domain.army.SoldierOrder
import com.ajedrezrpg.shared.domain.army.SoldierProfile

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ArmyScreen(
    kingdom: KingdomProfile,
    selectedSoldierId: String,
    onSelectSoldier: (String) -> Unit,
    onOpenSoldierDetail: (String) -> Unit,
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
    var previewOnLightSquare by rememberSaveable { mutableStateOf(true) }
    val selectedSoldier = kingdom.soldierById(selectedSoldierId)
        ?: kingdom.soldiers.first()
    val officers = kingdom.soldiers.filter { it.baseClass != SoldierClass.PAWN }
    val pawns = kingdom.soldiers.filter { it.baseClass == SoldierClass.PAWN }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.md, vertical = spacing.sm),
        verticalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        ScreenTopBar(
            title = kingdom.name,
            subtitle = "Ejército de ${kingdom.soldiers.size} soldados",
            actionLabel = "Ajustes",
            onAction = onOpenSettings
        )

        RealmBanner(kingdom.order)
        AjedrezCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.sm)
            ) {
                OrderEmblemGlyph(order = kingdom.order, size = 38.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = kingdom.order.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = kingdom.order.shortDescription,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                AjedrezSecondaryButton(
                    text = "Orden",
                    onClick = onChangeOrder,
                    modifier = Modifier.testTag("army_change_order")
                )
            }
        }

        AjedrezPrimaryButton(
            text = "Jugar una partida",
            onClick = onOpenMatchSetup,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("open_match_setup")
        )

        AjedrezSecondaryButton(
            text = "Campaña · La caída de Eryndor",
            onClick = onOpenCampaign,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("open_campaign")
        )

        if (onOpenDungeon != null) {
            AjedrezSecondaryButton("Mazmorras · Ahorcado", onOpenDungeon,
                Modifier.fillMaxWidth().testTag("open_dungeon"))
        }

        AjedrezSecondaryButton(
            text = "Cuartel · recursos y memoria",
            onClick = onOpenBarracks,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("open_barracks")
        )

        // Vista destacada traducida del vestidor HTML nativo
        AjedrezCard(highlighted = true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.sm)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    FounderFace(selectedSoldier, 92.dp)
                    SoldierPortrait(
                        spec = selectedSoldier.spriteSpecFor(kingdom.order),
                        soldierId = selectedSoldier.id,
                        size = 92.dp,
                        isLightSquare = previewOnLightSquare,
                        selected = true,
                        contentDescription = "${selectedSoldier.name}, ${selectedSoldier.baseClass.soldierTitle} (${selectedSoldier.baseClass.chessName}), ${kingdom.order.displayName}"
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                        verticalArrangement = Arrangement.spacedBy(spacing.xxs)
                    ) {
                        StatusPill(text = selectedSoldier.startingSquare.uppercase(), highlighted = true)
                        if (selectedSoldier.isReferenceCharacter) {
                            StatusPill(text = "Fundadora")
                        }
                        SoldierEmblemBadge(emblem = selectedSoldier.emblem)
                    }
                    Text(
                        text = selectedSoldier.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${selectedSoldier.baseClass.soldierTitle} · ${selectedSoldier.baseClass.chessName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Equipo: ${selectedSoldier.appearanceFor(selectedSoldier.baseClass).armorStyle.displayName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = selectedSoldier.bioNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.xs)
            ) {
                AjedrezPrimaryButton(
                    text = "Nombre y equipo",
                    onClick = { onOpenSoldierDetail(selectedSoldier.id) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_soldier_detail")
                )
                AjedrezSecondaryButton(
                    text = if (previewOnLightSquare) "Casilla oscura" else "Casilla clara",
                    onClick = { previewOnLightSquare = !previewOnLightSquare }
                )
            }
        }

        SectionHeader(
            title = "Mando y guardia (${officers.size})",
            subtitle = "Rey, dama, torres, alfiles y caballos."
        )
        SoldierGridSection(
            soldiers = officers,
            order = kingdom.order,
            selectedSoldierId = selectedSoldier.id,
            lightStart = true,
            onSelect = onSelectSoldier,
            onOpen = onOpenSoldierDetail
        )

        SectionHeader(
            title = "Soldados rasos (${pawns.size})",
            subtitle = "Mara (e2) es el personaje de referencia para personalización."
        )
        SoldierGridSection(
            soldiers = pawns,
            order = kingdom.order,
            selectedSoldierId = selectedSoldier.id,
            lightStart = false,
            onSelect = onSelectSoldier,
            onOpen = onOpenSoldierDetail
        )

        AjedrezSecondaryButton(
            text = "Abrir muestrario técnico de Fase 0",
            onClick = onOpenFase0Sampler,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("open_fase0_sampler")
        )
        Spacer(Modifier.height(spacing.sm))
    }
}

@Composable
private fun SoldierGridSection(
    soldiers: List<SoldierProfile>,
    order: SoldierOrder,
    selectedSoldierId: String,
    lightStart: Boolean,
    onSelect: (String) -> Unit,
    onOpen: (String) -> Unit
) {
    val spacing = LocalSpacing.current
    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
        val columns = if (LocalDensity.current.fontScale >= 1.25f) 1 else 2
        soldiers.chunked(columns).forEachIndexed { rowIndex, rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.xs)
            ) {
                rowItems.forEachIndexed { colIndex, soldier ->
                    val isLight = ((rowIndex + colIndex) % 2 == 0) == lightStart
                    SoldierRowCard(
                        soldier = soldier,
                        order = order,
                        selected = soldier.id == selectedSoldierId,
                        isLightSquare = isLight,
                        onClick = {
                            if (soldier.id == selectedSoldierId) {
                                onOpen(soldier.id)
                            } else {
                                onSelect(soldier.id)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (rowItems.size == 1 && columns == 2) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun SoldierRowCard(
    soldier: SoldierProfile,
    order: SoldierOrder,
    selected: Boolean,
    isLightSquare: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = LocalSpacing.current
    val armor = soldier.appearanceFor(soldier.baseClass).armorStyle

    Surface(
        modifier = modifier
            .heightIn(min = 68.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = "${soldier.name}, ${soldier.baseClass.soldierTitle} (${soldier.baseClass.chessName}), casilla ${soldier.startingSquare}, equipo de ${armor.displayName.lowercase()}"
            }
            .testTag("soldier_card_${soldier.id}"),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.xs)
        ) {
            if (hasFounderFace(soldier.id)) {
                FounderFace(soldier, 44.dp)
            } else SoldierPortrait(
                spec = soldier.spriteSpecFor(order),
                size = 44.dp,
                isLightSquare = isLightSquare,
                selected = selected,
                contentDescription = null
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = soldier.name,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${soldier.startingSquare.uppercase()} · ${soldier.baseClass.chessName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = armor.displayName,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
