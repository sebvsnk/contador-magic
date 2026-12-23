package com.mesamagic.contador.dibujo

import com.mesamagic.contador.dibujo.Disposicion.ABAJO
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

    @Test fun enfrentadosLaCintaNoSeQuita() =
        assertTrue((3..6).flatMap { sitios(it) }.all { Reparto(it, 9).cintaALaVista(dados = true) })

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

    private val haciaAbajo = (3..6).flatMap { sitios(it, ABAJO) }
    private val todos = (3..6).flatMap { sitios(it) } + haciaAbajo + sitios(2, VERTICAL) + sitios(2, LADO)

    private fun Caja.pisa(b: Caja) = x < b.derecha && b.x < derecha && y < b.abajo && b.y < abajo

    /** Lo que ocupan las cifras de verdad, en unidades de la mesa. */
    private fun cifras(s: Sitio, n: Numero, vida: String): Caja {
        val ancho = n.cuerpo * vida.sumOf { if (it.isDigit()) 0.504 else 0.606 }.toFloat()
        return Caja(s.x + s.medio(n.y) - ancho / 2, s.y + n.y - 0.265f * n.cuerpo, ancho, 0.66f * n.cuerpo)
    }

    /** Con todos hacia abajo, la isla y el micrófono quedan encima de la fila de arriba. */
    @Test fun haciaAbajoNadaQuedaTapadoPorLaIsla() {
        val encima = listOf(isla(ABAJO, dados = false), microfono(ABAJO))
        for (s in haciaAbajo) for (vida in listOf("0", "40", "100", "−100", "1000")) for (elegidos in listOf(0, 9)) {
            val caso = "$vida de ${s.jugador + 1} de ${s.jugadores} con $elegidos"
            val r = Reparto(s, elegidos)
            val cifras = cifras(s, r.numero(vida, null, dados = false), vida)
            val cajas = listOf(r.menos, r.mas, r.nombre, r.muelle) + List(r.enCinta, r::cinta)
            for (c in cajas.map { it.copy(x = it.x + s.x, y = it.y + s.y) }) {
                assertTrue("$caso: $cifras pisa $c", !cifras.pisa(c))
                for (e in encima) assertTrue("$caso: $c bajo $e", !c.pisa(e))
            }
            // Encima de las cifras queda sitio para lo que se acaba de sumar o restar.
            for (e in encima) assertTrue("$caso: $cifras bajo $e", !cifras.copy(y = cifras.y - 26).pisa(e))
            assertTrue("$caso: $cifras se sale", cifras.x >= s.x && cifras.derecha <= s.x + s.ancho && cifras.y - 26 >= s.y + 10)
        }
    }

    @Test fun haciaAbajoLasVidasSeVenGrandes() {
        for (s in haciaAbajo) {
            val r = Reparto(s, 0)
            assertEquals(216, r.numero("40", null, dados = false).cuerpo)
            assertTrue("${r.numero("100", null, dados = false)}", r.numero("100", null, dados = false).cuerpo >= 180)
        }
    }

    /** El dado se para arriba en el centro, y su resultado sale debajo, hasta 225. */
    @Test fun haciaAbajoElDadoNoTapaLasVidas() {
        val dado = Caja(530f, 0f, 220f, 225f)
        for (s in haciaAbajo) for (vida in listOf("40", "100", "−100")) for (elegidos in listOf(0, 9)) {
            val r = Reparto(s, elegidos)
            val n = r.numero(vida, null, dados = true)
            val cifras = cifras(s, n, vida)
            assertTrue("$cifras de ${s.jugador + 1} de ${s.jugadores}", !cifras.pisa(dado))
            assertTrue("$n se lee desde lejos", n.cuerpo >= if (s.centrado) 70 else 130)
            val cinta = if (r.cintaALaVista(dados = true)) List(r.enCinta, r::cinta) else emptyList()
            assertEquals("Solo se quita la del panel que tiene el dado encima", s.centrado, !r.cintaALaVista(dados = true))
            assertTrue("Sin dados está siempre", r.cintaALaVista(dados = false))
            for (c in listOf(r.menos, r.mas, r.nombre) + cinta) {
                assertTrue("$cifras pisa $c", !cifras.pisa(c.copy(x = c.x + s.x, y = c.y + s.y)))
            }
        }
    }

    /** Solo el menú con seis jugadores, de tres filas, no deja hueco entre él y el dado. */
    @Test fun haciaAbajoLasVidasSeVenEntreElDadoYUnaHoja() {
        for (s in haciaAbajo.filter { it.centrado }) for (hoja in Hoja.entries - Hoja.EDITOR) {
            if (hoja == Hoja.MENU && s.jugadores == 6) continue
            val r = Reparto(s, 9)
            val tapa = r.hoja(hoja, 13)
            val n = r.numero("40", tapa, dados = true)
            assertTrue("$n con $hoja y ${s.jugadores}", n.y - 0.265f * n.cuerpo >= 225 && n.y + 0.395f * n.cuerpo <= tapa.y && n.cuerpo >= 70)
        }
    }

    @Test fun haciaAbajoLasVidasSeVenSobreCadaHoja() {
        for (s in haciaAbajo) for (hoja in Hoja.entries - Hoja.EDITOR) for (vida in listOf("40", "−100")) {
            val r = Reparto(s, 0)
            val tapa = r.hoja(hoja, 13)
            val n = r.numero(vida, tapa, dados = false)
            val cifras = cifras(s, n, vida)
            assertTrue("$cifras y $hoja de ${s.jugador + 1} de ${s.jugadores}", cifras.abajo <= s.y + tapa.y && n.cuerpo >= 120)
            for (e in listOf(isla(ABAJO, dados = false), microfono(ABAJO))) assertTrue("$cifras bajo $e", !cifras.pisa(e))
        }
    }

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

    /** En el centro del muelle, haya los que haya. Cuando no caben ahí, tan a la derecha como dejan los tres puntos. */
    @Test fun losContadoresVanCentrados() {
        for (s in todos) for (elegidos in 0..9) for (dano in listOf(true, false)) {
            val r = Reparto(s, elegidos, conDano = dano, conImpuesto = dano)
            val caso = "Jugador ${s.jugador + 1} de ${s.jugadores}, ${s.medidas.alto}, $elegidos contadores, daño $dano"
            val c = r.contadores
            // Sin ninguno, el muelle es solo los tres puntos: no hay nada que centrar.
            if (c.ancho == 0f) continue
            val puntos = r.muelle.derecha - r.relleno - r.anchoMenu
            assertTrue("$caso: se sale por la izquierda, $c", c.x >= r.muelle.x + r.relleno - 0.01f)
            assertTrue("$caso: pisa los tres puntos, $c", c.derecha <= puntos - r.hueco + 0.01f)
            val centro = r.muelle.x + r.muelle.ancho / 2
            val topa = puntos - r.hueco - c.derecha < 0.5f
            assertTrue("$caso: $c no está en $centro", topa || kotlin.math.abs(c.x + c.ancho / 2 - centro) < 0.5f)
        }
        reparto(4, 1, 0).run {
            assertEquals("Tres rivales y el impuesto", 330f, contadores.ancho)
            assertEquals(muelle.x + muelle.ancho / 2, contadores.x + contadores.ancho / 2, 0.01f)
        }
        reparto(4, 1, 1).run { assertEquals("Uno más los ensancha hacia los dos lados", 394f, contadores.ancho) }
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
