package com.ajedrezrpg.shared.ui.barracks

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ajedrezrpg.shared.design.AjedrezCard
import com.ajedrezrpg.shared.design.AjedrezPrimaryButton
import com.ajedrezrpg.shared.design.AjedrezSecondaryButton
import com.ajedrezrpg.shared.design.LocalSpacing
import com.ajedrezrpg.shared.design.ScreenTopBar
import com.ajedrezrpg.shared.design.SectionHeader
import com.ajedrezrpg.shared.design.StatusPill
import com.ajedrezrpg.shared.domain.army.KingdomProfile
import com.ajedrezrpg.shared.domain.army.SoldierProfile
import com.ajedrezrpg.shared.domain.campaign.CampaignState
import com.ajedrezrpg.shared.domain.campaign.CampaignStatus
import com.ajedrezrpg.shared.domain.progression.ArmyProgression
import com.ajedrezrpg.shared.domain.progression.CaptureReproduction
import com.ajedrezrpg.shared.domain.progression.ProgressionCatalog
import com.ajedrezrpg.shared.domain.progression.SoldierSpecialization
import com.ajedrezrpg.shared.domain.progression.TitleId
import com.ajedrezrpg.shared.domain.progression.TrainingCatalog

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BarracksScreen(
    kingdom: KingdomProfile,
    progression: ArmyProgression,
    campaign: CampaignState?,
    reproduction: CaptureReproduction?,
    onPrepareCompany: () -> Unit,
    onRecruitSuccessor: (String) -> Unit,
    onReinstateVeteran: (String, String) -> Unit,
    onPurchaseSpecialization: (String, SoldierSpecialization) -> Unit,
    onOpenTraining: (String) -> Unit,
    onReproduceTitle: (TitleId) -> Unit,
    onBack: () -> Unit,
    catalog: ProgressionCatalog = ProgressionCatalog(),
    modifier: Modifier = Modifier
) {
    val spacing = LocalSpacing.current
    val activeCampaign = campaign?.status == CampaignStatus.ACTIVE
    var specializationSoldierId by rememberSaveable(kingdom.id) {
        mutableStateOf(kingdom.soldiers.firstOrNull()?.id.orEmpty())
    }
    val specializationSoldier = kingdom.soldierById(specializationSoldierId)
        ?: kingdom.soldiers.firstOrNull()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.md, vertical = spacing.sm),
        verticalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        ScreenTopBar(
            title = "Cuartel",
            subtitle = "Memoria y recursos de ${kingdom.name}",
            onBack = onBack
        )

        AjedrezCard(highlighted = true) {
            Text(
                text = "Saldos del cuartel",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                verticalArrangement = Arrangement.spacedBy(spacing.xxs)
            ) {
                StatusPill(text = "${progression.resources.gold} oro", highlighted = true)
                StatusPill(text = "${progression.resources.supplies} provisiones", highlighted = true)
                StatusPill(text = "${progression.resources.knowledge} conocimiento")
                StatusPill(
                    text = if (progression.companyPrepared) "Compañía lista" else "Compañía por preparar",
                    highlighted = !progression.companyPrepared
                )
            }
            Text(
                text = "Reclutar sucesor: ${catalog.recruitCost.describe()}. " +
                    "Preparar compañía: ${catalog.companyPreparationCost.describe()}. " +
                    "Especialización: ${catalog.specializationCost.describe()}.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (activeCampaign) {
                Text(
                    text = "Expedición activa: no se pueden gastar recursos hasta terminarla o retirarla. " +
                        "Las recompensas de capítulo se guardan en el cuartel.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Text(
                text = if (progression.companyPrepared) {
                    "La próxima compañía está preparada para partir."
                } else {
                    "La expedición anterior cerró: prepara la próxima compañía con provisiones antes de partir."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!progression.companyPrepared) {
                AjedrezPrimaryButton(
                    text = "Preparar compañía",
                    onClick = onPrepareCompany,
                    enabled = !activeCampaign,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("barracks_prepare_company")
                )
            }
        }

        SectionHeader(
            title = "Entrenamiento",
            subtitle = "Problemas propios sin esperas. Cada solución concede ${catalog.trainingReward.describe()} " +
                "y puede repetirse como vía gratuita."
        )
        TrainingCatalog.problems.forEach { problem ->
            val solved = problem.id in progression.completedTrainingProblemIds
            AjedrezCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${problem.kind.title} · ${problem.title}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = problem.prompt,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (solved) {
                        StatusPill(text = "Resuelto", highlighted = true)
                    }
                }
                AjedrezSecondaryButton(
                    text = "Entrenar",
                    onClick = { onOpenTraining(problem.id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_training_${problem.id}")
                )
            }
        }

        SectionHeader(
            title = "Formación titular",
            subtitle = "Cambiar un titular archiva su biografía y conserva su ID histórico."
        )
        kingdom.soldiers.forEach { soldier ->
            AjedrezCard {
                SoldierSummary(soldier = soldier)
                Text(
                    text = "Reclutar sucesor: ${catalog.recruitCost.describe()}. " +
                        "El sucesor tendrá ID nuevo; ${soldier.name} pasará a la memoria histórica.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AjedrezSecondaryButton(
                    text = "Reclutar sucesor",
                    onClick = { onRecruitSuccessor(soldier.id) },
                    enabled = !activeCampaign,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("recruit_successor_${soldier.id}")
                )
            }
        }

        SectionHeader(
            title = "Memoria histórica (${progression.historicalProfiles.size})",
            subtitle = "Biografías anteriores conservadas. Un veterano vuelve con su ID original."
        )
        if (progression.historicalProfiles.isEmpty()) {
            AjedrezCard {
                Text(
                    text = "Aún no hay biografías archivadas. Al reclutar un sucesor o recuperar un veterano, " +
                        "el titular saliente quedará aquí.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        progression.historicalProfiles.forEach { veteran ->
            val holder = kingdom.soldiers.firstOrNull {
                it.startingSquare == veteran.startingSquare && it.baseClass == veteran.baseClass
            }
            AjedrezCard {
                SoldierSummary(soldier = veteran, archived = true)
                Text(
                    text = veteran.origin,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (holder != null) {
                    AjedrezSecondaryButton(
                        text = "Recuperar veterano en ${veteran.startingSquare.uppercase()}",
                        onClick = { onReinstateVeteran(veteran.id, holder.id) },
                        enabled = !activeCampaign,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reinstate_veteran_${veteran.id}")
                    )
                } else {
                    Text(
                        text = "Sin titular compatible en la formación actual.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        SectionHeader(
            title = "Especializaciones",
            subtitle = "Se compran con conocimiento. Son memoria y prestigio: no dan ventajas en duelos."
        )
        if (specializationSoldier != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(spacing.xs)
            ) {
                kingdom.soldiers.forEach { soldier ->
                    AjedrezSecondaryButton(
                        text = if (soldier.id == specializationSoldier.id) "· ${soldier.name}" else soldier.name,
                        onClick = { specializationSoldierId = soldier.id },
                        modifier = Modifier.testTag("specialization_select_${soldier.id}")
                    )
                }
            }
            val currentSpec = progression.specializationFor(specializationSoldier.id)
            AjedrezCard {
                Text(
                    text = "${specializationSoldier.name} · ${specializationSoldier.baseClass.soldierTitle}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Especialización actual: ${currentSpec?.displayName ?: "ninguna"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SoldierSpecialization.entries.forEach { specialization ->
                    AjedrezSecondaryButton(
                        text = if (currentSpec == specialization) {
                            "${specialization.displayName} (activa)"
                        } else {
                            "${specialization.displayName} · ${catalog.specializationCost.describe()}"
                        },
                        onClick = { onPurchaseSpecialization(specializationSoldier.id, specialization) },
                        enabled = !activeCampaign && currentSpec != specialization,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("specialization_${specializationSoldier.id}_${specialization.id}")
                    )
                }
            }
        }

        SectionHeader(
            title = "Títulos y crónicas",
            subtitle = "Eventos verificables con rival, turno y repetición local."
        )
        progression.titles.forEach { award ->
            AjedrezCard(highlighted = award.title == TitleId.FOUNDER) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = award.title.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = award.title.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(text = "Turno ${award.turn}")
                }
                Text(
                    text = "Rival: ${award.rival} · Repetición: ${award.replayMoves.size} jugada(s)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = award.chronicleText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                AjedrezSecondaryButton(
                    text = "Reproducir captura",
                    onClick = { onReproduceTitle(award.title) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reproduce_title_${award.title.id}")
                )
                if (reproduction?.award?.title == award.title) {
                    Text(
                        text = if (reproduction.verified) {
                            "Reproducción verificada · sin recursos ni ventajas."
                        } else {
                            "Reproducción no verificada."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (reproduction.verified) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.error
                        },
                        modifier = Modifier.testTag("reproduction_result_${award.title.id}")
                    )
                }
            }
        }

        Spacer(Modifier.height(spacing.sm))
    }
}

@Composable
private fun SoldierSummary(
    soldier: SoldierProfile,
    archived: Boolean = false
) {
    val spacing = LocalSpacing.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.xs)
        ) {
            Text(
                text = soldier.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            StatusPill(
                text = if (archived) "Veterano" else soldier.startingSquare.uppercase(),
                highlighted = !archived
            )
        }
        Text(
            text = "${soldier.baseClass.soldierTitle} · ${soldier.startingSquare.uppercase()} · ID ${soldier.id}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = "Rasgos: ${soldier.traits.joinToString(", ").ifBlank { "sin registrar" }}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = soldier.bioNote,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
