package com.mesamagic.contador.arbitro

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException

class FicheroTest {
    @get:Rule val carpeta = TemporaryFolder()

    private fun fichero() = crearFichero(CARTAS_INVENTADAS.reader(), carpeta.root, 1).let { Fichero(carpeta.root) }

    @Test
    fun guardaLasCartasQueSePuedenJugar() = fichero().use { f ->
        assertEquals(8, f.entradas.size)
        val dragon = f.carta(0)
        assertEquals("Dragón de cartón", dragon.nombre)
        assertEquals(listOf("flying", "ward {2}"), dragon.cara.propias)
        assertTrue(dragon.cara.tiene("ward"))
        assertEquals(listOf("commander"), dragon.legal)
        assertEquals(1, dragon.aclaraciones.size)
        assertTrue(f.carta(2).puedeMandar)
    }

    @Test
    fun lasDeDosCarasVanJuntasYLosCorchetesDelTextoNoLasCortan() = fichero().use { f ->
        val puerta = f.carta(7)
        assertEquals(listOf("Puerta de día", "Puerta de noche"), puerta.caras.map { it.nombreEs })
        assertEquals("Say \"open\" ] }", puerta.cara.texto)
    }

    @Test
    fun unNombreQueSaleEnOtrasCartasEsCorriente() = fichero().use { f ->
        assertTrue(f.entradas[5].nombres.first { it.texto == "Crecer" }.corriente)
        assertFalse(f.entradas[4].nombres.any { it.corriente })
    }

    @Test
    fun siElArchivoNoEsElEsperadoLoDice() {
        for (malo in listOf("<html>Acepta el wifi</html>", CARTAS_INVENTADAS.dropLast(300), """{"meta":{},"data":{"a":[{"x":1}]}}""", "")) {
            assertThrows(malo.take(20), IOException::class.java) { crearFichero(malo.reader(), carpeta.root, 1) }
        }
        assertThrows(IOException::class.java) { crearFichero(CARTAS_INVENTADAS.reader(), carpeta.root, 100) }
    }
}
