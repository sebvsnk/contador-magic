package com.mesamagic.contador.arbitro

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

internal fun recurso(nombre: String) = Respuestas::class.java.getResource("/arbitro/$nombre")!!.readText()

class RespuestasTest {
    private val lexico = Lexico(recurso("lexico.txt"))
    private val respuestas = Respuestas(recurso("respuestas.txt"), lexico)

    private fun buscar(pregunta: String) = respuestas.buscar(lexico.leer(trocear(pregunta)))

    @Test
    fun cadaRespuestaEstaBienEscrita() {
        val fallos = respuestas.todas.flatMap { r ->
            val largos = r.pasos.filter { it.length > 130 } + listOfNotNull(r.titular.takeIf { it.length > 110 }, r.nota?.takeIf { it.length > 150 })
            r.temas.flatten().filter { it !in lexico.conceptos }.map { "${r.id}: no existe la idea «$it»" } +
                largos.map { "${r.id}: muy largo: $it" } +
                listOfNotNull("${r.id}: más de cinco pasos".takeIf { r.pasos.size > 5 })
        }
        assertEquals(emptyList<String>(), fallos)
        assertEquals("hay nombres repetidos", respuestas.todas.size, respuestas.todas.map { it.id }.toSet().size)
    }

    @Test
    fun cadaPreguntaPreparadaEncuentraSuRespuesta() {
        val fallos = respuestas.todas.flatMap { r ->
            r.preguntas.mapNotNull { p ->
                val sale = buscar(p).segura?.preparada?.id
                if (sale == r.id) null else "${r.id} <- $p -> $sale ${lexico.leer(trocear(p)).conceptos.map { it.id }}"
            }
        }
        assertEquals("", fallos.joinToString("\n"))
    }

    /** Equivocarse es peor que callar: como mucho dos de cada cien, y sin dejar de contestar nueve de cada diez. */
    @Test
    fun lasDichasDeOtraFormaTambien() = examinar("preguntas.txt")

    @Test
    fun yLasDelSegundoExamen() = examinar("preguntas2.txt")

    @Test
    fun yLasDelTercero() = examinar("preguntas3.txt")

    @Test
    fun yLasDelCuarto() = examinar("preguntas4.txt")

    /** Con estas no se ha ajustado nada: es la medida de verdad, y se le exige menos. */
    @Test
    fun yLasQueNuncaHaVisto() = examinar("preguntas5.txt", errar = 5, callar = 30)

    private fun examinar(cuales: String, errar: Int = 2, callar: Int = 10) {
        val examen = recurso(cuales).lines().filter { it.isNotBlank() && !it.startsWith("#") }.map { it.split(" | ") }
        val (sabidas, ajenas) = examen.partition { it[0] != "-" }
        val calladas = mutableListOf<String>()
        val errores = mutableListOf<String>()
        for ((id, pregunta) in sabidas) {
            val h = buscar(pregunta)
            val sale = h.segura?.preparada?.id
            val linea = "$id <- $pregunta -> ${sale ?: h.parecidas.map { it.preparada.id }} ${lexico.leer(trocear(pregunta)).run { conceptos.map { it.id } + sueltas }}"
            if (sale == null) calladas += linea else if (sale !in id.split("/")) errores += linea
        }
        for ((_, pregunta) in ajenas) buscar(pregunta).segura?.let { errores += "- <- $pregunta -> ${it.preparada.id}" }
        val informe = "$cuales: bien ${sabidas.size - calladas.size - errores.count { !it.startsWith("- ") }} de ${sabidas.size}\n" +
            "ERRORES ${errores.size}\n${errores.joinToString("\n")}\nCALLADAS ${calladas.size}\n${calladas.joinToString("\n")}"
        println(informe)
        assertTrue(informe, errores.size * 100 <= examen.size * errar && calladas.size * 100 <= sabidas.size * callar)
    }
}
