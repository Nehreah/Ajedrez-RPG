package com.ajedrezrpg.shared.ui.campaign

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
import com.ajedrezrpg.shared.design.ScreenTopBar
import com.ajedrezrpg.shared.design.SectionHeader
import com.ajedrezrpg.shared.design.StatusPill
import com.ajedrezrpg.shared.domain.army.KingdomProfile
import com.ajedrezrpg.shared.domain.campaign.CampaignChapter
import com.ajedrezrpg.shared.domain.campaign.CampaignState
import com.ajedrezrpg.shared.domain.campaign.CampaignStatus
import com.ajedrezrpg.shared.domain.progression.ArmyProgression
import com.ajedrezrpg.shared.domain.progression.ProgressionCatalog

@Composable
fun CampaignOverviewScreen(
    kingdom: KingdomProfile,
    campaign: CampaignState?,
    onStartCampaign: () -> Unit,
    onContinueCampaign: () -> Unit,
    onBack: () -> Unit,
    progression: ArmyProgression? = null,
    onPrepareCompany: () -> Unit = {},
    onOpenBarracks: () -> Unit = {},
    catalog: ProgressionCatalog = ProgressionCatalog(),
    modifier: Modifier = Modifier
) {
    val spacing = LocalSpacing.current
    var confirmNewExpedition by remember { mutableStateOf(false) }
    val campaignActive = campaign != null &&
        campaign.status == CampaignStatus.ACTIVE

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.md, vertical = spacing.sm),
        verticalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        ScreenTopBar(
            title = "La caída de Eryndor",
            subtitle = "Campaña offline · ${kingdom.name}",
            onBack = onBack
        )

        com.ajedrezrpg.shared.design.RealmBanner(kingdom.order)
        AjedrezCard(highlighted = campaign != null) {
            Text(
                text = "Campaña de cuatro capítulos",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Empiezas con tu formación de 16. Cada batalla es ajedrez real: las bajas " +
                    "son definitivas en la expedición, las promociones conservan su clase y los " +
                    "prisioneros mantienen su identidad. Se guarda automáticamente entre capítulos.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (campaign != null) {
                CampaignSummary(campaign = campaign)
            }
        }

        if (progression != null) {
            AjedrezCard(highlighted = !progression.companyPrepared) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Cuartel y próxima compañía",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${progression.resources.describe()} · " +
                                if (progression.companyPrepared) {
                                    "compañía preparada"
                                } else {
                                    "compañía por preparar (${catalog.companyPreparationCost.describe()})"
                                },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(
                        text = if (progression.companyPrepared) "Lista" else "Por preparar",
                        highlighted = progression.companyPrepared
                    )
                }
                if (!progression.companyPrepared) {
                    AjedrezPrimaryButton(
                        text = "Preparar compañía",
                        onClick = onPrepareCompany,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("campaign_prepare_company")
                    )
                }
                AjedrezSecondaryButton(
                    text = "Abrir Cuartel",
                    onClick = onOpenBarracks,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("campaign_open_barracks")
                )
            }
        }

        if (campaign != null && campaign.activeBattle != null) {
            when (campaign.resolution) {
                null -> AjedrezPrimaryButton(
                    text = "Continuar capítulo ${campaign.chapter.roman}",
                    onClick = onContinueCampaign,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("continue_campaign_chapter")
                )
                else -> AjedrezPrimaryButton(
                    text = "Ver resultado del capítulo ${campaign.chapter.roman}",
                    onClick = onContinueCampaign,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("continue_campaign_result")
                )
            }
        }

        AjedrezPrimaryButton(
            text = if (campaign == null) "Iniciar expedición" else "Nueva expedición",
            onClick = {
                if (campaignActive) {
                    confirmNewExpedition = true
                } else {
                    onStartCampaign()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("start_campaign")
        )

        SectionHeader(
            title = "Capítulos",
            subtitle = "Formaciones rivales con identidades propias y conducta diferenciada."
        )

        CampaignChapter.entries.forEach { chapter ->
            val completed = campaign?.completedChapters?.contains(chapter) == true
            val isCurrent = campaign?.chapter == chapter && campaign.status == CampaignStatus.ACTIVE
            val locked = campaign == null && chapter.order > 1
            ChapterCard(
                chapter = chapter,
                completed = completed,
                isCurrent = isCurrent,
                locked = locked
            )
        }

        AjedrezCard {
            Text(
                text = "Reglas de la campaña",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            val rules = listOf(
                "Blancas empiezan. En los capítulos I–III solo tu rey requiere protección y el rival nunca puede capturarlo.",
                "En I–III, si el rival se queda sin jugadas legales con piezas vivas, se rinde y sus supervivientes se retiran sin generar cautivos.",
                "Ahogado aliado o repetición en I–III permiten repetir el capítulo desde su entrada sin acumular recursos.",
                "El capítulo IV usa reglas clásicas; cualquier tablas permite repetir el capítulo.",
                "Si antes del capítulo IV solo queda tu rey, la expedición se cierra por retirada y podrás iniciar otra con los 16 personajes.",
                "Cada batalla reinicia captura al paso, contadores y enroque según sigan vivos el rey y las torres originales."
            )
            rules.forEach { rule ->
                Text(
                    text = "• $rule",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(spacing.sm))
    }

    if (confirmNewExpedition) {
        AlertDialog(
            onDismissRequest = { confirmNewExpedition = false },
            title = { Text("¿Iniciar una nueva expedición?") },
            text = {
                Text(
                    "Tienes una expedición en curso. Se reemplazará el guardado de campaña " +
                        "y volverás al capítulo I con los 16 personajes."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmNewExpedition = false
                        onStartCampaign()
                    },
                    modifier = Modifier.testTag("confirm_new_campaign")
                ) {
                    Text("Iniciar nueva")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmNewExpedition = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun CampaignSummary(campaign: CampaignState) {
    val spacing = LocalSpacing.current
    val fallen = campaign.roster.fallenSoldiers.size
    val promoted = campaign.roster.aliveSoldiers.count { it.isPromoted }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing.xs)
    ) {
        StatusPill(
            text = "Capítulo ${campaign.chapter.roman}",
            highlighted = true
        )
        StatusPill(text = "Vivos ${campaign.roster.aliveCount}/16")
        StatusPill(text = "Bajas $fallen")
        StatusPill(text = "Prisioneros ${campaign.prisoners.size}")
        if (promoted > 0) StatusPill(text = "Promociones $promoted")
    }
    val statusText = when (campaign.status) {
        CampaignStatus.ACTIVE -> when (campaign.resolution) {
            null -> "Expedición en curso: turno de juego guardado en el capítulo ${campaign.chapter.roman}."
            else -> "Capítulo ${campaign.chapter.roman} con resolución pendiente de confirmar."
        }
        CampaignStatus.VICTORY -> "¡Campaña completada! Registro final de 16 personajes conservado."
        CampaignStatus.DEFEAT -> "La expedición fue derrotada. Puedes iniciar una nueva."
        CampaignStatus.WITHDRAWN -> "La expedición se cerró por retirada. Ya puedes iniciar una nueva."
    }
    Text(
        text = statusText,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.testTag("campaign_status_text")
    )
}

@Composable
private fun ChapterCard(
    chapter: CampaignChapter,
    completed: Boolean,
    isCurrent: Boolean,
    locked: Boolean
) {
    AjedrezCard(highlighted = isCurrent) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LocalSpacing.current.xs)
        ) {
            StatusPill(text = "Capítulo ${chapter.roman}", highlighted = isCurrent)
            when {
                completed -> StatusPill(text = "Completado")
                isCurrent -> StatusPill(text = "En curso")
                locked -> StatusPill(text = "Bloqueado")
                else -> StatusPill(text = "Pendiente")
            }
        }
        Text(
            text = chapter.title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = chapter.subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = "Victoria: ${chapter.objective}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Conducta rival: ${campaignConductLabel(chapter)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium
        )
    }
}

fun campaignConductLabel(chapter: CampaignChapter): String = when (chapter) {
    CampaignChapter.CHAPTER_I -> "Isolde busca ataques dobles y pérdidas materiales."
    CampaignChapter.CHAPTER_II -> "Severin coordina líneas y defensa mutua."
    CampaignChapter.CHAPTER_III -> "Los hijos del reino avanzan protegidos y buscan promocionar."
    CampaignChapter.CHAPTER_IV -> "Oswald prioriza ganancias inmediatas y omite amenazas futuras."
}
