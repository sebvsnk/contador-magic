package com.mesamagic.contador.arbitro

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.Closeable
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.io.Reader

private const val CARTAS = "cartas.txt"
private const val NOMBRES = "nombres.txt"
private const val PALABRAS = "palabras.txt"
private val formato = Json { ignoreUnknownKeys = true }

/** Un nombre de una carta. Es [corriente] si sale tal cual en el texto de otras: decirlo no es nombrar la carta. */
class Nombre(val texto: String, val corriente: Boolean)

/** [rango] ordena por lo que se juega: cuanto más bajo, más. */
class Entrada(val rango: Int, val nombres: List<Nombre>, internal val desde: Long, internal val largo: Int)

/** Las cartas ya descargadas: los nombres en memoria y el resto en el disco. */
class Fichero(carpeta: File) : Closeable {
    val entradas: List<Entrada> = File(carpeta, NOMBRES).useLines { lineas ->
        lineas.map { linea ->
            val partes = linea.split('\t')
            Entrada(
                partes[2].toInt(),
                partes.drop(3).map { Nombre(it.removePrefix("*"), it.startsWith("*")) },
                partes[0].toLong(),
                partes[1].toInt(),
            )
        }.toList()
    }

    /** Palabras que salen a menudo en los textos en español. */
    val palabras: Set<String> = File(carpeta, PALABRAS).readLines().toHashSet()
    private val datos = RandomAccessFile(File(carpeta, CARTAS), "r")

    @Synchronized
    fun carta(cual: Int): Carta {
        val entrada = entradas[cual]
        val linea = ByteArray(entrada.largo)
        datos.seek(entrada.desde)
        datos.readFully(linea)
        return formato.decodeFromString(linea.decodeToString())
    }

    override fun close() = datos.close()
}

/**
 * Crea en [carpeta] el fichero a partir del «AtomicCards.json» de MTGJSON, carta a carta: entero no cabe en memoria.
 * Lanza [IOException] si salen menos de [minimo], porque entonces no es lo que se esperaba.
 */
fun crearFichero(lector: Reader, carpeta: File, minimo: Int): Int {
    carpeta.mkdirs()
    val indice = mutableListOf<Entrada>()
    val salida = File(carpeta, CARTAS).outputStream().buffered(1 shl 16)
    var donde = 0L
    try {
        salida.use {
            cadaCarta(lector) { json ->
                val caras = formato.decodeFromString<List<CaraMtg>>(json)
                val carta = caras.carta() ?: return@cadaCarta
                val linea = formato.encodeToString(carta).toByteArray()
                it.write(linea)
                it.write('\n'.code)
                val nombres = carta.caras.flatMap { c -> listOfNotNull(c.nombre, c.nombreEs) }.distinct()
                indice += Entrada(caras[0].edhrecRank ?: Int.MAX_VALUE, nombres.map { n -> Nombre(n, false) }, donde, linea.size)
                donde += linea.size + 1
            }
        }
    } catch (e: IllegalArgumentException) {
        throw IOException("El archivo de cartas no se entiende", e)
    }
    if (indice.size < minimo) throw IOException("Solo hay ${indice.size} cartas")
    apuntarNombres(carpeta, indice)
    return indice.size
}

/** Con cuántas apariciones en textos de otras cartas un nombre deja de servir para reconocerla. */
private const val VECES_CORRIENTE = 2
private const val VECES_PALABRA = 5

private fun apuntarNombres(carpeta: File, indice: List<Entrada>) {
    val claves = indice.map { e -> e.nombres.map { trocear(it.texto).joinToString(" ") } }
    val buscados = claves.flatten().filterTo(HashSet()) { it.count { c -> c == ' ' } < 3 }
    val veces = HashMap<String, Int>()
    val palabras = HashMap<String, Int>()
    File(carpeta, CARTAS).useLines { lineas ->
        lineas.forEachIndexed { i, linea ->
            val suyos = claves[i].toSet()
            val vistos = HashSet<String>()
            for (cara in formato.decodeFromString<Carta>(linea).caras) {
                val texto = trocear(cara.textoEs ?: continue)
                texto.forEach { palabras.merge(it, 1, Int::plus) }
                for (desde in texto.indices) for (n in 1..3) {
                    if (desde + n <= texto.size) vistos += texto.subList(desde, desde + n).joinToString(" ")
                }
            }
            for (v in vistos) if (v in buscados && v !in suyos) veces.merge(v, 1, Int::plus)
        }
    }
    File(carpeta, NOMBRES).bufferedWriter().use { w ->
        indice.forEachIndexed { i, e ->
            val nombres = e.nombres.mapIndexed { j, n -> (if ((veces[claves[i][j]] ?: 0) >= VECES_CORRIENTE) "*" else "") + n.texto }
            w.appendLine((listOf(e.desde, e.largo, e.rango) + nombres).joinToString("\t"))
        }
    }
    File(carpeta, PALABRAS).writeText(palabras.filterValues { it >= VECES_PALABRA }.keys.joinToString("\n"))
}

/** Recorre «{"meta":{…},"data":{"Nombre":[…],…}}» y da cada «[…]» por separado. */
internal fun cadaCarta(lector: Reader, usar: (String) -> Unit) {
    val trozo = CharArray(1 shl 16)
    val carta = StringBuilder()
    var hondo = 0
    var dentro = false
    var enTexto = false
    var escapado = false
    while (true) {
        val n = lector.read(trozo)
        if (n < 0) break
        var desde = 0
        for (i in 0 until n) {
            val c = trozo[i]
            if (enTexto) {
                if (escapado) escapado = false else if (c == '\\') escapado = true else if (c == '"') enTexto = false
                continue
            }
            when (c) {
                '"' -> enTexto = true
                '{', '[' -> {
                    if (c == '[' && hondo == 2) { dentro = true; desde = i }
                    hondo++
                }
                '}', ']' -> {
                    hondo--
                    if (dentro && hondo == 2) {
                        carta.append(trozo, desde, i + 1 - desde)
                        usar(carta.toString())
                        carta.setLength(0)
                        dentro = false
                    }
                }
            }
        }
        if (dentro) carta.append(trozo, desde, n - desde)
    }
    if (hondo != 0) throw IOException("El archivo de cartas está cortado")
}

@Serializable
private class CaraMtg(
    val name: String,
    val faceName: String? = null,
    val type: String,
    val text: String = "",
    val manaCost: String = "",
    val manaValue: Double = 0.0,
    val faceManaValue: Double? = null,
    val colors: List<String> = emptyList(),
    val colorIdentity: List<String> = emptyList(),
    val power: String? = null,
    val toughness: String? = null,
    val layout: String = "normal",
    val isFunny: Boolean = false,
    val edhrecRank: Int? = null,
    val legalities: Map<String, String> = emptyMap(),
    val leadershipSkills: Map<String, Boolean> = emptyMap(),
    val rulings: List<AclaracionMtg> = emptyList(),
    val foreignData: List<OtroIdioma> = emptyList(),
)

@Serializable
private class AclaracionMtg(val text: String)

@Serializable
private class OtroIdioma(
    val language: String,
    val name: String? = null,
    val faceName: String? = null,
    val text: String? = null,
    val type: String? = null,
)

private val SIN_PARTIDA = setOf("planar", "scheme", "vanguard")
private val FORMATOS = listOf("commander", "brawl", "standard", "modern", "pauper")

private fun List<CaraMtg>.carta(): Carta? {
    val primera = firstOrNull()?.takeIf { !it.isFunny && it.layout !in SIN_PARTIDA } ?: return null
    return Carta(
        caras = distinctBy { it.faceName ?: it.name }.map { c ->
            val es = c.foreignData.firstOrNull { it.language == "Spanish" }
            Cara(
                nombre = c.faceName ?: c.name,
                nombreEs = (es?.faceName ?: es?.name?.takeIf { " // " !in it })?.trim()?.takeIf { it.isNotEmpty() },
                tipo = c.type,
                tipoEs = es?.type,
                coste = c.manaCost,
                texto = c.text,
                textoEs = es?.text,
                colores = "WUBRG".filter { it.toString() in c.colors },
                valorMana = c.faceManaValue ?: c.manaValue,
                fuerza = c.power,
                resistencia = c.toughness,
            )
        },
        identidad = "WUBRG".filter { it.toString() in primera.colorIdentity },
        legal = FORMATOS.filter { primera.legalities[it] == "Legal" },
        prohibida = FORMATOS.filter { primera.legalities[it] == "Banned" },
        puedeMandar = primera.leadershipSkills["commander"] == true,
        aclaraciones = flatMap { it.rulings }.map { it.text }.distinct(),
    )
}
