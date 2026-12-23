# Fase 6 · Mazmorras y ahorcado

Ruta en Android: Ejército → Mazmorras · Ahorcado. Los expedientes proceden exclusivamente de La caída de Eryndor. Las capturas quedan confirmadas cuando se cierra el capítulo sin repetición, también al terminar la expedición por derrota o retirada. No hace falta jugar al ahorcado para avanzar.

Cada caso guarda el ID de expedición y rival, el capítulo, la partida, el captor, la posición de la jugada en el historial, la pista, la palabra y las letras. En una actualización desde fase 5 se recuperan los prisioneros que aún constan en el guardado. Si desapareció el historial de un capítulo anterior se muestra la referencia de campaña y se señala la ausencia del captor. No se pueden reconstruir expediciones sobrescritas.

Las letras correctas revelan todas sus posiciones. Las vocales con tilde equivalen a la letra base, la Ñ es independiente. Se permiten seis errores. Repetir una letra no consume un intento. El resultado pasa al archivo de crónicas y es definitivo, sin recompensas de juego. Reiniciar el reino elimina también esos expedientes.

## Validación antes de publicar

- Abrir una copia de un guardado v4 con campaña y cuartel. Validar la migración Room a v5 y revisar el esquema 5.json que debe generar KSP al compilar.
- Completar una batalla, abrir un caso y probar cierre de proceso tras una letra, rotación, doble toque y último intento. Confirmar una sola resolución y su persistencia al iniciar otra expedición.
- Verificar que las tablas con repetición, duelos y partidas de práctica no creen expedientes. Probar Ñ, espacios, vocales acentuadas y texto ampliado.
- Desde Proyecto ejecutar ./gradlew :shared:jvmTest :androidApp:assembleDebug :androidApp:lintDebug. Usar gradlew.bat en Windows.
- tools/dungeon_storage_smoke.py prueba SQL sobre el esquema v4 exportado. No sustituye la validación de Room en Android.
