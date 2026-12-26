package com.mesamagic.contador.dibujo

import com.mesamagic.contador.dibujo.Disposicion.LADO
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Los paneles de tres a seis jugadores en una sola fila: altos y estrechos. */
class ColumnaTest {
    private val sitios = (3..6).flatMap { sitios(it, LADO) }
    private val vidas = listOf("0", "40", "100", "−12", "−100", "1000")

    private fun Caja.pisa(b: Caja) = x < b.derecha && b.x < derecha && y < b.abajo && b.y < abajo
    private fun Caja.enMesa(s: Sitio) = copy(x = x + s.x, y = y + s.y)

    /** Lo que ocupan las cifras de verdad, en unidades del panel. */
    private fun cifras(s: Sitio, n: Numero, vida: String): Caja {
        val ancho = n.cuerpo * vida.sumOf { if (it.isDigit()) 0.504 else 0.606 }.toFloat()
        return Caja(s.ancho / 2 - ancho / 2, n.y - 0.265f * n.cuerpo, ancho, 0.66f * n.cuerpo)
    }

    private fun cadaCaso(que: (caso: String, Sitio, elegidos: Int, marcas: Int, conDano: Boolean, editando: Boolean) -> Unit) {
        for (s in sitios) for (elegidos in 0..9) for (marcas in 0..2) for (dano in listOf(true, false)) for (editando in listOf(true, false)) {
            que("${s.jugador + 1} de ${s.jugadores}, $elegidos contadores, $marcas marcas, daño $dano, editando $editando", s, elegidos, marcas, dano, editando)
        }
    }

    @Test fun cadaPanelUsaElSuyo() {
        assertTrue(sitios.all { Reparto(it, 0) is Columna })
        assertTrue((sitios(2, LADO) + sitios(4)).all { Reparto(it, 0) is Franjas })
    }

    /** No hay burbujas junto al nombre ni entre los signos: todos los contadores van en el muelle. */
    @Test fun cabeTodoSinPisarse() = cadaCaso { caso, s, elegidos, marcas, dano, editando ->
        val r = Reparto(s, elegidos, marcas, dano, dano, editando)
        assertEquals(caso, listOf(elegidos, 0, 0), listOf(r.enMuelle, r.enNombre, r.enCinta))
        assertEquals(caso, elegidos + if (dano) s.jugadores else 0, r.casillas.size)
        val abajo = if (editando) r.hoja(Hoja.EDITOR) else r.muelle
        val cajas = listOf(abajo, r.nombre, r.menos, r.mas) + List(marcas, r::marca)
        for (c in cajas) assertTrue("$caso: $c se sale", c.x >= 6 && c.derecha <= s.ancho - 6 && c.y >= 0 && c.abajo <= s.medidas.alto - 6)
        cajas.forEachIndexed { i, a -> for (b in cajas.drop(i + 1)) assertTrue("$caso: $a pisa $b", !a.pisa(b)) }
        assertTrue("$caso: el nombre", r.nombre.ancho >= 180)
        for (vida in vidas) {
            val n = r.numero(vida, null, dados = false)
            val cifras = cifras(s, n, vida)
            for (c in cajas) assertTrue("$caso: $vida, $cifras pisa $c", !cifras.pisa(c))
            assertTrue("$caso: $vida se sale, $cifras", cifras.x >= 8 && cifras.derecha <= s.ancho - 8)
        }
    }

    @Test fun lasCasillasCabenEnElMuelleYSeAciertaConElDedo() = cadaCaso { caso, s, elegidos, _, dano, _ ->
        val r = Reparto(s, elegidos, 0, dano, dano)
        val cajas = r.casillas + r.puntos
        for (c in cajas) {
            assertTrue("$caso: $c mide poco", c.ancho >= 43 && c.alto >= 56)
            val m = r.muelle
            assertTrue("$caso: $c fuera de $m", c.x >= m.x + r.relleno - 0.01f && c.derecha <= m.derecha - r.relleno + 0.01f)
            assertTrue("$caso: $c fuera de $m", c.y >= m.y + r.relleno - 0.01f && c.abajo <= m.abajo - r.relleno + 0.01f)
        }
        cajas.forEachIndexed { i, a ->
            for (b in cajas.drop(i + 1)) assertTrue("$caso: $a pisa $b", !a.copy(ancho = a.ancho - 0.01f).pisa(b))
        }
        assertEquals("$caso: los tres puntos, abajo a la derecha", r.muelle.derecha - r.relleno, r.puntos.derecha, 0.01f)
        assertTrue(caso, r.casillas.all { it.y <= r.puntos.y })
    }

    /** Las filas llenas van de lado a lado; la última, en el centro mientras no choque con los tres puntos. */
    @Test fun losContadoresVanCentrados() = cadaCaso { caso, s, elegidos, _, dano, _ ->
        val r = Reparto(s, elegidos, 0, dano, dano)
        val centro = r.muelle.x + r.muelle.ancho / 2
        for ((y, fila) in r.casillas.groupBy { it.y }) {
            val medio = (fila.first().x + fila.last().derecha) / 2
            val topa = y == r.puntos.y && r.puntos.x - r.hueco - fila.last().derecha < 0.5f
            assertTrue("$caso: la fila de $y está en $medio", topa || kotlin.math.abs(medio - centro) < 0.5f)
        }
    }

    @Test fun nadaQuedaTapadoPorLaIsla() {
        val encima = listOf(isla(LADO, dados = false), microfono(LADO))
        for (s in sitios) for (vida in vidas) {
            val n = Reparto(s, 9, 2).numero(vida, null, dados = false)
            val cifras = cifras(s, n, vida)
            // Con lo que se acaba de sumar o restar, que sale encima.
            for (e in encima) assertTrue("$cifras de ${s.jugador + 1} de ${s.jugadores}", !cifras.copy(y = cifras.y - 28).enMesa(s).pisa(e))
        }
    }

    @Test fun lasVidasSeVenGrandes() =
        assertEquals(listOf(300, 292, 229, 186), (3..6).map { Reparto(sitios(it, LADO)[0], 0).numero("40", null, dados = false).cuerpo })

    /** Las cifras de todos acaban a la misma altura, tengan las que tengan. */
    @Test fun lasVidasVanAlineadas() {
        for (s in sitios) for (vida in vidas) {
            assertEquals(340f, cifras(s, Reparto(s, 0).numero(vida, null, dados = false), vida).abajo, 0.6f)
        }
    }

    @Test fun elDadoNoTapaLasVidas() {
        val dado = Caja(530f, 0f, 220f, 225f)
        for (s in sitios) for (vida in listOf("40", "100", "−100")) {
            val n = Reparto(s, 9).numero(vida, null, dados = true)
            assertTrue("$n de ${s.jugador + 1} de ${s.jugadores}", !cifras(s, n, vida).enMesa(s).pisa(dado) && n.cuerpo >= 80)
        }
        val (izquierda, medio) = sitios(5, LADO).let { it[0] to it[2] }
        assertEquals("A quien está lejos no le cambia", 229, Reparto(izquierda, 0).numero("40", null, dados = true).cuerpo)
        assertEquals(160, Reparto(medio, 0).numero("40", null, dados = true).cuerpo)
    }

    @Test fun lasHojasDejanVerLasVidas() {
        for (s in sitios) for (hoja in Hoja.entries) {
            val r = Reparto(s, 0)
            val c = r.hoja(hoja, 13)
            assertTrue("$hoja de ${s.jugadores}: $c", c.x >= 6 && c.derecha <= s.ancho - 6 && c.abajo <= 794)
            for (vida in vidas) assertTrue("$hoja de ${s.jugadores} tapa $vida", c.y >= cifras(s, r.numero(vida, c, dados = false), vida).abajo)
        }
    }

    /** En los más estrechos no cabe una tira con todo seguido. */
    @Test fun desdeCuatroJugadoresLasHojasVanApiladas() =
        assertEquals(listOf(false, true, true, true), (3..6).map { Reparto(sitios(it, LADO)[0], 0).apilado })
}
