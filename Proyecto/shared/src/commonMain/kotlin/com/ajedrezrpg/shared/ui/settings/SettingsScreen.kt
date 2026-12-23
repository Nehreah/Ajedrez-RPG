package com.ajedrezrpg.shared.ui.settings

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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.ajedrezrpg.shared.design.AjedrezCard
import com.ajedrezrpg.shared.design.AjedrezSecondaryButton
import com.ajedrezrpg.shared.design.LocalSpacing
import com.ajedrezrpg.shared.design.ScreenTopBar
import com.ajedrezrpg.shared.design.SectionHeader
import com.ajedrezrpg.shared.domain.army.PreferencesState

@Composable
fun SettingsScreen(
    preferences: PreferencesState,
    hasKingdom: Boolean,
    onDarkThemeChange: (Boolean) -> Unit,
    onReducedMotionChange: (Boolean) -> Unit,
    onHighContrastChange: (Boolean) -> Unit,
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
        verticalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        ScreenTopBar(
            title = "Ajustes",
            subtitle = "Apariencia, accesibilidad y herramientas de prueba",
            onBack = onBack
        )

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
                Text("Se borrará el reino actual y los 16 soldados guardados en este dispositivo para volver a la pantalla de fundación.")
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
