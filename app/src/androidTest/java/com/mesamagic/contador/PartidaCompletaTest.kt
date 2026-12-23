package com.mesamagic.contador

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import com.mesamagic.contador.juego.historial
import com.mesamagic.contador.mesa.elegir
import com.mesamagic.contador.mesa.mesa
import com.mesamagic.contador.mesa.tocarEn
import com.mesamagic.contador.mesa.vidas
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Una partida de principio a fin, solo con lo que se puede tocar en la pantalla. */
class PartidaCompletaTest {
    @get:Rule val app = createComposeRule()

    private fun tocarTexto(texto: String) = app.tocarEn(app.onNodeWithText(texto))

    private fun poner(descripcion: String, veces: Int) {
        app.tocarEn(descripcion)
        repeat(veces) { app.tocarEn("Añadir uno") }
        tocarTexto("Listo")
    }

    private fun moler(noTierras: Int) {
        tocarTexto("Muele 3 por radiación")
        repeat(noTierras) { app.tocarEn("Añadir uno") }
        app.onNodeWithTag("molidas").assertTextEquals("$noTierras")
        tocarTexto("Listo")
    }

    @Test fun partidaDeCommanderDeSeis() {
        val nombres = listOf("Ana", "Leo", "Mía", "Raúl", "Sol", "Iván")
        val vm = app.mesa(null)
        app.tocarEn("6 jugadores")
        nombres.forEachIndexed { i, n -> app.onNodeWithContentDescription("Nombre de Jugador ${i + 1}").performTextInput(n) }
        app.onNodeWithContentDescription("Empieza Jugador 1").performSemanticsAction(SemanticsActions.OnClick)
        tocarTexto("Empezar con 6 jugadores")
        app.onNodeWithText("Turno de Ana").assertIsDisplayed()
        app.onNodeWithText("Commander, ronda 1").assertIsDisplayed()

        app.tocarEn("Restar 1 vida a Leo")
        app.tocarEn("Restar 1 vida a Iván", mantener = true)
        app.tocarEn("Sumar 1 vida a Raúl")
        app.elegir("Veneno", "Leo")
        app.tocarEn("Añadir uno")
        tocarTexto("Listo")
        app.elegir("Radiación", "Leo")
        repeat(2) { app.tocarEn("Añadir uno") }
        tocarTexto("Listo")
        poner("Impuesto de comandante de Ana: 0", 1)
        poner("Daño de comandante de Ana a Mía: 0", 5)
        listOf("40", "39", "35", "41", "40", "30").forEachIndexed { i, v -> app.vidas(i + 1, v) }

        tocarTexto("Pasar turno")
        moler(2)
        app.vidas(2, "37")
        tocarTexto("Deshacer")
        app.vidas(2, "39")
        tocarTexto("Deshacer")
        app.onNodeWithText("Turno de Ana").assertIsDisplayed()
        tocarTexto("Pasar turno")
        moler(1)
        app.vidas(2, "38")

        repeat(11) { tocarTexto("Pasar turno") }
        app.onNodeWithText("Commander, ronda 3").assertIsDisplayed()
        app.onNodeWithText("Turno de Ana").assertIsDisplayed()

        poner("Veneno de Leo: 2", 8)
        app.onNodeWithContentDescription("Eliminado por veneno").assertIsDisplayed()
        poner("Daño de comandante de Ana a Mía: 5", 16)
        app.vidas(3, "19")
        app.onNodeWithContentDescription("Eliminado por comandante").assertIsDisplayed()
        app.tocarEn("Nombre de Raúl", mantener = true)
        tocarTexto("Sale de la partida")
        app.onNodeWithContentDescription("Eliminado porque sale").assertIsDisplayed()
        repeat(4) { app.tocarEn("Restar 1 vida a Sol", mantener = true) }
        repeat(3) { app.tocarEn("Restar 1 vida a Iván", mantener = true) }
        app.onNodeWithText("Gana Ana").assertIsDisplayed()
        app.onNodeWithText("Pasar turno").assertDoesNotExist()

        tocarTexto("Historial")
        val lineas = vm.ui.value.partida!!.historial().flatMap { it.lineas }
        // Siete cambios de la primera ronda, las dos moliendas y las cinco eliminaciones.
        assertTrue("${lineas.size} cambios", lineas.size >= 14)
        for (l in lineas) {
            val leida = if (l.anulada) "Deshecho: ${l.texto}" else l.texto
            app.onNodeWithTag("registro").performScrollToNode(
                SemanticsMatcher(leida) {
                    it.config.getOrNull(SemanticsProperties.ContentDescription)?.any { d -> d.startsWith(leida) } == true
                },
            )
        }
        assertEquals("Leo muele 3 por radiación y pierde 2 vidas", lineas.single { it.anulada }.texto)
        app.onNodeWithTag("registro").performScrollToNode(
            SemanticsMatcher("turno deshecho") { n ->
                n.config.getOrNull(SemanticsProperties.Text)?.any { it.text == "Ronda 1, turno de Leo" } == true
            },
        )
    }
}
