package com.mesamagic.contador.dibujo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/** Los valores salen de ejecutar la maqueta aprobada. */
class SitioTest {
    private fun cerca(e: List<Double>, r: List<Float>) =
        e.zip(r).forEach { (a, b) -> assertEquals(a, b.toDouble(), 0.02) }

    @Test fun seisJugadores() {
        val s = sitios(6)
        cerca(listOf(783.2, 412.0, 0.0, 0.0, 412.0, 783.2), s.map { it.x })
        cerca(listOf(496.8, 456.0, 496.8, 496.8, 456.0, 496.8), s.map { it.ancho })
        assertEquals(listOf(432f, 432f, 432f, 0f, 0f, 0f), s.map { it.y })
        s[1].run {
            cerca(
                listOf(92.8, 363.2, 456.0, 0.0, 228.0, 47.0, 362.0),
                listOf(arribaIzq, arribaDer, abajoDer, abajoIzq, medio, xFichas, anchoFichas),
            )
        }
        s[0].run { cerca(listOf(265.8, 111.78, 362.0), listOf(medio, xFichas, anchoFichas)) }
    }

    @Test fun cuatroYDos() {
        sitios(4)[0].run {
            cerca(listOf(644.0, 636.0, 318.0, 98.0, 440.0), listOf(x, ancho, medio, xFichas, anchoFichas))
        }
        sitios(2)[1].run {
            cerca(listOf(0.0, 1280.0, 640.0, 420.0), listOf(x, ancho, medio, xFichas))
            assertFalse(abajo)
        }
    }

    @Test fun repartoDeFilas() =
        assertEquals(listOf(1, 2, 2, 3, 3), (2..6).map { n -> sitios(n).count { it.abajo } })
}
