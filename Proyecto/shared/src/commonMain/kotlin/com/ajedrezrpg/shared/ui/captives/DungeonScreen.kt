package com.ajedrezrpg.shared.ui.captives

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ajedrezrpg.shared.design.*
import com.ajedrezrpg.shared.domain.words.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DungeonScreen(store: CaptiveStore, back: () -> Unit, handleBack: @Composable (() -> Unit) -> Unit) {
    var rows by remember { mutableStateOf<List<Captive>?>(null) }
    var selected by remember { mutableStateOf<String?>(null) }
    var archive by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var retry by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()
    fun exit() {
        if (!busy) {
            if (selected == null) back() else selected = null
        }
    }
    handleBack(::exit)
    LaunchedEffect(store, retry) {
        failed = false
        try { rows = store.cases() }
        catch (e: CancellationException) { throw e }
        catch (_: Exception) { failed = true }
    }
    val all = rows.orEmpty()
    val current = all.find { it.id == selected }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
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
                    .clickable(role = Role.Button, onClick = ::exit),
                contentAlignment = Alignment.Center
            ) {
                Text("‹", color = MedievalColors.Cream, fontSize = 28.sp)
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "MAZMORRAS",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.sp),
                    color = MedievalColors.Gold
                )
                Text(
                    text = current?.name ?: "Expedientes de Eryndor",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = FontFamily.Serif,
                        fontSize = 24.sp
                    ),
                    color = MedievalColors.Cream,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.size(48.dp))
        }

        OrnamentalDivider()

        when {
            failed -> {
                AjedrezCard {
                    Text(
                        "No se pudo consultar o guardar el expediente. Recarga para ver la última letra confirmada.",
                        color = MedievalColors.Cream
                    )
                    AjedrezSecondaryButton("Recargar", { retry++ }, Modifier.fillMaxWidth())
                }
            }
            rows == null -> CircularProgressIndicator()
            current == null -> {
                val openCount = all.count { it.verdict == Verdict.OPEN }
                AjedrezSecondaryButton(
                    if (archive) "Ver pendientes ($openCount)" else "Ver crónicas (${all.size - openCount})",
                    { archive = !archive },
                    Modifier.fillMaxWidth()
                )
                val visible = all.filter { (it.verdict != Verdict.OPEN) == archive }
                if (visible.isEmpty()) {
                    AjedrezCard {
                        Text(
                            if (archive) "Todavía no hay juicios resueltos."
                            else "Sin casos pendientes. Las capturas se confirman al cerrar el capítulo de campaña.",
                            color = MedievalColors.Subtext,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                visible.forEach { entry ->
                    AjedrezCard(highlighted = entry.verdict == Verdict.OPEN) {
                        Text(
                            entry.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Serif),
                            color = MedievalColors.Cream
                        )
                        Text(
                            "Capítulo ${entry.chapter} · ${entry.verdict.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MedievalColors.Gold
                        )
                        Text(
                            "Captura · ${entry.captor ?: "Sin registro anterior"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MedievalColors.Subtext
                        )
                        TextButton(onClick = { selected = entry.id }) {
                            Text(
                                if (archive) "Leer crónica →" else if (entry.letters.isEmpty()) "Abrir caso →" else "Continuar →",
                                color = MedievalColors.Gold
                            )
                        }
                    }
                }
            }
            else -> {
                AjedrezCard(highlighted = true) {
                    Text(
                        "Capítulo ${current.chapter} · ${current.battle}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MedievalColors.Gold
                    )
                    Text(
                        current.captor?.let { "Captura de $it · Movimiento ${current.ply}" }
                            ?: "La versión anterior no conservó la jugada de captura.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MedievalColors.Subtext
                    )
                    Text(
                        current.clue,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = FontFamily.Serif,
                            fontStyle = FontStyle.Italic
                        ),
                        color = MedievalColors.Cream
                    )
                }
                if (current.verdict == Verdict.OPEN) {
                    AjedrezCard {
                        Text(
                            current.mask,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = FontFamily.Serif,
                                letterSpacing = 3.sp
                            ),
                            color = MedievalColors.Gold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            "Intentos restantes · ${current.remaining} de 6",
                            style = MaterialTheme.typography.bodySmall,
                            color = MedievalColors.Cream
                        )
                        LinearProgressIndicator(
                            progress = { current.remaining / 6f },
                            modifier = Modifier.fillMaxWidth(),
                            color = MedievalColors.Gold
                        )
                        Text(
                            "Letras usadas · " + current.letters.ifEmpty { "Ninguna" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MedievalColors.Subtext
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Captive.alphabet.forEach { key ->
                            OutlinedButton(
                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp),
                                contentPadding = PaddingValues(6.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (key !in current.letters) MedievalColors.GoldMuted else MedievalColors.GoldMuted.copy(alpha = 0.25f)
                                ),
                                enabled = !busy && key !in current.letters,
                                onClick = {
                                    if (!busy) {
                                        busy = true
                                        scope.launch {
                                            try {
                                                val saved = store.guess(current.id, key)
                                                rows = all.map { if (it.id == saved.id) saved else it }
                                                if (saved.verdict != Verdict.OPEN) archive = true
                                            } catch (e: CancellationException) { throw e }
                                            catch (_: Exception) { failed = true }
                                            finally { busy = false }
                                        }
                                    }
                                }
                            ) {
                                Text(key.toString(), color = MedievalColors.Cream)
                            }
                        }
                    }
                    Text(
                        "Se guarda cada letra. Puedes volver al reino sin terminar el juicio.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MedievalColors.Subtext,
                        textAlign = TextAlign.Center
                    )
                } else {
                    AjedrezCard(highlighted = true) {
                        Text(
                            current.verdict.label,
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Serif),
                            color = MedievalColors.Gold
                        )
                        Text("Palabra · ${current.answer}", color = MedievalColors.Cream)
                        Text("Caso cerrado en las crónicas del reino.", color = MedievalColors.Subtext)
                    }
                }
            }
        }
    }
}
