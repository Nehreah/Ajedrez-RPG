package com.ajedrezrpg.shared.duel

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.ajedrezrpg.shared.design.*
import com.ajedrezrpg.shared.domain.army.KingdomProfile
import com.ajedrezrpg.shared.domain.chess.*
import com.ajedrezrpg.shared.ui.board.*
import kotlinx.coroutines.*

private class Room(val local: KingdomProfile, val endpoint: Endpoint) {
    val side = if (endpoint.host) Side.WHITE else Side.BLACK
    val me = DuelRules.decode(DuelRules.roster(local), side)
    var other by mutableStateOf<KingdomProfile?>(null)
    var game by mutableStateOf<MatchState?>(null)
    var online by mutableStateOf(false)
    var active by mutableStateOf(false)
    var pending by mutableStateOf(false)
    var label by mutableStateOf("Preparando sala")
    private val actions = mutableListOf<String>()
    @Volatile private var link: DuelLink? = null

    val finished: Boolean get() = game?.let { MatchEngine.outcome(it) !is GameOutcome.Ongoing } == true

    fun pause() {
        close()
        label = "En pausa. Para continuar, reconecten primero el anfitrión y luego el invitado."
    }

    fun close() {
        link?.close()
        link = null
        online = false
        active = false
    }

    suspend fun connect(ctx: Context) {
        if (active) return
        val channel = DuelLink()
        link = channel
        active = true
        label = "Conectando…"
        val hello = "RPG1\n" + DuelRules.roster(local) + "\n" + actions.joinToString(",")
        val timeout = CoroutineScope(currentCoroutineContext()).launch {
            delay(120_000)
            if (channel === link && !online) {
                close()
                label = "La espera terminó. Pulsa Reconectar para volver a abrir la sala."
            }
        }
        try {
            channel.run(ctx, endpoint, hello, { text ->
                if (channel === link) label = text
            }) { packet ->
                withContext(Dispatchers.Main.immediate) {
                    check(channel === link)
                    if (!online) {
                        val parts = packet.split('\n', limit = 3)
                        require(parts.size == 3 && parts[0] == "RPG1")
                        val peer = DuelRules.decode(parts[1], side.opposite)
                        require(other == null || other == peer)
                        val history = if (parts[2].isEmpty()) emptyList() else parts[2].split(',')
                        val initial = game ?: if (endpoint.host) DuelRules.start(me, peer)
                            else DuelRules.start(peer, me).copy(boardFlipped = true)
                        val restored = DuelRules.resume(initial, actions, history, side.opposite)
                        if (history.size > actions.size) actions.add(history.last())
                        game = restored
                        other = peer
                        pending = true
                        timeout.cancel()
                        online = true
                        channel.send("ACK ${restored.revision}")
                    } else {
                        val fields = packet.split(' ', limit = 3)
                        val current = checkNotNull(game)
                        require(fields[1].toLong() == current.revision)
                        when (fields[0]) {
                            "ACK" -> {
                                require(pending && fields.size == 2)
                                pending = false
                                // El otro teléfono ya recibió y confirmó la última jugada.
                                if (finished) channel.close()
                            }
                            "MOVE" -> {
                                require(!pending && fields.size == 3)
                                game = DuelRules.play(current, side.opposite, current.revision, fields[2])
                                actions.add(fields[2])
                                channel.send("ACK ${current.revision + 1}")
                            }
                            else -> error("Mensaje no reconocido")
                        }
                    }
                }
            }
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            if (channel === link) label = if (game == null) "Sin conexión. Comprueba permisos, red, dirección y código."
                else "Duelo pausado. Reconecten primero el anfitrión y luego el invitado."
        } finally {
            timeout.cancel()
            if (link === channel) close()
        }
    }

    fun submit(action: String) {
        val current = game ?: return
        if (!online || pending) return
        val next = runCatching { DuelRules.play(current, side, current.revision, action) }.getOrNull() ?: return
        pending = true
        game = next
        actions.add(action)
        link?.send("MOVE ${current.revision} $action")
    }
}

@Composable
fun NearbyDuelScreen(kingdom: KingdomProfile, back: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val owner = LocalActivity.current as? ComponentActivity
    var connection by remember { mutableStateOf<Job?>(null) }
    var room by remember { mutableStateOf<Room?>(null) }
    var bluetooth by remember { mutableStateOf<Boolean?>(null) }
    var devices by remember { mutableStateOf<Map<String,String>>(emptyMap()) }
    var message by remember { mutableStateOf("") }
    var choice by remember { mutableStateOf(false) }
    var address by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    fun select(bt: Boolean) {
        devices = emptyMap()
        bluetooth = bt
        address = ""
        message = ""
        if (bt) devices = runCatching { paired(context) }.getOrDefault(emptyMap())
    }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (owner?.lifecycle?.currentState?.isAtLeast(Lifecycle.State.STARTED) != true) return@rememberLauncherForActivityResult
        if (it) select(choice) else message = "Permiso denegado. Puedes volver a intentarlo o elegir otro medio."
    }
    fun transport(bt: Boolean) {
        val permission = when {
            bt && Build.VERSION.SDK_INT >= 31 -> "android.permission.BLUETOOTH_CONNECT"
            !bt && Build.VERSION.SDK_INT >= 37 -> "android.permission.ACCESS_LOCAL_NETWORK"
            else -> null
        }
        if (permission != null && context.checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
            choice = bt
            request.launch(permission)
        } else select(bt)
    }
    fun connectVisible(session: Room) {
        if (owner?.lifecycle?.currentState?.isAtLeast(Lifecycle.State.STARTED) != true) return
        if (connection?.isActive == true) return
        connection = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            session.connect(context.applicationContext)
        }
    }
    fun start(e: Endpoint) {
        val session = Room(kingdom, e)
        room = session
        connectVisible(session)
    }
    fun release() {
        connection?.cancel()
        connection = null
        room?.pause()
        devices = emptyMap()
    }
    fun exit() {
        release()
        bluetooth = null
        address = ""
        code = ""
        if (room == null) back() else room = null
    }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                release()
                bluetooth = null
                address = ""
                code = ""
            }
        }
        owner?.lifecycle?.addObserver(observer)
        onDispose {
            owner?.lifecycle?.removeObserver(observer)
            release()
        }
    }
    BackHandler { exit() }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val current = room
        ScreenTopBar(if (current == null) "Buscar rivales" else "Duelo cercano", if (current == null) "Dos teléfonos · Sin servidor externo"
            else if (current.endpoint.bluetooth) "Bluetooth" else "Wi-Fi LAN", onBack = ::exit)
        if (current == null) {
            Text("Elige el mismo medio que tu rival. La sala espera hasta 2 minutos. Al minimizar se pausa la conexión.")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AjedrezSecondaryButton("Bluetooth", { transport(true) }, Modifier.weight(1f))
                AjedrezSecondaryButton("Wi-Fi LAN", { transport(false) }, Modifier.weight(1f))
            }
            if (message.isNotEmpty()) Text(message)
            val bt = bluetooth
            if (bt != null) {
                Text(if (bt) "Bluetooth · Empareja los teléfonos en Ajustes. Pulsa Bluetooth para actualizar."
                    else "Wi-Fi LAN · Conecta ambos equipos a la misma red privada.")
                Text("Se comparten el nombre del reino, la orden y los nombres, emblemas y armaduras de tus soldados.")
                AjedrezPrimaryButton("Crear sala · Blancas", {
                    start(Endpoint(bt, true, "", newRoomCode()))
                }, Modifier.fillMaxWidth())
                Text("Unirse · Negras", style = MaterialTheme.typography.titleMedium)
                if (bt) {
                    if (devices.isEmpty()) Text("Sin dispositivos emparejados. Comprueba que Bluetooth esté activo.")
                    devices.forEach { (id, name) ->
                        AjedrezSecondaryButton((if (id == address) "Elegido · " else "") + name + " · " + id.takeLast(5),
                            { address = id }, Modifier.fillMaxWidth())
                    }
                } else OutlinedTextField(address, { address = it.take(15).filter { c -> c in '0'..'9' || c == '.' } },
                    label = { Text("IPv4 del anfitrión") }, singleLine = true)
                OutlinedTextField(code, { code = it.filter { c -> c in '0'..'9' }.take(12) },
                    label = { Text("Código de 12 cifras") }, singleLine = true)
                AjedrezPrimaryButton("Unirse", { start(Endpoint(bt, false, address, code)) },
                    Modifier.fillMaxWidth(), enabled = code.length == 12 && address.isNotBlank())
            }
        } else {
            if (!current.online && !current.finished) {
                Text(current.label)
                if (current.endpoint.host) Text("Código · " + current.endpoint.code.chunked(4).joinToString(" "),
                    style = MaterialTheme.typography.titleLarge)
                if (!current.active) AjedrezPrimaryButton("Reconectar", {
                    connectVisible(current)
                })
            }
            val state = current.game
            val opponent = current.other
            if (state != null && opponent != null) DuelBoard(current, state, opponent)
            Text("Al salir de la sala se pierde este duelo. La campaña se conserva.")
            AjedrezSecondaryButton("Salir de la sala", ::exit)
        }
    }
}

@Composable
private fun DuelBoard(room: Room, game: MatchState, opponent: KingdomProfile) {
    val pos = remember(game) { MatchEngine.position(game) }
    val result = remember(game) { MatchEngine.outcome(game, pos) }
    val myTurn = room.online && !room.pending && result is GameOutcome.Ongoing && pos.sideToMove == room.side
    val white = if (room.endpoint.host) room.me else opponent
    val black = if (room.endpoint.host) opponent else room.me
    var selected by remember(game, myTurn) { mutableStateOf<Square?>(null) }
    var choices by remember(game, myTurn) { mutableStateOf<List<Move>>(emptyList()) }
    val targets = remember(selected, game, myTurn) {
        selected?.takeIf { myTurn && pos.board[it]?.side == room.side }
            ?.let { ChessRules.legalMovesFrom(pos, it).groupBy { m -> m.to } }.orEmpty()
    }
    Text("Rival · ${opponent.name}   |   Juegas con " + if (room.endpoint.host) "blancas" else "negras")
    Text(when {
        !room.online && result is GameOutcome.Ongoing -> "En pausa"
        room.pending && room.online -> "Esperando confirmación…"
        result is GameOutcome.Checkmate -> if (result.winner == room.side) "Victoria por mate" else "Derrota por mate"
        result is GameOutcome.Draw -> "Tablas · " + drawReasonLabel(result.reason)
        else -> (if (myTurn) "Tu turno" else "Turno rival") +
            (if (result is GameOutcome.Ongoing && result.inCheck) " · Jaque" else "")
    }, style = MaterialTheme.typography.titleMedium)
    MatchBoardGrid(white, pos, game, game.lastMove, game.moveHistory.lastOrNull()?.capturedPieceId != null,
        selected, targets, checkedKingSquare(pos, result), { sq ->
            val options = targets[sq].orEmpty()
            when {
                options.size > 1 -> choices = options
                options.size == 1 -> room.submit(options.first().uci)
                else -> selected = if (sq == selected) null else sq
            }
        }, blackArmy = black)
    selected?.let { sq -> pos.board[sq]?.let { piece ->
        val army = if (piece.side == Side.WHITE) white else black
        val unit = army.soldierById(piece.id.value)
        Text("${sq.algebraic} · ${unit?.name} · ${piece.kind.spanishName} · ${unit?.emblem?.displayName}")
    } }
    var picker by remember { mutableStateOf(false) }
    var fileA by remember { mutableStateOf("e") }
    var fileB by remember { mutableStateOf("e") }
    var rankA by remember { mutableStateOf(if (room.endpoint.host) "2" else "7") }
    var rankB by remember { mutableStateOf(if (room.endpoint.host) "4" else "5") }
    var feedback by remember(game) { mutableStateOf<String?>(null) }
    AjedrezSecondaryButton(if (picker) "Ocultar coordenadas" else "Selección por coordenadas", { picker = !picker })
    if (picker) CoordinatePicker(fileA, rankA, fileB, rankB, myTurn, feedback,
        { fileA = it }, { rankA = it }, { fileB = it }, { rankB = it }) {
        val origin = Square.fromAlgebraic(fileA + rankA)
        val destination = Square.fromAlgebraic(fileB + rankB)
        val moves = ChessRules.legalMovesFrom(pos, origin).filter { it.to == destination }
        if (myTurn && moves.isNotEmpty()) {
            selected = origin
            feedback = null
            if (moves.size == 1) room.submit(moves.single().uci) else choices = moves
        } else feedback = "Movimiento no disponible. Revisa las coordenadas y el turno."
    }
    if (choices.isNotEmpty()) PromotionDialog(room.me, selected?.let { pos.board[it] },
        choices.mapNotNull { it.promotion }, { kind ->
            choices.firstOrNull { it.promotion == kind }?.let { room.submit(it.uci) }
            choices = emptyList()
        }, { choices = emptyList() })
    if (myTurn) result.claimableDraws.forEach { claim ->
        AjedrezSecondaryButton(drawClaimLabel(claim), { room.submit("draw:" + claim.name) })
    }
}
