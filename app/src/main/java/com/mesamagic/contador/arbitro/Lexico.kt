package com.mesamagic.contador.arbitro

/**
 * Una idea del juego y las formas de decirla. Es [fuerte] si cambia de qué trata la pregunta: una respuesta que no la
 * tenga en cuenta no vale. [ingles] sirve para buscar en el reglamento y en las aclaraciones.
 */
class Concepto(val id: String, val fuerte: Boolean, val formas: List<List<String>>, val ingles: String, val nombre: String)

/** Lo que se ha entendido de una frase: sus conceptos, en orden, y las palabras que no son de ninguno. */
class Leido(val conceptos: List<Concepto>, val sueltas: List<String>)

/**
 * El vocabulario del juego. Cada línea del archivo es «id! : formas : inglés : Nombre», con «!» si es fuerte. En las
 * formas, «*» vale por cualquier final y las palabras corrientes sobran, salvo las que llevan «=» delante.
 */
class Lexico(archivo: String) {
    val conceptos: Map<String, Concepto> = archivo.lines()
        .filter { it.isNotBlank() && !it.startsWith("#") }
        .map { linea ->
            val (id, formas, ingles, nombre) = linea.split(" : ").map { it.trim() }
            Concepto(id.removeSuffix("!"), id.endsWith("!"), formas.split(",").map(::forma), ingles, nombre)
        }
        .associateBy { it.id }

    /** La habilidad que en las cartas inglesas se llama [habilidad]. */
    fun deIngles(habilidad: String): Concepto? = conceptos.values.firstOrNull { it.fuerte && (habilidad == it.ingles || it.ingles.startsWith("$habilidad ")) }

    private val formas = conceptos.values.flatMap { c -> c.formas.map { it to c } }.groupBy { it.first.first().take(2) }

    /** [palabras] viene de [trocear]. */
    fun leer(palabras: List<String>): Leido {
        val vistos = LinkedHashSet<Concepto>()
        val sueltas = mutableListOf<String>()
        var i = 0
        while (i < palabras.size) {
            val mejor = formas[palabras[i].take(2)].orEmpty()
                .mapNotNull { (forma, concepto) -> casa(forma, palabras, i)?.let { Triple(forma, concepto, it) } }
                .maxByOrNull { (forma) -> forma.size * 100 + forma.sumOf { it.length } }
            if (mejor == null) {
                if (palabras[i] !in VACIAS && palabras[i] !in RELLENO) sueltas += palabras[i]
                i++
            } else {
                vistos += mejor.second
                i = mejor.third
            }
        }
        return Leido(vistos.toList(), sueltas)
    }

    /** Dónde acaba la forma si empieza en [desde], o nulo si no está. Entre medias puede haber palabras corrientes. */
    private fun casa(forma: List<String>, palabras: List<String>, desde: Int): Int? {
        var i = desde
        for (parte in forma) {
            while (i < palabras.size && !esta(parte, palabras[i])) if (i == desde || palabras[i++] !in VACIAS) return null
            if (i++ == palabras.size) return null
        }
        return i
    }

    private fun esta(parte: String, palabra: String) =
        if (parte.endsWith('*')) palabra.startsWith(parte.dropLast(1)) else palabra == parte

    private fun forma(texto: String): List<String> = texto.trim().split(" ")
        .flatMap { p -> trocear(p).filter { p.startsWith('=') || it !in VACIAS }.map { if (p.endsWith('*')) "$it*" else it } }
        .also { require(it.isNotEmpty()) { "Solo tiene palabras corrientes: $texto" } }
}
