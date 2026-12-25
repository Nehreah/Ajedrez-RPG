package com.ajedrezrpg.shared.domain.campaign

/**
 * Relato y guiones de «La caída de Eryndor».
 *
 * Todo el texto narrativo vive aquí, separado de las reglas, para que las
 * pantallas de campaña puedan mostrar interludios coherentes al empezar y al
 * cerrar cada capítulo sin duplicar cadenas.
 */
data class StoryDialogueLine(
    val speaker: String,
    val role: String = "",
    val text: String
)

data class StoryDialogue(
    val id: String,
    val actLabel: String,
    val title: String,
    val subtitle: String,
    val lines: List<StoryDialogueLine>,
    val closingLabel: String,
    val dismissLabel: String? = "Ahora no"
)

data class CampaignChapterLore(
    val chapter: CampaignChapter,
    val seal: String,
    val leaderTitle: String,
    val dossier: String,
    val battlefield: String,
    val conduct: String,
    val lore: String
) {
    val leadGlyph: String
        get() = when (chapter) {
            CampaignChapter.CHAPTER_I -> "♛"
            CampaignChapter.CHAPTER_II -> "♜"
            CampaignChapter.CHAPTER_III -> "♝"
            CampaignChapter.CHAPTER_IV -> "♚"
        }
}

object CampaignStory {

    const val CAMPAIGN_TAGLINE =
        "La torre de señales de Eryndor se apagó en una sola noche. Dieciséis soldados " +
            "parten para descubrir quién entregó el reino y encender de nuevo la guardia."

    private val NARRATOR = "Narrador"
    private val MARA = "Mara"
    private val ISOLDE = "Isolde"
    private val SEVERIN = "Severin"
    private val HIJOS = "Los hijos del reino"
    private val OSWALD = "Oswald"

    val chapters: List<CampaignChapterLore> = listOf(
        CampaignChapterLore(
            chapter = CampaignChapter.CHAPTER_I,
            seal = "Ⅰ",
            leaderTitle = "La reina sin corona",
            dossier = "Isolde fue heredera legítima de Eryndor. Tras perder la corona en el Concilio " +
                "de Ceniza, reúne a dos caballeros leales y ataca en cuanto encuentra una pieza mal defendida.",
            battlefield = "Campo abierto al norte del bosque. Tu ejército entra en formación completa; " +
                "Isolde espera en d8 flanqueada por sus caballeros de b8 y g8.",
            conduct = "Busca ataques dobles y cambios favorables. No sacrifica a su reina si puede evitarlo.",
            lore = "La corona de Isolde nunca tocó el suelo: alguien la arrancó de sus manos y la fundió " +
                "para forjar el sello de Oswald. Desde entonces, su estandarte es un aro vacío que " +
                "recuerda lo que le falta."
        ),
        CampaignChapterLore(
            chapter = CampaignChapter.CHAPTER_II,
            seal = "Ⅱ",
            leaderTitle = "El alcaide de las puertas",
            dossier = "Severin juró defender las Puertas de Piedra hasta el último aliento. Comanda dos " +
                "torres y un alfil que se protegen entre sí y castigan cualquier avance descuidado.",
            battlefield = "El paso estrecho de las Puertas de Piedra. Severin resiste en a8, con torres " +
                "en a8 y h8 y un alfil en c8 vigilando la retaguardia.",
            conduct = "Coordina líneas abiertas y defensa mutua. Sus piezas se cubren antes de avanzar.",
            lore = "Las Puertas de Piedra se construyeron para frenar a los ejércitos del este. " +
                "Severin las cerró a los mensajeros de Eryndor la noche de la caída; dicen que " +
                "aún guarda bajo su capa la llave que nunca entregó."
        ),
        CampaignChapterLore(
            chapter = CampaignChapter.CHAPTER_III,
            seal = "Ⅲ",
            leaderTitle = "Los hijos del reino",
            dossier = "Los escuderos que crecieron entre las murallas de Eryndor forman la última línea " +
                "de una vieja guardia. Un alfil en f8 dirige a ocho peones decididos a coronar.",
            battlefield = "El patio de armas de Eryndor. El alfil de f8 observa desde atrás mientras " +
                "ocho peones cubren la séptima fila y sueñan con llegar a la octava.",
            conduct = "Avanzan protegidos y buscan promocionar. Si dejas pasar a un peón, puede " +
                "convertirse en una pieza mayor.",
            lore = "Ninguno de ellos conoció al rey anterior. Los hijos del reino solo saben que " +
                "les prometieron una casa y un nombre si defendían las murallas. Sus madres cosen " +
                "todavía las mismas capas verdes."
        ),
        CampaignChapterLore(
            chapter = CampaignChapter.CHAPTER_IV,
            seal = "Ⅳ",
            leaderTitle = "El rey de los necios",
            dossier = "Oswald se coronó con hierro robado y gobernó a golpe de decreto. Su guardia " +
                "completa ocupa la última línea: torres, caballos, alfiles, dama y peones.",
            battlefield = "El salón del trono, disposición clásica. Aquí el rey negro existe y la " +
                "victoria exige jaque mate: no basta con capturar piezas.",
            conduct = "Prioriza ganancias inmediatas y descuida amenazas futuras. Un ataque coordinado " +
                "puede romper su guardia antes de que reaccione.",
            lore = "Oswald fue cronista antes que rey. Escribió la historia de Eryndor a su antojo y " +
                "tachó el nombre de Isolde de todos los libros. La corona que lleva es demasiado " +
                "grande: dicen que aún no ha encontrado a nadie que se atreva a decírselo."
        )
    )

    fun loreFor(chapter: CampaignChapter): CampaignChapterLore =
        chapters.firstOrNull { it.chapter == chapter } ?: chapters.first()

    fun introDialogue(chapter: CampaignChapter, kingdomName: String): StoryDialogue {
        val lore = loreFor(chapter)
        val lines = when (chapter) {
            CampaignChapter.CHAPTER_I -> listOf(
                StoryDialogueLine(
                    speaker = MARA,
                    role = "Portaestandarte de $kingdomName",
                    text = "La torre de señales se apagó al alba. Si Eryndor no responde, " +
                        "nadie sabrá quién viene por nuestras fronteras."
                ),
                StoryDialogueLine(
                    speaker = ISOLDE,
                    role = "La reina sin corona",
                    text = "¿Habéis venido a servir al sello falso de Oswald? Entonces " +
                        "también tendréis que responder ante mi aro vacío."
                ),
                StoryDialogueLine(
                    speaker = NARRATOR,
                    text = "Primer choque: ${lore.battlefield} Objetivo: captura a Isolde y a sus caballeros."
                )
            )
            CampaignChapter.CHAPTER_II -> listOf(
                StoryDialogueLine(
                    speaker = MARA,
                    role = "Portaestandarte de $kingdomName",
                    text = "Las Puertas de Piedra siguen cerradas. Si Severin no abre, " +
                        "no habrá camino hacia el salón del trono."
                ),
                StoryDialogueLine(
                    speaker = SEVERIN,
                    role = "Alcaide de las Puertas",
                    text = "Nadie cruza sin mi permiso. Mis torres cubren la entrada y mi " +
                        "alfil vigila cada grieta."
                ),
                StoryDialogueLine(
                    speaker = NARRATOR,
                    text = "${lore.lore} Rompe la defensa: captura a Severin y a las torres y alfil que lo protegen."
                )
            )
            CampaignChapter.CHAPTER_III -> listOf(
                StoryDialogueLine(
                    speaker = MARA,
                    role = "Portaestandarte de $kingdomName",
                    text = "El patio de armas está lleno de caras jóvenes. No luchan por " +
                        "Oswald: luchan por la promesa de un nombre."
                ),
                StoryDialogueLine(
                    speaker = HIJOS,
                    role = "Escuderos de Eryndor",
                    text = "¡La guardia no se rinde! ¡Cada peón que cae abre el paso a otro!"
                ),
                StoryDialogueLine(
                    speaker = NARRATOR,
                    text = "${lore.lore} Detén al alfil de f8 y a los ocho peones, incluidos los que promocionen."
                )
            )
            CampaignChapter.CHAPTER_IV -> listOf(
                StoryDialogueLine(
                    speaker = MARA,
                    role = "Portaestandarte de $kingdomName",
                    text = "El salón del trono huele a tinta fresca. Oswald ha reescrito " +
                        "nuestra historia antes de que lleguemos."
                ),
                StoryDialogueLine(
                    speaker = OSWALD,
                    role = "Rey de los necios",
                    text = "¡Mirad! ¡Los héroes de la crónica! Si me dais jaque mate, " +
                        "al menos podré decir que lo vi venir."
                ),
                StoryDialogueLine(
                    speaker = NARRATOR,
                    text = "${lore.lore} Última batalla: reglas clásicas, captura y da jaque mate al rey Oswald."
                )
            )
        }
        return StoryDialogue(
            id = "intro_${chapter.id}",
            actLabel = "Capítulo ${chapter.roman} · ${chapter.title}",
            title = chapter.title,
            subtitle = chapter.subtitle,
            lines = lines,
            closingLabel = "Comenzar batalla",
            dismissLabel = "Ver el tablero"
        )
    }

    fun victoryDialogue(
        chapter: CampaignChapter,
        kingdomName: String,
        aliveCount: Int,
        prisoners: Int,
        nextChapter: CampaignChapter?
    ): StoryDialogue {
        val nextLabel = nextChapter?.let { "Avanzar al capítulo ${it.roman}" }
        val lines = when (chapter) {
            CampaignChapter.CHAPTER_I -> listOf(
                StoryDialogueLine(
                    speaker = ISOLDE,
                    role = "La reina sin corona",
                    text = "No he perdido una guerra... he recuperado una pregunta. " +
                        "Si vas a devolverle el nombre a Eryndor, empieza por las puertas de Severin."
                ),
                StoryDialogueLine(
                    speaker = MARA,
                    role = "Portaestandarte de $kingdomName",
                    text = "Isolde cede su aro. Que conste en el diario: la corona no estaba rota, " +
                        "solo esperaba a alguien que preguntara por ella."
                ),
                StoryDialogueLine(
                    speaker = NARRATOR,
                    text = "Capítulo I superado. La expedición continúa con $aliveCount soldados y " +
                        "$prisoners cautivos registrados. Las bajas de esta batalla no vuelven."
                )
            )
            CampaignChapter.CHAPTER_II -> listOf(
                StoryDialogueLine(
                    speaker = SEVERIN,
                    role = "Alcaide de las Puertas",
                    text = "La llave es vuestra. La cerré porque no distinguía amigos de saqueadores. " +
                        "Oswald ya está dentro del salón del trono."
                ),
                StoryDialogueLine(
                    speaker = MARA,
                    role = "Portaestandarte de $kingdomName",
                    text = "Las Puertas de Piedra se abren. Aún quedan escuderos en el patio de armas."
                ),
                StoryDialogueLine(
                    speaker = NARRATOR,
                    text = "Capítulo II superado. $aliveCount soldados siguen en pie y el diario guarda " +
                        "$prisoners nombres en los calabozos."
                )
            )
            CampaignChapter.CHAPTER_III -> listOf(
                StoryDialogueLine(
                    speaker = HIJOS,
                    role = "Escuderos de Eryndor",
                    text = "¿El rey de los necios es... nuestro rey? Entonces guardad la promesa " +
                        "que nos hicisteis: un nombre y una casa."
                ),
                StoryDialogueLine(
                    speaker = MARA,
                    role = "Portaestandarte de $kingdomName",
                    text = "El patio queda en silencio. Solo falta el salón del trono. " +
                        "Llevamos $aliveCount compañeros: entramos todos juntos."
                ),
                StoryDialogueLine(
                    speaker = NARRATOR,
                    text = "Capítulo III superado. La guardia del reino se ha rendido. El último " +
                        "sello de Oswald brilla al fondo del pasillo."
                )
            )
            CampaignChapter.CHAPTER_IV -> listOf(
                StoryDialogueLine(
                    speaker = OSWALD,
                    role = "Rey de los necios",
                    text = "Jaque mate... Bien. Al menos esta crónica la escribiréis vosotros y no yo."
                ),
                StoryDialogueLine(
                    speaker = MARA,
                    role = "Portaestandarte de $kingdomName",
                    text = "Se acabaron las coronas de hierro. Encenderemos la torre de señales y " +
                        "leeremos en voz alta los dieciséis nombres."
                ),
                StoryDialogueLine(
                    speaker = NARRATOR,
                    text = "Capítulo IV superado. La expedición de $kingdomName ha completado " +
                        "la campaña con $aliveCount soldados vivos y $prisoners cautivos."
                )
            )
        }
        return StoryDialogue(
            id = "victory_${chapter.id}",
            actLabel = "Victoria · Capítulo ${chapter.roman}",
            title = "Capítulo ${chapter.roman} superado",
            subtitle = chapter.title,
            lines = lines,
            closingLabel = nextLabel ?: "Ver el resumen de la campaña",
            dismissLabel = null
        )
    }

    fun finalVictoryDialogue(
        kingdomName: String,
        aliveCount: Int,
        prisoners: Int
    ): StoryDialogue = StoryDialogue(
        id = "final_victory",
        actLabel = "Expedición completada",
        title = "El amanecer de Eryndor",
        subtitle = "Crónica final de $kingdomName",
        lines = listOf(
            StoryDialogueLine(
                speaker = OSWALD,
                role = "Rey de los necios",
                text = "Jaque mate... Bien. Al menos esta crónica la escribiréis vosotros y no yo."
            ),
            StoryDialogueLine(
                speaker = MARA,
                role = "Portaestandarte de $kingdomName",
                text = "Se acabaron las coronas de hierro. Encenderemos la torre de señales y " +
                    "leeremos en voz alta los dieciséis nombres."
            ),
            StoryDialogueLine(
                speaker = NARRATOR,
                text = "La expedición de $kingdomName ha superado los cuatro capítulos con " +
                    "$aliveCount soldados vivos y $prisoners cautivos. Cada baja queda escrita " +
                    "en la memoria del cuartel; las promociones conservan su identidad."
            )
        ),
        closingLabel = "Volver al resumen",
        dismissLabel = null
    )

    fun defeatDialogue(chapter: CampaignChapter, kingdomName: String): StoryDialogue =
        StoryDialogue(
            id = "defeat_${chapter.id}",
            actLabel = "Expedición derrotada",
            title = "El rey ha caído",
            subtitle = "Capítulo ${chapter.roman} · ${chapter.title}",
            lines = listOf(
                StoryDialogueLine(
                    speaker = NARRATOR,
                    text = "El estandarte de $kingdomName toca el suelo en ${chapter.title}. " +
                        "El rey ha recibido jaque mate y la expedición se detiene aquí."
                ),
                StoryDialogueLine(
                    speaker = MARA,
                    role = "Portaestandarte de $kingdomName",
                    text = "Guardaremos lo aprendido. El cuartel abre de nuevo sus puertas para " +
                        "preparar la siguiente compañía."
                )
            ),
            closingLabel = "Volver al resumen",
            dismissLabel = null
        )

    fun withdrawalDialogue(kingdomName: String): StoryDialogue =
        StoryDialogue(
            id = "withdrawal",
            actLabel = "Expedición retirada",
            title = "Retirada con honor",
            subtitle = "La guardia de $kingdomName sigue en pie",
            lines = listOf(
                StoryDialogueLine(
                    speaker = NARRATOR,
                    text = "Solo queda el rey en pie. La expedición se repliega antes del capítulo IV " +
                        "para no perder el reino entero."
                ),
                StoryDialogueLine(
                    speaker = MARA,
                    role = "Portaestandarte de $kingdomName",
                    text = "Volveremos con más soldados y mejores planes. El cuartel recuerda a " +
                        "cada caído."
                )
            ),
            closingLabel = "Volver al resumen",
            dismissLabel = null
        )

    fun repeatDialogue(chapter: CampaignChapter, kingdomName: String = "tu reino"): StoryDialogue =
        StoryDialogue(
            id = "repeat_${chapter.id}",
            actLabel = "Capítulo sin resolver",
            title = "Tablas en ${chapter.title}",
            subtitle = "Se puede repetir el capítulo desde su entrada",
            lines = listOf(
                StoryDialogueLine(
                    speaker = NARRATOR,
                    text = "La batalla se detuvo en tablas. Repetir el capítulo restaura la " +
                        "expedición a su entrada, sin conservar bajas, promociones ni cautivos de este intento."
                ),
                StoryDialogueLine(
                    speaker = MARA,
                    role = "Portaestandarte de $kingdomName",
                    text = "Reagrupemos. Esta vez protegeremos mejor las diagonales."
                )
            ),
            closingLabel = "Repetir capítulo",
            dismissLabel = "Ver el tablero"
        )

    fun chapterCountLabel(campaign: CampaignState): String =
        "${campaign.completedChapters.size}/4 capítulos superados"
}
