package com.mesamagic.contador.mesa

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.platform.app.InstrumentationRegistry
import com.mesamagic.contador.ANCHO
import com.mesamagic.contador.MesaViewModel
import com.mesamagic.contador.juego.Contador.RADIACION
import com.mesamagic.contador.juego.Contador.VIDA
import com.mesamagic.contador.juego.Formato.LIBRE
import com.mesamagic.contador.juego.Marca
import com.mesamagic.contador.juego.Momento
import com.mesamagic.contador.juego.Titulo
import com.mesamagic.contador.juego.ajustar
import com.mesamagic.contador.juego.cambiarMomento
import com.mesamagic.contador.juego.estado
import com.mesamagic.contador.juego.marcar
import com.mesamagic.contador.juego.tomar
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Monarca, iniciativa, «A cada rival» y día y noche. */
class TitulosTest {
    @get:Rule val app = createComposeRule()

    private val MesaViewModel.estado get() = ui.value.partida!!.estado()
    private val MesaViewModel.vidas get() = estado.jugadores.map { it.vida }

    private fun nodo(descripcion: String) = app.onNodeWithContentDescription(descripcion)
    private fun noEsta(descripcion: String) = nodo(descripcion).assertDoesNotExist()
    private fun tocarTexto(texto: String) = app.tocarEn(app.onNodeWithText(texto))

    private fun caja(n: SemanticsNode): Rect {
        val l = app.onNodeWithTag("lienzo").fetchSemanticsNode().boundsInRoot
        val u = ANCHO / l.width
        val r = n.boundsInRoot
        return Rect((r.left - l.left) * u, (r.top - l.top) * u, (r.right - l.left) * u, (r.bottom - l.top) * u)
    }

    @Test fun laCoronaSaleAlElegirlaYSePasaConUnToque() {
        val vm = app.mesa(partida(4))
        noEsta("Pasar a Jugador 1: monarca")
        app.elegir("Monarca", "Jugador 2")
        nodo("Jugador 2 tiene: monarca").assertIsDisplayed()
        nodo("Más contadores para Jugador 2").assertIsDisplayed()
        for (i in listOf(1, 3, 4)) nodo("Pasar a Jugador $i: monarca").assertIsDisplayed()
        noEsta("Pasar a Jugador 1: iniciativa")
        app.tocarEn("Pasar a Jugador 4: monarca")
        nodo("Jugador 4 tiene: monarca").assertIsDisplayed()
        nodo("Pasar a Jugador 2: monarca").assertIsDisplayed()
        app.elegir("Iniciativa", "Jugador 1")
        assertEquals(mapOf(Titulo.MONARCA to 3, Titulo.INICIATIVA to 0), vm.estado.titulos)
        app.tocarEn("Más contadores para Jugador 4")
        nodo("Monarca para Jugador 4").assertIsSelected()
    }

    @Test fun quienCaeSueltaLaCorona() {
        val vm = app.mesa(partida(4).tomar(2, Titulo.MONARCA, 0))
        vm.tocar(2, VIDA, -40)
        nodo("Jugador 3 tiene: monarca").assertIsDisplayed()
        app.pierde("Jugador 3")
        for (i in listOf(1, 2, 4)) nodo("Pasar a Jugador $i: monarca").assertIsDisplayed()
        noEsta("Jugador 3 tiene: monarca")
        noEsta("Pasar a Jugador 3: monarca")
        app.tocarEn("Deshacer")
        nodo("Jugador 3 tiene: monarca").assertIsDisplayed()
    }

    @Test fun aCadaRivalSeAplicaYSeDeshaceDeUnaVez() {
        val vm = app.mesa(partida(4))
        app.elegir("A cada rival", "Jugador 3")
        repeat(2) { app.tocarEn("Uno más") }
        nodo("Tú ganas 0").assertIsSelected()
        app.tocarEn("Tú ganas 9")
        assertEquals("Aún no ha cambiado nada", listOf(40, 40, 40, 40), vm.vidas)
        tocarTexto("Aplicar")
        assertEquals(listOf(37, 37, 49, 37), vm.vidas)
        app.vidas(1, "37")
        app.onNodeWithText("+9").assertIsDisplayed()
        app.onNodeWithText("Aplicar").assertDoesNotExist()
        app.tocarEn("Deshacer")
        assertEquals(listOf(40, 40, 40, 40), vm.vidas)
    }

    @Test fun seAbreConLoUltimoYCancelarNoHaceNada() {
        val vm = app.mesa(partida(4))
        app.elegir("A cada rival", "Jugador 1")
        repeat(3) { app.tocarEn("Uno más") }
        app.tocarEn("Tú ganas 4")
        tocarTexto("Aplicar")
        app.elegir("A cada rival", "Jugador 1")
        app.onNodeWithTag("cada rival").assertTextEquals("4")
        nodo("Tú ganas 4").assertIsSelected()
        tocarTexto("Cancelar")
        assertEquals(listOf(44, 36, 36, 36), vm.vidas)
        app.elegir("A cada rival", "Jugador 2")
        app.onNodeWithTag("cada rival").assertTextEquals("1")
    }

    @Test fun mantenerVaDeDiezEnDiezSinPasarse() {
        app.mesa(partida(6))
        app.elegir("A cada rival", "Jugador 1")
        val cantidad = app.onNodeWithTag("cada rival")
        app.tocarEn("Uno menos")
        cantidad.assertTextEquals("1")
        app.tocarEn("Uno más", mantener = true)
        cantidad.assertTextEquals("11")
        repeat(9) { app.tocarEn("Uno más", mantener = true) }
        cantidad.assertTextEquals("99")
        app.tocarEn("Tú ganas 495")
        nodo("Tú ganas 495").assertIsSelected()
        enteros("Tú ganas 495")
        app.tocarEn("Uno menos", mantener = true)
        cantidad.assertTextEquals("89")
    }

    /** Mientras alguien elige, los demás siguen jugando. */
    @Test fun siVanCayendoSeActualizaYAlFinalSeCierra() {
        val vm = app.mesa(partida(3))
        app.elegir("A cada rival", "Jugador 1")
        app.tocarEn("Tú ganas 2")
        vm.tocar(1, VIDA, -40)
        app.onNodeWithText("Cada rival pierde").assertIsDisplayed()
        app.pierde("Jugador 2")
        app.onNodeWithText("El rival pierde").assertIsDisplayed()
        noEsta("Tú ganas 2")
        nodo("Tú ganas 1").assertIsSelected()
        vm.tocar(2, VIDA, -40)
        app.pierde("Jugador 3")
        app.onNodeWithText("Aplicar").assertDoesNotExist()
        vm.deshacer()
        app.waitForIdle()
        app.onNodeWithText("Aplicar").assertDoesNotExist()
    }

    @Test fun elSolCambiaALunaYSeVeEnLasTresMesas() {
        val vm = app.mesa(partida(2))
        noEsta("Es de día. Pasar a la noche")
        app.tocarEn("Más contadores para Jugador 2")
        app.tocarEn("Día y noche")
        app.tocarEn("Es de día. Pasar a la noche")
        assertEquals(Momento.NOCHE, vm.estado.momento)
        app.girarLaMesa()
        app.tocarEn("Es de noche. Pasar al día")
        app.tocarEn("Deshacer")
        app.girarLaMesa()
        app.tocarEn("Deshacer")
        nodo("Es de día. Pasar a la noche").assertIsDisplayed()
    }

    /** Los textos de debajo de un nodo, y él mismo, se leen enteros. Las vidas aparte: ajustan su propio tamaño. */
    private fun enteros(descripcion: String) {
        fun mirar(n: SemanticsNode) {
            if (n.config.getOrNull(SemanticsProperties.TestTag).orEmpty().startsWith("vida")) return
            if (SemanticsActions.GetTextLayoutResult in n.config) n.seLeeEntero()
            n.children.forEach(::mirar)
        }
        app.waitForIdle()
        mirar(app.onNodeWithContentDescription(descripcion, useUnmergedTree = true).fetchSemanticsNode())
    }

    private fun sinPisarse(que: String, nodos: List<SemanticsNode>) {
        val cajas = nodos.map(::caja)
        cajas.forEachIndexed { i, a ->
            assertTrue("$que: $a", a.left >= 0 && a.top >= 0 && a.right <= 1280 && a.bottom <= 800)
            for (b in cajas.drop(i + 1)) assertFalse("$que: $a y $b", a.deflate(0.5f).overlaps(b.deflate(0.5f)))
        }
    }

    /** El nombre más largo, las dos marcas y la etiqueta más ancha, en el panel más estrecho. */
    @Test fun marcasNombreYEtiquetaCabenConSeis() = marcasNombreYEtiqueta(girada = false)
    @Test fun marcasNombreYEtiquetaCabenConSeisHaciaAbajo() = marcasNombreYEtiqueta(girada = true)

    private fun marcasNombreYEtiqueta(girada: Boolean) {
        val nombres = List(6) { "Maximiliano Jos$it" }
        app.mesa(partida(6, nombres = nombres).tomar(0, Titulo.MONARCA, 0).tomar(1, Titulo.INICIATIVA, 1).marcar(1, Marca.SIGUE, 2))
        if (girada) app.girarLaMesa()
        app.waitForIdle()
        for (i in 1..6) {
            val nombre = nombres[i - 1]
            val panel = app.onNodeWithContentDescription(nombre).fetchSemanticsNode()
            val marcas = listOf("monarca", "iniciativa").map { t ->
                app.onNode(SemanticsMatcher(t) { n -> n.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().any { it == "$nombre tiene: $t" || it == "Pasar a $nombre: $t" } })
                    .fetchSemanticsNode()
            }
            val texto = app.onNodeWithTag("nombre$i", useUnmergedTree = true).fetchSemanticsNode()
            val etiqueta = app.onAllNodes(hasTestTag("situacion$i"), useUnmergedTree = true).fetchSemanticsNodes()
            sinPisarse(nombre, marcas + texto + etiqueta)
            for (n in marcas + texto + etiqueta) assertTrue(nombre, panel.boundsInRoot.inflate(1f).run { contains(n.boundsInRoot.topLeft) && contains(n.boundsInRoot.bottomRight) })
            assertTrue("Del nombre se lee algo", caja(texto).width > 70)
        }
    }

    @Test fun aCadaRivalCabeEnTodasLasMesas() {
        fun comprobar(quien: String) {
            app.elegir("A cada rival", quien)
            app.waitForIdle()
            val titulo = app.onNode(SemanticsMatcher("título") { n -> n.config.getOrNull(SemanticsProperties.Text).orEmpty().any { "rival pierde" in it.text } })
            val nodos = listOf("Uno menos", "Uno más", "Tú ganas 0", "Tú ganas 1").map { nodo(it).fetchSemanticsNode() } +
                listOf("Aplicar", "Cancelar", "Tú ganas").map { app.onNodeWithText(it).fetchSemanticsNode() } + titulo.fetchSemanticsNode()
            sinPisarse(quien, nodos)
            for (n in nodos.filter { SemanticsActions.OnClick in it.config }) assertTrue("Se acierta con el dedo", caja(n).run { width > 47 && height > 47 })
            enteros(quien)
            tocarTexto("Cancelar")
        }
        app.mesa(partida(2))
        comprobar("Jugador 1")
        comprobar("Jugador 2")
        app.girarLaMesa()
        comprobar("Jugador 2")
        app.irANuevaPartida()
        app.tocarEn("6 jugadores")
        tocarTexto("Empezar con 6 jugadores")
        for (i in 1..6) comprobar("Jugador $i")
        app.girarLaMesa()
        for (i in listOf(1, 2, 4, 5)) comprobar("Jugador $i")
    }

    private fun barra(textos: List<String>, dibujos: List<String>) {
        app.waitForIdle()
        for (t in textos) app.onNodeWithText(t).fetchSemanticsNode().seLeeEntero()
        val nodos = textos.map { app.onNodeWithText(it) } + dibujos.map { nodo(it) }
        sinPisarse("Barra", nodos.map { it.fetchSemanticsNode() })
    }

    private val botones = listOf("Deshacer", "Historial", "Es de día. Pasar a la noche", "Moneda y dados", "Más opciones de la mesa", "Preguntar al árbitro")

    @Test fun laBarraCabeConElSol() {
        val vm = app.mesa(partida(2, LIBRE).cambiarMomento(1))
        val botones = botones + "Girar la mesa"
        barra(emptyList(), botones)
        app.girarLaMesa()
        barra(emptyList(), botones)
        // Una carpeta en el sitio del archivo hace fallar la escritura, como con el almacenamiento lleno.
        val cache = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
        val carpeta = cache.listFiles { f -> f.name.startsWith("prueba-") }!!.maxBy { it.lastModified() }
        File(carpeta, "partida.json.tmp").mkdir()
        vm.tocar(0, VIDA, -1)
        app.waitUntil(5000) { vm.ui.value.sinGuardar }
        val aviso = "No se puede guardar"
        barra(emptyList(), botones + aviso)
        enteros(aviso)
    }

    @Test fun laBarraCabeAlAcabar() {
        val p = partida(4, LIBRE, listOf("Maximiliano Jose")).cambiarMomento(0)
        app.mesa((1..3).fold(p) { p, i -> p.cae(i) })
        val gana = "Gana Maximiliano Jose"
        barra(listOf("Nueva partida"), botones - "Es de día. Pasar a la noche" + "Girar la mesa" + gana)
        enteros(gana)
    }
}
