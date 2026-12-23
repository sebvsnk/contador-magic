package com.mesamagic.contador.arbitro

import com.mesamagic.contador.cartas.Descarga
import com.mesamagic.contador.cartas.Descargas
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.concurrent.CopyOnWriteArrayList
import java.util.zip.GZIPOutputStream

/** Un reglamento y unas cartas que no existen, con la forma de los de verdad. Los de verdad no van en el repositorio. */
val REGLAMENTO = """
    Invented Rules

    These rules are effective as of March 3, 2031.

    Contents
    1. Game Concepts
    702. Keyword Abilities
    Glossary
    Credits

    702. Keyword Abilities

    702.1. Words that stand for a longer rule.

    702.2. Bounce

    702.2a Bounce is a static ability.

    702.2b A creature with bounce returns the ball to the table. See rule 703.4c.
    Example: A creature with bounce catches the ball.

    703. Table Things

    703.4. A ball is part of the table. It rolls when somebody pushes it.

    703.4c Nobody can push two balls at once.

    Glossary

    Ball
    A round thing. See rule 703.4.

    Credits

    Nobody
""".trimIndent()

/** Una cara con la forma de MTGJSON. */
fun caraMtg(
    nombre: String,
    tipo: String,
    texto: String = "",
    es: String? = null,
    textoEs: String = "",
    coste: String = "{2}{G}",
    valor: Int = 3,
    colores: String = "G",
    identidad: String = colores,
    rango: Int? = null,
    manda: Boolean = false,
    legal: String = "Legal",
    cara: String? = null,
    caraEs: String? = null,
    disposicion: String = "normal",
    broma: Boolean = false,
    aclaraciones: List<String> = emptyList(),
) = """{"name":"$nombre","type":"$tipo","text":"${texto.replace("\n", "\\n")}","manaCost":"$coste","manaValue":$valor.0,
    ${cara?.let { """"faceName":"$it",""" }.orEmpty()}${rango?.let { """"edhrecRank":$it,""" }.orEmpty()}
    ${if (broma) """"isFunny":true,""" else ""}${if (manda) """"leadershipSkills":{"brawl":false,"commander":true},""" else ""}
    "colors":[${colores.toList().joinToString { "\"$it\"" }}],"colorIdentity":[${identidad.toList().joinToString { "\"$it\"" }}],
    "layout":"$disposicion","legalities":{"commander":"$legal"},"keywords":[],"power":"3","toughness":"3",
    "rulings":[${aclaraciones.joinToString { """{"date":"2031-01-01","text":"$it"}""" }}],
    "foreignData":[{"language":"French","name":"Rien","text":"[}"}${es?.let {
    """,{"language":"Spanish","name":"$it","text":"$textoEs","type":"Tipo"${caraEs?.let { c -> ""","faceName":"$c"""" }.orEmpty()}}"""
}.orEmpty()}]}"""

fun archivoMtg(vararg cartas: List<String>) =
    """{"meta":{"date":"2031-01-01","version":"9.9.9"},"data":{${cartas.withIndex().joinToString { (i, c) -> """"n$i":[${c.joinToString()}]""" }}}}"""

val CARTAS_INVENTADAS = archivoMtg(
    listOf(caraMtg("Cardboard Dragon", "Creature — Dragon", "Flying, ward {2}\n{T}: Draw a card.", "Dragón de cartón", "Vuela. Crecer es suyo.", rango = 50, aclaraciones = listOf("The Cardboard Dragon can't be folded."))),
    listOf(caraMtg("Cardboard Dragoon", "Creature — Human", "", "Dragona de cartulina", rango = 9000)),
    listOf(caraMtg("Vera, Table Keeper", "Legendary Creature — Human", "Hexproof", "Vera, guardiana de la mesa", "Lluvia de crecer.", rango = 10, manda = true)),
    listOf(caraMtg("Vera, the Forgotten", "Legendary Creature — Human", "", "Vera, la olvidada", rango = 8000, manda = true)),
    listOf(caraMtg("Blue Rain", "Instant", "Counter target creature spell.", "Lluvia azul", "Hace crecer [la hierba].", coste = "{U}{U}", valor = 2, colores = "U", rango = 70)),
    listOf(caraMtg("Grow", "Sorcery", "Target creature gets +3/+3 until end of turn.", "Crecer", "Crece mucho.", rango = 300)),
    listOf(caraMtg("Paragliding", "Enchantment", "Creatures you control have flying.", "Parapentismo", "Las criaturas pueden crecer.", rango = 400)),
    listOf(
        caraMtg("Day Door // Night Door", "Artifact", "Say \\\"open\\\" ] }", "Puerta de día // Puerta de noche", cara = "Day Door", caraEs = "Puerta de día", disposicion = "transform", rango = 500),
        caraMtg("Day Door // Night Door", "Land", "", "Puerta de día // Puerta de noche", cara = "Night Door", caraEs = "Puerta de noche", disposicion = "transform", rango = 500),
    ),
    listOf(caraMtg("Joke", "Creature", broma = true)),
    listOf(caraMtg("Some Plane", "Plane — Nowhere", disposicion = "planar")),
)

fun comprimido(texto: String): ByteArray = ByteArrayOutputStream().also { b -> GZIPOutputStream(b).use { it.write(texto.toByteArray()) } }.toByteArray()

/** Los sitios de los que se bajan el reglamento y las cartas, con lo inventado. Con [cortada], como sin conexión. */
class DescargasFalsas : Descargas {
    val pedidas = CopyOnWriteArrayList<String>()

    @Volatile var cortada = false
    @Volatile var edicion = "20310303"
    @Volatile var version = "9.9.9"
    @Volatile var reglas = REGLAMENTO
    @Volatile var cartas = comprimido(CARTAS_INVENTADAS)
    @Volatile var pagina: String? = null

    override fun abrir(url: String): Descarga {
        pedidas += url
        if (cortada) throw IOException("Sin conexión")
        val cuerpo = when {
            url == "https://magic.wizards.com/en/rules" ->
                (pagina ?: """<a href="https://media.wizards.com/2031/downloads/MagicCompRules $edicion.txt">TXT</a>""").toByteArray()
            url.endsWith("/Meta.json") -> """{"meta":{"date":"2031-01-01","version":"$version"},"data":{}}""".toByteArray()
            url.endsWith("/AtomicCards.json.gz") -> cartas
            url.startsWith("https://media.wizards.com/") && ' ' !in url -> reglas.toByteArray()
            else -> throw IOException("Ha respondido 404")
        }
        return Descarga(cuerpo.inputStream(), cuerpo.size.toLong())
    }
}

/** Un dictado que oye lo que se le diga con [decir]. */
class DictadoFalso(var oido: Oido = Oido.LISTO, override var permitido: Boolean = true) : Dictado {
    var oyente: Oyente? = null
    var conInternet: Boolean? = null
    var bajadas = 0

    /** Lo que da al terminar; si es nulo, no contesta nunca. */
    var alTerminar: String? = ""

    override fun mirar(alSaber: (Oido) -> Unit) = alSaber(oido)
    override fun bajar() { bajadas++ }
    override fun escuchar(conInternet: Boolean, pistas: List<String>, oyente: Oyente) {
        this.conInternet = conInternet
        this.oyente = oyente
    }

    fun decir(texto: String) {
        alTerminar = texto
        oyente!!.oye(texto)
    }

    override fun terminar() { alTerminar?.let { acabar(it) } }
    fun acabar(texto: String, fallo: Fallo? = null) { oyente?.acaba(texto, fallo ?: if (texto.isEmpty()) Fallo.NADA else null) }
    override fun soltar() { oyente = null }
}

/** Un Claude que solo apunta lo que se le pasa. */
class ClaudeFalso(var salida: Salida = Salida.APP) : Claude {
    var pasado: String? = null
    override fun preguntar(texto: String) = salida.also { pasado = texto }
}

class LecturaFalsa : Lectura {
    var leido: String? = null
    var alAcabar: () -> Unit = {}
    override fun leer(texto: String, alAcabar: () -> Unit) { leido = texto; this.alAcabar = alAcabar }
    override fun callar() { leido = null }
    override fun soltar() = Unit
}
