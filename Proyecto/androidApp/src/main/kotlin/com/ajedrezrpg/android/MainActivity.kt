package com.ajedrezrpg.android

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import com.ajedrezrpg.shared.data.AndroidAppContainer
import com.ajedrezrpg.shared.data.BackupCodec
import com.ajedrezrpg.shared.ui.AjedrezRpgApp

class MainActivity : ComponentActivity() {
    private lateinit var container: AndroidAppContainer
    private var pendingExportPayload: String? = null
    private var pendingImportCallback: ((String) -> Unit)? = null

    private val exportBackupLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        val payload = pendingExportPayload
        pendingExportPayload = null
        if (uri == null || payload == null) return@registerForActivityResult
        runCatching {
            contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(payload.toByteArray(Charsets.UTF_8))
                stream.flush()
            } ?: error("No se pudo abrir el archivo de destino.")
        }.onSuccess {
            Toast.makeText(this, "Copia exportada correctamente.", Toast.LENGTH_SHORT).show()
        }.onFailure { err ->
            Toast.makeText(
                this,
                "No se pudo exportar la copia: ${err.message ?: "error"}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private val importBackupLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        val callback = pendingImportCallback
        pendingImportCallback = null
        if (uri == null || callback == null) return@registerForActivityResult
        runCatching {
            contentResolver.openInputStream(uri)?.use { stream ->
                val buffer = ByteArray(BackupCodec.MAX_BACKUP_BYTES + 1)
                val read = stream.read(buffer)
                if (read <= 0) error("El archivo seleccionado está vacío.")
                if (read > BackupCodec.MAX_BACKUP_BYTES) {
                    error("El archivo supera el tamaño máximo permitido.")
                }
                String(buffer, 0, read, Charsets.UTF_8)
            } ?: error("No se pudo leer el archivo seleccionado.")
        }.onSuccess { raw ->
            callback(raw)
        }.onFailure { err ->
            Toast.makeText(
                this,
                "No se pudo leer la copia: ${err.message ?: "error"}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        container = AndroidAppContainer(applicationContext)
        setContent {
            AjedrezRpgApp(
                kingdomRepository = container.kingdomRepository,
                preferencesRepository = container.preferencesRepository,
                matchRepository = container.matchRepository,
                campaignRepository = container.campaignRepository,
                progressionRepository = container.progressionRepository,
                soundController = container.soundController,
                onRequestExportBackup = { payload ->
                    pendingExportPayload = payload
                    exportBackupLauncher.launch("ajedrez_rpg_copia.txt")
                },
                onRequestImportBackup = { callback ->
                    pendingImportCallback = callback
                    importBackupLauncher.launch(arrayOf("text/plain", "application/octet-stream", "*/*"))
                },
                handleBack = { handler -> androidx.activity.compose.BackHandler(onBack = handler) },
                duelScreen = { kingdom, exit -> com.ajedrezrpg.shared.duel.NearbyDuelScreen(kingdom, exit) },
                clockMs = { System.currentTimeMillis() }
            )
        }
    }

    override fun onPause() {
        super.onPause()
        if (::container.isInitialized) container.soundController.onPause()
    }

    override fun onResume() {
        super.onResume()
        if (::container.isInitialized) container.soundController.onResume()
    }

    override fun onDestroy() {
        if (::container.isInitialized) container.soundController.release()
        super.onDestroy()
    }
}
