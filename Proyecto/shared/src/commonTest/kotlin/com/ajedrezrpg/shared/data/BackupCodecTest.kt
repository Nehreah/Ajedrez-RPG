package com.ajedrezrpg.shared.data

import com.ajedrezrpg.shared.domain.army.ArmorStyle
import com.ajedrezrpg.shared.domain.army.ArmyFactory
import com.ajedrezrpg.shared.domain.army.PreferencesState
import com.ajedrezrpg.shared.domain.army.SoldierAppearance
import com.ajedrezrpg.shared.domain.army.SoldierClass
import com.ajedrezrpg.shared.domain.army.SoldierOrder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class BackupCodecTest {

    @Test
    fun idaYVueltaPreservaReinoSoldadosAparienciasYVolumenes() {
        val original = ArmyFactory.createKingdom("Nébrya | Norte", SoldierOrder.ASTROLABIO, 12345L)
            .renameSoldier(ArmyFactory.MARA_ID, "Mara; Guardia")
            .updateSoldierAppearance(
                ArmyFactory.MARA_ID,
                SoldierClass.PAWN,
                SoldierAppearance(ArmorStyle.GALA, "base")
            )
        val prefs = PreferencesState(
            darkTheme = false,
            reducedMotion = true,
            highContrast = true,
            sfxVolume = 25,
            musicVolume = 80
        )

        val encoded = BackupCodec.encode(original, prefs)
        val result = BackupCodec.decodeAndValidate(encoded)

        val valid = assertIs<BackupRestoreResult.Valid>(result)
        assertEquals(original, valid.snapshot.kingdom)
        assertEquals(prefs, valid.snapshot.preferences)
    }

    @Test
    fun rechazaCopiaCorruptaSinExcepciones() {
        assertIs<BackupRestoreResult.Invalid>(BackupCodec.decodeAndValidate(""))
        assertIs<BackupRestoreResult.Invalid>(BackupCodec.decodeAndValidate("OTRA_CABECERA|1"))
        assertIs<BackupRestoreResult.Invalid>(BackupCodec.decodeAndValidate("AJEDREZ_RPG_BACKUP|99"))

        val truncated = BackupCodec.encode(
            ArmyFactory.createKingdom("Nébrya", SoldierOrder.ONICE),
            PreferencesState()
        ).lineSequence().take(5).joinToString("\n")
        val invalid = assertIs<BackupRestoreResult.Invalid>(BackupCodec.decodeAndValidate(truncated))
        assertTrue(invalid.errors.isNotEmpty())
    }

    @Test
    fun rechazaCopiaDemasiadoGrande() {
        val oversized = "A".repeat(BackupCodec.MAX_BACKUP_BYTES + 1)
        assertIs<BackupRestoreResult.Invalid>(BackupCodec.decodeAndValidate(oversized))
    }
}
