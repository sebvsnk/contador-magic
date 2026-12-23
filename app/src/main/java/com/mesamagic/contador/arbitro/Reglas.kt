package com.mesamagic.contador.arbitro

import java.security.MessageDigest
import kotlin.math.ln

/** El reglamento oficial, en inglés, troceado por número y con un buscador por palabras (BM25). */
class Reglas(texto: String) {
    /** Una regla, o una entrada del glosario si [numero] es nulo. */
    class Trozo(val numero: String?, val titulo: String, val texto: String, palabras: List<String>) {
        internal val veces: Map<String, Int> = palabras.groupingBy { it }.eachCount()
        internal val largo = palabras.size
    }

    /** La fecha desde la que vale, como «November 6, 2026». */
    val edicion: String = Regex("effective as of ([^.]+)\\.").find(texto)?.groupValues?.get(1).orEmpty()

    private val reglas = LinkedHashMap<String, String>()
    private val capitulos = LinkedHashMap<String, String>()
    private val trozos: List<Trozo>
    private val enCuantos: Map<String, Int>
    private val largoMedio: Double
    private val porHuella by lazy { reglas.keys.associateBy { huella(it) } }

    init {
        val lineas = texto.removePrefix("\uFEFF").lines().map { it.trim() }
        // «Glossary» y «Credits» salen dos veces: en el índice y en su sitio.
        val inicioGlosario = lineas.indexOfLast { it == "Glossary" }.let { if (it < 0) lineas.size else it }
        val fin = lineas.indexOfLast { it == "Credits" }.let { if (it < inicioGlosario) lineas.size else it }

        var actual: String? = null
        for (linea in lineas.subList(0, inicioGlosario)) {
            val regla = REGLA.matchEntire(linea)
            val capitulo = CAPITULO.matchEntire(linea)
            when {
                regla != null -> {
                    actual = regla.groupValues[1]
                    reglas[actual] = regla.groupValues[2]
                }
                capitulo != null -> {
                    capitulos[capitulo.groupValues[1]] = capitulo.groupValues[2]
                    actual = null
                }
                linea.isNotEmpty() && actual != null -> reglas[actual] = reglas[actual] + "\n" + linea
            }
        }

        val glosario = LinkedHashMap<String, String>()
        var termino: String? = null
        for (linea in lineas.subList(minOf(inicioGlosario + 1, fin), fin)) {
            when {
                linea.isEmpty() -> termino = null
                termino == null -> { termino = linea; glosario[linea] = "" }
                else -> glosario[termino] = (glosario[termino] + "\n" + linea).trim()
            }
        }

        trozos = reglas.map { (n, t) ->
            val titulo = titulo(n)
            Trozo(n, titulo, t, palabras(t) + palabras(titulo))
        } + glosario.map { (n, t) -> Trozo(null, n, t, palabras(t) + palabras(n) + palabras(n)) }
        enCuantos = trozos.flatMap { it.veces.keys }.groupingBy { it }.eachCount()
        largoMedio = trozos.map { it.largo }.average()
    }

    val cuantas get() = reglas.size

    fun texto(numero: String): String? = reglas[numero]

    /** Los números que empiezan por [inicio], por orden. */
    fun desde(inicio: String, cuantas: Int): List<String> = reglas.keys.filter { it.startsWith(inicio) }.take(cuantas)

    /** De qué trata una regla, en inglés: «Trample» para la 702.19b, que cuelga de «702.19. Trample». */
    fun titulo(numero: String): String {
        val padre = reglas[numero.trimEnd { it.isLetter() }]
        return if (padre != null && padre.length < 40 && !padre.endsWith('.')) padre
        else capitulos[numero.substringBefore('.')].orEmpty()
    }

    /** Lo que identifica el texto de una regla. No cambia porque se renumeren las que nombra ni por sus ejemplos. */
    fun huella(numero: String): String? = reglas[numero]?.let { texto ->
        val propio = texto.lines().filterNot { it.startsWith("Example:") }.joinToString(" ").replace(NUMERO, "#")
        MessageDigest.getInstance("SHA-256").digest(propio.toByteArray()).take(6).joinToString("") { "%02x".format(it) }
    }

    /** El número que tiene ahora la regla con ese texto, o nulo si ya no existe tal cual. */
    fun conHuella(huella: String, antes: String): String? = if (huella(antes) == huella) antes else porHuella[huella]

    /** [consulta] va en inglés. */
    fun buscar(consulta: String, cuantas: Int): List<Trozo> {
        val buscadas = palabras(consulta).toSet()
        return trozos.map { it to puntos(it, buscadas) }.filter { it.second > 0 }
            .sortedByDescending { it.second }.take(cuantas).map { it.first }
    }

    private fun puntos(trozo: Trozo, buscadas: Set<String>): Double = buscadas.sumOf { palabra ->
        val veces = trozo.veces[palabra] ?: return@sumOf 0.0
        val cuantos = enCuantos.getValue(palabra)
        val rareza = ln(1 + (trozos.size - cuantos + 0.5) / (cuantos + 0.5))
        rareza * veces * 2.2 / (veces + 1.2 * (0.25 + 0.75 * trozo.largo / largoMedio))
    }

    internal companion object {
        private val REGLA = Regex("""(\d{3}\.\d+[a-z]?)\.?\s+(.+)""")
        private val CAPITULO = Regex("""(\d{3})\.\s+(.+)""")
        private val NUMERO = Regex("""\b\d{3}(\.\d+[a-z]?)?([–-][a-z0-9.]+)?""")
        private val INGLESAS = setOf("a", "an", "the", "of", "to", "in", "is", "it", "that", "and", "or", "be", "as", "for", "if", "on", "by", "are", "this", "with", "its")

        fun palabras(texto: String): List<String> = texto.lowercase()
            .split(Regex("[^a-z0-9.]+"))
            .map { it.trim('.') }
            .filter { it.isNotEmpty() && it !in INGLESAS }
            .map(::raizInglesa)

        /** Quita plurales y terminaciones verbales. Basto, pero igual en la pregunta y en la regla. */
        private fun raizInglesa(palabra: String): String {
            if (palabra.length < 5) return palabra.removeSuffix("s")
            for (final in listOf("ing", "ied", "ies", "ed", "es", "s")) {
                if (palabra.endsWith(final)) {
                    val base = palabra.removeSuffix(final)
                    if (base.length >= 3) return if (final.startsWith("i") && final != "ing") base + "y" else base.trimEnd('e')
                }
            }
            return palabra.trimEnd('e')
        }
    }
}
