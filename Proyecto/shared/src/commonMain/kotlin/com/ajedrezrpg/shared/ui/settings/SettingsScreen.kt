package com.ajedrezrpg.shared.ui.settings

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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ajedrezrpg.shared.design.AjedrezCard
import com.ajedrezrpg.shared.design.AjedrezSecondaryButton
import com.ajedrezrpg.shared.design.LocalSpacing
import com.ajedrezrpg.shared.design.MedievalColors
import com.ajedrezrpg.shared.design.OrnamentalDivider
import com.ajedrezrpg.shared.design.RibbonHeader
import com.ajedrezrpg.shared.design.SectionHeader
import com.ajedrezrpg.shared.domain.army.PreferencesState

@Composable
fun SettingsScreen(
    preferences: PreferencesState,
    hasKingdom: Boolean,
    onDarkThemeChange: (Boolean) -> Unit,
    onReducedMotionChange: (Boolean) -> Unit,
    onHighContrastChange: (Boolean) -> Unit,
    onSfxVolumeChange: (Int) -> Unit = {},
    onMusicVolumeChange: (Int) -> Unit = {},
    onExportBackup: (() -> Unit)? = null,
    onImportBackup: (() -> Unit)? = null,
    onOpenOrderChange: () -> Unit,
    onOpenFase0Sampler: () -> Unit,
    onResetKingdom: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = LocalSpacing.current
    var showResetDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.md, vertical = spacing.sm),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(role = Role.Button, onClick = onBack)
                    .testTag("nav_back"),
                contentAlignment = Alignment.Center
            ) {
                Text("‹", color = MedievalColors.Cream, fontSize = 28.sp)
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Ajustes",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = FontFamily.Serif,
                        fontSize = 28.sp
                    ),
                    color = MedievalColors.Cream,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Apariencia, accesibilidad y copias",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Serif,
                        fontStyle = FontStyle.Italic
                    ),
                    color = MedievalColors.Subtext
                )
            }
            Spacer(Modifier.size(48.dp))
        }

        OrnamentalDivider()
        RibbonHeader(title = "Preferencias")

        AjedrezCard {
            SectionHeader(title = "Preferencias locales")
            PreferenceToggleRow(
                title = "Tema oscuro",
                description = "Alterna entre fondo oscuro y claro.",
                checked = preferences.darkTheme,
                onCheckedChange = onDarkThemeChange,
                testTag = "toggle_dark_theme"
            )
            PreferenceToggleRow(
                title = "Alto contraste",
                description = "Refuerza bordes, textos y contraste de las casillas.",
                checked = preferences.highContrast,
                onCheckedChange = onHighContrastChange,
                testTag = "toggle_high_contrast"
            )
            PreferenceToggleRow(
                title = "Movimiento reducido",
                description = "Muestra los cambios de pantalla de forma inmediata.",
                checked = preferences.reducedMotion,
                onCheckedChange = onReducedMotionChange,
                testTag = "toggle_reduced_motion"
            )
            PreferenceSliderRow(
                title = "Volumen de efectos",
                description = "Confirmaciones sonoras locales (${preferences.sfxVolume} %).",
                value = preferences.sfxVolume,
                onValueChange = onSfxVolumeChange,
                testTag = "slider_sfx_volume"
            )
            PreferenceSliderRow(
                title = "Volumen de música",
                description = "Pista ambiental local cuando esté disponible (${preferences.musicVolume} %).",
                value = preferences.musicVolume,
                onValueChange = onMusicVolumeChange,
                testTag = "slider_music_volume"
            )
        }

        if (hasKingdom) {
            AjedrezCard {
                SectionHeader(title = "Reino")
                AjedrezSecondaryButton(
                    text = "Cambiar orden del reino",
                    onClick = onOpenOrderChange,
                    modifier = Modifier.fillMaxWidth()
                )
                AjedrezSecondaryButton(
                    text = "Reiniciar reino",
                    onClick = { showResetDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reset_kingdom_button")
                )
            }
        }

        if (onExportBackup != null || onImportBackup != null) {
            AjedrezCard {
                SectionHeader(
                    title = "Copias de seguridad",
                    subtitle = "Archivo local validado antes de reemplazar tus datos (reino, 16 soldados y ajustes)."
                )
                if (hasKingdom && onExportBackup != null) {
                    AjedrezSecondaryButton(
                        text = "Exportar copia",
                        onClick = onExportBackup,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("export_backup_button")
                    )
                }
                if (onImportBackup != null) {
                    AjedrezSecondaryButton(
                        text = "Importar copia",
                        onClick = onImportBackup,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("import_backup_button")
                    )
                }
            }
        }

        AjedrezCard {
            SectionHeader(
                title = "Diagnóstico visual",
                subtitle = "Muestrario de las 6 clases y 4 órdenes (Fase 0)."
            )
            AjedrezSecondaryButton(
                text = "Abrir muestrario de Fase 0",
                onClick = onOpenFase0Sampler,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Spacer(Modifier.height(spacing.sm))
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reiniciar reino") },
            text = {
                Text("Se borrarán el reino, los soldados, la campaña, los expedientes y las crónicas de las mazmorras. Esta acción no se puede deshacer.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        onResetKingdom()
                    }
                ) {
                    Text("Reiniciar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun PreferenceToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val spacing = LocalSpacing.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = spacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier
                .semantics {
                    contentDescription = title
                    stateDescription = if (checked) "Activado" else "Desactivado"
                }
                .testTag(testTag)
        )
    }
}

@Composable
private fun PreferenceSliderRow(
    title: String,
    description: String,
    value: Int,
    onValueChange: (Int) -> Unit,
    testTag: String
) {
    val spacing = LocalSpacing.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = spacing.xxs),
        verticalArrangement = Arrangement.spacedBy(spacing.xxs)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.toInt().coerceIn(0, 100)) },
            valueRange = 0f..100f,
            modifier = Modifier
                .semantics {
                    contentDescription = "$title: $value por ciento"
                }
                .testTag(testTag)
        )
    }
}
