package com.mesamagic.contador.arbitro

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

class BibliotecaTest {
    @get:Rule val temporal = TemporaryFolder()

    private val red = DescargasFalsas()
    private var hora = 1_000_000_000_000L
    private lateinit var carpeta: File
    private val dia = 24 * 60 * 60 * 1000L

    @Before
    fun preparar() { carpeta = File(temporal.root, "arbitro") }

    private fun biblioteca() = Biblioteca(carpeta, red, { hora }, minReglas = 5, minCartas = 5)

    private fun Biblioteca.bajar(todo: Boolean = false) = actualizar(todo) {}

    @Test
    fun alPrincipioNoHayNadaYLuegoSeConserva() {
        assertFalse(biblioteca().abrir().completo)
        val avances = mutableListOf<Float>()
        val nuevo = biblioteca().actualizar(todo = false) { avances += it }
        assertTrue(nuevo.completo)
        assertEquals(avances.sorted(), avances)
        assertEquals(1f, avances.last())
        nuevo.fichero!!.close()

        val otra = biblioteca().abrir()
        assertEquals("March 3, 2031", otra.reglas!!.edicion)
        assertEquals("Cardboard Dragon", otra.fichero!!.carta(0).cara.nombre)
        otra.fichero.close()
    }

    @Test
    fun siNoHaCambiadoNadaNoSeVuelveABajar() {
        val b = biblioteca()
        b.bajar().fichero!!.close()
        red.pedidas.clear()
        hora += 8 * dia
        val nada = b.bajar()
        assertNull(nada.reglas)
        assertNull(nada.fichero)
        assertEquals(listOf(PAGINA_REGLAS), red.pedidas)

        hora += 31 * dia
        red.pedidas.clear()
        assertNull("misma versión", b.bajar().fichero)
        assertEquals(listOf(PAGINA_REGLAS, VERSION_CARTAS), red.pedidas)
    }

    @Test
    fun unReglamentoNuevoTraeTambienLasCartasNuevas() {
        val b = biblioteca()
        b.bajar().fichero!!.close()
        red.edicion = "20310604"
        red.version = "10.0.0"
        hora += 8 * dia
        val nuevo = b.bajar()
        assertTrue(nuevo.completo)
        nuevo.fichero!!.close()
        assertTrue(red.pedidas.any { it.endsWith("MagicCompRules%2020310604.txt") })
        biblioteca().abrir().fichero!!.close()
        assertEquals("solo queda una carpeta de cartas", 1, carpeta.listFiles { f -> f.isDirectory }!!.size)
    }

    @Test
    fun unaDescargaQueFallaDejaLoQueHabia() {
        val b = biblioteca()
        b.bajar().fichero!!.close()
        red.version = "10.0.0"
        for (cartas in listOf(red.cartas.copyOf(red.cartas.size / 2), "<html>wifi</html>".toByteArray(), comprimido(archivoMtg()))) {
            red.cartas = cartas
            assertThrows(IOException::class.java) { b.bajar(todo = true) }
            val sigue = biblioteca().abrir()
            assertTrue(sigue.completo)
            sigue.fichero!!.close()
            assertEquals(1, carpeta.listFiles { f -> f.isDirectory }!!.size)
        }
    }

    @Test
    fun unReglamentoQueNoLoEsNoSeGuarda() {
        val b = biblioteca()
        b.bajar().fichero!!.close()
        red.edicion = "20310604"
        red.reglas = "Acepta las condiciones del wifi"
        assertThrows(IOException::class.java) { b.bajar() }
        assertNotNull(biblioteca().abrir().reglas)
    }

    @Test
    fun siNoSeEncuentraElEnlaceSeUsaUnoConocidoSoloLaPrimeraVez() {
        red.pagina = "<html>nada</html>"
        val b = biblioteca()
        b.bajar().fichero!!.close()
        assertTrue(red.pedidas.any { it.startsWith("https://media.wizards.com/2026/") })
        red.pedidas.clear()
        assertNull(b.bajar().reglas)
        assertEquals(listOf(PAGINA_REGLAS), red.pedidas)
    }

    @Test
    fun alCancelarNoQuedaNadaAMedias() {
        class Cancelada : RuntimeException()
        assertThrows(Cancelada::class.java) { biblioteca().actualizar(todo = false) { if (it > 0.02f) throw Cancelada() } }
        assertNull(biblioteca().abrir().fichero)
        assertEquals(0, carpeta.listFiles { f -> f.isDirectory }!!.size)
    }

    @Test
    fun tocaMirarUnaVezPorSemana() {
        val b = biblioteca()
        assertTrue(b.tocaMirar())
        b.bajar().fichero!!.close()
        assertFalse(b.tocaMirar())
        hora += 6 * dia
        assertFalse(b.tocaMirar())
        hora += 2 * dia
        assertTrue(b.tocaMirar())
        hora -= 100 * dia
        assertTrue("si el reloj se atrasa, se mira", b.tocaMirar())
    }

    @Test
    fun unArchivoEstropeadoNoImpideAbrir() {
        biblioteca().bajar().fichero!!.close()
        File(carpeta, "guardado.json").writeText("{")
        assertNull(biblioteca().abrir().fichero)
        val otra = biblioteca().bajar()
        assertTrue(otra.completo)
        otra.fichero!!.close()
        carpeta.listFiles { f -> f.isDirectory }!!.forEach { File(it, "nombres.txt").writeText("roto") }
        assertNull(biblioteca().abrir().fichero)
    }
}
