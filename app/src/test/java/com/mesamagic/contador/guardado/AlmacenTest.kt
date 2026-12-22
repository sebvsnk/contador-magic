package com.mesamagic.contador.guardado

import com.mesamagic.contador.juego.Contador.COMANDANTE
import com.mesamagic.contador.juego.Contador.RADIACION
import com.mesamagic.contador.juego.Contador.VIDA
import com.mesamagic.contador.juego.Marca
import com.mesamagic.contador.juego.ajustar
import com.mesamagic.contador.juego.deshacer
import com.mesamagic.contador.juego.marcar
import com.mesamagic.contador.juego.mesa
import com.mesamagic.contador.juego.moler
import com.mesamagic.contador.juego.pasarTurno
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class AlmacenTest {
    @get:Rule val carpeta = TemporaryFolder()
    private val almacen by lazy { Almacen(carpeta.root) }
    private fun archivo(nombre: String) = File(carpeta.root, nombre)

    @Test fun loGuardadoSeLeeIgual() {
        val p = mesa().ajustar(1, RADIACION, 3, 10).ajustar(0, COMANDANTE, 4, 20, origen = 2).pasarTurno(30)
            .moler(2, 40).marcar(3, Marca.SALE, 50).marcar(3, null, 60).deshacer(70)
        almacen.guardar(p)
        assertEquals(p, almacen.leer())
    }

    @Test fun sinArchivoDevuelveNull() {
        assertNull(almacen.leer())
        assertFalse(almacen.hayAnterior())
        assertNull(almacen.recuperarAnterior())
    }

    @Test fun unArchivoDanadoNoRompeYSeConserva() {
        archivo("partida.json").writeText("""{"version":1,"par""")
        assertNull(almacen.leer())
        assertEquals("""{"version":1,"par""", archivo("partida-rota.json").readText())
        assertFalse(archivo("partida.json").exists())
    }

    @Test fun unaPartidaImposibleCuentaComoDanada() {
        almacen.guardar(mesa(2).ajustar(1, VIDA, -1, 0))
        val texto = archivo("partida.json").readText()
        archivo("partida.json").writeText(texto.replace("\"jugador\":1", "\"jugador\":7"))
        assertNull(almacen.leer())
        assertTrue(archivo("partida-rota.json").exists())
    }

    @Test fun unTemporalAMediasNoAfecta() {
        almacen.guardar(mesa())
        archivo("partida.json.tmp").writeText("basura")
        assertEquals(mesa(), almacen.leer())
    }

    @Test fun archivarYRecuperarIntercambian() {
        val a = mesa(2).ajustar(0, VIDA, -1, 0)
        val b = mesa(3).ajustar(1, VIDA, -2, 0)
        almacen.guardar(a)
        almacen.archivar()
        assertTrue(almacen.hayAnterior())
        almacen.guardar(b)
        assertEquals(a, almacen.recuperarAnterior())
        assertEquals(a, almacen.leer())
        assertEquals(b, almacen.recuperarAnterior())
    }
}
