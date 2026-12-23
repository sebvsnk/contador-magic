package com.mesamagic.contador.mesa

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.mesamagic.contador.juego.Contador.MANA
import com.mesamagic.contador.juego.Contador.VENENO
import com.mesamagic.contador.juego.Contador.VIDA
import com.mesamagic.contador.juego.Formato.PAUPER
import com.mesamagic.contador.juego.Mana
import com.mesamagic.contador.juego.Partida
import com.mesamagic.contador.juego.ajustar
import com.mesamagic.contador.juego.elegir
import com.mesamagic.contador.juego.estado
import com.mesamagic.contador.juego.extras
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Los contadores de los tres puntos. */
class ExtrasTest {
    @get:Rule val app = createComposeRule()

    private fun nodo(descripcion: String) = app.onNodeWithContentDescription(descripcion)
    private fun noEsta(descripcion: String) = nodo(descripcion).assertDoesNotExist()
    private fun tocarTexto(texto: String) = app.tocarEn(app.onNodeWithText(texto))

    @Test fun elElegidoSeQuedaSoloEnSuPanel() {
        app.mesa(partida(4))
        app.elegir("Tesoros", "Jugador 2")
        app.tocarEn("Añadir uno")
        tocarTexto("Listo")
        nodo("Tesoros de Jugador 2: 2").assertIsDisplayed()
        noEsta("Tesoros de Jugador 1: 0")
        app.tocarEn("Más contadores para Jugador 2")
        nodo("Tesoros para Jugador 2: 2").assertIsSelected()
        nodo("Veneno para Jugador 2").assertIsDisplayed()
    }

    @Test fun aCeroSigueHastaQueSeQuita() {
        app.mesa(partida(4))
        app.elegir("Energía", "Jugador 3")
        app.tocarEn("Quitar uno")
        noEsta("Quitar uno")
        tocarTexto("Listo")
        nodo("Energía de Jugador 3: 0").assertIsDisplayed()
        app.tocarEn("Energía de Jugador 3: 0")
        tocarTexto("Quitar")
        noEsta("Energía de Jugador 3: 0")
        app.onNodeWithText("Listo").assertDoesNotExist()
    }

    @Test fun elImpuestoNoSeQuita() {
        app.mesa(partida(4))
        app.tocarEn("Impuesto de comandante de Jugador 1: 0")
        nodo("Quitar uno").assertIsDisplayed()
        app.onNodeWithText("Quitar").assertDoesNotExist()
    }

    @Test fun elManaSeCuentaPorColores() {
        val vm = app.mesa(partida(4))
        app.elegir("Maná flotante", "Jugador 4")
        repeat(2) { app.tocarEn("Añadir maná azul: $it") }
        app.tocarEn("Añadir maná negro: 0")
        app.tocarEn("Gastar maná rojo")
        tocarTexto("Listo")
        nodo("Maná flotante de Jugador 4: 3").assertIsDisplayed()
        assertEquals(listOf(0, 2, 1, 0, 0, 0), vm.ui.value.partida!!.estado().jugadores[3].mana)
        app.tocarEn("Maná flotante de Jugador 4: 3")
        app.tocarEn("Gastar maná azul")
        tocarTexto("Vaciar")
        nodo("Añadir maná azul: 0").assertIsDisplayed()
        tocarTexto("Quitar")
        noEsta("Maná flotante de Jugador 4: 0")
    }

    @Test fun pasarTurnoVaciaElManaYDeshacerLoDevuelve() {
        app.mesa(partida(2).ajustar(1, MANA, 3, 0, Mana.VERDE.ordinal))
        nodo("Maná flotante de Jugador 2: 3").assertIsDisplayed()
        tocarTexto("Pasar turno")
        nodo("Maná flotante de Jugador 2: 0").assertIsDisplayed()
        tocarTexto("Deshacer")
        nodo("Maná flotante de Jugador 2: 3").assertIsDisplayed()
    }

    @Test fun deshacerConLaTiraAbiertaNoLoTraeDeVuelta() {
        val vm = app.mesa(partida(4))
        app.elegir("Veneno", "Jugador 1")
        vm.deshacer()
        app.waitForIdle()
        tocarTexto("Listo")
        noEsta("Veneno de Jugador 1: 0")
        noEsta("Veneno de Jugador 1: 1")
    }

    private fun Partida.conTodos() = config.jugadores.indices.fold(this) { p, i ->
        p.config.formato.extras.fold(p) { q, c ->
            if (c == VENENO) q.elegir(i, c, 0) else q.ajustar(i, c, 12, 0, Mana.AZUL.ordinal.takeIf { c == MANA })
        }
    }

    private fun caja(descripcion: String): Rect = nodo(descripcion).fetchSemanticsNode().boundsInRoot

    /** Los nodos de contadores de un jugador, tal como se ven. */
    private fun fichas(jugador: Int): List<Rect> = app.onAllNodes(
        SemanticsMatcher("contadores de $jugador") { n ->
            n.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().any {
                (" de Jugador $jugador: " in it && !it.startsWith("Daño")) || " a Jugador $jugador: " in it ||
                    it == "Más contadores para Jugador $jugador"
            }
        },
    ).fetchSemanticsNodes().map { it.boundsInRoot }

    private fun comprobar(p: Partida, visibles: Int) {
        app.mesa(p.conTodos())
        val n = p.config.jugadores.size
        for (i in 1..n) {
            val panel = app.onNodeWithContentDescription("Jugador $i").fetchSemanticsNode().boundsInRoot
            val cajas = fichas(i)
            assertEquals("Jugador $i", visibles, cajas.size)
            for (c in cajas) assertTrue("$c en $panel", c.left >= panel.left && c.right <= panel.right && c.top >= panel.top && c.bottom <= panel.bottom)
            cajas.forEachIndexed { a, uno ->
                for (otro in cajas.drop(a + 1)) assertFalse("$uno y $otro de $i", uno.deflate(1f).overlaps(otro.deflate(1f)))
            }
        }
        // El menú los tiene todos, con su valor, y ningún nombre se sale de su casilla.
        app.tocarEn("Más contadores para Jugador 1")
        val faltan = p.config.formato.extras.map { "${it.titulo} para Jugador 1: ${if (it == VENENO) 1 else 12}" }.toMutableList()
        fun tachar() = faltan.removeAll { app.onAllNodesWithContentDescription(it).fetchSemanticsNodes().size == 1 }
        app.waitForIdle()
        tachar()
        if (n > 2) app.tocarEn("Más opciones para Jugador 1")
        app.waitForIdle()
        tachar()
        assertEquals(emptyList<String>(), faltan)
    }

    // Daño de los rivales, impuesto, los elegidos que caben y los tres puntos.
    @Test fun todosElegidosConSeis() = comprobar(partida(6), visibles = 5 + 1 + 3 + 1)
    @Test fun todosElegidosConCuatro() = comprobar(partida(4), visibles = 3 + 1 + 4 + 1)
    @Test fun todosElegidosConDos() = comprobar(partida(2), visibles = 1 + 1 + 9 + 1)
    @Test fun todosElegidosEnPauperConSeis() = comprobar(partida(6, PAUPER), visibles = 7 + 1)

    @Test fun losNombresDelMenuCabenConSeis() {
        app.mesa(partida(6))
        nombresEnteros()
    }

    @Test fun losNombresDelMenuCabenConDos() {
        app.mesa(partida(2))
        nombresEnteros()
        app.tocarEn(app.onNodeWithText("Cerrar"))
        app.tocarEn("Girar la mesa")
        nombresEnteros()
    }

    private val menu = SemanticsMatcher("casillas del menú") { n ->
        val que = n.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().singleOrNull().orEmpty()
        (que.endsWith(" para Jugador 1") && !que.startsWith("Más contadores")) || que == "Día y noche" || que == "Volver"
    }

    /** Todas las opciones salen una vez, con su nombre entero. */
    private fun nombresEnteros() {
        val vistas = mutableListOf<String>()
        fun repasar() {
            app.waitForIdle()
            for (casilla in app.onAllNodes(menu, useUnmergedTree = true).fetchSemanticsNodes()) {
                val texto = casilla.children.single { SemanticsProperties.Text in it.config }
                vistas += casilla.config[SemanticsProperties.ContentDescription].single().removeSuffix(" para Jugador 1")
                texto.seLeeEntero()
                assertTrue("${vistas.last()} se sale", texto.boundsInRoot.run { left >= casilla.boundsInRoot.left && right <= casilla.boundsInRoot.right })
            }
        }
        app.tocarEn("Más contadores para Jugador 1")
        repasar()
        val opciones = Opcion.entries.map { it.titulo }
        if ("Más opciones" in vistas) {
            app.tocarEn("Más opciones para Jugador 1")
            repasar()
            assertEquals((opciones + "Más opciones" + "Volver").sorted(), vistas.sorted())
            app.tocarEn("Volver")
            nodo("Tesoros para Jugador 1").assertIsDisplayed()
        } else assertEquals(opciones.sorted(), vistas.sorted())
    }

    @Test fun quienEstaEliminadoNoTomaNiQuitaVidas() {
        app.mesa(partida(4).ajustar(0, VIDA, -40, 0))
        app.tocarEn("Más contadores para Jugador 1")
        fun sinEllas() = listOf("Monarca", "Iniciativa", "A cada rival").forEach { noEsta("$it para Jugador 1") }
        nodo("Día y noche").assertIsDisplayed()
        sinEllas()
        app.tocarEn("Más opciones para Jugador 1")
        nodo("Tormenta para Jugador 1").assertIsDisplayed()
        sinEllas()
    }
}
