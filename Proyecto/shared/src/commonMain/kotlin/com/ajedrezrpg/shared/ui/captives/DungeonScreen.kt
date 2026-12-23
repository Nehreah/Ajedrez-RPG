package com.ajedrezrpg.shared.ui.captives

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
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
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ScreenTopBar("Mazmorras", current?.name ?: "Ahorcado · Expedientes de Eryndor", onBack = ::exit)
        when {
            failed -> {
                Text("No se pudo consultar o guardar el expediente. Recarga para ver la última letra confirmada.")
                AjedrezSecondaryButton("Recargar", { retry++ })
            }
            rows == null -> CircularProgressIndicator()
            current == null -> {
                val openCount = all.count { it.verdict == Verdict.OPEN }
                AjedrezSecondaryButton(if (archive) "Ver pendientes ($openCount)" else
                    "Ver crónicas (${all.size - openCount})", { archive = !archive })
                val visible = all.filter { (it.verdict != Verdict.OPEN) == archive }
                if (visible.isEmpty()) Text(if (archive) "Todavía no hay juicios resueltos."
                    else "Sin casos pendientes. Las capturas se confirman al cerrar el capítulo de campaña.")
                visible.forEach { entry ->
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            Text(entry.name, style = MaterialTheme.typography.titleMedium)
                            Text("Capítulo ${entry.chapter} · ${entry.verdict.label}")
                            Text("Captura · ${entry.captor ?: "Sin registro anterior"}")
                            TextButton(onClick = { selected = entry.id }) {
                                Text(if (archive) "Leer crónica" else if (entry.letters.isEmpty()) "Abrir caso" else "Continuar")
                            }
                        }
                    }
                }
            }
            else -> {
                Text("Capítulo ${current.chapter} · ${current.battle}", style = MaterialTheme.typography.bodySmall)
                Text(current.captor?.let { "Captura de $it · Movimiento ${current.ply}" }
                    ?: "La versión anterior no conservó la jugada de captura.")
                Text(current.clue, style = MaterialTheme.typography.titleMedium)
                if (current.verdict == Verdict.OPEN) {
                    Text(current.mask, style = MaterialTheme.typography.headlineSmall)
                    Text("Intentos restantes · ${current.remaining} de 6")
                    LinearProgressIndicator(progress = { current.remaining / 6f }, modifier = Modifier.fillMaxWidth())
                    Text("Letras usadas · " + current.letters.ifEmpty { "Ninguna" })
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Captive.alphabet.forEach { key ->
                            OutlinedButton(modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp),
                                contentPadding = PaddingValues(6.dp),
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
                                }) { Text(key.toString()) }
                        }
                    }
                    Text("Se guarda cada letra. Puedes volver al ejército sin terminar el juicio.")
                } else {
                    Text(current.verdict.label, style = MaterialTheme.typography.titleLarge)
                    Text("Palabra · ${current.answer}")
                    Text("Caso cerrado en las crónicas del reino.")
                }
            }
        }
    }
}
