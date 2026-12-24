# Ajedrez RPG — Plan de mejora visual a 2.5D Pixel Art Moderno (sin Blender)

> **Documento adaptado de [`Plan_Ajedrez_RPG_2_5D.html`](./Plan_Ajedrez_RPG_2_5D.html).**  
> **Decisión:** se mantiene el enfoque **100 % 2D en ejecución con Compose Multiplatform** y **sin Blender ni motor 3D**. La sensación de volumen 2.5D se logra mediante **pixel art moderno de alta definición** (sombras proyectadas, peanas con relieve, iluminación cenital consistente, perspectiva elevada 3/4 y capas ambientales), conservando intactas todas las reglas de ajedrez, identidades de los 16 soldados, campaña, mazmorras y funcionamiento sin conexión.
>
> **Estado de ejecución:** fases 1–10 implementadas y verificadas en PC en la versión `0.8.3-2.5d-preview`; evidencia, pipeline y pendientes en dispositivo en [`Proyecto/docs/FASE_2_5D.md`](./Proyecto/docs/FASE_2_5D.md).

---

## Dirección visual propuesta (2.5D Pixel Art Moderno)

- **Miniaturas pixel art con volumen:** sprites nítidos (`FilterQuality.None`) con sombreado direccional (luz superior izquierda cálida, rebote frío en sombras), *hue-shifting*, contornos selectivos (*sel-out*) y peana ovalada/circular con brillo metálico por orden.
- **Tablero legible con profundidad:** casillas marfil (`#ECE3CD`) y verde bosque (`#1A3128`) con bisel sutil, marco de madera/piedra envejecida y detalles en oro (`#D9B262`), manteniendo la cuadrícula lógica 8 × 8 y sus áreas táctiles exactas.
- **Vista frontal elevada (3/4):** las figuras se dibujan con ligera elevación (equivalente visual a 30–40°), sobresaliendo sutilmente por encima de su casilla mediante anclaje en la base y ordenación por fila (`zIndex`) para que las piezas delanteras tapen correctamente a las traseras sin invadir las zonas táctiles.
- **Identidad por orden:** Vigilia de Ónice, Caballeros del Alba, Guardia de la Raíz y Jinetes del Astrolabio se distinguen por paleta, materiales, peana e insignia.
- **Combate limpio:** sin navegación inferior ni paneles redundantes durante la partida; feedback claro de selección, movimientos legales, capturas, jaque, enroque y avisos.

---

## 1. Dirección artística y unidades

Se preservan los nombres, personalidades, ejércitos, títulos y crónicas existentes. Ninguna mejora visual modifica las reglas ni elimina rasgos narrativos.

| Clase | Rol | Rasgos en Pixel Art 2.5D Moderno |
|---|---|---|
| **Peón** | Infantería | Rostro individual (8 peones únicos), armadura ligera con brillo especular, escudo redondo y peana sencilla |
| **Torre** | Guardián | Silueta ancha y robusta, hombreras pesadas, escudo rectangular de cuerpo entero y peana reforzada |
| **Caballo** | Caballería | Montura y jinete en escorzo 3/4 compacto para no tapar casillas adyacentes; crin y gualdrapa detalladas |
| **Alfil** | Clérigo / Lancero | Silueta esbelta vertical, lanza o báculo alto con punta metálica, manto con pliegues sombreados |
| **Reina** | Soberana | Diadema/corona de picos, capa abierta con caída en volumen y detalles heráldicos |
| **Rey** | Monarca | Corona ancha, cetro/bastón ceremonial, hombreras reales y peana dorada |

### Personalización modular sin Blender
- **Capas registradas en 2D:** en lugar de renderizar combinaciones 3D, se combinan capas pixel art compatibles (cuerpo base por clase + uniforme Campaña/Gala + futuras piezas individuales: casco, peto, capa e insignia; gualdrapa para caballo; blasón grande para torre) con anclaje compartido.
- **Retratos HD (96 × 96 / 128 × 128 px):** retratos expresivos por capas con marco circular dorado para ficha, compañía y diálogos.

### Escenarios (fondos y marcos)
1. **Salón real:** marfil, piedra pulida y estandartes heráldicos.
2. **Catedral gótica:** piedra oscura, vitrales violetas y relieves discretos.
3. **Bosque antiguo:** pasarelas de roble, musgo en los bordes y luciérnagas suaves (sin invadir el tablero).
4. **Fortaleza abandonada:** piedra envejecida y faroles cálidos con contraste suficiente para lectura rápida.

---

## 2. Tecnologías y estándar de producción 2D

| Tecnología | Responsabilidad |
|---|---|
| **Aseprite / LibreSprite / Pixel Editor** | Dibujo por capas, paletas indexadas, *hue-shifting*, sombras y ciclos de animación |
| **Python (PIL)** | Validación automática de dimensiones, transparencia, anclaje, empaquetado de atlas y catálogo JSON |
| **Kotlin** | Lógica, estados, reglas FIDE, campaña y persistencia sin cambios |
| **Compose Multiplatform** | Renderizado `FilterQuality.None`, ordenación por fila (`zIndex`), sombras, partículas sutiles y animaciones |
| **PNG / WebP** | Imágenes con canal alfa limpio; sin halo ni suavizado accidental |

### Especificación técnica de sprites
- **Tablero (unidades):** lienzo base **64 × 64 px** (o **96 × 96 px** en lotes HD), escalado entero o `FilterQuality.None` en Compose.
- **Retratos / fichas:** **96 × 96 px** o **128 × 128 px**.
- **Anclaje:** centro inferior de la peana `(0.5, 0.90)` en coordenadas normalizadas, idéntico en todos los fotogramas para evitar saltos.
- **Sombra proyectada:** sombra ovalada semitransparente separada o integrada en capa inferior fija bajo la peana.
- **Ciclos de animación:** reposo (4 frames), marcha/desplazamiento (5–6 frames), ataque/captura (4 frames) y promoción (6 frames), más modo estático para **Movimiento reducido**.

---

## 3. Integración en Compose (contrato visual)

```text
art-source/
├── pixel-masters/       # Archivos editables por capas (.aseprite / maestros PNG) — fuera del APK
├── palettes/            # Paletas por orden (Ónice, Alba, Raíz, Astrolabio)
└── export-tools/        # Scripts Python de validación, atlas y catálogo

Proyecto/shared/src/commonMain/composeResources/
├── drawable/            # Sprites y atlas optimizados (WebP/PNG)
└── files/               # catalog.json con anclajes y metadatos visuales
```

- **Contrato único (`UnitRenderer` / `SpriteCatalog`):** la lógica de dominio solo conoce IDs de personaje (`PieceId`, `SoldierProfile`). El renderizador resuelve el sprite, la peana, la sombra y el estado animado.
- **Ordenación visual por fila:** en el tablero, las filas inferiores tienen mayor `zIndex` para que las cabezas, lanzas o estandartes de piezas altas se superpongan con naturalidad sin afectar al toque de las 64 casillas.
- **Respaldo automático:** si falta una variante (p. ej. gala o promoción), se recurre al sprite base de la clase sin bloquear la partida.

---

## 4. Fases de implementación (adaptadas sin Blender)

| Fase | Nombre | Objetivo | Criterio de salida |
|---|---|---|---|
| **1** | **Auditoría** | Inventariar los 48 sprites actuales, atlas (`line_units`, `march_units`, `line_faces`, `officer_faces`, `realm_views`), IDs y peso base del APK (~20 MB) | Mapa completo de correspondencias sin tocar lógica |
| **2** | **Prototipo 2.5D Pixel Art** | Crear 6 clases de una orden + 3 rivales en resolución 64×64 con peana, sombra y luz 3/4; probar sobre el tablero real en filas contiguas | Aprobación de silueta, anclaje y contraste en móvil |
| **3** | **Sistema de paletas y capas** | Estandarizar peanas, sombras, brillos metálicos y capas modulares (uniforme, casco, capa, insignia) entre las 4 órdenes | Kit coherente sin solapamientos ni píxeles sueltos |
| **4** | **Automatización Python** | Scripts para validar transparencia, anclaje constante, generar atlas/WebP y verificar referencias del catálogo | Un lote se regenera con un solo comando |
| **5** | **Migración por lotes** | Actualizar progresivamente las 4 órdenes y las 48+ variantes manteniendo los mismos IDs de los 16 soldados | Correspondencia 1:1 verificada para cada ID |
| **6** | **Renderizador 2.5D en Compose** | Incorporar anclaje en peana, sombra independiente y `zIndex` por fila manteniendo las casillas táctiles exactas | Partidas jugables y fichas correctas con respaldo ante faltantes |
| **7** | **Animaciones y micro-detalles** | Reposo suave, salto de caballo con sombra dinámica, carga de torre, brillo de captura/jaque y modo reducido | Animaciones fluidas sin desincronizar turnos |
| **8** | **Escenarios e interfaz** | Pulido completo de fondos por capítulo, marcos dorados, tipografía serif y detalles atmosféricos sutiles (luciérnagas, vitrales) | Coherencia visual en todas las pantallas y accesibilidad intacta |
| **9** | **Optimización** | Evaluar PNG vs. WebP sin pérdida, caché de bitmaps, decodificación bajo demanda y control de tamaño del APK | Memoria y peso dentro del presupuesto acordado |
| **10** | **Validación final** | Regresiones de ajedrez, campaña completa offline, pruebas en dispositivos pequeños/grandes y actualización de docs | Compilaciones debug/release y APK verificados |

---

## 5. Rendimiento, almacenamiento y pruebas de regresión

- **Presupuesto de memoria:** un sprite RGBA de 64 × 64 px ocupa ~16 KiB en RAM (y a 96 × 96 px ~36 KiB), muy por debajo de los 256 KiB de un render 256 × 256 px, permitiendo animaciones fluidas incluso en gama baja.
- **Sin dependencias de red:** todos los recursos empaquetados localmente en `composeResources`.
- **Regresiones obligatorias tras cada lote:**
  - Tablero inicial, enroque (corto/largo y atajo `e1 → h1/a1`), captura al paso y 4 promociones.
  - Escenarios de campaña I–IV, bajas persistentes, cautivos en Mazmorras y Cuartel.
  - Giro del tablero, avisos claros en jugadas no válidas, selección por coordenadas y TalkBack.
  - Legibilidad en pantallas de 360 dp, escala de fuente al 200 % y modo de movimiento reducido.
