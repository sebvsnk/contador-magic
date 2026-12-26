package com.mesamagic.contador.mesa

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.mesamagic.contador.juego.Contador.COMANDANTE
import com.mesamagic.contador.juego.Contador.MANA
import com.mesamagic.contador.juego.Contador.VIDA
import com.mesamagic.contador.juego.Formato.LIBRE
import com.mesamagic.contador.juego.Mana
import com.mesamagic.contador.juego.Marca
import com.mesamagic.contador.juego.Titulo.INICIATIVA
import com.mesamagic.contador.juego.Titulo.MONARCA
import com.mesamagic.contador.juego.ajustar
import com.mesamagic.contador.juego.estado
import com.mesamagic.contador.juego.extras
import com.mesamagic.contador.juego.tomar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** La mesa de tres a seis con todos en una sola fila. Las posiciones van en unidades de la maqueta: 1280 × 800. */
class FilaTest {
    @get:Rule val app = createComposeRule()

    private fun enFila() = repeat(2) { app.girarLaMesa() }
    private fun caja(tag: String) = app.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    @Test fun deIzquierdaADerechaPorOrden() {
        val vm = app.mesa(partida(3))
        enFila()
        app.waitForIdle()
        assertTrue(vm.ui.value.run { haciaAbajo && enUnaFila })
        val vidas = (1..3).map { caja("vida$it").center }
        assertEquals(vidas.map { it.x }.sorted(), vidas.map { it.x })
        assertEquals("A la misma altura", 1, vidas.map { it.y }.distinct().size)
        app.toque(80, 250)
        app.vidas(1, "39")
        app.toque(350, 250)
        app.toque(350, 250)
        app.vidas(1, "41")
        app.toque(500, 250)
        app.vidas(2, "39")
        app.toque(1230, 250)
        app.vidas(3, "41")
        app.girarLaMesa()
        app.waitForIdle()
        assertFalse(vm.ui.value.run { haciaAbajo || enUnaFila })
    }

    /** Todos los contadores a la vez, los dos títulos y seis jugadores: es cuando menos sitio hay. */
    @Test fun enElMasEstrechoSeVenTodosLosContadores() {
        val p = LIBRE.extras.fold(partida(6, LIBRE)) { p, c -> if (c == MANA) p else p.ajustar(2, c, 2, 0) }
        app.mesa(p.tomar(2, MONARCA, 0).tomar(2, INICIATIVA, 0))
        enFila()
        for (c in LIBRE.extras - MANA) app.onNodeWithContentDescription("${c.titulo} de Jugador 3: 2").assertIsDisplayed()
        app.tocarEn("${(LIBRE.extras - MANA).last().titulo} de Jugador 3: 2")
        app.tocarEn("Añadir uno")
        app.tocarEn(app.onNodeWithText("Listo"))
        app.onNodeWithContentDescription("${(LIBRE.extras - MANA).last().titulo} de Jugador 3: 3").assertIsDisplayed()
    }

    @Test fun enElMasEstrechoSePuedeTodo() {
        val vm = app.mesa(partida(6))
        fun ellos() = vm.ui.value.partida!!.estado().jugadores
        enFila()
        app.tocarEn("Daño de comandante de Jugador 1 a Jugador 6: 0")
        repeat(3) { app.tocarEn("Añadir uno") }
        app.tocarEn("Quitar uno")
        app.tocarEn(app.onNodeWithText("Listo"))
        assertEquals(2 to 38, ellos()[5].run { valor(COMANDANTE, 0) to vida })
        app.elegir("Maná flotante", "Jugador 2")
        app.tocarEn("Añadir maná azul: 0")
        app.tocarEn(app.onNodeWithText("Listo"))
        assertEquals(1, ellos()[1].mana[Mana.AZUL.ordinal])
        app.elegir("A cada rival", "Jugador 4")
        app.tocarEn("Uno más")
        app.tocarEn(app.onNodeWithText("Aplicar"))
        assertEquals(38, ellos()[0].vida)
    }

    /** Las hojas de los paneles estrechos: nada sale cortado. */
    @Test fun enLasHojasSeLeeTodo() {
        app.mesa(partida(6))
        enFila()
        fun seLee(vararg textos: String) = textos.forEach {
            app.onAllNodes(hasText(it), useUnmergedTree = true).fetchSemanticsNodes().apply { assertFalse(it, isEmpty()) }.forEach { n -> n.seLeeEntero() }
        }
        app.tocarEn("Daño de comandante de Jugador 1 a Jugador 6: 0")
        seLee("De Jugador 1", "Listo")
        app.tocarEn(app.onNodeWithText("Listo"))
        app.elegir("Experiencia", "Jugador 6")
        app.tocarEn("Quitar uno")
        seLee("Experiencia", "Quitar", "Listo")
        app.tocarEn(app.onNodeWithText("Quitar"))
        app.elegir("A cada rival", "Jugador 6")
        seLee("Cada rival pierde", "Tú ganas", "Cancelar", "Aplicar")
        app.tocarEn(app.onNodeWithText("Cancelar"))
        app.elegir("Maná flotante", "Jugador 6")
        seLee("Quitar", "Listo")
        app.tocarEn(app.onNodeWithText("Listo"))
        app.tocarEn("Nombre de Jugador 6", mantener = true)
        seLee("Sale de la partida", "Cerrar")
    }

    @Test fun laPreguntaCabeEnTodosLosTamanos() {
        val vm = app.mesa(partida(6).ajustar(2, VIDA, -40, 0).ajustar(4, VIDA, -45, 0))
        enFila()
        for (texto in listOf("Sigue en juego", "Ha perdido")) {
            val nodos = app.onAllNodes(hasText(texto), useUnmergedTree = true).fetchSemanticsNodes()
            assertEquals(2, nodos.size)
            nodos.forEach { it.seLeeEntero() }
        }
        app.pierde("Jugador 3")
        app.tocarEn("Jugador 5 sigue en juego")
        assertEquals(listOf(Marca.PIERDE, Marca.SIGUE), vm.ui.value.partida!!.estado().jugadores.run { listOf(this[2].marca, this[4].marca) })
    }

    @Test fun elDadoNoTapaLasVidasDeNadie() {
        app.mesa(partida(5))
        enFila()
        app.tocarEn("Moneda y dados")
        app.tocarEn("Lanzar un dado de 20")
        app.waitForIdle()
        val letrero = app.onAllNodesWithTag("letrero").fetchSemanticsNodes().single().boundsInRoot
        for (i in 1..5) assertFalse("Las vidas de $i", letrero.overlaps(app.tinta("vida$i")))
    }
}
