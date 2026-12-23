# Ajedrez RPG simple
## Plan de implementación · Android primero · Kotlin y Compose Multiplatform

**Decisión de producto.** Una persona funda su reino, reconoce a sus dieciséis soldados, juega con ellos y vuelve a encontrarlos con una historia propia. El juego funciona sin conexión, sin cuenta, sin publicidad, sin patrocinios, sin ventana de apoyo y sin SDK de monetización. Tampoco se incorpora el diario del desarrollador.

**Estado de partida.** Existe una referencia web con cuatro órdenes, una lámina de Mara y 48 candidatos de soldados de 32 × 32. Es material de diseño. El motor, el guardado nativo y la aplicación Android están por construir. Los criterios siguientes son pruebas que deberán pasar, no resultados ya obtenidos.

### Soldados y armaduras en el tablero

La figura jugable siempre es una persona o un jinete completo. Los nombres de ajedrez se conservan en el motor, la notación, el tutorial y la descripción accesible. La vista simplificada mantiene las figuras humanas y reduce ornamentos y movimiento.

| Regla | Personaje y rasgo permanente | Animación prevista |
|---|---|---|
| Peón | Soldado raso con escudo redondo pequeño y equipo sencillo | Paso corto, giro al capturar en diagonal |
| Caballo | Caballero montado, con cabeza y patas del caballo visibles | La montura se reúne, salta y aterriza en el destino legal en L |
| Torre | Soldado superpesado, hombrera ancha y escudo rectangular de cuerpo entero | Gira hacia el destino, se inclina y carga de frente. Admite filas y columnas en ambos sentidos, sin atravesar unidades |
| Alfil | Lancero más esbelto con asta larga y punta clara | Inclina la lanza en la dirección de la diagonal y recupera la guardia |
| Dama | Reina estratega con diadema de pico largo y manto abierto | Paso amplio con gesto de mando |
| Rey | Rey comandante con corona ancha y bastón | Paso breve. Al enrocar, coordinar la llegada del superpesado |

**Vestidor individual.** En Ejército → Soldado → Equipo, previsualizar y confirmar o cancelar. Dos conjuntos iniciales, campaña y gala. En el prototipo se cambia el conjunto entero. Para el juego, habilitar por separado casco, peto, capa e insignia tras comprobar compatibilidad con los fotogramas de cada clase. Reservar gualdrapas para el jinete y blasones grandes para la guardia pesada. Mostrar por qué un objeto es incompatible. La orden aporta la paleta, el jugador elige el equipo y las hazañas desbloquean detalles opcionales.

Guardar la apariencia por ID de soldado y clase, separada de las reglas. Ejemplo de prueba: vestir a Mara de gala, dejar otro raso con equipo de campaña y reiniciar. Promover a Mara a lancera con la insignia y el conjunto compatibles. Si falta una variante, usar el conjunto base de lancera sin borrar las preferencias de raso. Al volver a su clase recupera su atuendo y sus títulos. La indumentaria no cambia alcance, capturas, turnos ni comportamiento de la IA.

**Lote de exploración incluido.** 6 clases × 4 órdenes × 2 armaduras = 48 PNG estáticos de 32 × 32. El HTML incorpora un vestidor. La carpeta de referencia incluye el generador editable, la lámina de referencia y el inventario. Los diseños prueban proporciones y legibilidad, no son los retratos definitivos ni secuencias animadas. En fase 0 probar las seis siluetas sobre tablero lleno. Poner especial atención en crines, extremos de lanzas, coronas y bordes de escudos. A 1× verificar que el equipo de gala no confunde a un raso con un oficial. Mantener marcas de bando independientes de la orden.

### Mapa de entregas

| Entrega | Fases | Qué se puede comprobar |
|---|---|---|
| Primera demostración en teléfono | 0–3 | Elegir orden, nombrar un peón, moverlo legalmente y reanudar tras cerrar la aplicación |
| Alfa de campaña | 4–5 | Terminar cuatro batallas, conservar pérdidas, registrar hazañas y reconstruir el ejército |
| Beta local | 6–8 | Resolver los casos de cautivos, jugar por Bluetooth o Wi-Fi LAN y reconocer cada orden en la interfaz terminada |
| Versión 1.0 | 9 | Instalar, actualizar, restaurar una copia y completar todo el recorrido sin red |
| Extensiones independientes | 10 | Otros destinos de publicación |

Cada fase termina con una compilación reproducible, pruebas pertinentes, evidencia visual cuando cambia la interfaz y una etiqueta de Git. Resolver los fallos que impidan cumplir su criterio antes de abrir otra fase.

## 1. Decisiones técnicas

| Área | Elección | Motivo y límite |
|---|---|---|
| Lenguaje y plataforma | Kotlin Multiplatform, Android como primer destino, JVM para pruebas comunes en PC | Compartir reglas y UI. El destino JVM no obliga a distribuir una aplicación de escritorio. |
| Interfaz | Compose Multiplatform, Material 3 como base de controles y tema propio | Tipografía, color, marcos y estados propios. Navegación Compose compatible con KMP entre pantallas. |
| Tablero | Composición de 64 casillas con semántica, sprites PNG y Canvas para trazos decorativos | Facilita probar teclado, toque y lector de pantalla. Medir antes de sustituir componentes por dibujo manual. |
| Estado | ViewModel, coroutines, StateFlow, UiState inmutable y acciones explícitas | La UI observa. La IA calcula fuera del hilo principal y se cancela al abandonar la partida. |
| Persistencia | Room para KMP, SQLite, KSP, esquemas y migraciones versionados | Una transacción por jugada y por cierre de batalla. DataStore Preferences solo para ajustes locales. |
| Contenido | kotlinx.serialization, JSON versionado, Compose Resources | Campañas, biografías, diccionario, títulos, retratos y textos empaquetados. Validar referencias antes de compilar. |
| Dependencias | Inyección manual por constructor desde AppContainer | Sustituir repositorios y reloj en pruebas. Incorporar un contenedor externo solo si resuelve un problema medido. |
| Sonido | Adaptador Android para efectos cortos y música local | Volúmenes separados, pausa en segundo plano, confirmaciones visuales equivalentes. |
| Herramientas | Android Studio, SDK, emulador, Gradle Wrapper, Kotlin DSL, Git, Antigravity y Aseprite o LibreSprite | Android Studio para compilar y perfilar. Antigravity para cambios acotados y pruebas. El arte editable queda fuera del APK. |
| Calidad | kotlin.test, pruebas JVM, Compose UI instrumentado, Android Lint y pruebas manuales en teléfono | Automatizar reglas y estados. Revisar legibilidad, sonido y tacto en hardware real. |

**Versiones.** Al crear el proyecto elegir un conjunto estable compatible de Kotlin, plugin de Compose Compiler alineado con Kotlin, Compose Multiplatform, AGP, Gradle, JDK y KSP. Registrar versiones exactas en gradle/libs.versions.toml, Wrapper y README después de una compilación limpia. Evitar versiones dinámicas. Propuesta inicial de minSdk 26 por coste de soporte, revisable según dispositivos y dependencias. Fijar compileSdk y targetSdk al preparar la compilación, y verificar requisitos de publicación antes de lanzar. No se presupone una matriz ya compilada.

## 2. Arquitectura limpia de dos módulos

~~~text
:androidApp                         Aplicación Android, Activity, composición y manifiesto
:shared                             Biblioteca KMP
  src/commonMain/kotlin/
    design/                         Tema, componentes, semántica y sprites
    domain/
      army/ chess/ campaign/ words/ progression/
    data/                           Room, contenido, repositorios y migraciones
    ui/                             Navegación, estado y pantallas por función
      kingdom/ roster/ board/ campaign/ captives/ chronicles/ settings/
  src/commonMain/composeResources/   PNG, traducciones, audio y catálogos
  src/androidMain/                   Archivos, audio y creación de base en Android
  src/jvmMain/                       Adaptadores necesarios para pruebas de escritorio
  src/commonTest/                    Reglas, escenarios y repositorios en memoria
art-source/                          Maestros, paletas, licencias y exportaciones
docs/                                Arquitectura, balance, pruebas y guía de arte
~~~

Usar com.android.application en androidApp y com.android.kotlin.multiplatform.library en shared. No crear un módulo Gradle por pantalla ni por juego. Separar el motor en una biblioteca si llega a reutilizarse fuera del proyecto o si la compilación y las dependencias lo justifican.

**Dependencias.** La UI envía intenciones al estado de pantalla. El dominio contiene reglas independientes de Compose, Android, SQL y archivos. La capa de datos implementa los contratos que necesita el dominio. El punto de composición construye objetos concretos. Entre pantallas viajan identificadores, nunca copias completas de un ejército.

### SOLID aplicado a decisiones reales

- **Responsabilidad única.** ChessRules valida una posición. CampaignRules decide cuándo termina el capítulo. ArtworkResolver elige el sprite. Ninguno guarda datos.
- **Abierto a extensión.** Un capítulo nuevo usa datos si solo cambia formación, texto y perfil de IA. Una condición de victoria inédita justifica una regla nueva.
- **Sustitución.** El repositorio en memoria y Room deben superar los mismos casos de guardado, duplicación y recuperación.
- **Segregación.** La galería consulta retratos sin permisos para cerrar batallas. El rival solo recibe posición y movimientos legales.
- **Inversión.** FinishBattle recibe un contrato de escritura atómica. No crear interfaces para cada clase ni casos de uso que se limiten a reenviar una llamada.

### Identidad, guardado y consecuencias

| Registro | Invariante |
|---|---|
| Reino y soldado | ID permanente, nombre editable, orden, apariencia, personalidad y clase base. Un cambio de nombre no rompe una rivalidad. |
| Formación | Asocia soldado con casilla inicial. Impide repetir ID, incluso si hay dos reinos con los mismos identificadores. |
| Expedición | Guarda versión de campaña, participantes, bajas, promociones y capítulo. Una expedición activa por perfil en 1.0. |
| Partida y jugada | Posición inicial, bando, enroques, captura al paso, contadores, mapa casilla–ID, secuencia y resultado. Conservar historial para repetición y crónicas. |
| Cautivo y juicio | ID enemigo, captor, partida, versión de palabra, letras y decisión. Una resolución por caso. |
| Hazaña y recursos | Identificador único del evento de origen. Registrar saldo y movimiento juntos. Nunca otorgar dos veces por reabrir la pantalla. |

Cada jugada aceptada se guarda antes de confirmar el turno siguiente. Si falla el guardado, conservar el último estado confirmado y permitir reintentar. Al terminar, una transacción registra resultado, bajas, prisioneros, título y recursos aplicables. Reanudar una finalización pendiente debe producir el mismo resultado. La elección de orden pertenece al reino en Room. DataStore conserva volumen, movimiento reducido, contraste y ayudas.

## 3. Fases de implementación

### Fase 0 · Base reproducible en el PC

**Arte.** Iniciar en Antigravity con el ZIP de referencia. Al cerrar esta fase devolver a ChatGPT la muestra indicada en 4.1.

1. Crear el repositorio y los dos módulos. Configurar destino Android y JVM de prueba, catálogo, Wrapper, KSP y recursos. Guardar las fuentes artísticas originales sin sobrescribirlas.
2. Construir una pantalla de prueba con una pieza, texto en español y cambio de tema. Registrar los nombres de las tareas realmente generadas con ./gradlew tasks --all. En Windows utilizar gradlew.bat.
3. Configurar integración continua con compilación debug, pruebas JVM y lint en cada cambio. Mantener claves de firma y archivos locales fuera de Git.

**Salida.** Desde un clon limpio, compilar con ./gradlew :androidApp:assembleDebug, ejecutar la tarea JVM comprobada e instalar en emulador y teléfono. Abrir en modo avión. Adjuntar matriz de versiones y primer APK de prueba.

### Fase 1 · Dirección de arte, reino y plantilla persistente

**Arte.** Crear en ChatGPT los pilotos 1A y 1B de la sección 4.1, con prueba en Android entre ambos. No esperar a la fase 8.

1. Implementar el recorrido Fundación → Orden → Ejército. Permitir creación rápida con nombres sugeridos. El ejército existe antes de entrar a campaña.
2. Generar ocho peones, dos caballos, dos torres, dos alfiles, una reina y un rey. Dar a cada uno un nombre, rasgos, origen, emblema e ID. Usar a Mara como referencia de personalización. Mostrar cambios de apariencia antes de guardarlos.
3. Construir el paquete design con colores semánticos, tipografía, espaciado, botones, tarjetas, selector, ficha y animación reducida. Crear Room y preferencias. Usar los soldados de prueba mientras se terminan los personajes detallados.
4. Revisar el selector HTML como referencia, trasladar la interacción a componentes nativos y aislar cada retrato. El prototipo web queda fuera de la aplicación.

**Salida.** Renombrar dos peones, cambiar de orden, cerrar el proceso y reabrir. Deben seguir existiendo los mismos 16 ID, con los nombres editados. Probar texto ampliado, tema claro y oscuro, y las cuatro órdenes.

### Fase 2 · Motor de ajedrez comprobable

**Arte.** Usar los pilotos aprobados como referencia. Las pruebas de reglas en el PC son independientes del arte.

1. Implementar en Kotlin puro Board, Position, Move y PieceId. Separar ataques, movimientos candidatos, validación del rey y aplicación de jugada. Comenzar con una estructura sencilla de 64 casillas.
2. Cubrir jaque, mate, ahogado, enroque, captura al paso, cuatro promociones y reglas de tablas. Conservar derechos de enroque, historial de posiciones y contadores. Distinguir tablas reclamables y automáticas.
3. Construir una variante explícita para los capítulos sin rey enemigo. Compartir movimientos y ataques, con validación específica. Rechazar posiciones sin ambos reyes en partidas clásicas.
4. Implementar reproducción desde posición inicial y jugadas. Una pieza promovida conserva su ID. Validar posiciones guardadas antes de cargarlas.

**Salida.** Contar desde la posición clásica inicial 20, 400 y 8.902 secuencias legales a profundidades 1, 2 y 3. Añadir posiciones especiales, una captura al paso que expone al rey, enroque por casilla atacada y promociones. Verificar que reproducir el historial reconstruye la posición y las identidades. Ninguna prueba requiere Android.

### Fase 3 · Primer encuentro jugable

**Arte.** Cerrar el lote de tablero de la sección 4.1 con una captura del encuentro real antes de producir animaciones en serie.

1. Dibujar tablero y controles con coordenadas reversibles. Permitir tocar origen y destino, arrastrar opcionalmente, cancelar, consultar ficha y elegir promoción. Mostrar última jugada, selección, captura y jaque mediante color y forma.
2. Separar el clic en una pieza de la apertura de su perfil mediante un botón accesible. Proporcionar alternativa de selección por coordenadas con controles grandes en pantallas pequeñas.
3. Crear un rival inicial que elija jugadas legales con criterio simple. Al calcular, asociar la respuesta a la revisión de partida. Descartarla si el usuario cambió de partida o se restauró otra posición.
4. Incluir partida clásica local y escenario de la reina. Guardar después de cada jugada. Una animación interrumpida nunca vuelve a aplicar el movimiento.

**Salida.** Elegir a Mara, moverla, cerrar durante el turno rival y reabrir. Verificar un solo movimiento por turno. Repetir la prueba en promoción, captura, giro de pantalla y falta de espacio simulado. Esta es la primera entrega para evaluar si jugar resulta cómodo.

### Fase 4 · Campaña La caída de Eryndor

El jugador entra con una formación propia de 16. Los rivales de la capital pertenecen a una guardia de reserva con identidades distintas. Toda la campaña es ajedrez. Se puede pasar al siguiente capítulo sin abrir las mazmorras.

| Capítulo | Formación negra propuesta | Conducta | Victoria |
|---|---|---|---|
| I · La reina sin corona | Reina d8, caballos b8 y g8 | Isolde busca ataques dobles y pérdidas materiales | Capturar a los tres |
| II · Las puertas de piedra | Torres a8 y h8, alfil c8 | Severin coordina líneas y defensa mutua | Capturar a los tres |
| III · Los hijos del reino | Alfil f8, ocho peones a7–h7 | Avance protegido y promoción | Capturar a los nueve, incluidos los promovidos |
| IV · El rey de los necios | Formación clásica completa de 16 | Oswald prioriza ganancias inmediatas y omite amenazas futuras | Jaque mate |

**Reglas propuestas para cerrar ambigüedades.** Blancas empiezan. En I–III solo el rey aliado requiere protección. El rival puede mover cualquier pieza según su patrón y nunca captura al rey. Mate aliado termina la expedición. Si el rival aún tiene piezas pero carece de jugadas, se rinde y sus supervivientes se retiran sin generar cautivos. Ahogado aliado o tercera repetición en la variante permite repetir el capítulo desde su entrada sin acumular recursos. En IV se aplican reglas clásicas, con repetición del capítulo si hay tablas. Si solo queda el rey propio antes de IV, cerrar por retirada y recuperar capacidad de reclutamiento. No declarar imposible una posición solo por tener pocas tropas.

Cada batalla inicia en las casillas de origen de los supervivientes. Los huecos permanecen vacíos. Una promoción conserva su clase durante la expedición y vuelve a la casilla del peón original al iniciar otro capítulo. Reiniciar captura al paso, contadores y derechos de enroque según presencia de rey y torres originales. Validar que la posición sea admisible. Ante conflicto por una promoción, usar un despliegue alternativo validado antes de empezar el capítulo.

**IA.** Compartir un generador de movimientos legales. Aplicar búsqueda con poda alfa-beta, límite de tiempo y evaluación por perfil. Oswald elige entre candidatos legales con evaluación superficial. Los mandos previos ponderan coordinación y desgaste. Las pruebas usan semillas fijas. Medir tiempo, bajas por clase, repeticiones, abandonos y victorias en simulaciones locales, sin recopilar datos personales.

**Salida.** Completar los cuatro capítulos con una partida guardada entre cada uno. Verificar que nunca reaparece una baja, no se duplican prisioneros y el rey final dispone de sus 16 personajes. Comparar rutas con pocas y muchas bajas. Ajustar las posiciones si una apertura resuelve sistemáticamente un capítulo sin decisiones.

### Fase 5 · Cuartel, recuperación y memoria del ejército

- **Propuesta por defecto.** Cada captura aliada supone una muerte definitiva dentro de esa expedición. El perfil histórico permanece utilizable en duelos. Al cerrar la campaña se puede volver a desplegar la plantilla en una nueva expedición. La muerte irreversible para toda la cuenta queda fuera de 1.0 por ahora.
- Reservar oro para reclutar, provisiones para preparar la siguiente compañía y conocimiento para especializaciones. No gastar recursos en mitad de la campaña ni comprar ventajas en duelos. Diferenciar un sucesor con ID nuevo de un veterano que vuelve a estar disponible.
- Entrenar con problemas propios de coronación, tenedor, clavada y mate. Sin esperas reales. Con saldo cero debe existir una vía gratuita para completar una formación reglamentaria antes de empezar otra expedición.
- Probar costes y premios en un catálogo editable. Simular diez derrotas seguidas, reclutamiento repetido y reapertura del resultado. Sin saldos negativos ni bloqueos.
- Desbloquear Fundador, Matagigantes y Ascendido mediante eventos verificables. Guardar rival, turno y repetición. Generar crónicas a partir de plantillas locales y rasgos de personalidad.

**Salida.** Cambiar un titular por un recluta sin sobrescribir la biografía anterior. Reproducir la captura que originó un título y confirmar que la reproducción no concede recursos.

### Fase 6 · Mazmorras y ahorcado

1. Al cerrar un capítulo sin repetición, convertir capturas enemigas en expedientes persistentes en Room v5. Mostrar quién hizo la captura y en qué partida. El rey derrotado por mate no cuenta como una captura.
2. Desde Ejército → Mazmorras, abrir un caso y resolver una palabra relacionada con el personaje. Catálogo español local con Ñ distinta, vocales con o sin tilde equivalentes, letras repetidas sin penalización adicional y espacios visibles.
3. Presentar intentos restantes con texto y símbolos. El acierto concede indulto, agotar intentos registra la sentencia de ejecución solo en la crónica, sin representación visual. Sin recursos ni bonificaciones asociadas a la sentencia.
4. Persistir la palabra, las letras y los intentos. Impedir cambiar de palabra al reiniciar o duplicar una resolución. Permitir salir y continuar más tarde.

**Salida.** Probar una palabra con Ñ, otra con tilde, letra repetida, cierre en el último intento y doble pulsación. Terminar la campaña sin abrir este modo y comprobar que los casos quedan disponibles.

### Fase 7 · Duelos entre amigos por Bluetooth o Wi-Fi LAN

- Dos teléfonos Android, cada uno con su ejército. Desde Ejército → Jugar una partida → Buscar rivales, elegir Bluetooth clásico emparejado o TCP por Wi-Fi LAN. Sin servidor externo ni intercambio de archivos.
- Crear sala con blancas o unirse con negras. Código temporal compartido en persona. En LAN introducir IPv4, en Bluetooth elegir un dispositivo emparejado. Solicitar permisos solo al elegir el transporte.
- Intercambiar las identidades visibles y el aspecto de las 16 unidades de cada bando. Separar los ID. Conservar reglas clásicas y validar en ambos extremos turno, revisión, legalidad, promoción, mate y tablas. No ejecutar IA ni alterar bajas o recursos de campaña.
- Abrir sockets solo al crear, unirse o reconectar. Limitar la espera a 120 segundos. Cerrar al salir o minimizar y pausar al desconectar. Reconectar mientras se conserva la sala, comparar historiales y recuperar una acción pendiente. Las rivalidades persistentes quedan para una revisión posterior.

**Salida.** Compilar y ejecutar las pruebas de docs/FASE_7.md en dos equipos con ambos transportes, permisos denegados, pérdida de enlace durante promoción y cierre sin duplicados. No cerrar la fase hasta validar los dos medios.

### Fase 8 · Acabado artístico y accesibilidad

La producción artística comienza en la fase 1. Aquí se completa la revisión del conjunto.

| Orden | Material y señal propia | Escenario y movimiento ambiental |
|---|---|---|
| Vigilia de Ónice | Acero negro, plumas recortadas, creciente plateada | Catedral gótica, luz violeta sobre el vitral |
| Caballeros del Alba | Marfil, oro, paño azul, disco solar | Ciudadela blanca, reflejos de cascadas |
| Guardia de la Raíz | Cuero, cobre y hojas escalonadas | Puentes de roble, luciérnagas |
| Jinetes del Astrolabio | Bronce, índigo, estrella de ocho puntas | Observatorio de arenisca, anillos en rotación |

**Auditoría del piloto ya aprobado.** Comparar el tablero completo con los pilotos 1A y 1B. Revisar las 24 siluetas y diferenciar los ocho peones mediante rostro, broche y nombre.

**Especificación de producción.** Probar 32 × 32 para cada soldado y 96 × 96 para ficha. Maestros por capas, fondo transparente, pivote al centro de los pies, exportación sin suavizado y escalado entero cuando quepa. Reposo de cuatro fotogramas, desplazamiento corto y promoción de seis. Evitar mover todo el tablero a la vez. El modo reducido muestra el resultado directamente.

**Control del arte.** Registrar autoría, permiso de uso y origen de cada archivo. Convención orden_clase_accion_00.png. Validar tamaño, transparencia, pivote, referencias, ausencia de píxeles vecinos y parpadeos. Mantener nombres y diálogos fuera del PNG. Entregar comparación 1× y 3× antes de aprobar el lote.

**Interfaz.** Reino, Ejército, Jugar y Crónicas como destinos principales. Mazmorras accesibles desde Reino. Durante la partida ocultar la navegación global, priorizar el tablero y mantener una franja estable con nombre, clase y acción. En pantalla ancha, mover la ficha al lateral. Usar letra pixelada en encabezados cortos y tipografía legible en diálogos.

**Salida.** Probar en anchos de 360, 412 y 800 dp, orientación horizontal, fuente al 200 %, TalkBack, control por teclado, escala de grises y movimiento reducido. Completar un movimiento y una promoción sin arrastrar ni depender del color. Verificar que las casillas anuncien coordenada, bando, clase y nombre. Cuando no quepan controles de 48 dp, ofrecer selección alternativa de origen y destino.

### Fase 9 · Estabilización y distribución Android

1. Probar instalación limpia, actualización desde el esquema anterior, cierre forzado, modo avión, almacenamiento escaso y restauración de copia dañada. Validar copia en una base temporal antes de reemplazar datos. Conservar la anterior si falla.
2. Medir arranque, memoria, tiempos de IA y fluidez en teléfono de referencia. Objetivos iniciales de laboratorio: primera interacción en menos de 3 s y respuesta rival habitual en menos de 2 s. Anotar equipo, compilación, mediana y percentil 95. Ajustar después de medir.
3. Revisar manifiesto combinado y dependencias. Sin permisos de red innecesarios, identificador publicitario, rastreadores ni SDK ajenos al alcance. Comprobar licencias de fuentes, imágenes y música.
4. Generar APK de pruebas y AAB de distribución firmado fuera del repositorio. Preparar capturas reales, clasificación de contenido, política de privacidad conforme al comportamiento efectivo, notas de versión y guía de copias. Hacer prueba cerrada antes de publicación.
5. Consolidar README, decisiones de diseño, configuración reproducible, guía de arte, migraciones y pruebas. Entregar código fuente, catálogo, informe y arte de producción.

**Salida.** Cero fallos conocidos que corrompan progreso, permitan jugadas ilegales o bloqueen la campaña. Dos recorridos completos, uno sin red y otro después de actualizar. Mantener publicación manual separada de la compilación.

### Fase 10 · Después de la primera versión (DESACTIVADA)

> **Estado:** desactivada para la versión 1.0 (`FeatureFlags.PHASE_10_ENABLED = false`). Solo se reactivará de forma manual por la persona usuaria.

1. Preparar escritorio si hay demanda. Después evaluar iOS y su entorno de compilación. No prometer compatibilidad por compartir código hasta probar ventanas, guardado y entrada en cada destino.
2. Posponer juego remoto, clasificación global y servidores hasta definir identidad, moderación y coste de operación. Mantener solo ajedrez y ahorcado en el alcance actual.

## 4. Trabajo desde el PC

| Responsable propuesto | Trabajo por entrega |
|---|---|
| Dirección creativa y arte asistido | Bocetos comparativos, sprites, retratos, escenarios, diálogos y revisión de consistencia. Aprobar primero un lote pequeño. |
| Antigravity sobre el repositorio local | Implementar una fase, listar cambios, ejecutar pruebas disponibles y documentar errores y decisiones. |
| Autor del proyecto | Revisar cambios, probar en teléfono, decidir reglas y balance, custodiar firma y autorizar publicación. |

### 4.1. Cuándo pasar el arte entre ChatGPT y Antigravity

**Primer envío, ahora.** Abrir en Antigravity la carpeta Proyecto. El plan y los recursos en art-source/referencia/ ya están preparados. Conservar la lámina de Mara como referencia de identidad y los 48 soldados para las pruebas de escala. El PC puede completar la fase 0 con este material. El archivo HTML sirve de referencia, no se distribuye dentro del APK.

**Primer regreso, al terminar la fase 0.** Traer aquí una captura de la pantalla de prueba, el tamaño real de cada casilla en píxeles, el color de ambos fondos y la ruta de recursos. Si aún no hay tablero, construir un muestrario de 2 × 2 con tamaño equivalente a una casilla del tablero completo. No hace falta esperar al motor. El intercambio es manual mediante archivos o un repositorio accesible desde ambos entornos. No hay sincronización automática.

| Fase y lote | ChatGPT crea o revisa | Antigravity en el PC integra y devuelve | Condición para avanzar |
|---|---|---|---|
| 0 · Base | Lámina y 48 soldados estáticos | Muestrario nativo, dimensiones y captura sin compresión | Se entiende la escala real y no hay suavizado |
| 1A · Contraste | Mara y guardia superpesado de Ónice y Alba. Cuatro poses estáticas de 32 × 32. Dos retratos de Mara de 96 × 96 | Validador y vista comparativa de cada figura en ambas casillas y bandos. Devuelve la cuadrícula y capturas | El jugador reconoce peón, torre y bando sin leer. Mara conserva el rostro |
| 1B · Identidad | Extender el refinamiento del piloto a Raíz y Astrolabio. Definir los cuatro emblemas y paletas | Aplicar temas en la misma ficha y pantalla de orden. Devolver las cuatro variantes | Mantener silueta y legibilidad al intercambiar uniformes |
| 2–3 · Tablero | Refinar las cuatro clases restantes por orden en tandas de cuatro. Diseñar una muestra de reposo y promoción | Montar las 24 combinaciones de clase y orden, medir tiempos y probar un tablero lleno. Devolver vídeo y capturas | Reconocer las seis clases sin confundir el alfil con un peón. Aprobar un ciclo antes de multiplicarlo |
| 4 · Campaña | Isolde, caballeros, guardianes, infantería y corte. Fondos por capítulo, comenzando por la reina | Asociar arte a ID, probar encuadres y separación de fondo, piezas y texto | El mismo cautivo mantiene su identidad al cambiar de pantalla |
| 5–6 · Cuartel y mazmorras | Insignias, materiales, retratos y fondo del tribunal | Componer fichas y escenas, comprobar títulos largos, teclado, contraste y escalado | Ninguna decoración tapa al personaje, palabra o controles |
| 7–8 · Duelos y acabado | Corregir solo ID rechazados, revisar parpadeos y coherencia de las cuatro órdenes | Probar órdenes iguales, accesibilidad, dispositivos y animación reducida. Entregar informe y comparación | El autor valida el conjunto jugable en teléfono |
| 9–10 · Entrega y expansión | Revisar únicamente regresiones o formatos nuevos | Excluir maestros del APK, registrar peso y licencias. Repetir muestrario al abrir otra plataforma | Los recursos publicados coinciden con las versiones aprobadas |

### 4.2. Separar ilustración, sprite y código

- **Aquí, decisiones artísticas.** Definir silueta, expresión, materiales, luz, paleta y fotogramas clave. Enviar referencias ilustradas aparte de los PNG que aspiran a producción. Una ilustración de alta resolución no cuenta como sprite terminado. Evitar reducir la lámina de cuatro retratos para fabricar cuerpos completos.
- **En el PC, trabajo repetible.** Preparar con Antigravity scripts de validación, exportación y previsualización. Dibujar en Compose los marcos adaptables, el tablero, indicadores de turno y textos. El desplazamiento de casilla a casilla se programa. La postura, el movimiento de la capa y la expresión se dibujan. Evitar exportar cada combinación de nombre, armadura y título como imagen completa.
- **En el editor de píxel, retoque fino.** Si una punta, un ojo o un borde falla por uno o dos píxeles, ajustar el maestro en Aseprite o LibreSprite y exportar otra vez. Si cambia la identidad, la proporción o el gesto, devolver aquí la muestra y el referente aprobado. Si el PNG está bien pero se ve borroso en Android, corregir escalado y filtrado en el PC.
- **Autor, aprobación final.** Evaluar primero a 1× en la pantalla de juego y luego a 3× para localizar defectos. El aumento no sustituye la prueba de lectura real. Un lote rechazado detiene la producción de sus variantes, no las pruebas independientes del motor.

### 4.3. Paquete de intercambio y control de calidad

Enviar un ZIP por lote y revisión, por ejemplo arte_01a_r01.zip. El repositorio del PC conserva todos los maestros aprobados. No sobrescribirlos al descomprimir. El primer lote de refinamiento 1A, posterior a los 48 bocetos, contiene seis candidatos, cuatro cuerpos y dos retratos. Los emblemas se añaden en 1B.

~~~text
arte_01a_r01/
  manifiesto.csv
  referencia/          Guía de color y silueta. No entra en el APK
  candidatos/          PNG individuales, un fotograma por archivo
  revision/            Montaje 1× y 3×, capturas y observaciones
~~~

Ejemplo de registro para un candidato, sin dar por producida la imagen:

~~~csv
id,revision,archivo,ancho,alto,pivote_x,pivote_y,estado
onice_mara_reposo_00,1,onice_mara_reposo_00.png,32,32,16,30,candidato
~~~

Usar coordenadas desde la esquina superior izquierda. Pivote de pies propuesto (16,30) para el piloto. Mantener idéntico en toda la secuencia. Anclar los retratos a la línea de ojos. El estado pasa de candidato a validado técnicamente y después a aprobado por el autor. Conservar el ID al corregir, subir la revisión y anotar el cambio.

**Pruebas en PC.** Rechazar archivos ausentes, duplicados, dimensiones incorrectas, transparencia perdida en cuerpos, marcos vacíos y pivotes fuera del lienzo. Marcar para revisión bordes tocados, variaciones de paleta o desplazamientos entre fotogramas. Una pluma separada puede ser intencional. No eliminar píxeles automáticamente. Revisar contaminación de recortes sobre fondo claro, oscuro y magenta. Copiar únicamente exportaciones aprobadas a los recursos de producción. Mantener candidatos en el muestrario de desarrollo.

**Devolución a ChatGPT.** Adjuntar manifiesto, candidato original, capturas completas y recortes 1× y 3×, más vídeo si hay movimiento. Señalar dispositivo, densidad, tamaño de casilla y revisión. Por cada fallo registrar ID, efecto observado, resultado esperado y responsable. No enviar el repositorio entero si basta con estos archivos.

### 4.4. Encargos reutilizables

**PC tras completar la fase 0**

> Crea un muestrario de desarrollo con las casillas reales y los PNG de soldados disponibles. Registra tamaño en píxeles, densidad y colores. Prepara la importación de arte_01a_r01, sin inventar archivos ausentes. Comprueba dimensiones y transparencia. Devuelve capturas y resultados reales. No modifiques los originales ni generes todavía las demás clases.

**ChatGPT al recibir las primeras capturas**

> Usa las capturas y la lámina de Mara adjuntas para crear el lote 1A del plan. Mantén el rostro y distingue vestuario, clase y bando. Entrega cada candidato aislado y su manifiesto. Distingue claramente cualquier boceto de los PNG ya verificados. Detente antes de refinar las otras órdenes.

**PC al recibir un lote**

> Importa los candidatos en el muestrario. No retoques la dirección artística. Valida manifiesto y archivos, renderiza cada variante sobre ambas casillas y devuelve las pruebas de la sección 4.3. Si falta un recurso, informa su ID. No sustituyas silenciosamente un personaje por otro. Conserva los maestros de la revisión anterior.

**ChatGPT al revisar un lote**

> Compara la vista real con la referencia aprobada. Separa defectos del PNG, escalado en Compose y problemas de contraste. Lista ID aprobables y rechazados. Corrige únicamente los defectos artísticos del lote y conserva los ID. Indica qué necesita retoque manual en el PC.

### Encargo inicial para Antigravity

> Lee Plan_Ajedrez_RPG_simple.md completo y revisa la carpeta actual. Ejecuta únicamente la fase 0. Conserva los originales del prototipo web y del arte. Si ya existe un proyecto, identifica su estructura antes de modificarlo. Crea androidApp y shared con Kotlin Multiplatform, Compose Multiplatform y un destino JVM de pruebas. Selecciona versiones estables compatibles y documenta la matriz exacta. Muestra a las seis clases de soldados de art-source/referencia/arte/ sobre casillas claras y oscuras. Documenta densidad, tamaño y colores. Muestra al soldado seleccionado en una pantalla accesible y escribe una prueba común. Ejecuta la compilación debug, pruebas JVM y lint. Entrega archivos cambiados, comandos, resultados y tareas que necesiten dispositivo. No declares realizadas las pruebas que no pudiste ejecutar. No añadas monetización, cuentas, servidor, analítica ni módulos adicionales. No publiques ni modifiques claves.

### Prueba de aceptación que conecta todo el proyecto

Crear el reino de Nébrya, elegir Ónice y llamar Mara al peón de e2. Hacer que capture a la reina en una posición de prueba legal. Cerrar y restaurar. Confirmar un título Matagigantes y un único expediente con Mara como captora. Completar la campaña sin visitar las mazmorras. Resolver el caso después. Cambiar a Alba y disputar un duelo local. Verificar el mismo ID, la nueva apariencia, la hazaña original y un historial sin duplicados.

## 5. Referencias técnicas oficiales

- [Compatibilidad de Compose Multiplatform](https://kotlinlang.org/docs/multiplatform/compose-compatibility-and-versioning.html)
- [Plugin de biblioteca Android para KMP](https://developer.android.com/kotlin/multiplatform/plugin)
- [Guía de arquitectura Android](https://developer.android.com/topic/architecture/recommendations)
- [Room para KMP](https://developer.android.com/kotlin/multiplatform/room)
- [DataStore para KMP](https://developer.android.com/kotlin/multiplatform/datastore)
- [Recursos compartidos de Compose](https://kotlinlang.org/docs/multiplatform/compose-multiplatform-resources.html)
- [Pruebas de Compose Multiplatform](https://kotlinlang.org/docs/multiplatform/compose-test.html)
- [Configuración de Antigravity](https://antigravity.google/docs/settings/)

Las reglas de campaña, las dimensiones artísticas, las metas de rendimiento y los límites de alcance son decisiones de diseño propuestas para este juego.
