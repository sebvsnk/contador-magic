package com.mesamagic.contador.dibujo

import com.mesamagic.contador.dibujo.Disposicion.ABAJO
import com.mesamagic.contador.dibujo.Disposicion.FILAS
import com.mesamagic.contador.dibujo.Disposicion.LADO
import com.mesamagic.contador.dibujo.Disposicion.VERTICAL
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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

    /** La de dos y la de más se eligen por separado. */
    @Test fun cadaMesaTieneDosDisposiciones() {
        for (vertical in listOf(true, false)) {
            assertEquals(List(4) { FILAS }, (3..6).map { disposicion(it, vertical, haciaAbajo = false) })
            assertEquals(List(4) { ABAJO }, (3..6).map { disposicion(it, vertical, haciaAbajo = true) })
        }
        for (haciaAbajo in listOf(true, false)) {
            assertEquals(listOf(VERTICAL, LADO), listOf(true, false).map { disposicion(2, it, haciaAbajo) })
        }
    }

    /** De tres en adelante, además, todos en una sola fila. */
    @Test fun tambienTodosDeIzquierdaADerecha() {
        assertEquals(List(4) { LADO }, (3..6).map { disposicion(it, vertical = true, haciaAbajo = true, enUnaFila = true) })
        assertEquals("Enfrentados no hay una sola fila", FILAS, disposicion(4, vertical = true, haciaAbajo = false, enUnaFila = true))
        assertEquals("La de dos va por su cuenta", VERTICAL, disposicion(2, vertical = true, haciaAbajo = true, enUnaFila = true))
    }

    @Test fun alGirarSePasaPorTodas() {
        assertEquals(listOf(ABAJO, LADO, FILAS), listOf(FILAS, ABAJO, LADO).map { it.siguiente(3) })
        assertEquals(listOf(LADO, VERTICAL), listOf(VERTICAL, LADO).map { it.siguiente(2) })
    }

    @Test fun deIzquierdaADerechaPorOrden() {
        for (n in 3..6) {
            val s = sitios(n, LADO)
            assertEquals("Con $n", List(n) { it }, s.sortedBy { it.x }.map { it.jugador })
            assertTrue("Nadie está girado", s.all { it.abajo && it.y == 0f && it.medidas.alto == ALTO_MESA && it.jugadores == n })
            assertEquals(0f, s.first().x, 0.01f)
            assertEquals(ANCHO_MESA, s.last().run { x + ancho }, 0.01f)
            for ((a, b) in s.zipWithNext()) {
                assertEquals("Entre dos, con $n", 6f, b.x - a.x - a.ancho, 0.01f)
                assertEquals("Todos igual de anchos", a.ancho, b.ancho, 0.01f)
            }
        }
    }

    private val Sitio.centro get() = x + ancho / 2

    /** Al cambiar de una a otra nadie se va a otro lado de la mesa. */
    @Test fun todosHaciaAbajoSinCambiarDeSitio() {
        for (n in 3..6) {
            val abajo = sitios(n, ABAJO)
            assertEquals("Nadie está girado, con $n", List(n) { true }, abajo.map { it.abajo })
            fun orden(s: List<Sitio>) = s.sortedWith(compareBy({ it.y }, { it.centro })).map { it.jugador }
            assertEquals("Con $n", orden(sitios(n)), orden(abajo))
            assertEquals("Con $n", List(n) { n }, abajo.map { it.jugadores })
        }
    }

    @Test fun todosHaciaAbajoLlenanLaMesaSinPisarse() {
        for (n in 3..6) {
            val filas = sitios(n, ABAJO).groupBy { it.y }.toSortedMap().values.toList()
            assertEquals("Con $n", 2, filas.size)
            for (fila in filas) {
                val s = fila.sortedBy { it.x }
                assertEquals(0f, s.first().x, 0.01f)
                assertEquals(ANCHO_MESA, s.last().run { x + ancho }, 0.01f)
                for ((a, b) in s.zipWithNext()) assertEquals("Entre dos, con $n", 6f, b.x - a.x - a.ancho, 0.01f)
                assertEquals("Todos igual de anchos", s.first().ancho, s.last().ancho, 0.01f)
            }
            val (arriba, abajo) = filas.map { it.first() }
            assertEquals(0f, arriba.y, 0f)
            assertEquals(6f, abajo.y - arriba.medidas.alto, 0f)
            assertEquals(ALTO_MESA, abajo.y + abajo.medidas.alto, 0f)
            assertEquals("Las vidas, igual de grandes en las dos filas", arriba.medidas.cuerpo, abajo.medidas.cuerpo)
        }
    }

    @Test fun haciaAbajoElMicrofonoSoloAsomaArriba() {
        assertEquals(listOf(2), sitios(3, ABAJO).filter { it.centrado }.map { it.jugador })
        assertEquals(listOf(4), sitios(6, ABAJO).filter { it.centrado }.map { it.jugador })
        assertTrue(listOf(4, 5).all { n -> sitios(n, ABAJO).none { it.centrado } })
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
        assertEquals("Hacia abajo, los de la derecha", listOf(true, false, false, false, false, true), derecha(sitios(6, ABAJO)))
        assertEquals(listOf(false, true), derecha(sitios(2, LADO)))
        assertEquals(listOf(false, false), derecha(sitios(2, VERTICAL)))
    }

    @Test fun laIslaVaEnElCentroDeLaMesa() {
        assertEquals(Caja(277f, 370f, 726f, 60f), isla(FILAS, dados = false))
        assertEquals(Caja(37f, 610f, 726f, 60f), isla(VERTICAL, dados = false))
        assertEquals(Caja(277f, 12f, 726f, 60f), isla(LADO, dados = false))
        assertEquals(Caja(120f, 12f, 1040f, 60f), isla(LADO, dados = true))
        for (dados in listOf(true, false)) assertEquals("Si todos miran al mismo lado, arriba", isla(LADO, dados), isla(ABAJO, dados))
        assertEquals(microfono(LADO), microfono(ABAJO))
        assertEquals(Caja(10f, 586f, 780f, 108f), isla(VERTICAL, dados = true))
        assertEquals("Sin nada que decir, solo los botones", Caja(426f, 370f, 428f, 60f), isla(FILAS, dados = false, corta = true))
        assertEquals(Caja(186f, 610f, 428f, 60f), isla(VERTICAL, dados = false, corta = true))
        assertEquals(Caja(426f, 12f, 428f, 60f), isla(ABAJO, dados = false, corta = true))
        assertEquals(Caja(348f, 588f, 104f, 104f), microfono(VERTICAL))
    }
}
