package com.mesamagic.contador.mesa

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import com.mesamagic.contador.juego.Azar
import com.mesamagic.contador.juego.Contador.COMANDANTE
import com.mesamagic.contador.juego.Contador.VIDA
import com.mesamagic.contador.juego.Formato.PAUPER
import com.mesamagic.contador.juego.ajustar
import com.mesamagic.contador.juego.pasarTurno
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private const val VACIO = "Aún no hay cambios. Cada vida, veneno o daño que toquéis quedará anotado aquí."

class RegistroTest {
    @get:Rule val app = createComposeRule()

    private fun pulsarTexto(texto: String) = app.onNodeWithText(texto).performTouchInput { click() }

    private fun linea(texto: String) = SemanticsMatcher("línea que empieza por «$texto»") {
        it.config.getOrNull(SemanticsProperties.ContentDescription)?.any { d -> d.startsWith(texto) } == true
    }

    @Test fun vacio() {
        app.mesa(partida(4))
        pulsarTexto("Historial")
        app.onNodeWithText(VACIO).assertIsDisplayed()
        pulsarTexto("Volver a la mesa")
        app.onNodeWithText("Pasar turno").assertIsDisplayed()
    }

    @Test fun losTurnosAgrupanSusCambios() {
        app.mesa(partida(4, nombres = listOf("Ana", "Leo")).ajustar(1, VIDA, -3, 0).pasarTurno(9000))
        pulsarTexto("Historial")
        app.onNodeWithText("Ronda 1, turno de Ana").assertIsDisplayed()
        app.onNodeWithText("Ronda 1, turno de Leo").assertIsDisplayed()
        app.onNode(linea("Leo pierde 3 vidas, de 40 a 37")).assertIsDisplayed()
    }

    @Test fun deshacerTachaYNoBorra() {
        app.mesa(partida(4).ajustar(1, VIDA, -3, 0))
        pulsarTexto("Historial")
        app.onNode(linea("Jugador 2 pierde 3 vidas")).assertIsDisplayed()
        pulsarTexto("Deshacer lo último")
        app.onNode(linea("Deshecho: Jugador 2 pierde 3 vidas")).assertIsDisplayed()
        pulsarTexto("Volver a la mesa")
        app.vidas(2, "40")
    }

    @Test fun lasTiradasQuedanApuntadasYNoSeDeshacen() {
        val vm = app.mesa(partida(4).ajustar(1, VIDA, -3, 0))
        vm.tirar(Azar.D20)
        vm.tirar(Azar.D20)
        pulsarTexto("Historial")
        app.onAllNodes(linea("Dado de 20: ")).assertCountEquals(2)
        pulsarTexto("Deshacer lo último")
        app.onNode(linea("Deshecho: Jugador 2 pierde 3 vidas")).assertIsDisplayed()
        app.onAllNodes(linea("Dado de 20: ")).assertCountEquals(2)
    }

    @Test fun matrizDeComandante() {
        app.mesa(partida(4).ajustar(1, COMANDANTE, 12, 0, origen = 3))
        pulsarTexto("Historial")
        app.onNodeWithContentDescription("Jugador 2 recibe de Jugador 4: 12").assertIsDisplayed()
        app.onNodeWithContentDescription("Jugador 4 recibe de Jugador 2: 0").assertIsDisplayed()
    }

    @Test fun sinMatrizEnPauper() {
        app.mesa(partida(2, PAUPER))
        app.tocarEn(app.onNodeWithText("Historial"))
        app.onNodeWithText("Volver a la mesa").assertIsDisplayed()
        app.onAllNodesWithText("Daño de comandante").assertCountEquals(0)
    }

    @Test fun girarAlOtroLado() {
        app.mesa(partida(4).ajustar(1, VIDA, -3, 0))
        pulsarTexto("Historial")
        pulsarTexto("Girar al otro lado")
        app.waitForIdle()
        val lienzo = app.onNodeWithTag("lienzo").fetchSemanticsNode().boundsInRoot
        fun tocar(texto: String): Offset {
            val sitio = app.onNodeWithText(texto).fetchSemanticsNode().boundsInRoot.center - lienzo.topLeft
            app.enMesa { click(sitio) }
            return sitio
        }
        val deshacer = tocar("Deshacer lo último")
        assertTrue("$deshacer", deshacer.y > lienzo.height * 0.8f)
        app.onNode(linea("Deshecho: Jugador 2 pierde 3 vidas")).assertIsDisplayed()
        tocar("Volver a la mesa")
        app.vidas(2, "40")
    }

    @Test fun quinientosCambios() {
        var p = partida(4)
        repeat(500) { p = p.ajustar(it % 4, VIDA, if (it == 0) 7 else -1, it * 10_000L) }
        app.mesa(p)
        pulsarTexto("Historial")
        val primera = linea("Jugador 1 gana 7 vidas, de 40 a 47")
        app.onNode(primera).assertDoesNotExist()
        app.onNodeWithTag("registro").performScrollToNode(primera)
        app.onNode(primera).assertIsDisplayed()
    }
}
