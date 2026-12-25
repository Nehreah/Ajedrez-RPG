package com.ajedrezrpg.shared.ui.campaign

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ajedrezrpg.shared.design.AjedrezCard
import com.ajedrezrpg.shared.design.AjedrezPrimaryButton
import com.ajedrezrpg.shared.design.AjedrezSecondaryButton
import com.ajedrezrpg.shared.design.ElegantGlyph
import com.ajedrezrpg.shared.design.ElegantIcon
import com.ajedrezrpg.shared.design.HeroBannerHeader
import com.ajedrezrpg.shared.design.HeroScene
import com.ajedrezrpg.shared.design.MedievalIcon
import com.ajedrezrpg.shared.design.LocalSpacing
import com.ajedrezrpg.shared.design.MedievalColors
import com.ajedrezrpg.shared.design.MedievalHexButton
import com.ajedrezrpg.shared.design.MedievalMenuRow
import com.ajedrezrpg.shared.design.OrnamentalDivider
import com.ajedrezrpg.shared.domain.army.KingdomProfile
import com.ajedrezrpg.shared.domain.campaign.CampaignChapter
import com.ajedrezrpg.shared.domain.campaign.CampaignState
import com.ajedrezrpg.shared.domain.campaign.CampaignStatus
import com.ajedrezrpg.shared.domain.campaign.CampaignStory
import com.ajedrezrpg.shared.domain.progression.ArmyProgression
import com.ajedrezrpg.shared.domain.progression.ProgressionCatalog
import com.ajedrezrpg.shared.design.MedievalSerif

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
    var showRulesDialog by remember { mutableStateOf(false) }
    var showLoreDialog by remember { mutableStateOf(false) }
    var selectedChapter by remember { mutableStateOf<CampaignChapter?>(null) }
    val campaignActive = campaign != null && campaign.status == CampaignStatus.ACTIVE

    val aliveCount = campaign?.roster?.aliveCount ?: kingdom.soldiers.size
    val fallenCount = campaign?.roster?.fallenSoldiers?.size ?: 0
    val prisonerCount = campaign?.prisoners?.size ?: 0

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HeroBannerHeader(
            order = kingdom.order,
            onBack = onBack,
            rightActionLabel = "ⓘ",
            rightActionTag = "campaign_rules_info",
            onRightAction = { showRulesDialog = true },
            bannerHeight = 205.dp,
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
                text = "La caída de Eryndor",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = MedievalSerif,
                    fontSize = 30.sp
                ),
                color = MedievalColors.Cream,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Campaña · ${kingdom.name}",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = MedievalSerif,
                    fontStyle = FontStyle.Italic
                ),
                color = MedievalColors.Subtext
            )

            OrnamentalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CampaignStat(icon = MedievalIcon.SWORD, text = "$aliveCount/16 soldados")
                Text("|", color = MedievalColors.GoldMuted.copy(alpha = 0.5f))
                CampaignStat(icon = MedievalIcon.CLOSE, text = "$fallenCount bajas")
                Text("|", color = MedievalColors.GoldMuted.copy(alpha = 0.5f))
                CampaignStat(icon = MedievalIcon.CHAIN, text = "$prisonerCount prisioneros")
            }

            val statusLine = when (campaign?.status) {
                CampaignStatus.ACTIVE -> when (campaign.resolution) {
                    null -> "Expedición en curso · Capítulo ${campaign.chapter.roman}"
                    else -> "Capítulo ${campaign.chapter.roman} · Resolución pendiente"
                }
                CampaignStatus.VICTORY -> "Campaña completada · $aliveCount soldados en pie · $prisonerCount prisioneros"
                CampaignStatus.DEFEAT -> "Expedición derrotada · Lista para reiniciar"
                CampaignStatus.WITHDRAWN -> "Expedición retirada · Lista para reiniciar"
                null -> "Sin expedición activa · Listos para partir"
            }

            Text(
                text = "•  $statusLine",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = MedievalSerif,
                    fontStyle = FontStyle.Italic
                ),
                color = MedievalColors.Gold,
                modifier = Modifier.testTag("campaign_status_text")
            )

            AjedrezCard {
                Text(
                    text = "Crónica de Eryndor",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = MedievalSerif,
                        fontSize = 20.sp
                    ),
                    color = MedievalColors.Cream
                )
                Text(
                    text = CampaignStory.CAMPAIGN_TAGLINE,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = MedievalSerif,
                        fontStyle = FontStyle.Italic
                    ),
                    color = MedievalColors.Subtext
                )
                val activeChapter = campaign?.chapter
                if (activeChapter != null) {
                    val lore = CampaignStory.loreFor(activeChapter)
                    Text(
                        text = "Capítulo ${activeChapter.roman} · ${lore.leaderTitle}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MedievalColors.Gold
                    )
                    Text(
                        text = lore.battlefield,
                        style = MaterialTheme.typography.bodySmall,
                        color = MedievalColors.Cream
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs)
                ) {
                    AjedrezSecondaryButton(
                        text = "Leer la crónica completa",
                        onClick = { showLoreDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("campaign_open_lore")
                    )
                    AjedrezSecondaryButton(
                        text = "Briefing del capítulo",
                        onClick = {
                            selectedChapter = campaign?.chapter ?: CampaignChapter.CHAPTER_I
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("campaign_open_briefing")
                    )
                }
            }

            if (progression != null && !progression.companyPrepared) {
                AjedrezPrimaryButton(
                    text = "Preparar compañía (${catalog.companyPreparationCost.describe()})",
                    onClick = onPrepareCompany,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("campaign_prepare_company")
                )
            }

            if (campaign != null && campaign.activeBattle != null) {
                val actionText = if (campaign.resolution == null) {
                    "Continuar expedición"
                } else {
                    "Ver resultado (${campaign.chapter.roman})"
                }
                val actionTag = if (campaign.resolution == null) {
                    "continue_campaign_chapter"
                } else {
                    "continue_campaign_result"
                }
                MedievalHexButton(
                    text = actionText,
                    trailingGlyph = "→",
                    onClick = onContinueCampaign,
                    modifier = Modifier.testTag(actionTag)
                )
            } else {
                MedievalHexButton(
                    text = "Iniciar expedición",
                    trailingGlyph = "→",
                    onClick = onStartCampaign,
                    modifier = Modifier.testTag("start_campaign")
                )
            }

            Spacer(Modifier.height(4.dp))

            Column(modifier = Modifier.fillMaxWidth()) {
                val chapters = CampaignChapter.entries
                chapters.forEachIndexed { index, chapter ->
                    val completed = campaign?.completedChapters?.contains(chapter) == true
                    val isCurrent = campaign?.chapter == chapter && campaign.status == CampaignStatus.ACTIVE
                    val locked = !completed && !isCurrent && (
                        (campaign == null && chapter.order > 1) ||
                            (campaign != null && chapter.order > campaign.chapter.order)
                        )
                    ChapterTimelineRow(
                        chapter = chapter,
                        completed = completed,
                        isCurrent = isCurrent,
                        locked = locked,
                        showConnector = index < chapters.lastIndex,
                        onClick = { selectedChapter = chapter }
                    )
                }
            }

            HorizontalDivider(color = MedievalColors.GoldMuted.copy(alpha = 0.5f))

            MedievalMenuRow(
                title = "Cuartel",
                subtitle = if (progression?.companyPrepared == true) {
                    "Compañía preparada"
                } else {
                    "Preparar compañía y recursos"
                },
                leadingGlyph = "⛺",
                onClick = onOpenBarracks,
                modifier = Modifier.testTag("campaign_open_barracks")
            )

            if (campaign != null) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button) {
                            confirmNewExpedition = true
                        }
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag("start_campaign"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ElegantIcon(icon = MedievalIcon.ROTATE, size = 18.dp, tint = MedievalColors.Gold)
                    Text(
                        text = "Nueva expedición",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = MedievalSerif,
                            fontStyle = FontStyle.Italic
                        ),
                        color = MedievalColors.Cream
                    )
                }
            }

            Spacer(Modifier.height(spacing.md))
        }
    }

    selectedChapter?.let { chapter ->
        val lore = CampaignStory.loreFor(chapter)
        val completed = campaign?.completedChapters?.contains(chapter) == true
        AlertDialog(
            onDismissRequest = { selectedChapter = null },
            modifier = Modifier.testTag("campaign_chapter_briefing"),
            title = {
                Text("Capítulo ${chapter.roman} · ${chapter.title}")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = lore.leaderTitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = MedievalColors.Gold
                    )
                    Text(text = chapter.subtitle, style = MaterialTheme.typography.bodySmall)
                    Text(text = "Rival: ${chapter.enemyLeaderName}", style = MaterialTheme.typography.bodySmall)
                    Text(text = "Objetivo: ${chapter.objective}", style = MaterialTheme.typography.bodySmall)
                    Text(text = "Cómo actúa: ${lore.conduct}", style = MaterialTheme.typography.bodySmall)
                    Text(text = lore.battlefield, style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = lore.lore,
                        style = MaterialTheme.typography.bodySmall,
                        fontStyle = FontStyle.Italic
                    )
                    Text(
                        text = when {
                            completed -> "Estado: completado en esta expedición."
                            campaign?.chapter == chapter && campaign.status == CampaignStatus.ACTIVE ->
                                "Estado: capítulo en curso."
                            campaign == null -> "Estado: disponible al iniciar la expedición."
                            else -> "Estado: bloqueado hasta superar los capítulos anteriores."
                        },
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedChapter = null }) {
                    Text("Cerrar")
                }
            }
        )
    }

    if (showLoreDialog) {
        AlertDialog(
            onDismissRequest = { showLoreDialog = false },
            modifier = Modifier.testTag("campaign_lore_dialog"),
            title = { Text("Crónica de Eryndor") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = CampaignStory.CAMPAIGN_TAGLINE,
                        style = MaterialTheme.typography.bodySmall,
                        fontStyle = FontStyle.Italic
                    )
                    CampaignStory.chapters.forEach { lore ->
                        Text(
                            text = "Capítulo ${lore.chapter.roman} · ${lore.chapter.title}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MedievalColors.Gold
                        )
                        Text(
                            text = "${lore.leaderTitle} — ${lore.chapter.subtitle}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "Objetivo: ${lore.chapter.objective}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "Cómo actúa: ${lore.conduct}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = lore.lore,
                            style = MaterialTheme.typography.bodySmall,
                            fontStyle = FontStyle.Italic
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLoreDialog = false }) {
                    Text("Cerrar")
                }
            }
        )
    }

    if (showRulesDialog) {
        AlertDialog(
            onDismissRequest = { showRulesDialog = false },
            title = { Text("Reglas de la campaña") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val rules = listOf(
                        "Blancas empiezan. En I–III solo tu rey requiere protección y el rival nunca puede capturarlo.",
                        "En I–III, si el rival se queda sin jugadas legales con piezas vivas, se rinde sin generar cautivos.",
                        "Ahogado aliado o repetición en I–III permiten repetir el capítulo sin acumular recursos.",
                        "El capítulo IV usa reglas clásicas; cualquier tablas permite repetir el capítulo.",
                        "Si antes del capítulo IV solo queda tu rey, la expedición se cierra por retirada."
                    )
                    rules.forEach { rule ->
                        Text(text = "• $rule", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRulesDialog = false }) {
                    Text("Entendido")
                }
            }
        )
    }

    if (confirmNewExpedition) {
        AlertDialog(
            onDismissRequest = { confirmNewExpedition = false },
            title = { Text("¿Iniciar una nueva expedición?") },
            text = {
                Text(
                    "Se reemplazará el guardado de campaña actual y volverás al capítulo I " +
                        "con los 16 personajes de la compañía."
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
private fun ChapterTimelineRow(
    chapter: CampaignChapter,
    completed: Boolean,
    isCurrent: Boolean,
    locked: Boolean,
    showConnector: Boolean,
    onClick: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 2.dp)
            .testTag("campaign_chapter_${chapter.id}"),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(
            modifier = Modifier.width(48.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        if (isCurrent || completed) {
                            Brush.verticalGradient(listOf(Color(0xFF57431F), Color(0xFF23190D)))
                        } else {
                            Brush.verticalGradient(listOf(Color(0xFF23352B), Color(0xFF15241C)))
                        }
                    )
                    .border(
                        width = if (isCurrent) 1.6.dp else 1.dp,
                        color = if (isCurrent || completed) MedievalColors.Gold else MedievalColors.GoldMuted.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(22.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                ElegantGlyph(
                    glyph = when (chapter) {
                        CampaignChapter.CHAPTER_I -> "♛"
                        CampaignChapter.CHAPTER_II -> "♜"
                        CampaignChapter.CHAPTER_III -> "♝"
                        CampaignChapter.CHAPTER_IV -> "⚑"
                    },
                    size = 22.dp,
                    tint = when {
                        isCurrent || completed -> MedievalColors.GoldLight
                        else -> MedievalColors.Subtext.copy(alpha = 0.55f)
                    }
                )
            }
            if (showConnector) {
                Canvas(modifier = Modifier.width(2.dp).height(34.dp)) {
                    drawLine(
                        color = MedievalColors.GoldMuted.copy(alpha = 0.7f),
                        start = Offset(size.width / 2f, 0f),
                        end = Offset(size.width / 2f, size.height),
                        strokeWidth = 3f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(top = 4.dp, bottom = if (showConnector) 14.dp else 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = if (isCurrent || completed) {
                    "${chapter.roman} · ${chapter.title}"
                } else {
                    "Capítulo ${chapter.roman}"
                },
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = MedievalSerif,
                    fontSize = 19.sp
                ),
                color = if (isCurrent || completed) MedievalColors.Cream else MedievalColors.Subtext
            )
            if (isCurrent || completed) {
                Text(
                    text = chapter.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MedievalColors.Subtext
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                val statusColor = if (isCurrent) MedievalColors.Gold else MedievalColors.Subtext.copy(alpha = 0.8f)
                when {
                    completed -> ElegantIcon(MedievalIcon.CHECK, size = 13.dp, tint = statusColor)
                    locked -> ElegantIcon(MedievalIcon.LOCK, size = 13.dp, tint = statusColor)
                    isCurrent -> Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(MedievalColors.Gold)
                    )
                }
                Text(
                    text = when {
                        completed -> "Completado"
                        isCurrent -> "En curso"
                        locked -> "Bloqueado"
                        else -> "Pendiente"
                    },
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = MedievalSerif,
                        fontStyle = FontStyle.Italic
                    ),
                    color = statusColor
                )
            }
        }
    }
}

fun campaignConductLabel(chapter: CampaignChapter): String = when (chapter) {
    CampaignChapter.CHAPTER_I -> "Isolde busca ataques dobles y pérdidas materiales."
    CampaignChapter.CHAPTER_II -> "Severin coordina líneas y defensa mutua."
    CampaignChapter.CHAPTER_III -> "Los hijos del reino avanzan protegidos y buscan promocionar."
    CampaignChapter.CHAPTER_IV -> "Oswald prioriza ganancias inmediatas y omite amenazas futuras."
}

@Composable
private fun CampaignStat(
    icon: MedievalIcon,
    text: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        ElegantIcon(icon = icon, size = 15.dp, tint = MedievalColors.Gold)
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = MedievalSerif),
            color = MedievalColors.Cream
        )
    }
}
