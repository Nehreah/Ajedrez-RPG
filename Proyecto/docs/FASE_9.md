# Fase 9 · Estabilización y distribución Android (preparación)

Lista técnica de cierre para la versión `1.0` según [`Plan_Ajedrez_RPG_simple.md`](../Plan_Ajedrez_RPG_simple.md).

## Implementado en código

- **Copia de seguridad local validada e integrada en Ajustes** (`shared/src/commonMain/kotlin/com/ajedrezrpg/shared/data/BackupCodec.kt`, `SettingsScreen.kt`, `AppState.kt` y `MainActivity.kt`):
  - Formato versionado (`AJEDREZ_RPG_BACKUP|1`) con reino, 16 soldados, apariencias por clase y preferencias locales (incluidos volúmenes de audio).
  - Exportación e importación conectadas al selector de archivos de Android (SAF: `CreateDocument` / `OpenDocument`), sin permisos de almacenamiento.
  - Escapado reversible de separadores, límite máximo (`128 KiB`) y validación íntegra antes de restaurar (`BackupRestoreResult.Valid` / `Invalid`). Una copia inválida o corrupta no modifica los datos existentes; si falla la escritura, se restauran el reino y las preferencias previas.
  - Pruebas en `BackupCodecTest.kt` (3/3) y `BackupAndFlagsTest.kt` (3/3).
- **Fase 10 desactivada**:
  - `FeatureFlags.PHASE_10_ENABLED = false` (`shared/src/commonMain/kotlin/com/ajedrezrpg/shared/domain/FeatureFlags.kt`). Permanece fuera de la versión `1.0` hasta que la persona usuaria decida reactivarla manualmente.
- **Control de migraciones Room**:
  - Esquemas exportados en `shared/schemas/com.ajedrezrpg.shared.data.AjedrezDatabase/`: `1.json`, `2.json`, `3.json`, `4.json` y `5.json`.
  - `MIGRATION_1_2`, `MIGRATION_2_3`, `MIGRATION_3_4` y `MIGRATION_4_5` registradas en `AjedrezDatabase.create(...)`.
  - `tools/dungeon_storage_smoke.py` verifica SQL `4 → 5`.

## Optimización de recursos 2.5D

La evaluación PNG frente a WebP sin pérdida del lote 2.5D y la decisión de mantener PNG están documentadas en [`FASE_2_5D.md`](FASE_2_5D.md#evaluación-png-vs-webp-sin-pérdida-fase-9).

## Checklist pendiente en dispositivo físico / publicación

1. **Pruebas de persistencia real**:
   - Instalación limpia, actualización desde una base v4 real a v5, cierre forzado en mitad de una jugada y en mitad de una letra del ahorcado, modo avión y almacenamiento escaso.
   - Probar en teléfono real exportar e importar una copia desde Ajustes (válida, truncada y archivo demasiado grande).
2. **Mediciones de rendimiento** (objetivos iniciales: primera interacción `< 3 s`, respuesta rival `< 2 s`):
   - Registrar dispositivo, versión de Android, compilación, mediana y p95 de arranque, memoria, tiempos de IA y fluidez de la marcha de Fase 8.3.
3. **Auditoría de manifiesto y licencias**:
   - `AndroidManifest.xml` solo declara permisos para el duelo cercano de Fase 7 (`INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_LOCAL_NETWORK`, `BLUETOOTH` máx. API 30, `BLUETOOTH_CONNECT`); sin publicidad, analítica ni rastreadores.
   - Confirmar que los recursos de `art-source/` y `Ajedrez_RPG_Fase8_3/` quedan fuera del APK/AAB.
   - Documentar licencias de fuentes, imágenes y audio.
4. **Distribución manual**:
   - Generar AAB firmado **fuera del repositorio**, capturas reales, política de privacidad acorde al comportamiento real, notas de versión y prueba cerrada.
