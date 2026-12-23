# Fase 1 · Dirección de arte, reino y plantilla persistente

Estado de implementación de la **Fase 1** según [`Plan_Ajedrez_RPG_simple.md`](../Plan_Ajedrez_RPG_simple.md).

## Qué se implementó

### 1. Dominio y contratos (`shared/src/commonMain/kotlin/com/ajedrezrpg/shared/domain/army/`)
- `KingdomModels.kt`:
  - `SoldierEmblem`, `EquipmentSlot` (con reglas de compatibilidad: gualdrapa solo para `KNIGHT`, blasón grande solo para `ROOK`, explicando el motivo de incompatibilidad).
  - `SoldierAppearance` y `SoldierProfile` con `appearancesByClass: Map<SoldierClass, SoldierAppearance>` para guardar apariencia por ID y clase con fallback a `CAMPANA` sin borrar preferencias de otras clases.
  - `KingdomProfile` con operaciones inmutables que preservan los 16 ID al cambiar de orden o renombrar.
  - `ArmyFactory` con nombres sugeridos (`Nébrya`, `Solen`, `Valverde`, `Almenara`, `Brumaire`), plantilla inicial de 16 soldados (**Mara** en `e2` como personaje de referencia) y validador de invariantes.
- `KingdomContracts.kt`: contratos `KingdomRepository` y `PreferencesRepository` (`PreferencesState`: `darkTheme`, `reducedMotion`, `highContrast`).

### 2. Sistema de diseño (`shared/src/commonMain/kotlin/com/ajedrezrpg/shared/design/`)
- `Theme.kt`: paletas semánticas de las cuatro órdenes (`OrderPalettes`), temas claro/oscuro y alto contraste, `AjedrezTypography`, `AjedrezSpacing`, `LocalReducedMotion`, `LocalHighContrast`.
- `Components.kt`: `AjedrezPrimaryButton`, `AjedrezSecondaryButton`, `AjedrezCard`, `SectionHeader`, `ScreenTopBar`, `StatusPill`, `SoldierPortrait` (siempre con `FilterQuality.None`), `OrderEmblemGlyph` (emblemas geométricos en Canvas), `SoldierEmblemBadge`, `OrderOptionCard`, `CheckerSwatch`.

### 3. Persistencia y repositorios
- **Común / pruebas**: `InMemoryKingdomRepository` e `InMemoryPreferencesRepository` (`shared/src/commonMain/kotlin/com/ajedrezrpg/shared/data/InMemoryRepositories.kt`).
- **Android (Room + SQLite)**: `AjedrezDatabase.kt` (`kingdoms`, `soldiers`, `soldier_appearances` con claves foráneas y `UNIQUE(kingdomId, startingSquare)`), `RoomKingdomRepository.kt` (escritura transaccional atómica) y esquema versionado exportado en `shared/schemas/com.ajedrezrpg.shared.data.AjedrezDatabase/1.json`.
- **Android (preferencias)**: `AndroidPreferencesRepository.kt` respaldado por `SharedPreferences` detrás del contrato `PreferencesRepository`.
  - *Nota técnica*: `androidx.datastore` no estaba en la caché local offline de Gradle; al estar abstraído detrás de `PreferencesRepository`, podrá sustituirse por DataStore Preferences sin tocar dominio ni UI cuando haya acceso a red.
- **Inyección manual**: `AndroidAppContainer` oculta `RoomDatabase` detrás de los contratos del dominio y es consumido desde `MainActivity.kt`.

### 4. Interfaz nativa (`shared/src/commonMain/kotlin/com/ajedrezrpg/shared/ui/`)
- `AppState.kt` y `AjedrezRpgApp.kt`: navegación tipada en `commonMain` y `StateFlow<AppUiState>`.
- `kingdom/FoundationScreen.kt`: fundación del reino con sugerencias y creación rápida.
- `kingdom/OrderSelectionScreen.kt`: selección de las 4 órdenes con vista previa de las 6 clases (también reutilizada para cambiar de orden conservando ID y nombres).
- `roster/ArmyScreen.kt`: plantilla completa de 16 soldados (traducción nativa de `vestidor.html`, con retratos aislados sobre casillas claras/oscuras y acceso directo a Mara).
- `roster/SoldierDetailScreen.kt`: edición de nombre, vista previa de equipo (**Campaña / Gala**) con **Confirmar** y **Cancelar**, selector de clase para probar la apariencia de promoción sin perder el atuendo de clase base, y estado de ranuras futuras con explicación de incompatibilidad.
- `settings/SettingsScreen.kt`: tema oscuro, alto contraste, movimiento reducido, cambio de orden, reinicio del reino con confirmación y acceso al muestrario técnico de Fase 0.

## Dependencias añadidas (fijadas en `libs.versions.toml`)
- `androidx.room:room-runtime:2.8.4`
- `androidx.room:room-ktx:2.8.4`
- `androidx.room:room-compiler:2.8.4` (vía `kspAndroid`)
- `androidx.sqlite:sqlite-framework:2.6.2`
- `androidx.annotation:annotation-experimental:1.5.1` (fijada por disponibilidad completa en caché offline frente a `1.5.0`)
- `org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0` en `commonMain`

## Evidencia verificada en este entorno (offline)
- **JDK usado**: OpenJDK 27.0.1.1 (con aviso de Kotlin cayendo a target `JVM_26`).
- **`:shared:jvmTest`**: `BUILD SUCCESSFUL` — **16/16 pruebas correctas**:
  - `ArtworkResourcesTest`: 2/2
  - `SoldierModelsTest`: 5/5
  - `KingdomModelsTest`: 7/7
  - `AppStateHolderTest`: 2/2
- **`:androidApp:assembleDebug`**: `BUILD SUCCESSFUL` — `Proyecto/androidApp/build/outputs/apk/debug/androidApp-debug.apk` (12 701 108 bytes).
- **`:androidApp:lintDebug`**: `BUILD SUCCESSFUL` — **0 errores, 6 avisos** (todos de versiones más recientes disponibles, sin avisos nuevos).
- **Esquema Room**: exportado en `Proyecto/shared/schemas/com.ajedrezrpg.shared.data.AjedrezDatabase/1.json`.

## Pendiente en dispositivo físico / emulador
No se ha ejecutado todavía la app en un teléfono o emulador desde este entorno. Para dar por cerrada la salida manual de la Fase 1:
1. Instalar el APK debug (`0.2.0-fase1`), fundar un reino, renombrar dos peones, vestir a Mara de gala y cambiar de orden.
2. Cerrar el proceso por completo y reabrir: comprobar que persisten los mismos 16 ID, los nombres editados, la apariencia de Mara y la orden.
3. Probar texto ampliado (200 %), tema claro/oscuro, alto contraste y las cuatro órdenes.
4. Capturar muestras para los pilotos de arte 1A/1B.
