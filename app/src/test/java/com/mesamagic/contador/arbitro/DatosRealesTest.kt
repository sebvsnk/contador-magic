package com.mesamagic.contador.arbitro

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.util.zip.GZIPInputStream
import kotlin.random.Random

/** Con el reglamento y las cartas de verdad, si están en «datos/», que no se sube. Sin ellos se salta. */
class DatosRealesTest {
    private val datos = listOf("../datos", "datos").map(::File).firstOrNull { it.isDirectory }
    private val lexico = Lexico(recurso("lexico.txt"))
    private val respuestas = Respuestas(recurso("respuestas.txt"), lexico)

    private fun dato(nombre: String) = datos?.resolve(nombre).also { assumeTrue("Falta datos/$nombre", it?.exists() == true) }!!

    /** Con -Dhuellas=ruta las vuelve a apuntar, después de releer las respuestas que han cambiado. */
    @Test
    fun cadaReglaCitadaExisteYNoHaCambiadoDesdeQueSeReviso() {
        val reglas = Reglas(dato("reglas.txt").readText())
        val combinaciones = bloques(recurso("combinaciones.txt")).map { (id, porTipo) -> preparada(id, porTipo) }
        val citadas = (respuestas.todas + combinaciones).flatMap { it.citas }.map { it.numero }.distinct().sorted()
        val ahora = citadas.joinToString("\n") { "$it ${reglas.huella(it)}" }
        System.getProperty("huellas")?.let { File(it).writeText(ahora + "\n") }
        assertEquals(emptyList<String>(), citadas.filter { reglas.texto(it) == null })
        assertEquals(ahora, recurso("huellas.txt").trim())
    }

    /** Preparar el fichero tarda, así que se guarda entre ejecuciones. */
    private fun fichero(): Fichero {
        val carpeta = File(System.getProperty("java.io.tmpdir"), "fichero-real-${dato("cartas.json.gz").length()}")
        if (!File(carpeta, "listo").exists()) {
            val cuantas = GZIPInputStream(dato("cartas.json.gz").inputStream(), 1 shl 16).reader().use { crearFichero(it, carpeta, 30_000) }
            File(carpeta, "listo").writeText("$cuantas")
        }
        return Fichero(carpeta)
    }

    @Test
    fun reconoceCartasDeVerdad() = fichero().use { fichero ->
        val reconocedor = Reconocedor(fichero, lexico)
        val fallos = recurso("nombres.txt").lines().filter { " | " in it }.mapNotNull { linea ->
            val (esperadas, frase) = linea.split(" | ")
            val salen = reconocedor.buscar(trocear(frase)).map { fichero.carta(it.cartas.first()).cara.nombre }
            if (salen == esperadas.split(" + ").filter { it != "-" }) null else "$linea -> $salen"
        }
        assertEquals("", fallos.joinToString("\n"))
    }

    @Test
    fun lasCombinacionesNombranCartasQueExisten() = fichero().use { fichero ->
        val nombres = fichero.entradas.flatMapTo(HashSet()) { e -> e.nombres.map { it.texto } }
        val nombradas = bloques(recurso("combinaciones.txt")).flatMap { (_, porTipo) -> porTipo.getValue('c').single().split(" + ", "/") }
        assertEquals(emptyList<String>(), nombradas.filter { it !in nombres })
    }

    private fun arbitro(fichero: Fichero) = Arbitro(::recurso).apply {
        reglas = Reglas(dato("reglas.txt").readText())
        baraja = Baraja(fichero, lexico)
    }

    /** «nivel | principio del titular | pregunta». Las últimas están escritas como las oyó el dictado de Android. */
    @Test
    fun contestaSobreCartasDeVerdad() = fichero().use { fichero ->
        val arbitro = arbitro(fichero)
        val fallos = recurso("cartas.txt").lines().filter { " | " in it }.mapNotNull { linea ->
            val (nivel, titular, pregunta) = linea.split(" | ")
            val r = arbitro.responder(pregunta)
            if (r.nivel.name == nivel && r.titular.startsWith(titular)) null
            else "$linea\n    -> ${r.nivel} ${r.titular} ${r.cartas.map { it.carta.cara.nombre }} ${r.ideas}"
        }
        assertEquals("", fallos.joinToString("\n"))
    }

    /** Ninguna carta de verdad hace fallar una comprobación, y las que no se entienden se quedan sin contestar. */
    @Test
    fun ningunaCartaRompeLasComprobaciones() = fichero().use { fichero ->
        val azar = Random(7)
        val cartas = List(1500) { fichero.carta(azar.nextInt(fichero.entradas.size)) }
        val preguntas = listOf("contrarrestar", "destruir", "matar", "exiliar", "bloquear", "objetivo", "rebotar a la mano", "lanzar en el turno de otro", "mareo", "identidad", "legal")
        var contestadas = 0
        for (p in preguntas) {
            val leido = lexico.leer(trocear(p))
            for ((a, b) in cartas.zipWithNext()) {
                if (comprobar(leido, listOf(Nombrada(a, trocear(p)), Nombrada(b, listOf("con")))) != null) contestadas++
                if (comprobar(leido, listOf(Nombrada(a, trocear(p)))) != null) contestadas++
            }
        }
        assertTrue("$contestadas", contestadas > 1000)
    }

    @Test
    fun seRevisaronConElReglamentoDeAhora() = assertEquals(EDICION_REVISADA, Reglas(dato("reglas.txt").readText()).edicion)

    /** Lo que oye de verdad el dictado de Android en español cuando se dice el nombre en inglés. */
    @Test
    fun proponeCartasPorComoSuenan() = fichero().use { fichero ->
        val arbitro = arbitro(fichero)
        for ((oido, carta) in listOf("que hace cratero of bemod" to "Craterhoof Behemoth", "que hace blasfemasak" to "Blasphemous Act")) {
            val duda = arbitro.responder(oido).dudas.single()
            // Se ofrece con el nombre que se ha dicho, no con el español.
            val opcion = duda.cartas.firstOrNull { it.nombre == carta }
            assertNotNull("$oido: ${duda.palabra} -> ${duda.cartas.map { it.nombre }}", opcion)
            val r = arbitro.responder(oido, cambios = mapOf(duda.donde to opcion!!.cual))
            assertEquals(carta, r.cartas.single().carta.cara.nombre)
            assertTrue(r.titular, r.titular.startsWith("Esto es lo que dice"))
        }
    }
}
