package com.mesamagic.contador.arbitro

import kotlin.math.ln

/** Una regla en la que se basa una respuesta. [ahora] es su número actual, o nulo si su texto ha cambiado. */
data class Cita(val numero: String, val titulo: String, val ahora: String? = numero)

/** El dibujo de un ejemplo: cuadraditos de color con su texto debajo. */
data class Reparto(val titulo: String, val grupos: List<Grupo>)

data class Grupo(val cuantos: Int, val color: String, val texto: String)

/** Una respuesta escrita y revisada de antemano. */
class Preparada(
    val id: String,
    /** Lo que tiene que tener la pregunta: una idea de cada grupo. */
    val temas: List<Set<String>>,
    val preguntas: List<String>,
    val titular: String,
    val pasos: List<String>,
    val nota: String?,
    val ejemplo: Reparto?,
    val citas: List<Cita>,
)

/** Una respuesta y, de sus preguntas, la que más se parece a la que se ha hecho. */
class Encontrada(val preparada: Preparada, val pregunta: String)

/** [segura] solo si encaja con holgura. [parecidas], las que más se acercan, de mejor a peor. */
class Hallazgo(val segura: Encontrada?, val parecidas: List<Encontrada>)

/** Las respuestas preparadas y cómo encontrar la de una pregunta. */
class Respuestas(archivo: String, lexico: Lexico) {
    val todas: List<Preparada> = leer(archivo)

    /** Lo que se compara: ideas del léxico y raíces de las demás palabras. */
    private class Rasgos(val ideas: Set<String>, val fuertes: Set<String>, val palabras: Set<String>)

    /** [texto] son los rasgos de la propia respuesta: también habla de lo que nombra ella. */
    private class Ficha(val preparada: Preparada, val ejemplos: List<Rasgos>, texto: List<Rasgos>) {
        val ideas = (ejemplos + texto).flatMapTo(HashSet()) { it.ideas } + preparada.temas.flatten()
        val palabras = (ejemplos + texto).flatMapTo(HashSet()) { it.palabras }
    }

    private val fichas = todas.map { p -> Ficha(p, rasgos(lexico, p.preguntas), rasgos(lexico, p.pasos + p.titular + listOfNotNull(p.nota))) }
    private val cuantas = fichas.sumOf { it.ejemplos.size }
    private val enCuantas = fichas.flatMap { it.ejemplos }.flatMap { it.ideas + it.palabras.map { p -> "~$p" } }.groupingBy { it }.eachCount()

    fun buscar(leido: Leido): Hallazgo {
        val q = rasgos(leido)
        val total = peso(q.ideas, q.palabras)
        if (q.ideas.isEmpty()) return Hallazgo(null, emptyList())
        val puntuadas = fichas.map { ficha ->
            val cumple = ficha.preparada.temas.all { grupo -> grupo.any { it in q.ideas } }
            val sobran = q.fuertes - ficha.ideas
            val (cual, parecido) = ficha.ejemplos.mapIndexed { i, e ->
                i to 2 * peso(q.ideas intersect e.ideas, q.palabras intersect e.palabras) / (total + peso(e.ideas, e.palabras))
            }.maxBy { it.second }
            val cubierto = peso(q.ideas intersect ficha.ideas, q.palabras intersect ficha.palabras) / total
            Puntos(Encontrada(ficha.preparada, ficha.preparada.preguntas[cual]), cumple && sobran.isEmpty(), cumple, (parecido + cubierto) / 2 + CONCRETA * (ficha.preparada.temas.size - 1))
        }.sortedByDescending { it.valor }
        val validas = puntuadas.filter { it.vale }
        val mejor = validas.firstOrNull()
        val rival = validas.getOrNull(1)?.valor ?: 0.0
        val segura = mejor?.takeIf { it.valor >= MINIMO && (it.valor >= HOLGADO || it.valor - rival >= VENTAJA) }?.cual
        // Se ofrecen las que hablan de lo mismo, aunque la pregunta traiga algo que no tratan.
        val parecidas = puntuadas.filter { it.cumple && it.cual !== segura && it.valor >= PARECIDA }.take(MAX_PARECIDAS).map { it.cual }
        return Hallazgo(segura, parecidas)
    }

    /** La regla principal de cada idea, según la respuesta que trata solo de ella. */
    fun reglasDe(ideas: List<Concepto>): List<Cita> = ideas.mapNotNull { idea ->
        fichas.map { it.preparada }.filter { p -> p.temas.all { idea.id in it } }.minByOrNull { p -> p.temas.sumOf { it.size } }?.citas?.first()
    }.distinctBy { it.numero }

    private class Puntos(val cual: Encontrada, val vale: Boolean, val cumple: Boolean, val valor: Double)

    private fun rasgos(lexico: Lexico, frases: List<String>) = frases.map { rasgos(lexico.leer(trocear(it))) }

    private fun rasgos(leido: Leido) = Rasgos(
        leido.conceptos.mapTo(LinkedHashSet()) { it.id },
        leido.conceptos.filter { it.fuerte }.mapTo(HashSet()) { it.id },
        leido.sueltas.filterNot { p -> p.all { it.isDigit() } }.mapTo(LinkedHashSet(), ::raiz),
    )

    private fun peso(ideas: Set<String>, palabras: Set<String>) = ideas.sumOf(::rareza) + palabras.sumOf { 0.5 * rareza("~$it") }

    /** Una palabra que no sale en ninguna pregunta preparada pesa lo mismo que una corriente. */
    private fun rareza(rasgo: String) = ln(1.0 + cuantas / (enCuantas[rasgo] ?: CORRIENTE).toDouble())

    private companion object {
        const val MINIMO = 0.54
        const val HOLGADO = 0.8
        const val VENTAJA = 0.04
        /** Entre dos que encajan, gana la que pide más cosas. */
        const val CONCRETA = 0.05
        const val PARECIDA = 0.35
        const val MAX_PARECIDAS = 3
        const val CORRIENTE = 60

        fun leer(archivo: String): List<Preparada> = bloques(archivo).map { (id, porTipo) -> preparada(id, porTipo) }
    }
}

/** Los bloques de un archivo de respuestas: su nombre y, por la letra con la que empiezan, sus líneas. */
internal fun bloques(archivo: String): List<Pair<String, Map<Char, List<String>>>> = archivo.split(Regex("\\n\\s*\\n"))
    .map { bloque -> bloque.lines().filter { it.isNotBlank() && !it.startsWith("#") } }
    .filter { it.isNotEmpty() }
    .map { lineas -> lineas[0] to lineas.drop(1).groupBy({ it[0] }, { it.drop(2).trim() }) }

internal fun preparada(id: String, porTipo: Map<Char, List<String>>) = Preparada(
    id = id,
    temas = porTipo['t']?.single()?.split(' ').orEmpty().map { it.split('/').toSet() },
    preguntas = porTipo['?'].orEmpty(),
    titular = porTipo.getValue('=').single(),
    pasos = porTipo['-'].orEmpty(),
    nota = porTipo['!']?.single(),
    ejemplo = porTipo['e']?.single()?.let(::reparto),
    citas = porTipo.getValue('r').single().split(" | ").map { it.split(' ', limit = 2).let { (n, t) -> Cita(n, t) } },
)

/** «Título | color n texto | color n texto». */
private fun reparto(linea: String): Reparto {
    val partes = linea.split(" | ")
    return Reparto(
        partes[0],
        partes.drop(1).map { it.split(' ', limit = 3).let { (color, n, texto) -> Grupo(n.toInt(), color, "$n $texto") } },
    )
}
