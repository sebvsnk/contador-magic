package com.mesamagic.contador.cartas

import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

private val JPEG = byteArrayOf(-1, -40, -1, -32, 7)

class IlustracionesTest {
    @get:Rule val carpeta = TemporaryFolder()
    private val red = RedFalsa { Respuesta(200, JPEG) }
    private val elegidas by lazy { File(carpeta.root, "elegidas") }
    private val vistas by lazy { File(carpeta.root, "vistas") }

    private fun TestScope.ilustraciones() = Ilustraciones(elegidas, vistas, red, StandardTestDispatcher(testScheduler))

    private suspend fun falla(que: suspend () -> Unit) = try {
        que()
        false
    } catch (_: IOException) {
        true
    }

    private fun archivos() = carpeta.root.walk().filter { it.isFile }.map { it.name }.toList()

    @Test fun seDescargaUnaSolaVez() = runTest {
        assertArrayEquals(JPEG, ilustraciones().elegida(arte(1))!!.readBytes())
        assertArrayEquals("También tras cerrar la app", JPEG, ilustraciones().elegida(arte(1))!!.readBytes())
        assertEquals(listOf(arte(1).url), red.pedidas)
    }

    @Test fun laElegidaAprovechaLaMiniatura() = runTest {
        ilustraciones().miniatura(arte(1))
        red.cortada = true
        val elegida = ilustraciones().elegida(arte(1))!!
        assertEquals(elegidas, elegida.parentFile)
        vistas.deleteRecursively()
        assertArrayEquals("Android puede vaciar las miniaturas", JPEG, ilustraciones().elegida(arte(1))!!.readBytes())
        assertArrayEquals(JPEG, ilustraciones().miniatura(arte(1))!!.readBytes())
    }

    @Test fun lasQueSoloSeHanVistoNoSeGuardanConLasElegidas() = runTest {
        ilustraciones().miniatura(arte(1))
        assertTrue(elegidas.listFiles().orEmpty().isEmpty())
    }

    @Test fun siYaNoExisteNoSeReintenta() = runTest {
        red.responder = { Respuesta(404) }
        assertNull(ilustraciones().elegida(arte(1)))
    }

    @Test fun loQueNoEsUnaImagenNoSeGuarda() = runTest {
        for (r in listOf(PAGINA_DE_ACCESO, Respuesta(200), Respuesta(503))) {
            red.responder = { r }
            assertTrue(falla { ilustraciones().elegida(arte(1)) })
        }
        assertEquals(emptyList<String>(), archivos())
    }

    @Test fun alVolverLaConexionSeDescarga() = runTest {
        red.cortada = true
        assertTrue(falla { ilustraciones().elegida(arte(1)) })
        red.cortada = false
        assertArrayEquals(JPEG, ilustraciones().elegida(arte(1))!!.readBytes())
    }

    @Test fun laOlvidadaSeVuelveADescargar() = runTest {
        ilustraciones().miniatura(arte(1))
        ilustraciones().elegida(arte(1))
        ilustraciones().olvidar(arte(1))
        assertEquals(emptyList<String>(), archivos())
        ilustraciones().elegida(arte(1))
        assertEquals(2, red.pedidas.size)
    }
}
