package com.mesamagic.contador.juego

import com.mesamagic.contador.juego.Contador.VIDA
import com.mesamagic.contador.juego.Titulo.INICIATIVA
import com.mesamagic.contador.juego.Titulo.MONARCA
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TitulosTest {
    private fun Partida.titulo(cual: Titulo) = estado().titulos[cual]
    private fun Partida.cae(jugador: Int, hora: Long = 0) = ajustar(jugador, VIDA, -40, hora)

    @Test fun alEmpezarNoLosTieneNadie() {
        assertEquals(emptyMap<Titulo, Int>(), mesa().estado().titulos)
        assertNull(mesa().estado().momento)
    }

    @Test fun cadaUnoVaPorSuCuenta() {
        val p = mesa().tomar(1, MONARCA, 0).tomar(2, INICIATIVA, 1).tomar(3, MONARCA, 2)
        assertEquals(mapOf(MONARCA to 3, INICIATIVA to 2), p.estado().titulos)
        assertEquals(1, p.deshacer(3).titulo(MONARCA))
        assertNull(p.deshacer(3).deshacer(4).deshacer(5).titulo(MONARCA))
    }

    @Test fun tomarloDeNuevoOEliminadoNoCambiaNada() {
        val p = mesa().tomar(1, MONARCA, 0).cae(2)
        assertEquals(p, p.tomar(1, MONARCA, 1))
        assertEquals(p, p.tomar(2, MONARCA, 1))
    }

    @Test fun siCaePasaAQuienTieneElTurno() {
        val p = mesa().pasarTurno(0).tomar(3, MONARCA, 1).tomar(3, INICIATIVA, 2)
        assertEquals(mapOf(MONARCA to 1, INICIATIVA to 1), p.cae(3).estado().titulos)
        assertEquals("También si se rinde", 1, p.marcar(3, Marca.SALE, 3).titulo(MONARCA))
    }

    @Test fun siCaeEnSuTurnoPasaAlSiguienteEnJuego() {
        val p = mesa().tomar(0, MONARCA, 0).cae(1)
        assertEquals(2, p.cae(0).titulo(MONARCA))
        assertEquals("El turno sigue siendo de quien ha caído", 3, p.cae(0).cae(2).titulo(MONARCA))
    }

    /** Caen a la vez quien la tiene y quien tiene el turno. */
    @Test fun siCaenVariosALaVezPasaAAlguienQueSigue() {
        val p = mesa().ajustar(0, VIDA, -39, 0).ajustar(1, VIDA, -39, 0).tomar(1, MONARCA, 1)
        assertEquals(2, p.quitarACadaRival(3, 1, Gana.NADA, 2).marcar(0, Marca.SALE, 3).titulo(MONARCA))
    }

    @Test fun siVuelveAContarLaRecupera() {
        val p = mesa().tomar(2, MONARCA, 0)
        assertEquals(0, p.cae(2, 100).titulo(MONARCA))
        assertEquals("Se corrige", 2, p.cae(2, 100).ajustar(2, VIDA, 10, 90_000).titulo(MONARCA))
        assertEquals("Ángel de platino", 2, p.cae(2, 100).marcar(2, Marca.SIGUE, 200).titulo(MONARCA))
        assertEquals("Se deshace", 2, p.cae(2, 100).deshacer(200).titulo(MONARCA))
    }

    @Test fun siOtroLaTomoDespuesNoLaRecupera() {
        val p = mesa().tomar(2, MONARCA, 0).cae(2).tomar(3, MONARCA, 5).marcar(2, Marca.SIGUE, 6)
        assertEquals(3, p.titulo(MONARCA))
    }

    @Test fun siNoQuedaNadieNoLaTieneNadie() {
        val p = mesa(2).tomar(1, MONARCA, 0).cae(0).cae(1)
        assertNull(p.titulo(MONARCA))
        assertEquals(0, p.marcar(0, Marca.SIGUE, 5).titulo(MONARCA))
    }

    @Test fun primeroEsDeDiaYLuegoAlterna() {
        val p = mesa().cambiarMomento(0)
        assertEquals(Momento.DIA, p.estado().momento)
        assertEquals(Momento.NOCHE, p.cambiarMomento(1).estado().momento)
        assertEquals(Momento.DIA, p.cambiarMomento(1).cambiarMomento(2).estado().momento)
        assertEquals("No cambia al pasar turno", Momento.NOCHE, p.cambiarMomento(1).pasarTurno(2).estado().momento)
        assertNull(p.deshacer(1).estado().momento)
    }

    @Test fun textosDelHistorial() {
        val config = mesa(3).config.copy(jugadores = listOf(Jugador(), Jugador(), Jugador("Leo")))
        val p = Partida(config).tomar(2, MONARCA, 0).tomar(2, INICIATIVA, 1).cambiarMomento(2).cambiarMomento(3)
        val lineas = p.historial().single().lineas
        assertEquals(
            listOf("Se hace de noche", "Se hace de día", "Leo toma la iniciativa", "Leo es monarca"),
            lineas.map { it.texto },
        )
        for (l in lineas) assertNull(l.antes)
    }
}
