package com.mesamagic.contador.mesa

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.Lifecycle
import androidx.test.espresso.Espresso
import com.mesamagic.contador.arbitro.Oido
import com.mesamagic.contador.juego.estado
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private const val ARROLLAR = "qué pasa si ataco con arrollar y toque mortal y me bloquea un cuatro cuatro"

class ArbitroTest {
    @get:Rule val app = createAndroidComposeRule<ComponentActivity>()

    private fun ver(texto: String) {
        app.waitUntil("No sale «$texto»", 8000) { app.onAllNodesWithText(texto).fetchSemanticsNodes().isNotEmpty() }
        app.onNodeWithText(texto).assertIsDisplayed()
    }

    private fun tocar(texto: String) {
        ver(texto)
        app.tocarEn(app.onNodeWithText(texto))
    }

    private fun preguntar(a: ArbitroDePrueba, texto: String) {
        ver("Te escucho")
        app.runOnUiThread { a.dictado.decir(texto) }
        tocar("He terminado")
    }

    private fun abrir(n: Int = 6, a: ArbitroDePrueba = ArbitroDePrueba()) = app.mesa(partida(n), arbitro = a).also { app.tocarEn("Preguntar al árbitro") }

    @Test fun oyeEntiendeYContesta() {
        val a = ArbitroDePrueba(descargado = false)
        abrir(a = a)
        tocar("Ahora no")
        ver("Te escucho")
        app.runOnUiThread { a.dictado.decir(ARROLLAR) }
        ver(ARROLLAR)
        ver("Toque mortal")
        tocar("He terminado")
        ver("Respuesta revisada")
        ver("Basta con 1 de daño al bloqueador. El resto pasa al jugador.")
        ver("1 al bloqueador")
        tocar("702.19b Arrollar")
        ver("Descarga el reglamento para leerla aquí.")
        tocar("Leer en voz alta")
        ver("Dejar de leer")
        assertTrue(a.lectura.leido!!.startsWith("Basta con 1"))
        tocar("Otra pregunta")
        ver("Te escucho")
        assertNull("al volver a preguntar, se calla", a.lectura.leido)
        tocar("Cancelar")
        app.onNodeWithText("Pasar turno").assertIsDisplayed()
        app.onNodeWithText("Te escucho").assertDoesNotExist()
    }

    @Test fun contestaConElTextoDeLasCartas() {
        val a = ArbitroDePrueba()
        abrir(a = a)
        preguntar(a, "lanzo dragón de cartón y lo contrarrestan con lluvia azul")
        ver("Sí. Lluvia azul contrarresta Dragón de cartón.")
        ver("Hace crecer [la hierba].")
        app.tocarEn(app.onNodeWithText("Hace crecer [la hierba]."))
        ver("Counter target creature spell.")
    }

    @Test fun siNoLoSabeLoDiceYDejaBuscar() {
        val a = ArbitroDePrueba()
        abrir(a = a)
        preguntar(a, "tengo lluvia azul y parapentismo, quién gana las vidas")
        ver("Sin respuesta segura")
        ver("No tengo una respuesta preparada para esto.")
        tocar("Preguntar a Claude")
        ver("Se ha abierto Claude. Si no sale la pregunta, pégala: está copiada.")
        assertTrue(a.claude.pasado!!, "Counter target creature spell." in a.claude.pasado!!)
        tocar("Buscar en el reglamento")
        app.onNodeWithContentDescription("Qué buscar").performTextInput("703.4")
        tocar("703.4c Table Things")
        ver("Nobody can push two balls at once.")
        tocar("Volver")
        app.onNodeWithText("Nobody can push two balls at once.").assertDoesNotExist()
        tocar("Volver")
        ver("Sin respuesta segura")
    }

    @Test fun avisaSiHaCambiadoUnaRegla() {
        val a = ArbitroDePrueba()
        abrir(a = a)
        preguntar(a, ARROLLAR)
        ver("Por revisar")
        ver("El reglamento ha cambiado en la 702.19b")
    }

    @Test fun seCorrigeUnaCartaMalOida() {
        val a = ArbitroDePrueba()
        abrir(a = a)
        preguntar(a, "qué hace vera")
        ver("Esto es lo que dice Vera, guardiana de la mesa.")
        app.tocarEn("Carta: Vera, guardiana de la mesa. Corregir")
        tocar("Vera, la olvidada")
        ver("Esto es lo que dice Vera, la olvidada.")
    }

    @Test fun laPrimeraVezDescarga() {
        val a = ArbitroDePrueba(descargado = false)
        a.red.cortada = true
        abrir(a = a)
        ver("Preparar el árbitro")
        tocar("Descargar")
        app.waitUntil("No avisa", 8000) { app.onAllNodesWithText("No se ha podido descargar", substring = true).fetchSemanticsNodes().isNotEmpty() }
        a.red.cortada = false
        tocar("Descargar")
        ver("Todo listo")
        tocar("Preguntar")
        ver("Te escucho")
        ver("Reglamento de\nmarzo de 2031")
    }

    @Test fun sinEspanolDeCasaDejaElegir() {
        val a = ArbitroDePrueba()
        a.dictado.oido = Oido.DESCARGABLE
        abrir(a = a)
        ver("Falta el dictado en español")
        assertNull("no escucha sin que se elija", a.dictado.conInternet)
        tocar("Descargar el español")
        ver("Descargando el dictado")
        assertEquals(1, a.dictado.bajadas)
        tocar("Dictar con internet")
        ver("Te escucho")
        assertEquals(true, a.dictado.conInternet)
        tocar("Cambiar")
        ver("Descargando el dictado")
    }

    /** El teclado sale en horizontal: la hoja también, y después vuelve a como estaba la mesa. */
    @Test fun enVerticalSeEscribeEnHorizontal() {
        abrir(n = 2)
        ver("Te escucho")
        tocar("Escribir")
        val campo = app.onNodeWithContentDescription("Pregunta para el árbitro")
        campo.fetchSemanticsNode().boundsInRoot.let { assertTrue("$it", it.width > it.height) }
        campo.performTextInput("¿Qué es arrollar?")
        campo.performImeAction()
        ver("Has preguntado")
        app.onNodeWithText("Has preguntado").fetchSemanticsNode().boundsInRoot.let { assertTrue("$it", it.height > it.width) }
    }

    @Test fun losToquesNoLleganALaMesa() {
        val vm = abrir()
        ver("Te escucho")
        for ((x, y) in listOf(36 to 162, 1244 to 162, 36 to 637, 640 to 20, 640 to 400)) app.toque(x, y)
        app.waitForIdle()
        assertTrue(vm.ui.value.partida!!.estado().jugadores.all { it.vida == 40 })
        ver("Te escucho")
    }

    @Test fun giradaSeSigueTocandoBien() {
        val a = ArbitroDePrueba()
        abrir(a = a)
        preguntar(a, ARROLLAR)
        ver("Volver a la mesa")
        val antes = sitio(app.onNodeWithText("Volver a la mesa"))
        tocar("Girar al otro lado")
        app.waitForIdle()
        val ahora = sitio(app.onNodeWithText("Volver a la mesa"))
        assertTrue("$antes $ahora", ahora.left > antes.right && ahora.bottom < antes.top)
        tocar("Volver a la mesa")
        app.onNodeWithText("Pasar turno").assertIsDisplayed()
    }

    @Test fun atrasCierraDeUnaEnUna() {
        val a = ArbitroDePrueba()
        abrir(a = a)
        preguntar(a, ARROLLAR)
        ver("Por revisar")
        app.tocarEn(app.onNodeWithText("702.2c Toque mortal"))
        ver("Regla 702.2c, en inglés")
        Espresso.pressBack()
        app.onNodeWithText("Regla 702.2c, en inglés").assertDoesNotExist()
        ver("Por revisar")
        Espresso.pressBack()
        app.onNodeWithText("Por revisar").assertDoesNotExist()
        app.onNodeWithText("Pasar turno").assertIsDisplayed()
    }

    @Test fun alSalirDeLaAppDejaDeOir() {
        val a = ArbitroDePrueba()
        abrir(a = a)
        ver("Te escucho")
        app.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        assertNull(a.dictado.oyente)
        app.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        ver("Toca el micrófono para hablar")
        app.tocarEn("Hablar al árbitro")
        ver("Te escucho")
    }

    /** Ningún botón se sale de la hoja ni pisa a otro, y todo el texto se lee entero, en las tres mesas. */
    @Test fun todoCabe() {
        val a = ArbitroDePrueba()
        val vm = abrir(n = 2, a = a)
        for (vertical in listOf(true, false)) {
            ver("Te escucho")
            // Sale al terminar de abrir las cartas.
            ver("Actualizar")
            enSuSitio("Cancelar", "Escribir", "He terminado", "Actualizar", "¿Qué hace Anillo solar?", "¿Cuándo me muele la radiación?")
            preguntar(a, "lanzo dragón de cartón y lo contrarrestan con lluvia azul")
            ver("Por revisar")
            enSuSitio("Otra pregunta", "Leer en voz alta", "Girar al otro lado", "Volver a la mesa", "701.6a Contrarrestar")
            app.onNodeWithText("Preguntar a Claude").assertDoesNotExist()
            tocar("Otra pregunta")
            preguntar(a, "tengo lluvia azul y parapentismo, quién gana las vidas")
            tocar("Preguntar a Claude")
            enSuSitio("Decirlo de otra forma", "Buscar en el reglamento", "Preguntar a Claude", "Girar al otro lado", "Volver a la mesa")
            tocar("Volver a la mesa")
            if (vertical) {
                app.runOnUiThread { vm.girarMesa() }
                app.tocarEn("Preguntar al árbitro")
            }
        }
    }

    private fun sitio(nodo: SemanticsNodeInteraction): Rect {
        val lienzo = app.onNodeWithTag("lienzo").fetchSemanticsNode().boundsInRoot
        return nodo.fetchSemanticsNode().boundsInRoot.translate(-lienzo.left, -lienzo.top).let { r ->
            val e = lienzo.width / 1280f
            Rect(r.left / e, r.top / e, r.right / e, r.bottom / e)
        }
    }

    private fun enSuSitio(vararg textos: String) {
        val sitios = textos.map { t ->
            val nodo = app.onNodeWithText(t)
            nodo.fetchSemanticsNode().seLeeEntero()
            t to sitio(nodo)
        }
        sitios.forEachIndexed { i, (t, r) ->
            assertTrue("«$t» en $r", r.left >= 40 && r.top >= 28 && r.right <= 1240 && r.bottom <= 772)
            for ((otro, s) in sitios.drop(i + 1)) assertFalse("«$t» pisa «$otro»", r.overlaps(s))
        }
    }
}
