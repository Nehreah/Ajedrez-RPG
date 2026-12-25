package com.ajedrezrpg.shared.ui.campaign

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ajedrezrpg.shared.design.AjedrezPrimaryButton
import com.ajedrezrpg.shared.design.AjedrezSecondaryButton
import com.ajedrezrpg.shared.design.LocalSpacing
import com.ajedrezrpg.shared.design.MedievalColors
import com.ajedrezrpg.shared.design.MedievalSerif
import com.ajedrezrpg.shared.design.OrnamentalDivider
import com.ajedrezrpg.shared.design.StatusPill
import com.ajedrezrpg.shared.domain.campaign.StoryDialogue

/**
 * Interludio narrativo de campaña con avance paso a paso.
 * El botón final es el que lleva al siguiente capítulo (o al resumen), de modo
 * que el jugador nunca salta una victoria sin leer la crónica.
 */
@Composable
fun CampaignStoryDialog(
    dialogue: StoryDialogue,
    onComplete: () -> Unit,
    modifier: Modifier = Modifier,
    onDismiss: (() -> Unit)? = null
) {
    val spacing = LocalSpacing.current
    var lineIndex by rememberSaveable(dialogue.id) { mutableStateOf(0) }
    val safeIndex = lineIndex.coerceIn(0, (dialogue.lines.size - 1).coerceAtLeast(0))
    val total = dialogue.lines.size.coerceAtLeast(1)
    val line = dialogue.lines.getOrNull(safeIndex)
    val isLast = safeIndex >= total - 1

    Dialog(
        onDismissRequest = { onDismiss?.invoke() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = modifier
                .padding(horizontal = 18.dp)
                .fillMaxWidth()
                .testTag("campaign_story_dialog"),
            shape = RoundedCornerShape(20.dp),
            color = MedievalColors.ForestBottom
        ) {
            Column(
                modifier = Modifier
                    .background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            listOf(androidx.compose.ui.graphics.Color(0xFF223B2F), androidx.compose.ui.graphics.Color(0xFF0E1D17))
                        )
                    )
                    .border(1.5.dp, MedievalColors.GoldMuted, RoundedCornerShape(20.dp))
                    .padding(spacing.md),
                verticalArrangement = Arrangement.spacedBy(spacing.sm)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs)
                ) {
                    StatusPill(text = dialogue.actLabel, highlighted = true)
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "${safeIndex + 1} / $total",
                        style = MaterialTheme.typography.labelSmall,
                        color = MedievalColors.Subtext
                    )
                }

                Text(
                    text = dialogue.title,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = MedievalSerif,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MedievalColors.Cream
                )
                Text(
                    text = dialogue.subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = MedievalSerif,
                        fontStyle = FontStyle.Italic
                    ),
                    color = MedievalColors.Gold
                )

                OrnamentalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(MedievalColors.HexMid)
                            .border(1.2.dp, MedievalColors.GoldMuted, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = speakerGlyph(line?.speaker),
                            style = MaterialTheme.typography.titleMedium,
                            color = MedievalColors.GoldLight
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = line?.speaker ?: "Narrador",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = MedievalSerif),
                            color = MedievalColors.GoldLight
                        )
                        val role = line?.role.orEmpty()
                        if (role.isNotBlank()) {
                            Text(
                                text = role,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = MedievalSerif,
                                    fontStyle = FontStyle.Italic
                                ),
                                color = MedievalColors.Subtext
                            )
                        }
                    }
                }

                Text(
                    text = line?.text.orEmpty(),
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 17.sp,
                        lineHeight = 25.sp
                    ),
                    color = MedievalColors.Cream,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 92.dp)
                        .verticalScroll(rememberScrollState())
                        .testTag("campaign_story_line")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(total) { dotIndex ->
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .size(if (dotIndex == safeIndex) 9.dp else 6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (dotIndex <= safeIndex) MedievalColors.Gold
                                    else MedievalColors.GoldMuted.copy(alpha = 0.45f)
                                )
                        )
                    }
                }

                if (safeIndex > 0) {
                    AjedrezSecondaryButton(
                        text = "Anterior",
                        onClick = { lineIndex = safeIndex - 1 },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("campaign_story_previous")
                    )
                }

                if (isLast) {
                    AjedrezPrimaryButton(
                        text = dialogue.closingLabel,
                        onClick = onComplete,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("campaign_story_complete")
                    )
                } else {
                    AjedrezPrimaryButton(
                        text = "Siguiente",
                        onClick = { lineIndex = safeIndex + 1 },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("campaign_story_next")
                    )
                }

                val dismissLabel = dialogue.dismissLabel
                if (dismissLabel != null && onDismiss != null) {
                    AjedrezSecondaryButton(
                        text = dismissLabel,
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("campaign_story_dismiss")
                    )
                }
            }
        }
    }
}

private fun speakerGlyph(speaker: String?): String = when (speaker) {
    "Mara" -> "♙"
    "Isolde" -> "♛"
    "Severin" -> "♜"
    "Oswald" -> "♚"
    "Los hijos del reino" -> "♝"
    else -> "✦"
}
