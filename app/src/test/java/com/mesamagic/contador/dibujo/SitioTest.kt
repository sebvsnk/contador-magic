package com.mesamagic.contador.dibujo

import com.mesamagic.contador.dibujo.Disposicion.FILAS
import com.mesamagic.contador.dibujo.Disposicion.LADO
import com.mesamagic.contador.dibujo.Disposicion.VERTICAL
import org.junit.Assert.assertEquals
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

    @Test fun cuatroJugadores() {
        sitios(4)[0].run {
            cerca(listOf(644.0, 636.0, 318.0, 98.0, 440.0), listOf(x, ancho, medio, xFichas, anchoFichas))
        }
    }

    @Test fun repartoDeFilas() =
        assertEquals(listOf(2, 2, 3, 3), (3..6).map { n -> sitios(n).count { it.abajo } })

    @Test fun soloLaMesaDeDosCambiaDeDisposicion() {
        assertEquals(List(4) { FILAS }, (3..6).map { disposicion(it, vertical = true) })
        assertEquals(listOf(VERTICAL, LADO), listOf(true, false).map { disposicion(2, it) })
    }

    private fun caja(s: Sitio) = listOf(s.x, s.y, s.ancho, s.medidas.alto, s.medidas.cristal).map { it.toInt() }

    @Test fun dosEnVertical() {
        val s = sitios(2, VERTICAL)
        assertEquals(listOf(listOf(0, 688, 800, 592, 428), listOf(0, 0, 800, 592, 428)), s.map(::caja))
        assertEquals("El de arriba mira hacia el otro lado", listOf(true, false), s.map { it.abajo })
        s[0].run { cerca(listOf(400.0, 24.0, 752.0), listOf(medio, xFichas, anchoFichas)) }
    }

    @Test fun dosDeIzquierdaADerecha() {
        val s = sitios(2, LADO)
        assertEquals(listOf(listOf(0, 64, 638, 736, 572), listOf(642, 64, 638, 736, 572)), s.map(::caja))
        assertEquals("Los dos miran al mismo lado", listOf(true, true), s.map { it.abajo })
        s[1].run { cerca(listOf(319.0, 20.0, 598.0), listOf(medio, xFichas, anchoFichas)) }
    }

    /** Las cifras de Grenze se dibujan un 6,5 % de su tamaño por debajo del centro de la caja. */
    @Test fun lasVidasDeDosJugadoresVanEnElCentro() {
        for (d in listOf(VERTICAL, LADO)) sitios(2, d)[0].medidas.run {
            for (arte in listOf(true, false)) for (letra in listOf(150, cuerpo)) {
                assertEquals("$d", cristal / 2, yNumero(letra, arte) + 72 + 0.065f * letra, 0.01f)
            }
            assertEquals("$d", cristal / 2, ySigno + ladoSigno / 2, 0.01f)
        }
    }

    @Test fun losContadoresQueCabenEnSuFila() {
        fun caben(n: Int, d: Disposicion, dano: Boolean, impuesto: Boolean) = sitios(n, d).map { it.caben(dano, impuesto) }
        assertEquals("Commander", listOf(2, 2, 1, 1), (3..6).map { caben(it, FILAS, dano = true, impuesto = true).distinct().single() })
        assertEquals(listOf(5, 5), caben(2, VERTICAL, dano = true, impuesto = true))
        assertEquals(listOf(3, 3), caben(2, LADO, dano = true, impuesto = true))
        assertEquals("Pauper", listOf(6, 6, 6, 6, 6, 6), caben(6, FILAS, dano = false, impuesto = false))
        assertEquals("Los siete de Pauper", listOf(7, 7), caben(2, LADO, dano = false, impuesto = false))
    }
}
