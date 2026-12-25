package com.ajedrezrpg.shared.ui.barracks

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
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
import com.ajedrezrpg.shared.design.MedievalMenuRow
import com.ajedrezrpg.shared.design.OrnamentalDivider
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
import com.ajedrezrpg.shared.design.MedievalSerif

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
    onOpenCampaign: (() -> Unit)? = null,
    catalog: ProgressionCatalog = ProgressionCatalog(),
    modifier: Modifier = Modifier
) {
    val spacing = LocalSpacing.current
    val activeCampaign = campaign?.status == CampaignStatus.ACTIVE
    var showGuide by rememberSaveable(kingdom.id) { mutableStateOf(true) }
    var pendingRecruitId by rememberSaveable(kingdom.id) { mutableStateOf<String?>(null) }
    var pendingPrepare by rememberSaveable(kingdom.id) { mutableStateOf(false) }
    var pendingSpecSoldierId by rememberSaveable(kingdom.id) { mutableStateOf<String?>(null) }
    var pendingSpecId by rememberSaveable(kingdom.id) { mutableStateOf<String?>(null) }
    var showRecruitSection by rememberSaveable(kingdom.id) { mutableStateOf(false) }
    var showSpecSection by rememberSaveable(kingdom.id) { mutableStateOf(false) }
    var showMemorySection by rememberSaveable(kingdom.id) { mutableStateOf(false) }
    var specializationSoldierId by rememberSaveable(kingdom.id) {
        mutableStateOf(kingdom.soldiers.firstOrNull()?.id.orEmpty())
    }
    val specializationSoldier = kingdom.soldierById(specializationSoldierId)
        ?: kingdom.soldiers.firstOrNull()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HeroBannerHeader(
            order = kingdom.order,
            onBack = onBack,
            bannerHeight = 190.dp,
            hero = HeroScene.BARRACKS
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            Text(
                text = "Cuartel",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = MedievalSerif,
                    fontSize = 30.sp
                ),
                color = MedievalColors.Cream,
                textAlign = TextAlign.Center
            )
            Text(
                text = kingdom.name,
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
                BarracksResourceStat(
                    icon = MedievalIcon.COIN,
                    text = "${progression.resources.gold} Oro"
                )
                Text("|", color = MedievalColors.GoldMuted.copy(alpha = 0.5f))
                BarracksResourceStat(
                    icon = MedievalIcon.SATCHEL,
                    text = "${progression.resources.supplies} Provisiones"
                )
                Text("|", color = MedievalColors.GoldMuted.copy(alpha = 0.5f))
                BarracksResourceStat(
                    icon = MedievalIcon.BOOK,
                    text = "${progression.resources.knowledge} Conocimiento"
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = if (activeCampaign) {
                        "•  Expedición activa · Recursos reservados"
                    } else {
                        "•  Cuartel abierto · Recursos disponibles"
                    },
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = MedievalSerif,
                        fontStyle = FontStyle.Italic
                    ),
                    color = MedievalColors.Gold
                )
                Text(
                    text = if (progression.companyPrepared) {
                        "Compañía preparada"
                    } else {
                        "Compañía por preparar (${catalog.companyPreparationCost.describe()})"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MedievalColors.Subtext
                )
            }

            val completedTrainingIds = progression.completedTrainingProblemIds
            val totalLessons = TrainingCatalog.problems.size
            val solvedLessons = TrainingCatalog.solvedCount(completedTrainingIds)
            val nextLesson = TrainingCatalog.nextUnsolved(completedTrainingIds)
            val canPrepare = !activeCampaign &&
                !progression.companyPrepared &&
                progression.resources.canAfford(catalog.companyPreparationCost)
            val canRecruit = !activeCampaign &&
                progression.resources.canAfford(catalog.recruitCost)
            val guideSteps = listOf(
                "Academia" to "Lecciones superadas: $solvedLessons/$totalLessons. Entrena sin coste para ganar recursos.",
                "Compañía" to "Prepara la próxima compañía antes de partir de expedición.",
                "Expedición" to "Avanza por los capítulos y protege a tus dieciséis soldados.",
                "Memoria" to "Recluta sucesores o recupera veteranos sin borrar su historia."
            )
            val guideDone = listOf(
                solvedLessons > 0,
                progression.companyPrepared,
                campaign != null,
                progression.historicalProfiles.isNotEmpty() || progression.nextRecruitNumber > 1
            )
            AjedrezCard(highlighted = !activeCampaign && !progression.companyPrepared) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Primeros pasos en el cuartel",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = MedievalSerif),
                        color = MedievalColors.Cream
                    )
                    AjedrezSecondaryButton(
                        text = if (showGuide) "Ocultar guía" else "Ver guía",
                        onClick = { showGuide = !showGuide },
                        modifier = Modifier.testTag("barracks_toggle_guide")
                    )
                }
                if (showGuide) {
                    Text(
                        text = "El cuartel guarda la memoria de $kingdom.name. Entrena sin coste, " +
                            "consigue recursos y decide cuándo gastarlos.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = MedievalSerif,
                            fontStyle = FontStyle.Italic
                        ),
                        color = MedievalColors.Subtext
                    )
                    guideSteps.forEachIndexed { index, (title, detail) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            ElegantGlyph(
                                glyph = if (guideDone[index]) "✓" else "${index + 1}",
                                size = 16.dp,
                                tint = if (guideDone[index]) MedievalColors.Gold else MedievalColors.Subtext
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (guideDone[index]) MedievalColors.GoldLight else MedievalColors.Cream
                                )
                                Text(
                                    text = detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MedievalColors.Subtext
                                )
                            }
                        }
                    }
                }
                when {
                    activeCampaign -> {
                        StatusPill(text = "Expedición activa", highlighted = true)
                        Text(
                            text = "Los recursos están reservados hasta cerrar la expedición. " +
                                "Puedes seguir entrenando en la Academia sin gastar.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MedievalColors.Gold
                        )
                    }
                    canPrepare -> {
                        StatusPill(text = "Siguiente paso recomendado", highlighted = true)
                        Text(
                            text = "Prepara la compañía (${catalog.companyPreparationCost.describe()}) " +
                                "para poder salir de expedición.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MedievalColors.Cream
                        )
                        AjedrezPrimaryButton(
                            text = "Preparar compañía",
                            onClick = { pendingPrepare = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("barracks_guide_prepare")
                        )
                    }
                    !progression.companyPrepared -> {
                        StatusPill(text = "Faltan provisiones", highlighted = true)
                        Text(
                            text = "Necesitas ${catalog.companyPreparationCost.describe()} para preparar la " +
                                "compañía. Resuelve una lección de la Academia para conseguirlas.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MedievalColors.Cream
                        )
                        if (nextLesson != null) {
                            AjedrezPrimaryButton(
                                text = "Ir a la siguiente lección",
                                onClick = { onOpenTraining(nextLesson.id) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("barracks_guide_training")
                            )
                        }
                    }
                    progression.companyPrepared && onOpenCampaign != null -> {
                        StatusPill(text = "Compañía lista para partir", highlighted = true)
                        Text(
                            text = "La compañía ya está preparada. Entra en la Campaña para iniciar " +
                                "la expedición por los cuatro capítulos de Eryndor.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MedievalColors.Cream
                        )
                        AjedrezPrimaryButton(
                            text = "Ir a la Campaña",
                            onClick = onOpenCampaign,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("barracks_guide_campaign")
                        )
                    }
                    nextLesson != null -> {
                        StatusPill(text = "Siguiente paso recomendado", highlighted = true)
                        val nextIndex = TrainingCatalog.indexOf(nextLesson.id) + 1
                        Text(
                            text = "Lección $nextIndex de $totalLessons: ${nextLesson.title}. " +
                                "Cada desafío concede +${catalog.trainingReward.gold} oro, " +
                                "+${catalog.trainingReward.supplies} provisión y " +
                                "+${catalog.trainingReward.knowledge} conocimiento.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MedievalColors.Cream
                        )
                        AjedrezPrimaryButton(
                            text = "Continuar la Academia",
                            onClick = { onOpenTraining(nextLesson.id) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("barracks_guide_training")
                        )
                    }
                    canRecruit -> {
                        StatusPill(text = "Compañía lista", highlighted = true)
                        Text(
                            text = "La ruta está completada. Puedes entrenar para acumular recursos, " +
                                "preparar especializaciones o reclutar un sucesor.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MedievalColors.Cream
                        )
                    }
                    else -> {
                        StatusPill(text = "Compañía lista", highlighted = true)
                        Text(
                            text = "Entrena en la Academia para conseguir recursos antes de " +
                                "reclutar o especializar a tus soldados.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MedievalColors.Cream
                        )
                    }
                }
            }

            BarracksSectionTitle(title = "Preparación")

            Column(modifier = Modifier.fillMaxWidth()) {
                MedievalMenuRow(
                    title = "Reclutar sucesor",
                    subtitle = when {
                        activeCampaign -> "Bloqueado durante una expedición activa"
                        !canRecruit -> "Saldo insuficiente: ${catalog.recruitCost.describe()}"
                        else -> "Coste: ${catalog.recruitCost.describe()}"
                    },
                    leadingGlyph = "♛",
                    locked = activeCampaign,
                    onClick = { if (!activeCampaign) showRecruitSection = !showRecruitSection }
                )

                if (showRecruitSection && !activeCampaign) {
                    Column(
                        modifier = Modifier.padding(vertical = spacing.xs),
                        verticalArrangement = Arrangement.spacedBy(spacing.xs)
                    ) {
                        kingdom.soldiers.forEach { soldier ->
                            AjedrezCard {
                                SoldierSummary(soldier = soldier)
                                AjedrezSecondaryButton(
                                    text = if (canRecruit) {
                                        "Reclutar sucesor (${catalog.recruitCost.describe()})"
                                    } else {
                                        "Saldo insuficiente (${catalog.recruitCost.describe()})"
                                    },
                                    onClick = { pendingRecruitId = soldier.id },
                                    enabled = canRecruit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("recruit_successor_${soldier.id}")
                                )
                            }
                        }
                    }
                }

                MedievalMenuRow(
                    title = "Preparar compañía",
                    subtitle = when {
                        activeCampaign -> "Bloqueado durante una expedición activa"
                        progression.companyPrepared -> "Ya está preparada para partir"
                        !canPrepare -> "Faltan recursos: ${catalog.companyPreparationCost.describe()}"
                        else -> "Coste: ${catalog.companyPreparationCost.describe()}"
                    },
                    leadingGlyph = "⛺",
                    locked = activeCampaign || progression.companyPrepared || !canPrepare,
                    onClick = { if (canPrepare) pendingPrepare = true },
                    modifier = Modifier.testTag("barracks_prepare_company")
                )

                MedievalMenuRow(
                    title = "Especialización",
                    subtitle = if (activeCampaign) {
                        "Bloqueado durante una expedición activa"
                    } else {
                        "Coste: ${catalog.specializationCost.describe()}"
                    },
                    leadingGlyph = "⚔",
                    locked = activeCampaign,
                    onClick = { if (!activeCampaign) showSpecSection = !showSpecSection }
                )

                if (showSpecSection && !activeCampaign && specializationSoldier != null) {
                    Column(
                        modifier = Modifier.padding(vertical = spacing.xs),
                        verticalArrangement = Arrangement.spacedBy(spacing.xs)
                    ) {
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
                                color = MedievalColors.Cream
                            )
                            Text(
                                text = "Actual: ${currentSpec?.displayName ?: "ninguna"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MedievalColors.Subtext
                            )
                            SoldierSpecialization.entries.forEach { specialization ->
                                AjedrezSecondaryButton(
                                    text = if (currentSpec == specialization) {
                                        "${specialization.displayName} (activa)"
                                    } else {
                                        "${specialization.displayName} · ${catalog.specializationCost.describe()}"
                                    },
                                    onClick = {
                                        pendingSpecSoldierId = specializationSoldier.id
                                        pendingSpecId = specialization.id
                                    },
                                    enabled = currentSpec != specialization,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("specialization_${specializationSoldier.id}_${specialization.id}")
                                )
                            }
                        }
                    }
                }
            }

            BarracksSectionTitle(title = "Academia del cuartel")

            val completedTraining = progression.completedTrainingProblemIds
            val solvedTraining = TrainingCatalog.solvedCount(completedTraining)
            val totalTraining = TrainingCatalog.problems.size
            val nextTraining = TrainingCatalog.nextUnsolved(completedTraining)

            AjedrezCard(highlighted = nextTraining != null) {
                if (nextTraining != null) {
                    val nextIndex = TrainingCatalog.indexOf(nextTraining.id) + 1
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(text = "Siguiente lección", highlighted = true)
                        Text(
                            text = "Lección $nextIndex de $totalTraining",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "${nextTraining.kind.title} · ${nextTraining.title}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = nextTraining.prompt,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (nextTraining.lesson.isNotBlank()) {
                        Text(
                            text = "Idea clave: ${nextTraining.lesson}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    AjedrezPrimaryButton(
                        text = "Comenzar desafío",
                        onClick = { onOpenTraining(nextTraining.id) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("start_next_training")
                    )
                } else {
                    StatusPill(text = "Ruta completada", highlighted = true)
                    Text(
                        text = "Has superado las $totalTraining lecciones del cuartel.",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Repite cualquier desafío desde la ruta para seguir entrenando y ganar recursos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = "Ruta de aprendizaje · $solvedTraining de $totalTraining superadas",
                style = MaterialTheme.typography.bodySmall,
                color = MedievalColors.Gold,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Recompensa por desafío: +${catalog.trainingReward.gold} oro · " +
                    "+${catalog.trainingReward.supplies} provisión · " +
                    "+${catalog.trainingReward.knowledge} conocimiento",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = MedievalSerif,
                    fontStyle = FontStyle.Italic
                ),
                color = MedievalColors.Subtext,
                textAlign = TextAlign.Center
            )

            Column(modifier = Modifier.fillMaxWidth()) {
                TrainingCatalog.problems.forEachIndexed { index, problem ->
                    val solved = problem.id in completedTraining
                    val isNext = problem.id == nextTraining?.id
                    MedievalMenuRow(
                        title = "Lección ${index + 1} · ${problem.kind.title}",
                        subtitle = "${problem.title} · ${
                            when {
                                solved -> "Resuelto"
                                isNext -> "Siguiente"
                                else -> "Pendiente"
                            }
                        }",
                        leadingGlyph = if (solved) "✓" else problem.kind.glyph,
                        onClick = { onOpenTraining(problem.id) },
                        modifier = Modifier.testTag("open_training_${problem.id}")
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button) { showMemorySection = !showMemorySection }
                    .padding(vertical = 12.dp, horizontal = 4.dp)
                    .testTag("toggle_company_memory"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ElegantIcon(
                    icon = MedievalIcon.BOOK,
                    size = 19.dp,
                    tint = MedievalColors.Gold
                )
                Text(
                    text = "Memoria de la compañía",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = MedievalSerif,
                        fontStyle = FontStyle.Italic
                    ),
                    color = MedievalColors.Gold,
                    modifier = Modifier.weight(1f)
                )
                ElegantIcon(
                    icon = MedievalIcon.ARROW_RIGHT,
                    size = 17.dp,
                    tint = MedievalColors.Gold
                )
            }

            if (showMemorySection) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(spacing.sm)
                ) {
                    Text(
                        text = "Memoria histórica (${progression.historicalProfiles.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MedievalColors.Cream
                    )
                    if (progression.historicalProfiles.isEmpty()) {
                        AjedrezCard {
                            Text(
                                text = "Aún no hay biografías archivadas. Al reclutar un sucesor o recuperar un veterano, el titular saliente quedará aquí.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MedievalColors.Subtext
                            )
                        }
                    } else {
                        progression.historicalProfiles.forEach { veteran ->
                            val holder = kingdom.soldiers.firstOrNull {
                                it.startingSquare == veteran.startingSquare && it.baseClass == veteran.baseClass
                            }
                            AjedrezCard {
                                SoldierSummary(soldier = veteran, archived = true)
                                if (holder != null) {
                                    AjedrezSecondaryButton(
                                        text = "Recuperar veterano en ${veteran.startingSquare.uppercase()}",
                                        onClick = { onReinstateVeteran(veteran.id, holder.id) },
                                        enabled = !activeCampaign,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("reinstate_veteran_${veteran.id}")
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "Títulos y crónicas (${progression.titles.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MedievalColors.Cream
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
                                        color = MedievalColors.Cream
                                    )
                                    Text(
                                        text = award.title.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MedievalColors.Subtext
                                    )
                                }
                                StatusPill(text = "Turno ${award.turn}")
                            }
                            Text(
                                text = "Rival: ${award.rival} · Repetición: ${award.replayMoves.size} jugada(s)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MedievalColors.Subtext
                            )
                            Text(
                                text = award.chronicleText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MedievalColors.Cream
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
                                        MedievalColors.Gold
                                    } else {
                                        MaterialTheme.colorScheme.error
                                    },
                                    modifier = Modifier.testTag("reproduction_result_${award.title.id}")
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(spacing.lg))
        }
    }

    pendingRecruitId?.let { soldierId ->
        val soldier = kingdom.soldierById(soldierId)
        AlertDialog(
            onDismissRequest = { pendingRecruitId = null },
            modifier = Modifier.testTag("barracks_confirm_recruit"),
            title = { Text("Reclutar sucesor") },
            text = {
                Text(
                    "Se archivará la biografía de ${soldier?.name ?: soldierId} en la memoria del ejército " +
                        "y ocupará su casilla ${soldier?.startingSquare?.uppercase() ?: ""} un nuevo soldado " +
                        "con ID propio. Coste: ${catalog.recruitCost.describe()}."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingRecruitId = null
                        onRecruitSuccessor(soldierId)
                    },
                    modifier = Modifier.testTag("barracks_confirm_recruit_yes")
                ) { Text("Reclutar") }
            },
            dismissButton = {
                TextButton(onClick = { pendingRecruitId = null }) { Text("Cancelar") }
            }
        )
    }

    if (pendingPrepare) {
        AlertDialog(
            onDismissRequest = { pendingPrepare = false },
            modifier = Modifier.testTag("barracks_confirm_prepare"),
            title = { Text("Preparar la próxima compañía") },
            text = {
                Text(
                    "Se descontarán ${catalog.companyPreparationCost.describe()} del cuartel. " +
                        "Con la compañía preparada podrás iniciar o continuar una expedición."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingPrepare = false
                        onPrepareCompany()
                    },
                    modifier = Modifier.testTag("barracks_confirm_prepare_yes")
                ) { Text("Preparar") }
            },
            dismissButton = {
                TextButton(onClick = { pendingPrepare = false }) { Text("Cancelar") }
            }
        )
    }

    if (pendingSpecSoldierId != null && pendingSpecId != null) {
        val soldier = kingdom.soldierById(pendingSpecSoldierId!!)
        val specialization = SoldierSpecialization.fromId(pendingSpecId!!)
        if (soldier != null && specialization != null) {
            AlertDialog(
                onDismissRequest = {
                    pendingSpecSoldierId = null
                    pendingSpecId = null
                },
                modifier = Modifier.testTag("barracks_confirm_specialization"),
                title = { Text("Especializar a ${soldier.name}") },
                text = {
                    Text(
                        "Se registrará ${specialization.displayName} (${specialization.description}) " +
                            "como memoria del ejército. Coste: ${catalog.specializationCost.describe()}. " +
                            "No altera reglas ni ventajas de combate."
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val soldierId = pendingSpecSoldierId
                            pendingSpecSoldierId = null
                            pendingSpecId = null
                            if (soldierId != null) {
                                onPurchaseSpecialization(soldierId, specialization)
                            }
                        },
                        modifier = Modifier.testTag("barracks_confirm_specialization_yes")
                    ) { Text("Especializar") }
                },
                dismissButton = {
                    TextButton(onClick = {
                        pendingSpecSoldierId = null
                        pendingSpecId = null
                    }) { Text("Cancelar") }
                }
            )
        }
    }
}

@Composable
private fun BarracksSectionTitle(title: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = MedievalSerif,
                fontSize = 21.sp
            ),
            color = MedievalColors.Cream
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 1.dp,
            color = MedievalColors.GoldMuted.copy(alpha = 0.65f)
        )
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
            text = soldier.bioNote,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun BarracksResourceStat(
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
