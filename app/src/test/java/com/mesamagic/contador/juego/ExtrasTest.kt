package com.mesamagic.contador.juego

import com.mesamagic.contador.juego.Contador.COMANDANTE
import com.mesamagic.contador.juego.Contador.COMIDA
import com.mesamagic.contador.juego.Contador.ENERGIA
import com.mesamagic.contador.juego.Contador.EXPERIENCIA
import com.mesamagic.contador.juego.Contador.IMPUESTO
import com.mesamagic.contador.juego.Contador.MANA
import com.mesamagic.contador.juego.Contador.PISTAS
import com.mesamagic.contador.juego.Contador.RADIACION
import com.mesamagic.contador.juego.Contador.TESOROS
import com.mesamagic.contador.juego.Contador.TORMENTA
import com.mesamagic.contador.juego.Contador.VENENO
import com.mesamagic.contador.juego.Formato.BRAWL
import com.mesamagic.contador.juego.Formato.COMMANDER
import com.mesamagic.contador.juego.Formato.LIBRE
import com.mesamagic.contador.juego.Formato.PAUPER
import com.mesamagic.contador.juego.Mana.AZUL
import com.mesamagic.contador.juego.Mana.INCOLORO
import com.mesamagic.contador.juego.Mana.NEGRO
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

/** Los contadores que salen con los tres puntos. */
class ExtrasTest {
    private fun Partida.jugador(i: Int) = estado().jugadores[i]
    private fun Partida.mana(color: Mana, n: Int, jugador: Int = 0) = ajustar(jugador, MANA, n, 0, color.ordinal)

    @Test fun cuales() {
        val todos = listOf(TESOROS, MANA, VENENO, RADIACION, ENERGIA, EXPERIENCIA, PISTAS, COMIDA, TORMENTA)
        assertEquals(listOf(COMANDANTE, IMPUESTO) to todos, COMMANDER.run { fijos to extras })
        assertEquals(COMMANDER.run { fijos to extras }, LIBRE.run { fijos to extras })
        val sinCommander = todos - RADIACION - EXPERIENCIA
        assertEquals(listOf(IMPUESTO) to sinCommander, BRAWL.run { fijos to extras })
        assertEquals(emptyList<Contador>() to sinCommander, PAUPER.run { fijos to extras })
    }

    @Test fun alEmpezarNoHayNinguno() =
        assertEquals(List(4) { emptyList<Contador>() }, mesa().estado().jugadores.map { it.elegidos })

    @Test fun elegidoEmpiezaEnUnoYSoloEnEseJugador() {
        val p = mesa().elegir(1, TESOROS, 0).elegir(1, VENENO, 0)
        assertEquals(listOf(TESOROS, VENENO), p.jugador(1).elegidos)
        assertEquals(listOf(1, 1), listOf(TESOROS, VENENO).map { p.jugador(1).valor(it) })
        assertEquals(emptyList<Contador>(), p.jugador(0).elegidos)
        assertEquals(p, p.elegir(1, TESOROS, 9))
    }

    @Test fun seQuedaACeroYSoloEntoncesSePuedeQuitar() {
        val p = mesa().elegir(0, PISTAS, 0)
        assertEquals(p, p.quitar(0, PISTAS, 1))
        val aCero = p.ajustar(0, PISTAS, -1, 1)
        assertEquals(listOf(PISTAS), aCero.jugador(0).elegidos)
        assertEquals(aCero, aCero.ajustar(0, PISTAS, -1, 2))
        val quitado = aCero.quitar(0, PISTAS, 3)
        assertEquals(emptyList<Contador>(), quitado.jugador(0).elegidos)
        assertEquals(quitado, quitado.quitar(0, PISTAS, 4))
        assertEquals(1, quitado.elegir(0, PISTAS, 5).jugador(0).valor(PISTAS))
    }

    @Test fun deshacerLaEleccionLoQuitaConSuValor() {
        val p = mesa().elegir(0, ENERGIA, 0).ajustar(0, ENERGIA, 2, 0)
        assertEquals(3, p.jugador(0).valor(ENERGIA))
        assertEquals(1, p.deshacer(1).jugador(0).valor(ENERGIA))
        assertEquals(mesa().estado(), p.deshacer(1).deshacer(1).estado())
    }

    /** Las partidas de antes de los tres puntos solo guardaban ajustes. */
    @Test fun ajustarUnoSinElegirTambienLoPone() {
        val p = mesa().ajustar(0, VENENO, 3, 0).ajustar(1, RADIACION, 2, 0).ajustar(0, IMPUESTO, 1, 0)
        assertEquals(listOf(VENENO) to listOf(RADIACION), p.jugador(0).elegidos to p.jugador(1).elegidos)
    }

    @Test fun losQueElFormatoNoTieneSeIgnoran() {
        val p = mesa(f = PAUPER)
        assertEquals(p, p.elegir(0, RADIACION, 0).elegir(0, EXPERIENCIA, 0).elegir(0, IMPUESTO, 0))
        assertEquals(p, p.ajustar(0, RADIACION, 1, 0))
        assertEquals(mesa(), mesa().elegir(0, COMANDANTE, 0))
    }

    @Test fun elVenenoElegidoTambienElimina() =
        assertEquals(Causa.VENENO, mesa().elegir(0, VENENO, 0).ajustar(0, VENENO, 9, 0).jugador(0).causa)

    @Test fun laRadiacionElegidaAvisaEnElTurnoSiguiente() =
        assertEquals(1, mesa().elegir(1, RADIACION, 0).pasarTurno(1).estado().muele)

    @Test fun elManaVaPorColoresYEmpiezaACero() {
        val p = mesa().elegir(0, MANA, 0)
        assertEquals(listOf(MANA) to 0, p.jugador(0).run { elegidos to valor(MANA) })
        val q = p.mana(AZUL, 2).mana(NEGRO, 1).mana(INCOLORO, 4).mana(AZUL, -1)
        assertEquals(listOf(0, 1, 1, 0, 0, 4), q.jugador(0).mana)
        assertEquals(listOf(6, 1, 0), q.jugador(0).run { listOf(valor(MANA), valor(MANA, AZUL.ordinal), valor(MANA, 0)) })
        assertEquals("No baja de 0", q, q.mana(NEGRO, -2))
        assertEquals("Con maná no se quita", q, q.quitar(0, MANA, 9))
    }

    @Test fun elManaNecesitaColor() {
        assertThrows(IllegalArgumentException::class.java) { mesa().ajustar(0, MANA, 1, 0) }
        assertThrows(IllegalArgumentException::class.java) { mesa().ajustar(0, TESOROS, 1, 0, origen = 1) }
    }

    @Test fun vaciarElManaEsUnSoloCambio() {
        val p = mesa().mana(AZUL, 2).mana(NEGRO, 1)
        val vacio = p.vaciarMana(0, 5)
        assertEquals(p.cambios.size + 1, vacio.cambios.size)
        assertEquals(listOf(MANA) to 0, vacio.jugador(0).run { elegidos to valor(MANA) })
        assertEquals(p.estado(), vacio.deshacer(6).estado())
        assertEquals(vacio, vacio.vaciarMana(0, 7))
        assertEquals(p, p.vaciarMana(1, 5))
    }

    @Test fun pasarTurnoVaciaElManaYLaTormentaDeTodos() {
        val p = mesa().mana(AZUL, 2).mana(NEGRO, 3, jugador = 2).elegir(2, TORMENTA, 0).elegir(0, TESOROS, 0)
        val q = p.pasarTurno(9)
        assertEquals(listOf(0, 0, 0), listOf(q.jugador(0).valor(MANA), q.jugador(2).valor(MANA), q.jugador(2).valor(TORMENTA)))
        assertEquals("Siguen en pantalla", listOf(MANA, TORMENTA), q.jugador(2).elegidos)
        assertEquals("Los tesoros no se gastan solos", 1, q.jugador(0).valor(TESOROS))
        assertEquals(p.estado(), q.deshacer(10).estado())
    }

    private fun texto(p: Partida) = p.historial().first().lineas.first().run { listOf(texto, antes, despues) }

    @Test fun textosDelHistorial() {
        val p = mesa().elegir(0, TESOROS, 0)
        assertEquals(listOf("Jugador 1 consigue 1 tesoro", "0", "1"), texto(p))
        assertEquals("Jugador 1 consigue 2 tesoros", texto(p.ajustar(0, TESOROS, 2, 0))[0])
        assertEquals(listOf("Jugador 1 gasta 1 tesoro", "1", "0"), texto(p.ajustar(0, TESOROS, -1, 0)))
        assertEquals(listOf("Jugador 1 deja de contar tesoros", null, null), texto(p.ajustar(0, TESOROS, -1, 0).quitar(0, TESOROS, 0)))
        assertEquals("Jugador 1 recibe 1 de veneno", texto(mesa().elegir(0, VENENO, 0))[0])
        assertEquals("Jugador 1 gasta 3 pistas", texto(mesa().ajustar(0, PISTAS, 5, 0).ajustar(0, PISTAS, -3, 9000))[0])
        assertEquals("Jugador 1 consigue 1 comida", texto(mesa().elegir(0, COMIDA, 0))[0])
        assertEquals("Jugador 1 gana 2 de experiencia", texto(mesa().ajustar(0, EXPERIENCIA, 2, 0))[0])
        assertEquals("Jugador 1 consigue 2 de energía", texto(mesa().ajustar(0, ENERGIA, 2, 0))[0])
        assertEquals("Jugador 1 sube 1 la tormenta", texto(mesa().elegir(0, TORMENTA, 0))[0])
    }

    @Test fun textosDelMana() {
        assertEquals(listOf("Jugador 1 empieza a contar maná flotante", null, null), texto(mesa().elegir(0, MANA, 0)))
        val p = mesa().mana(AZUL, 2).mana(INCOLORO, 1)
        assertEquals(listOf("Jugador 1 añade 1 de maná incoloro", "2", "3"), texto(p))
        assertEquals("Jugador 1 gasta 2 de maná azul", texto(p.ajustar(0, MANA, -2, 9000, AZUL.ordinal))[0])
        assertEquals(listOf("Jugador 1 vacía su maná", "3", "0"), texto(p.vaciarMana(0, 9000)))
    }

    @Test fun losRecursosNoSalenEnElAvisoDeVidas() = assertNull(mesa().elegir(0, TESOROS, 0).ajustar(0, TESOROS, 3, 0).aviso(0, 0))
}
