package com.mesamagic.contador.mesa

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import com.mesamagic.contador.juego.Contador.COMANDANTE
import com.mesamagic.contador.juego.Contador.RADIACION
import com.mesamagic.contador.juego.Contador.VENENO
import com.mesamagic.contador.juego.Contador.VIDA
import com.mesamagic.contador.juego.Formato.PAUPER
import com.mesamagic.contador.juego.ajustar
import com.mesamagic.contador.juego.estado
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class FichasTest {
    @get:Rule val app = createComposeRule()

    private fun ver(descripcion: String) = app.onNodeWithContentDescription(descripcion).assertIsDisplayed()
    private fun noEsta(descripcion: String) = app.onNodeWithContentDescription(descripcion).assertDoesNotExist()
    private fun texto(texto: String) = app.onNodeWithText(texto)
    private fun pulsarTexto(texto: String) = texto(texto).performTouchInput { click() }

    @Test fun veneno() {
        app.mesa(partida())
        noEsta("Veneno de Jugador 1: 0")
        app.elegir("Veneno", "Jugador 1")
        app.pulsar("Añadir uno")
        pulsarTexto("Listo")
        ver("Veneno de Jugador 1: 2")
        noEsta("Añadir uno")
    }

    @Test fun danoDeComandante() {
        app.mesa(partida())
        app.pulsar("Daño de comandante de Jugador 2 a Jugador 1: 0")
        app.pulsar("Añadir uno")
        app.vidas(1, "39")
        texto("De Jugador 2").assertIsDisplayed()
        app.pulsar("Quitar uno")
        app.vidas(1, "40")
    }

    @Test fun impuesto() {
        app.mesa(partida())
        app.pulsar("Impuesto de comandante de Jugador 1: 0")
        app.pulsar("Añadir uno")
        pulsarTexto("Listo")
        ver("Impuesto de comandante de Jugador 1: 2")
    }

    @Test fun cadaFormatoEnsenaSusContadores() {
        app.mesa(partida(3, PAUPER))
        app.tocarEn("Más contadores para Jugador 1")
        ver("Veneno para Jugador 1")
        noEsta("Radiación para Jugador 1")
        texto("Cerrar").assertIsDisplayed()
        pulsarTexto("Cerrar")
        noEsta("Impuesto de comandante de Jugador 1: 0")
        noEsta("Daño de comandante de Jugador 2 a Jugador 1: 0")
        texto("Daño de comandante").assertDoesNotExist()
    }

    @Test fun noSeMuelenMasDeLasQueHay() {
        app.mesa(partida().ajustar(1, RADIACION, 3, 0))
        app.tocarEn("Radiación de Jugador 2: 3")
        pulsarTexto("Muele 3 por radiación")
        texto("¿Cuántas no eran tierra?").assertIsDisplayed()
        app.onNodeWithTag("molidas").assertTextEquals("0")
        repeat(4) { app.pulsar("Añadir uno") }
        app.onNodeWithTag("molidas").assertTextEquals("3")
        app.pulsar("Quitar uno")
        pulsarTexto("Listo")
        app.vidas(2, "38")
        ver("Radiación de Jugador 2: 1")
        texto("Muele 1 por radiación").assertDoesNotExist()
    }

    @Test fun loQueHaceOtroNoDesviaLosToques() {
        val vm = app.mesa(partida())
        app.tocarEn("Daño de comandante de Jugador 2 a Jugador 1: 0")
        app.waitForIdle()
        val mas = app.onNodeWithContentDescription("Añadir uno").fetchSemanticsNode().boundsInRoot.center -
            app.onNodeWithTag("lienzo").fetchSemanticsNode().boundsInRoot.topLeft
        app.enMesa { click(mas) }
        vm.tocar(1, VIDA, -1)
        app.waitForIdle()
        repeat(2) { app.enMesa { click(mas) } }
        app.waitForIdle()
        val jugador = vm.ui.value.partida!!.estado().jugadores[0]
        assertEquals("daño y veneno", 3 to 0, jugador.dano[1] to jugador.valor(VENENO))
    }

    @Test fun cadaJugadorTieneSuTiraAbierta() {
        app.mesa(partida())
        app.elegir("Veneno", "Jugador 1")
        app.elegir("Veneno", "Jugador 2")
        app.onAllNodesWithContentDescription("Añadir uno").assertCountEquals(2)
    }

    /** Quien se queda sin vidas no cae solo: se le pregunta en su panel, donde estaban los contadores. */
    @Test fun sinVidasSePregunta() {
        app.mesa(partida().ajustar(0, VIDA, -39, 0))
        noEsta("Jugador 1 ha perdido")
        app.tocarEn("Restar 1 vida a Jugador 1")
        ver("Nombre de Jugador 1. ¿Sigue en juego?")
        ver("Jugador 1 sigue en juego")
        noEsta("Más contadores para Jugador 1")
        app.tocarEn("Jugador 1 ha perdido")
        ver("Nombre de Jugador 1. Eliminado sin vidas")
        noEsta("Jugador 1 ha perdido")
        ver("Más contadores para Jugador 1")
        app.tocarEn("Deshacer")
        ver("Jugador 1 ha perdido")
        app.tocarEn("Jugador 1 sigue en juego")
        ver("Nombre de Jugador 1. Sigue en juego")
        app.tocarEn("Restar 1 vida a Jugador 1")
        noEsta("Jugador 1 ha perdido")
        app.vidas(1, "−1")
    }

    @Test fun siSeCorrigenLasVidasLaPreguntaSeVa() {
        app.mesa(partida().ajustar(2, VIDA, -40, 0))
        ver("Jugador 3 ha perdido")
        app.tocarEn("Sumar 1 vida a Jugador 3")
        noEsta("Jugador 3 ha perdido")
        ver("Más contadores para Jugador 3")
    }

    @Test fun conVenenoODanoDeComandanteTambienSePregunta() {
        app.mesa(partida().ajustar(1, VENENO, 10, 0).ajustar(3, COMANDANTE, 21, 0, 0))
        app.tocarEn("Jugador 2 ha perdido")
        ver("Nombre de Jugador 2. Eliminado por veneno")
        app.tocarEn("Jugador 4 ha perdido")
        ver("Nombre de Jugador 4. Eliminado por comandante")
    }

    /** Quien está apuntando un golpe no puede encontrarse otra cosa debajo del dedo. */
    @Test fun laPreguntaEsperaAQueSeCierreLoAbierto() {
        val vm = app.mesa(partida().ajustar(0, VIDA, -38, 0))
        app.tocarEn("Daño de comandante de Jugador 2 a Jugador 1: 0")
        repeat(4) { app.tocarEn("Añadir uno") }
        app.vidas(1, "−2")
        assertEquals(4, vm.ui.value.partida!!.estado().jugadores[0].dano[1])
        noEsta("Jugador 1 ha perdido")
        app.tocarEn("Nombre de Jugador 1. ¿Sigue en juego?")
        ver("Jugador 1 ha perdido")
    }

    @Test fun laPreguntaDeEliminadoSeVaSiElJugadorRevive() {
        val vm = app.mesa(partida().ajustar(0, VIDA, -39, 0))
        app.tocarEn("Restar 1 vida a Jugador 1")
        app.pierde("Jugador 1")
        app.tocarEn("Nombre de Jugador 1. Eliminado sin vidas")
        texto("Sigue en juego").assertIsDisplayed()
        repeat(2) { vm.deshacer() }
        app.waitForIdle()
        texto("Sigue en juego").assertDoesNotExist()
        app.tocarEn("Restar 1 vida a Jugador 1")
        app.pierde("Jugador 1")
        ver("Nombre de Jugador 1. Eliminado sin vidas")
        texto("Sigue en juego").assertDoesNotExist()
    }

    @Test fun laPreguntaDeRadiacionSeVaSiYaNoLaTiene() {
        val vm = app.mesa(partida(2).ajustar(1, RADIACION, 3, 0))
        app.tocarEn("Radiación de Jugador 2: 3")
        app.tocarEn(texto("Muele 3 por radiación"))
        texto("¿Cuántas no eran tierra?").assertIsDisplayed()
        vm.deshacer()
        app.waitForIdle()
        texto("¿Cuántas no eran tierra?").assertDoesNotExist()
        vm.tocar(1, RADIACION, 2)
        app.waitForIdle()
        texto("¿Cuántas no eran tierra?").assertDoesNotExist()
        ver("Radiación de Jugador 2: 2")
    }

    @Test fun eliminadoYSigueEnJuego() {
        app.mesa(partida().cae(2))
        app.pulsar("Nombre de Jugador 3. Eliminado sin vidas")
        pulsarTexto("Sigue en juego")
        noEsta("Nombre de Jugador 3. Eliminado sin vidas")
        pulsarTexto("Sigue en juego")
        pulsarTexto("Ha perdido")
        ver("Nombre de Jugador 3. Eliminado sin vidas")
    }

    @Test fun saleDeLaPartida() {
        app.mesa(partida())
        app.onNodeWithContentDescription("Nombre de Jugador 3")
            .performTouchInput { down(center); advanceEventTime(600); up() }
        pulsarTexto("Sale de la partida")
        ver("Nombre de Jugador 3. Eliminado porque sale")
        app.pulsar("Nombre de Jugador 3. Eliminado porque sale")
        pulsarTexto("Vuelve a contar")
        ver("Nombre de Jugador 3")
    }

    @Test fun finDePartida() {
        app.mesa(partida(2).ajustar(0, VIDA, -39, 0))
        app.tocarEn("Restar 1 vida a Jugador 1")
        texto("Gana la partida").assertDoesNotExist()
        app.pierde("Jugador 1")
        texto("Gana la partida").assertIsDisplayed()
        ver("Gana Jugador 2")
        texto("Nueva partida").assertIsDisplayed()
        repeat(4) { app.tocarEn("Restar 1 vida a Jugador 2", mantener = true) }
        app.pierde("Jugador 2")
        ver("Nadie queda en pie")
    }

    @Test fun nombresLargosYVidasDeCuatroCifras() {
        app.mesa(partida(nombres = List(6) { "W".repeat(16) }).ajustar(1, VIDA, -140, 0))
        fun caja(tag: String): Rect = app.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        app.vidas(2, "−100")
        assertFalse(caja("nombre2").overlaps(caja("situacion2")))
        assertTrue(caja("nombre2").width > 100)
        for (signo in listOf("menos2", "mas2")) assertFalse(signo, app.tinta("vida2").overlaps(caja(signo)))
    }

    @Test fun lasVidasDeTresCifrasNoTapanLosSignos() {
        val vm = app.mesa(partida().ajustar(1, VIDA, 60, 0))
        fun caja(tag: String): Rect = app.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        app.vidas(2, "100")
        for (signo in listOf("menos2", "mas2")) assertFalse("100 y $signo", app.tinta("vida2").overlaps(caja(signo)))
        vm.tocar(1, VIDA, -120)
        app.vidas(2, "−20")
        for (signo in listOf("menos2", "mas2")) assertFalse("−20 y $signo", app.tinta("vida2").overlaps(caja(signo)))
    }

    @Test fun elNumeroQuedaEntreLosSignosEnTodosLosPaneles() {
        app.mesa(partida())
        fun centro(tag: String) = app.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.center.x
        for (i in 1..6) assertEquals("Jugador $i", (centro("menos$i") + centro("mas$i")) / 2, centro("vida$i"), 45f)
    }

    /** El nombre, en el centro de su placa, y los contadores, en el del panel. Con uno más, también. */
    @Test fun elNombreYLosContadoresVanCentrados() {
        app.mesa(partida(4))
        fun caja(descripcion: String) = app.onNodeWithContentDescription(descripcion).fetchSemanticsNode().boundsInRoot
        fun comprobar(ultimo: String) {
            app.waitForIdle()
            for (i in 1..4) {
                val placa = app.onNode(hasContentDescription("Nombre de Jugador $i", substring = true)).fetchSemanticsNode().boundsInRoot
                val texto = app.onNodeWithTag("nombre$i", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
                assertEquals("Nombre de $i", placa.center.x, texto.center.x, 4f)
            }
            val desde = caja("Daño de comandante de Jugador 2 a Jugador 1: 0").left
            assertEquals("Hasta $ultimo", caja("Jugador 1").center.x, (desde + caja(ultimo).right) / 2, 4f)
        }
        comprobar("Impuesto de comandante de Jugador 1: 0")
        app.elegir("Tesoros", "Jugador 1")
        app.tocarEn(app.onNodeWithText("Listo"))
        comprobar("Tesoros de Jugador 1: 1")
    }

    @Test fun lasCifrasDeLosContadoresCabenEnSuFicha() {
        app.mesa(partida().ajustar(0, VENENO, 4, 0))
        val ficha = app.onNodeWithContentDescription("Veneno de Jugador 1: 4", useUnmergedTree = true)
            .fetchSemanticsNode()
        val cifra = ficha.children.single { it.config.contains(SemanticsProperties.Text) }
        val medidas = mutableListOf<TextLayoutResult>()
        cifra.config[SemanticsActions.GetTextLayoutResult].action!!(medidas)
        // Las cifras se apoyan en la línea base: si se acerca al borde, salen cortadas.
        val pie = cifra.positionInRoot.y + medidas.single().firstBaseline
        assertTrue("$pie en ${ficha.boundsInRoot}", pie < ficha.boundsInRoot.bottom - 8)
    }
}
