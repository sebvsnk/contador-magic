package com.mesamagic.contador.dibujo

import com.mesamagic.contador.dibujo.Disposicion.FILAS
import com.mesamagic.contador.dibujo.Disposicion.LADO
import com.mesamagic.contador.dibujo.Disposicion.VERTICAL
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Los valores salen de ejecutar la maqueta aprobada. */
class RepartoTest {
    private fun reparto(n: Int, jugador: Int, elegidos: Int, d: Disposicion = FILAS, marcas: Int = 0) =
        Reparto(sitios(n, d)[jugador - 1], elegidos, marcas)

    private fun Reparto.dondeVan() = listOf(enMuelle, enNombre, enCinta)
    private fun Caja.enteros() = listOf(x, y, ancho, alto).map { it.toInt() }

    @Test fun seisJugadores() {
        reparto(6, 1, 0).run {
            assertEquals(listOf(97, 316, 390, 72), muelle.enteros())
            assertEquals(listOf(83, 264, 405, 46), nombre.enteros())
            assertEquals(listOf(44f, 45f, 44f), listOf(anchoRival, anchoFicha, anchoMenu))
            assertEquals(listOf(72, 209, 50, 50), menos.enteros())
            assertEquals(12f, sitio.ancho - mas.derecha, 0.01f)
        }
        reparto(6, 2, 9).run {
            assertEquals(listOf(1, 3, 5), dondeVan())
            assertEquals(listOf(26, 316, 407, 72), muelle.enteros())
            assertEquals(47f, anchoRival)
            assertEquals(189f, nombre.ancho)
            assertEquals(listOf(114, 209, 43, 46), cinta(0).enteros())
        }
    }

    @Test fun cuatroYCincoJugadores() {
        assertEquals(listOf(4, 1, 0), reparto(4, 1, 5).dondeVan())
        reparto(4, 1, 9).run {
            assertEquals(listOf(4, 2, 3), dondeVan())
            assertEquals(listOf(68f, 60f, 60f), listOf(anchoRival, anchoFicha, anchoMenu))
            assertEquals(228f, cinta(0).x)
        }
        assertEquals("Los de una fila de dos tienen más sitio", listOf(2, 3), listOf(2, 4).map { reparto(5, it, 9).enMuelle })
    }

    @Test fun dosJugadores() {
        reparto(2, 1, 9, VERTICAL).run {
            assertEquals(listOf(7, 2, 0), dondeVan())
            assertEquals(listOf(15, 531, 770, 92), muelle.enteros())
            assertEquals(listOf(15, 466, 590, 56), nombre.enteros())
            assertEquals(listOf(170f, 58f), listOf(anchoRival, anchoFicha))
        }
        reparto(2, 1, 5, LADO).run {
            assertEquals(listOf(4, 1, 0), dondeVan())
            assertEquals(listOf(15, 694, 607, 92), muelle.enteros())
            assertEquals(listOf(133f, 72f), listOf(anchoRival, anchoFicha))
        }
        assertEquals(listOf(5, 4, 0), reparto(2, 1, 9, LADO).dondeVan())
    }

    @Test fun lasHojas() {
        assertEquals(listOf(24, 316, 410, 72), reparto(6, 2, 0).hoja(Hoja.EDITOR).enteros())
        assertEquals("Trece opciones y «Cerrar» en tres filas de cinco", 198f, reparto(6, 2, 0).hoja(Hoja.MENU, 13).alto)
        assertEquals("O en dos de siete", 136f, reparto(4, 2, 0).hoja(Hoja.MENU, 13).alto)
        assertEquals(160f, reparto(2, 2, 0, LADO).hoja(Hoja.MENU, 13).alto)
        assertEquals(470f, reparto(4, 2, 0).hoja(Hoja.CADA_RIVAL).ancho)
        assertEquals(700f, reparto(2, 2, 0, VERTICAL).hoja(Hoja.MANA).ancho)
    }

    @Test fun lasVidas() {
        fun numero(r: Reparto, vida: String, tapa: Hoja? = null, dados: Boolean = false) =
            r.numero(vida, tapa?.let { r.hoja(it, 13) }, dados)
        val centro = reparto(6, 2, 0)
        assertEquals(Numero(131f, 262), numero(centro, "40"))
        assertEquals(196, numero(centro, "100").cuerpo)
        assertEquals(Numero(172f, 180), numero(centro, "40", dados = true))
        assertEquals("Solo se aparta el del centro", Numero(131f, 262), numero(reparto(6, 1, 0), "40", dados = true))
        assertEquals(Numero(120f, 170), numero(centro, "40", Hoja.MENU))
        assertEquals(Numero(122f, 190), numero(centro, "40", Hoja.MANA))
        assertEquals(Numero(121f, 236), numero(reparto(6, 2, 9), "40"))
        assertEquals(Numero(253f, 490), numero(reparto(2, 1, 0, VERTICAL), "40"))
        assertEquals(Numero(271f, 430), numero(reparto(2, 1, 0, VERTICAL), "40", dados = true))
        assertEquals(Numero(351.5f, 429), numero(reparto(2, 1, 0, LADO), "40"))
    }

    private val todos = (3..6).flatMap { sitios(it) } + sitios(2, VERTICAL) + sitios(2, LADO)

    @Test fun nadaSeSaleDelPanelNiSePisa() {
        for (s in todos) for (elegidos in 0..9) for (marcas in 0..2) for (dano in listOf(true, false)) {
            val r = Reparto(s, elegidos, marcas, dano, dano)
            val caso = "Jugador ${s.jugador + 1} de ${s.jugadores}, ${s.medidas.alto}, $elegidos contadores y $marcas marcas"
            assertEquals(caso, elegidos, r.dondeVan().sum())
            val cajas = listOf(r.muelle, r.nombre, r.menos, r.mas) + List(r.enNombre, r::burbuja) + List(marcas, r::marca) +
                List(r.enCinta, r::cinta)
            for (c in cajas) {
                assertTrue("$caso: $c se sale", c.x >= s.izquierda(c.y + 23, c.abajo - 15) && c.derecha <= s.derecha(c.y + 23, c.abajo - 15))
                assertTrue("$caso: $c es muy estrecha", c.ancho >= 43)
            }
            cajas.forEachIndexed { i, a ->
                for (b in cajas.drop(i + 1)) {
                    val pisa = a.x < b.derecha && b.x < a.derecha && a.y < b.abajo && b.y < a.abajo
                    assertTrue("$caso: $a pisa $b", !pisa)
                }
            }
            assertTrue("$caso: del nombre se lee algo", r.nombre.ancho >= 80)
            // Lo de dentro del muelle cabe a lo ancho.
            val rivales = if (dano) s.jugadores - 1 else 0
            val dentro = rivales * (r.anchoRival + r.hueco) + (if (dano) Reparto.SEPARACION + r.hueco else 0f) +
                (r.enMuelle + if (dano) 1 else 0) * (r.anchoFicha + r.hueco) + r.anchoMenu + 2 * r.relleno
            assertTrue("$caso: $dentro en ${r.muelle.ancho}", dentro <= r.muelle.ancho + 0.01f)
            if (dano) assertTrue("$caso: se acierta con el dedo", r.anchoRival >= 40)
        }
    }

    @Test fun lasHojasNoSeSalen() {
        for (s in todos) for (hoja in Hoja.entries) {
            val c = Reparto(s, 0).hoja(hoja, 13)
            assertTrue("$hoja de ${s.jugador + 1} de ${s.jugadores}", c.x >= s.izquierda(c.y + 23, c.abajo - 15) && c.derecha <= s.derecha(c.y + 23, c.abajo - 15))
            assertTrue("$hoja mide ${c.ancho}", c.ancho >= 350)
        }
    }

    @Test fun sinDanoNiImpuestoElMuelleSoloOcupaLoQueLleva() {
        fun muelle(elegidos: Int) = Reparto(sitios(6)[1], elegidos, conDano = false, conImpuesto = false)
        assertEquals("Los tres puntos solos", 54f, muelle(0).muelle.ancho)
        muelle(7).run { assertEquals(listOf(7, 0, 0), dondeVan()) }
        muelle(3).run { assertEquals("Centrado", sitio.medio(350f), muelle.x + muelle.ancho / 2, 1f) }
    }
}
