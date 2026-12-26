package com.mesamagic.contador.dibujo

import com.mesamagic.contador.dibujo.Disposicion.ABAJO
import com.mesamagic.contador.dibujo.Disposicion.LADO
import com.mesamagic.contador.dibujo.Disposicion.VERTICAL
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EncuadreTest {
    private fun cerca(e: List<Double>, r: Encuadre) =
        e.zip(listOf(r.x, r.y, r.ancho, r.alto)).forEach { (a, b) -> assertEquals(a, b.toDouble(), 0.05) }

    /** Con el recorte de Scryfall y las cuentas de la maqueta. */
    @Test fun comoEnLaMaqueta() {
        cerca(listOf(-10.0, -3.37, 548.42, 400.37), encuadre(sitios(6)[0], 626, 457))
        cerca(listOf(-42.91, 0.0, 543.81, 397.0), encuadre(sitios(6)[1], 626, 457))
        cerca(listOf(-10.0, -55.93, 657.0, 479.63), encuadre(sitios(4)[0], 626, 457))
        for (i in 0..1) {
            cerca(listOf(-36.28, 0.0, 872.56, 637.0), encuadre(sitios(2, VERTICAL)[i], 626, 457))
            cerca(listOf(-119.84, 0.0, 876.67, 640.0), encuadre(sitios(2, LADO)[i], 626, 457))
        }
    }

    @Test fun cubreSuSitioSinDeformar() {
        val formas = listOf(626 to 457, 457 to 626, 1000 to 200, 300 to 300)
        val todos = (3..6).flatMap { sitios(it) + sitios(it, ABAJO) + sitios(it, LADO) } + sitios(2, VERTICAL) + sitios(2, LADO)
        for (s in todos) for ((ancho, alto) in formas) encuadre(s, ancho, alto).run {
            val caso = "Jugador ${s.jugador + 1} de ${s.jugadores}, $ancho × $alto"
            assertEquals(caso, ancho.toDouble() / alto, (this.ancho / this.alto).toDouble(), 0.001)
            assertTrue(caso, x <= 0 && x + this.ancho >= s.ancho)
            assertTrue(caso, y <= 0 && y + this.alto >= s.medidas.altoArte - 0.01f)
        }
    }
}
