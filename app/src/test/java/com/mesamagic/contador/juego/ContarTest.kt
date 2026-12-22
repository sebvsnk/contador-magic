package com.mesamagic.contador.juego

import com.mesamagic.contador.juego.Contador.COMANDANTE
import com.mesamagic.contador.juego.Contador.IMPUESTO
import com.mesamagic.contador.juego.Contador.RADIACION
import com.mesamagic.contador.juego.Contador.VENENO
import com.mesamagic.contador.juego.Contador.VIDA
import com.mesamagic.contador.juego.Formato.BRAWL
import com.mesamagic.contador.juego.Formato.COMMANDER
import com.mesamagic.contador.juego.Formato.PAUPER
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContarTest {
    @Test fun vidasPorFormato() {
        assertEquals(listOf(40, 30, 20, 20, 20, 30), Formato.entries.map { it.vidasIniciales(4) })
        assertEquals(25, BRAWL.vidasIniciales(2))
    }

    @Test fun contadoresPorFormato() {
        assertEquals(listOf(COMANDANTE, VENENO, RADIACION, IMPUESTO), COMMANDER.contadores)
        assertEquals(listOf(VENENO, IMPUESTO), BRAWL.contadores)
        assertEquals(listOf(VENENO), PAUPER.contadores)
    }

    @Test fun toquesSeguidosSonUnCambio() {
        val p = mesa().ajustar(0, VIDA, -1, 1000).ajustar(0, VIDA, -1, 3499)
        assertEquals(1, p.cambios.size)
        assertEquals(38, p.estado().jugadores[0].vida)
    }

    @Test fun aLosDosSegundosYMedioEsOtroCambio() =
        assertEquals(2, mesa().ajustar(0, VIDA, -1, 1000).ajustar(0, VIDA, -1, 3500).cambios.size)

    @Test fun otroJugadorNoSeparaYElGrupoPasaAlFinal() {
        val p = mesa().ajustar(0, VIDA, -1, 1000).ajustar(1, VIDA, -1, 1500).ajustar(0, VIDA, -1, 2000)
        assertEquals(listOf(1 to -1, 0 to -2), p.cambios.map { (it as Ajuste).jugador to it.cantidad })
    }

    @Test fun sumarYRestarSeguidoNoDejaCambio() =
        assertTrue(mesa().ajustar(0, VIDA, 1, 1000).ajustar(0, VIDA, -1, 1200).cambios.isEmpty())

    @Test fun unRelojQueRetrocedeNoAgrupa() =
        assertEquals(2, mesa().ajustar(0, VIDA, -1, 5000).ajustar(0, VIDA, -1, 1000).cambios.size)

    @Test fun lasVidasBajanDeCeroYElVenenoNo() {
        assertEquals(-5, mesa().ajustar(0, VIDA, -45, 0).estado().jugadores[0].vida)
        assertEquals(mesa(), mesa().ajustar(0, VENENO, -1, 0))
    }

    @Test fun elDanoDeComandanteRestaVidasYAlCorregirLasDevuelve() {
        val p = mesa().ajustar(1, COMANDANTE, 6, 0, origen = 3)
        assertEquals(34, p.estado().jugadores[1].vida)
        assertEquals(6, p.estado().jugadores[1].dano[3])
        assertEquals(36, p.ajustar(1, COMANDANTE, -2, 9000, origen = 3).estado().jugadores[1].vida)
    }

    @Test fun comandantesDistintosNoSeAgrupan() =
        assertEquals(2, mesa().ajustar(0, COMANDANTE, 1, 0, 1).ajustar(0, COMANDANTE, 1, 100, 2).cambios.size)

    @Test fun unContadorQueElFormatoNoTieneSeIgnora() =
        assertEquals(mesa(f = BRAWL), mesa(f = BRAWL).ajustar(0, COMANDANTE, 5, 0, 1))

    @Test fun grietas() = assertEquals(
        listOf(0, 1, 1, 2, 2),
        listOf(-27, -28, -33, -34, -40).map { mesa().ajustar(0, VIDA, it, 0).estado().jugadores[0].grieta },
    )
}
