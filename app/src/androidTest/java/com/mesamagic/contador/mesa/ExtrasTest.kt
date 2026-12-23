package com.mesamagic.contador.mesa

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.mesamagic.contador.ANCHO
import com.mesamagic.contador.juego.Contador.MANA
import com.mesamagic.contador.juego.Contador.VENENO
import com.mesamagic.contador.juego.Contador.VIDA
import com.mesamagic.contador.juego.Formato.PAUPER
import com.mesamagic.contador.juego.Mana
import com.mesamagic.contador.juego.Partida
import com.mesamagic.contador.juego.Titulo
import com.mesamagic.contador.juego.ajustar
import com.mesamagic.contador.juego.elegir
import com.mesamagic.contador.juego.estado
import com.mesamagic.contador.juego.extras
import com.mesamagic.contador.juego.tomar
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
        app.tocarEn("Deshacer")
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

    private fun cajas(que: (String) -> Boolean): List<Rect> = app.onAllNodes(
        SemanticsMatcher("cajas") { n -> n.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().any(que) },
    ).fetchSemanticsNodes().map { it.boundsInRoot }

    /** Los contadores de un jugador, tal como se ven. */
    private fun fichas(jugador: Int) = cajas {
        (" de Jugador $jugador: " in it && !it.startsWith("Daño")) || it == "Más contadores para Jugador $jugador" ||
            (" a Jugador $jugador: " in it && !it.startsWith("Pasar"))
    }

    /** Su nombre y las marcas que lleva al lado. */
    private fun nombreYMarcas(jugador: Int) = cajas {
        it.startsWith("Nombre de Jugador $jugador") || it.startsWith("Jugador $jugador tiene") || it.startsWith("Pasar a Jugador $jugador:")
    }

    private fun comprobar(p: Partida, visibles: Int, girada: Boolean = false) {
        app.mesa(p.conTodos())
        if (girada) app.girarLaMesa()
        app.waitForIdle()
        val n = p.config.jugadores.size
        for (i in 1..n) {
            val panel = app.onNodeWithContentDescription("Jugador $i").fetchSemanticsNode().boundsInRoot
            val fichas = fichas(i)
            assertEquals("Jugador $i", visibles, fichas.size)
            val cajas = fichas + nombreYMarcas(i)
            val unidad = ANCHO / app.onNodeWithTag("lienzo").fetchSemanticsNode().boundsInRoot.width
            for (c in cajas) assertTrue("Se acierta con el dedo: $c", c.width * unidad > 38.5f && c.height * unidad > 38.5f)
            for (c in cajas) assertTrue("$c en $panel", c.left >= panel.left && c.right <= panel.right && c.top >= panel.top && c.bottom <= panel.bottom)
            cajas.forEachIndexed { a, uno ->
                for (otro in cajas.drop(a + 1)) assertFalse("$uno y $otro de $i", uno.deflate(1f).overlaps(otro.deflate(1f)))
            }
        }
        // El menú los tiene todos, con su valor.
        app.tocarEn("Más contadores para Jugador 1")
        for (e in p.config.formato.extras) nodo("${e.titulo} para Jugador 1: ${if (e == VENENO) 1 else 12}").assertIsDisplayed()
    }

    private fun Partida.conMarcas() = tomar(0, Titulo.MONARCA, 0).tomar(1, Titulo.INICIATIVA, 0)

    // Daño de los rivales, impuesto, todos los elegidos y los tres puntos.
    @Test fun todosElegidosConSeis() = comprobar(partida(6), visibles = 5 + 1 + 9 + 1)
    @Test fun todosElegidosYLasDosMarcasConSeis() = comprobar(partida(6).conMarcas(), visibles = 5 + 1 + 9 + 1)
    @Test fun todosElegidosYLasDosMarcasConCinco() = comprobar(partida(5).conMarcas(), visibles = 4 + 1 + 9 + 1)
    @Test fun todosElegidosConCuatro() = comprobar(partida(4).conMarcas(), visibles = 3 + 1 + 9 + 1)
    @Test fun todosElegidosConDos() = comprobar(partida(2), visibles = 1 + 1 + 9 + 1)
    @Test fun todosElegidosYLasDosMarcasConSeisHaciaAbajo() = comprobar(partida(6).conMarcas(), visibles = 5 + 1 + 9 + 1, girada = true)
    @Test fun todosElegidosYLasDosMarcasConTresHaciaAbajo() = comprobar(partida(3).conMarcas(), visibles = 2 + 1 + 9 + 1, girada = true)
    @Test fun todosElegidosEnPauperConSeis() = comprobar(partida(6, PAUPER), visibles = 7 + 1)

    @Test fun losNombresDelMenuCabenConSeis() {
        app.mesa(partida(6))
        nombresEnteros()
        app.tocarEn(app.onNodeWithText("Cerrar"))
        app.girarLaMesa()
        nombresEnteros()
    }

    @Test fun losNombresDelMenuCabenConDos() {
        app.mesa(partida(2))
        nombresEnteros()
        app.tocarEn(app.onNodeWithText("Cerrar"))
        app.girarLaMesa()
        nombresEnteros()
    }

    private val menu = SemanticsMatcher("casillas del menú") { n ->
        val que = n.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().singleOrNull().orEmpty()
        (que.endsWith(" para Jugador 1") && !que.startsWith("Más contadores")) || que == "Día y noche"
    }

    /** Todas las opciones salen una vez, con su nombre entero. */
    private fun nombresEnteros() {
        val vistas = mutableListOf<String>()
        app.tocarEn("Más contadores para Jugador 1")
        app.waitForIdle()
        for (casilla in app.onAllNodes(menu, useUnmergedTree = true).fetchSemanticsNodes()) {
            val texto = casilla.children.single { SemanticsProperties.Text in it.config }
            vistas += casilla.config[SemanticsProperties.ContentDescription].single().removeSuffix(" para Jugador 1")
            texto.seLeeEntero()
            assertTrue("${vistas.last()} se sale", texto.boundsInRoot.run { left >= casilla.boundsInRoot.left && right <= casilla.boundsInRoot.right })
        }
        assertEquals(Opcion.entries.map { it.titulo }.sorted(), vistas.sorted())
    }

    @Test fun quienEstaEliminadoNoTomaNiQuitaVidas() {
        app.mesa(partida(4).ajustar(0, VIDA, -40, 0))
        app.tocarEn("Más contadores para Jugador 1")
        for (que in listOf("Día y noche", "Tormenta para Jugador 1")) nodo(que).assertIsDisplayed()
        for (que in listOf("Monarca", "Iniciativa", "A cada rival")) noEsta("$que para Jugador 1")
    }
}
