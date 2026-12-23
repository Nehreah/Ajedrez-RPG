# Fase 7 · Duelo cercano entre dos Android

Se integra con la fase 6 sin modificar sus expedientes. Verificar antes de cerrar esta fase. No sustituir el proyecto por el prototipo HTML.

## Prueba en PC y teléfonos

Desde Proyecto ejecutar `./gradlew :androidApp:assembleDebug :shared:jvmTest :androidApp:lintDebug --console=plain` (gradlew.bat en Windows). Usar las versiones del README y el SDK Android 37.1 del flujo CI. Instalar el APK debug en ambos teléfonos, crear un reino en cada uno y abrir Ejército → Jugar una partida → Buscar rivales.

- Bluetooth clásico. Emparejar ambos en Ajustes, activar Bluetooth y conceder dispositivos cercanos. Crear sala y elegir el teléfono anfitrión en el segundo móvil. Pulsar Bluetooth para actualizar la lista.
- Wi-Fi LAN. Misma red privada con IPv4, sin aislamiento de clientes. El anfitrión escucha únicamente en su IPv4 Wi-Fi, TCP 42719. Introducir la IP mostrada en el segundo móvil. No se usa DNS ni hace falta abrir puertos del router. Android 17 requiere aceptar acceso local para target 37.
- En ambas rutas el anfitrión entrega al invitado el código aleatorio de 12 cifras. No se envía por el enlace. Compartir solo con el rival. Blancas inician. Para volver a intentar con otros datos, salir y crear sala nueva.
- Si hay una interrupción, conservar ambas pantallas abiertas. Esperar la pausa, pulsar Reconectar primero en el anfitrión y después en el invitado. Deben coincidir el enlace, la dirección y los perfiles. Se acepta una sola acción pendiente. Si los historiales difieren se cierra el enlace. Una sala nueva no recupera otra partida.
- Cierre, rotación con recreación de actividad o terminación del proceso pueden perder el duelo. No hay persistencia de partidas multijugador, historial de rivalidades ni servicio en segundo plano en esta entrega. La campaña individual mantiene su almacenamiento independiente.

## Diseño y procedencia

Se revisó Arete-Desarrollo(1), especialmente WifiLanTransport.kt y la separación del transporte BLE. Se adaptaron los patrones de conexión TCP persistente, tiempos de espera, cierre de recursos y mensajes delimitados. Implementación específica del juego, sin importar el módulo social GPL, su malla, cuentas ni escaneo continuo. Bluetooth usa RFCOMM seguro emparejado, con UUID propio, no el descubrimiento BLE de Arete.

DuelRules en commonMain resuelve identidad por bando y casilla inicial, apariencia, reglas de turno, tablas y reconciliación. DuelLink en androidMain gestiona sockets y RoomWire. La capa Android solicita permisos bajo demanda. Cada conexión intercambia versión y dos valores aleatorios de 16 bytes. Se usa PBKDF2-HMAC-SHA256 con 120000 iteraciones y AES-GCM con contadores por sentido. El protocolo no ha recibido auditoría. Tratar el código como secreto temporal. No usar redes públicas. Se admite un par por sala. Se intercambia el perfil visible del reino y de cada soldado, sin biografías privadas, expediciones o recursos.

## Matriz pendiente en dos dispositivos

Repetir por separado con Bluetooth sin Wi-Fi y con LAN sin Bluetooth. Registrar modelo, Android, capturas y resultados.
- Denegar el permiso y volver a jugar en solitario. Reintentar con permiso concedido. Comprobar código erróneo, IP inválida y cancelación mientras se espera.
- Elegir la misma orden, nombres y armaduras diferentes. Verificar orientación, marcadores de bando, jaque, enroque, captura al paso y promoción.
- Probar f2f3, e7e5, g2g4 y d8h4. Ambos deben mostrar mate de negras. Dos toques rápidos no generan acciones duplicadas.
- Desconectar antes de confirmar una promoción y después de enviarla. Reconectar y comparar turno, última jugada y piezas en ambos tableros. Nunca premiar una desconexión.
- Salir durante la espera y volver a crear sala. Comprobar liberación de sockets, integridad de la campaña y ausencia de cambios en el cuartel.

## Evidencia de esta revisión

Se comprobó el XML del manifiesto y la navegación interna del HTML. Se ejecutó tools/duel_wire_smoke.py con dos sockets TCP en localhost y una implementación independiente en Python. Pasaron fragmentación de tramas, confirmaciones, rechazo de clave incorrecta, repetición y límite de tamaño. Esta prueba no ejecuta el código Kotlin. El Wrapper no pudo descargar Gradle 9.5.0 por falta de acceso de red en el entorno de edición. Quedan pendientes las cuatro pruebas de DuelRulesTest, compilación, lint y ensayos físicos. La evidencia de la fase 5 no certifica esta revisión.


## Energía y ciclo de vida

El menú no escanea ni abre sockets por sí solo. Bluetooth consulta una vez los dispositivos ya emparejados al elegir ese medio. No hay proceso de descubrimiento BLE, Wi-Fi Direct ni escaneos repetidos. LAN consulta la red al crear o unirse. Los permisos se piden al elegir el medio. Solo Crear sala, Unirse o Reconectar inician conexión.

La espera se cierra al cabo de 120 segundos. Al salir, pasar a segundo plano (ON_STOP) o desmontar la pantalla se cancelan trabajos y se cierran los sockets. No se apagan las radios del sistema. Al volver no se inicia nada automáticamente. En un duelo vivo se intercambia un pulso cada 20 segundos y se comprueba el silencio cada 15 segundos, con umbral de 60 segundos. El último ACK de una partida terminada cierra el enlace. Si el otro equipo no detecta una caída de inmediato, esperar su pausa.

Probar en ambos teléfonos con el perfilador: inicio, campaña y mazmorras sin tráfico del duelo. Abrir Buscar rivales sin tocar nada. Al crear una sala comprobar liberación al minimizar y al agotar dos minutos. Repetir con una partida activa, reconectar y verificar revisión. No se ha medido el consumo físico.
