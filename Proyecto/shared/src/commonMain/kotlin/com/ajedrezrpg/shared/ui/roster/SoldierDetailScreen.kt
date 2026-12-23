package com.ajedrezrpg.shared.ui.roster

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import com.ajedrezrpg.shared.design.SoldierEmblemBadge
import com.ajedrezrpg.shared.design.SoldierPortrait
import com.ajedrezrpg.shared.design.StatusPill
import com.ajedrezrpg.shared.domain.army.ArmorStyle
import com.ajedrezrpg.shared.domain.army.ArmyFactory
import com.ajedrezrpg.shared.domain.army.EquipmentSlot
import com.ajedrezrpg.shared.domain.army.SoldierAppearance
import com.ajedrezrpg.shared.domain.army.SoldierClass
import com.ajedrezrpg.shared.domain.army.SoldierOrder
import com.ajedrezrpg.shared.domain.army.SoldierProfile
import com.ajedrezrpg.shared.domain.army.SoldierSpriteSpec

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SoldierDetailScreen(
    soldier: SoldierProfile,
    order: SoldierOrder,
    onRename: (String) -> Unit,
    onSaveAppearance: (SoldierClass, SoldierAppearance) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = LocalSpacing.current
    var draftName by remember(soldier.id, soldier.name) { mutableStateOf(soldier.name) }
    var previewClass by rememberSaveable(soldier.id) { mutableStateOf(soldier.baseClass) }
    val savedAppearanceForClass = soldier.appearanceFor(previewClass)
    var draftArmor by remember(soldier.id, previewClass, savedAppearanceForClass) {
        mutableStateOf(savedAppearanceForClass.armorStyle)
    }

    LaunchedEffect(soldier.id, previewClass, savedAppearanceForClass.armorStyle) {
        draftArmor = savedAppearanceForClass.armorStyle
    }

    val hasUnsavedNameChange = draftName.trim() != soldier.name && draftName.isNotBlank()
    val hasUnsavedEquipmentChange = draftArmor != savedAppearanceForClass.armorStyle
    val previewSpec = SoldierSpriteSpec(
        order = order,
        soldierClass = previewClass,
        armorStyle = draftArmor
    )
    val previewClasses = if (soldier.baseClass == SoldierClass.PAWN) {
        listOf(SoldierClass.PAWN, SoldierClass.BISHOP, SoldierClass.KNIGHT, SoldierClass.ROOK, SoldierClass.QUEEN)
    } else {
        listOf(soldier.baseClass)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.md, vertical = spacing.sm),
        verticalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        ScreenTopBar(
            title = soldier.name,
            subtitle = "${soldier.baseClass.soldierTitle} (${soldier.baseClass.chessName}) · Casilla ${soldier.startingSquare.uppercase()}",
            onBack = onBack
        )

        com.ajedrezrpg.shared.design.FounderFace(soldier, 112.dp)
        // Identidad y rasgos
        AjedrezCard {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                verticalArrangement = Arrangement.spacedBy(spacing.xxs)
            ) {
                if (soldier.isReferenceCharacter) StatusPill(text = "Fundadora", highlighted = true)
                SoldierEmblemBadge(emblem = soldier.emblem)
                soldier.traits.forEach { trait ->
                    StatusPill(text = trait)
                }
            }
            Text(
                text = "Origen: ${soldier.origin} · Emblema: ${soldier.emblem.displayName}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = soldier.bioNote,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        // Edición de nombre (conserva ID permanente)
        AjedrezCard {
            SectionHeader(
                title = "Nombre del soldado",
                subtitle = "Cambiar el nombre conserva su ID (${soldier.id}), su equipo y su historia."
            )
            OutlinedTextField(
                value = draftName,
                onValueChange = { draftName = it.take(ArmyFactory.MAX_SOLDIER_NAME_LENGTH) },
                label = { Text("Nombre visible") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("soldier_name_input")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
                AjedrezPrimaryButton(
                    text = "Guardar nombre",
                    onClick = { onRename(draftName) },
                    enabled = hasUnsavedNameChange,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_soldier_name")
                )
                AjedrezSecondaryButton(
                    text = "Revertir",
                    onClick = { draftName = soldier.name },
                    enabled = draftName != soldier.name
                )
            }
        }

        // Vestidor individual con vista previa antes de guardar
        AjedrezCard(highlighted = hasUnsavedEquipmentChange) {
            SectionHeader(
                title = "Equipo (vista previa)",
                subtitle = if (hasUnsavedEquipmentChange) {
                    "Tienes cambios sin confirmar. Pulsa Confirmar para guardarlos o Cancelar para descartarlos."
                } else {
                    "La apariencia se guarda por ID y clase, separada de las reglas de juego."
                }
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    SoldierPortrait(
                        spec = previewSpec,
                        soldierId = soldier.id,
                        size = 112.dp,
                        isLightSquare = true,
                        selected = hasUnsavedEquipmentChange,
                        contentDescription = "Vista previa sobre casilla clara: ${previewSpec.accessibleDescription}"
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Casilla clara",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.padding(horizontal = 10.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    SoldierPortrait(
                        spec = previewSpec,
                        soldierId = soldier.id,
                        size = 112.dp,
                        isLightSquare = false,
                        selected = hasUnsavedEquipmentChange,
                        contentDescription = "Vista previa sobre casilla oscura: ${previewSpec.accessibleDescription}"
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Casilla oscura",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (previewClasses.size > 1) {
                Text(
                    text = "Probar apariencia por clase (promoción):",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalArrangement = Arrangement.spacedBy(spacing.xxs)
                ) {
                    previewClasses.forEach { cls ->
                        FilterChip(
                            selected = previewClass == cls,
                            onClick = { previewClass = cls },
                            label = {
                                Text(
                                    if (cls == soldier.baseClass) "${cls.soldierTitle} (base)" else cls.soldierTitle
                                )
                            },
                            modifier = Modifier.testTag("preview_class_${cls.id}")
                        )
                    }
                }
                if (!soldier.hasSavedAppearanceFor(previewClass)) {
                    Text(
                        text = "Sin variante guardada para ${previewClass.soldierTitle}: se muestra el conjunto base de campaña sin borrar tus preferencias de ${soldier.baseClass.soldierTitle}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = "Conjunto:",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
                ArmorStyle.entries.forEach { armor ->
                    FilterChip(
                        selected = draftArmor == armor,
                        onClick = { draftArmor = armor },
                        label = { Text(armor.displayName) },
                        modifier = Modifier.testTag("select_armor_${armor.id}")
                    )
                }
            }
            Text(
                text = "El uniforme es puramente cosmético: no cambia alcance, capturas, turnos ni comportamiento de la IA.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.xs)
            ) {
                AjedrezPrimaryButton(
                    text = "Confirmar equipo",
                    onClick = {
                        onSaveAppearance(
                            previewClass,
                            savedAppearanceForClass.copy(armorStyle = draftArmor)
                        )
                    },
                    enabled = hasUnsavedEquipmentChange,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("confirm_equipment")
                )
                AjedrezSecondaryButton(
                    text = "Cancelar",
                    onClick = { draftArmor = savedAppearanceForClass.armorStyle },
                    enabled = hasUnsavedEquipmentChange,
                    modifier = Modifier.testTag("cancel_equipment")
                )
            }
        }

        // Ranuras futuras y explicación de incompatibilidad
        AjedrezCard {
            SectionHeader(
                title = "Piezas individuales (planificadas)",
                subtitle = "Estado para ${previewClass.soldierTitle}:"
            )
            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                EquipmentSlot.entries.forEach { slot ->
                    val compatible = slot.isCompatibleWith(previewClass)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(spacing.xs)
                        ) {
                            Text(
                                text = slot.displayName,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            StatusPill(
                                text = if (compatible) "Próximamente" else "Incompatible"
                            )
                        }
                        Text(
                            text = slot.statusDescription(previewClass),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(spacing.sm))
    }
}
