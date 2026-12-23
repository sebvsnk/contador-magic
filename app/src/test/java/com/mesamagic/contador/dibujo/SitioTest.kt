package com.mesamagic.contador.dibujo

import com.mesamagic.contador.dibujo.Disposicion.FILAS
import com.mesamagic.contador.dibujo.Disposicion.LADO
import com.mesamagic.contador.dibujo.Disposicion.VERTICAL
import org.junit.Assert.assertEquals
import org.junit.Test

/** Los valores salen de ejecutar la maqueta aprobada. */
class SitioTest {
    private fun cerca(e: List<Double>, r: List<Float>) {
        assertEquals(e.size, r.size)
        e.zip(r).forEach { (a, b) -> assertEquals(a, b.toDouble(), 0.02) }
    }

    @Test fun seisJugadores() {
        val s = sitios(6)
        cerca(listOf(782.2, 411.0, 0.0, 0.0, 411.0, 782.2), s.map { it.x })
        cerca(listOf(497.8, 458.0, 497.8, 497.8, 458.0, 497.8), s.map { it.ancho })
        assertEquals(listOf(403f, 403f, 403f, 0f, 0f, 0f), s.map { it.y })
        s[1].run { cerca(listOf(92.8, 365.2, 458.0, 0.0, 229.0), listOf(arribaIzq, arribaDer, abajoDer, abajoIzq, medio)) }
        assertEquals(264.21, s[0].medio.toDouble(), 0.02)
        assertEquals("El micrófono asoma en los del centro", listOf(1, 4), s.filter { it.centrado }.map { it.jugador })
        assertEquals(emptyList<Int>(), s.filter { it.amplio }.map { it.jugador })
    }

    @Test fun deTresACincoJugadores() {
        sitios(4)[0].run { cerca(listOf(643.0, 637.0, 318.5), listOf(x, ancho, medio)) }
        assertEquals(listOf(3, 4), sitios(5).filter { it.amplio }.map { it.jugador })
        assertEquals("El de arriba, con tres", listOf(2), sitios(3).filter { it.centrado }.map { it.jugador })
    }

    @Test fun repartoDeFilas() =
        assertEquals(listOf(2, 2, 3, 3), (3..6).map { n -> sitios(n).count { it.abajo } })

    @Test fun soloLaMesaDeDosCambiaDeDisposicion() {
        assertEquals(List(4) { FILAS }, (3..6).map { disposicion(it, vertical = true) })
        assertEquals(listOf(VERTICAL, LADO), listOf(true, false).map { disposicion(2, it) })
    }

    private fun caja(s: Sitio) = listOf(s.x, s.y, s.ancho, s.medidas.alto, s.medidas.zona).map { it.toInt() }

    @Test fun dosEnVertical() {
        val s = sitios(2, VERTICAL)
        assertEquals(listOf(listOf(0, 643, 800, 637, 462), listOf(0, 0, 800, 637, 462)), s.map(::caja))
        assertEquals("El de arriba mira hacia el otro lado", listOf(true, false), s.map { it.abajo })
        assertEquals(400f, s[0].medio, 0f)
    }

    @Test fun dosDeIzquierdaADerecha() {
        val s = sitios(2, LADO)
        assertEquals(listOf(listOf(0, 0, 637, 800, 625), listOf(643, 0, 637, 800, 625)), s.map(::caja))
        assertEquals("Los dos miran al mismo lado", listOf(true, true), s.map { it.abajo })
    }

    @Test fun elCreditoVaLejosDelMicrofono() {
        fun derecha(s: List<Sitio>) = s.map { it.creditoALaDerecha }
        assertEquals(listOf(true, false, true, false), derecha(sitios(4)))
        assertEquals("Los de en medio, a su izquierda", listOf(true, false, false, true, false, false), derecha(sitios(6)))
        assertEquals(listOf(false, true), derecha(sitios(2, LADO)))
        assertEquals(listOf(false, false), derecha(sitios(2, VERTICAL)))
    }

    @Test fun laIslaVaEnElCentroDeLaMesa() {
        assertEquals(Caja(330f, 370f, 620f, 60f), isla(FILAS, dados = false))
        // Con dos jugadores cabe además el botón que gira la mesa.
        assertEquals(Caja(37f, 610f, 726f, 60f), isla(VERTICAL, dados = false))
        assertEquals(Caja(277f, 12f, 726f, 60f), isla(LADO, dados = false))
        assertEquals(Caja(120f, 12f, 1040f, 60f), isla(LADO, dados = true))
        assertEquals(Caja(10f, 586f, 780f, 108f), isla(VERTICAL, dados = true))
        assertEquals(Caja(348f, 588f, 104f, 104f), microfono(VERTICAL))
    }
}
