package com.mesamagic.contador.arbitro

/** Si una carta sirve para un «target …». */
internal sealed interface Encaje {
    data object Si : Encaje

    data class No(val porque: String) : Encaje

    /** Sirve solo si se cumple algo que no está escrito en la carta, como «si está atacando». */
    data class Segun(val condicion: String) : Encaje
}

internal val COLORES_INGLESES = mapOf("white" to 'W', "blue" to 'U', "black" to 'B', "red" to 'R', "green" to 'G')
internal val COLORES_ES = mapOf('W' to "blanca", 'U' to "azul", 'B' to "negra", 'R' to "roja", 'G' to "verde")
private val TIPOS = mapOf(
    "creature" to "una criatura", "artifact" to "un artefacto", "enchantment" to "un encantamiento", "land" to "una tierra",
    "planeswalker" to "un planeswalker", "battle" to "una batalla", "instant" to "un instantáneo", "sorcery" to "un conjuro",
)
private val ESTADOS = mapOf(
    "attacking" to "está atacando", "blocking" to "está bloqueando", "tapped" to "está girada", "untapped" to "está enderezada",
    "nontoken" to "no es una ficha", "token" to "es una ficha",
)
private val DUENOS = listOf(
    Regex(" (an opponent controls|you don't control|you do not control)$") to "la controla un rival",
    Regex(" (you control)$") to "la controlas tú",
)
private val VALOR = Regex(" with mana value (\\d+) or (less|greater)$")
private val MEDIDA = Regex(" with (power|toughness) (\\d+) or (less|greater)$")
private val CON = Regex(" (with|without) (flying|defender)$")

/**
 * Compara [cara] con lo que pide [frase], en el inglés de las cartas y sin el «target». Nulo si hay una sola palabra
 * que no se entiende: es preferible no contestar.
 */
internal fun encaja(frase: String, cara: Cara): Encaje? {
    var resto = " " + frase.trim().lowercase()
    val segun = mutableListOf<String>()
    val noes = mutableListOf<String>()

    for ((patron, condicion) in DUENOS) patron.find(resto)?.let {
        segun += condicion
        resto = resto.removeRange(it.range)
    }
    VALOR.find(resto)?.let {
        val (n, sentido) = it.destructured
        if (!cumple(cara.valorMana, n.toDouble(), sentido)) noes += "su valor de maná es ${numero(cara.valorMana)}"
        if ('X' in cara.coste) segun += "su valor de maná, contando la X, es $n ${if (sentido == "less") "o menos" else "o más"}"
        resto = resto.removeRange(it.range)
    }
    MEDIDA.find(resto)?.let {
        val (cual, n, sentido) = it.destructured
        val tiene = (if (cual == "power") cara.fuerza else cara.resistencia)?.toDoubleOrNull() ?: return null
        val nombre = if (cual == "power") "fuerza" else "resistencia"
        if (!cumple(tiene, n.toDouble(), sentido)) noes += "tiene $nombre ${numero(tiene)}, si nada se la ha cambiado"
        resto = resto.removeRange(it.range)
    }
    CON.find(resto)?.let {
        val (modo, habilidad) = it.destructured
        if (cara.tiene(habilidad) != (modo == "with")) noes += if (habilidad == "flying") (if (modo == "with") "no vuela" else "vuela") else return null
        resto = resto.removeRange(it.range)
    }

    val tipos = mutableListOf<String>()
    val colores = mutableListOf<Char>()
    val palabras = resto.replace(",", " ,").trim().split(" ")
    for (p in palabras) {
        val negado = p.removePrefix("non").takeIf { it != p }
        when {
            p in setOf("spell", "permanent", "or", "and", ",") || p.isEmpty() -> {}
            p == "legendary" -> if ("Legendary" !in cara.tipo) noes += "no es legendaria"
            p == "nonlegendary" -> if ("Legendary" in cara.tipo) noes += "es legendaria"
            p == "nonbasic" -> if ("Basic" in cara.tipo) noes += "es una tierra básica"
            p == "colorless" -> if (cara.colores.isNotEmpty()) noes += "tiene color"
            p == "multicolored" -> if (cara.colores.length < 2) noes += "no es multicolor"
            p in ESTADOS -> segun += ESTADOS.getValue(p)
            p in TIPOS -> tipos += p
            p in COLORES_INGLESES -> colores += COLORES_INGLESES.getValue(p)
            negado in TIPOS -> if (cara.es(negado!!)) noes += "es ${TIPOS.getValue(negado)}"
            negado in COLORES_INGLESES -> COLORES_INGLESES.getValue(negado!!).let { if (it in cara.colores) noes += "es ${COLORES_ES.getValue(it)}" }
            else -> return null
        }
    }
    val varios = "or" in palabras
    // «Artifact creature» pide las dos cosas y «red creature or artifact» es ambiguo.
    if (tipos.size > 1 && !varios || tipos.size > 1 && colores.isNotEmpty() || segun.size > 1 && varios) return null
    if (tipos.isNotEmpty() && tipos.none { cara.es(it) }) noes += "no es " + tipos.joinToString(" ni ") { TIPOS.getValue(it) }
    if (colores.isNotEmpty() && colores.none { it in cara.colores }) noes += "no es " + colores.joinToString(" ni ") { COLORES_ES.getValue(it) }
    return when {
        noes.isNotEmpty() -> Encaje.No(noes.joinToString(" y "))
        segun.isNotEmpty() -> Encaje.Segun(segun.joinToString(" y "))
        else -> Encaje.Si
    }
}

/** Los tipos de criatura contra los que hay protección, del plural al singular. */
private val TRIBUS = mapOf(
    "demons" to "demon", "dragons" to "dragon", "vampires" to "vampire", "werewolves" to "werewolf", "zombies" to "zombie",
    "humans" to "human", "goblins" to "goblin", "beasts" to "beast", "clerics" to "cleric", "wizards" to "wizard", "eldrazi" to "eldrazi",
)

/** Si la protección de [cara] vale contra [otra]. Nulo si no se entiende. */
internal fun protegidaDe(cara: Cara, otra: Cara): Boolean? {
    val texto = cara.sinParentesis.lowercase()
    if ("protection from" !in texto) return false
    val propias = cara.propias.filter { it.startsWith("protection from ") }
    // Si la da a otras, o la gana a veces, no se puede saber.
    if (propias.size != Regex("protection from").findAll(texto).count()) return null
    return propias.flatMap { it.removePrefix("protection from ").split(" and from ") }.map { de ->
        when (de.trim()) {
            in COLORES_INGLESES -> COLORES_INGLESES.getValue(de.trim()) in otra.colores
            "each color", "all colors" -> otra.colores.isNotEmpty()
            "multicolored" -> otra.colores.length > 1
            "everything" -> true
            "creatures", "artifacts", "enchantments", "instants", "planeswalkers" -> otra.es(de.trim().removeSuffix("s"))
            "sorceries" -> otra.es("sorcery")
            in TRIBUS -> otra.es(TRIBUS.getValue(de.trim()))
            else -> return null
        }
    }.any { it }
}

private fun cumple(tiene: Double, pide: Double, sentido: String) = if (sentido == "less") tiene <= pide else tiene >= pide

internal fun numero(n: Double) = if (n % 1.0 == 0.0) n.toInt().toString() else n.toString()
