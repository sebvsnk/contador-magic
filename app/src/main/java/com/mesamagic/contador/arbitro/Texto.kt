package com.mesamagic.contador.arbitro

import java.text.Normalizer

private val MARCAS = Regex("\\p{Mn}+")
private val APOSTROFOS = Regex("['’`´]")
private val MENOS = Regex("[-−–](?=\\d)")
private val SIGNOS = Regex("[^a-z0-9]+")

private val NUMEROS = listOf(
    "cero", "uno", "dos", "tres", "cuatro", "cinco", "seis", "siete", "ocho", "nueve", "diez", "once", "doce", "trece",
    "catorce", "quince", "dieciseis", "diecisiete", "dieciocho", "diecinueve", "veinte", "veintiuno",
).withIndex().associate { it.value to "${it.index}" } +
    mapOf("veintiun" to "21", "treinta" to "30", "cuarenta" to "40", "cincuenta" to "50", "cien" to "100")

/**
 * Las palabras de una frase, en minúsculas, sin acentos ni signos y con los números en cifras, porque el dictado
 * escribe unas veces «cuatro» y otras «4». Un «+1/+1» queda como si se hubiera dicho en voz alta.
 */
fun trocear(texto: String): List<String> = Normalizer.normalize(texto.lowercase().replace(APOSTROFOS, ""), Normalizer.Form.NFD)
    .replace(MARCAS, "")
    .replace(MENOS, " menos ")
    .replace("+", " mas ")
    .split(SIGNOS)
    .filter { it.isNotEmpty() }
    .map { NUMEROS[it] ?: it }

/** Palabras que no dicen de qué va la pregunta, aunque puedan formar parte de una expresión: «sin cartas». */
val RELLENO: Set<String> = (
    "carta cartas jugador jugadores alguien uso usa usan usar usado ahora queda quedo quedan dejar deja tenia dice dicen diga " +
        "significa seguir hicieron llevo explica explicame oye funciona funcionan sirven quiero quieren exactamente bien " +
        "siguiente proximo hacerlo hora entonces verdad realmente igual tal unica solamente mismas propio propia"
    ).split(" ").toSet()

/** Palabras que no ayudan a saber de qué va una pregunta. «No» y «sin» se quedan: le dan la vuelta. */
val VACIAS: Set<String> = (
    "a al algo algun alguna alguno alla ahi aqui asi aun cada como con cosa cosas cual cuales cualquier cuando cuanta cuantas " +
        "cuanto cuantos da dan de del desde digamos donde e el ella ellas ellos en entonces era eres es esa ese eso esos esas " +
        "esta estan estar estas este esto estos estoy fue ha haber hace hacen hacer haces hago han hasta hay he i igual ir la las " +
        "le les lo los luego mas me mi mientras mio mis misma mismo mismos momento muy ni nos o ocurre ocurren os otra otras " +
        "otro otros para parte pasa pasan pasar pasaria pero podemos poder podria pone porque por pueda puede pueden puedo " +
        "pues que quien quiere quiero se sea segun ser seria si sigo sigue siguen sirve sobre solo son su sucede sus tal tambien tampoco tan " +
        "tanto te tenemos tener tengo tenga tiene tienen tienes ti todavia todo toda todas todos tu tus u un una unas unos va vale " +
        "vamos van vez veces voy y ya yo"
    ).split(" ").toSet() - setOf("mas")

/** Lo que queda de una palabra al quitarle el final, para que «permanente» y «permanentes» sean lo mismo. */
fun raiz(palabra: String): String =
    if (palabra.length < 5) palabra.removeSuffix("s") else palabra.removeSuffix("s").removeSuffix("e").take(6)

/** Cómo suena una palabra, para que valga aunque el dictado la escriba mal: «esquisita» suena como «exquisita». */
fun sonido(palabra: String): String {
    val p = palabra.replace("ph", "f").replace("qu", "k")
    return buildString {
        var i = 0
        while (i < p.length) {
            val c = p[i]
            val sig = p.getOrNull(i + 1)
            val suave = sig == 'e' || sig == 'i'
            val s = when {
                c == 'c' && sig == 'h' -> { i++; 'x' }
                c == 'l' && sig == 'l' -> { i++; 'y' }
                c == 'g' && sig == 'u' && p.getOrNull(i + 2).let { it == 'e' || it == 'i' } -> { i++; 'g' }
                c == 'c' -> if (suave) 's' else 'k'
                c == 'g' && suave -> 'j'
                c == 'z' || c == 'x' -> 's'
                c == 'v' || c == 'w' -> 'b'
                c == 'm' && (sig == 'p' || sig == 'b') -> 'n'
                c == 'h' -> null
                else -> c
            }
            if (s != null && s != lastOrNull()) append(s)
            i++
        }
    }
}

/** De 0 a 1, cuánto se parecen dos palabras. 0 en cuanto se sabe que no llegan a [minimo]. */
fun parecido(a: String, b: String, minimo: Double): Double {
    val largo = maxOf(a.length, b.length)
    if (largo == 0) return 1.0
    val tope = ((1 - minimo) * largo).toInt()
    if (kotlin.math.abs(a.length - b.length) > tope) return 0.0
    var antes = IntArray(b.length + 1) { it }
    var ahora = IntArray(b.length + 1)
    for (i in 1..a.length) {
        ahora[0] = i
        var mejor = i
        for (j in 1..b.length) {
            ahora[j] = minOf(antes[j] + 1, ahora[j - 1] + 1, antes[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
            mejor = minOf(mejor, ahora[j])
        }
        if (mejor > tope) return 0.0
        antes = ahora.also { ahora = antes }
    }
    return if (antes[b.length] > tope) 0.0 else 1 - antes[b.length].toDouble() / largo
}
