package com.mesamagic.contador.mesa

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.test.platform.app.InstrumentationRegistry
import com.mesamagic.contador.ANCHO
import com.mesamagic.contador.App
import com.mesamagic.contador.MesaViewModel
import com.mesamagic.contador.guardado.Almacen
import com.mesamagic.contador.juego.Config
import com.mesamagic.contador.juego.Formato
import com.mesamagic.contador.juego.Jugador
import com.mesamagic.contador.juego.Partida
import com.mesamagic.contador.juego.vidasIniciales
import kotlinx.coroutines.Dispatchers
import java.io.File
import kotlin.random.Random

fun partida(n: Int = 6, f: Formato = Formato.COMMANDER, nombres: List<String> = emptyList()) =
    Partida(Config(f, f.vidasIniciales(n), List(n) { Jugador(nombres.getOrElse(it) { "" }) }, empieza = 0))

/** Abre la app con [partida] ya guardada, o sin ninguna. */
fun ComposeContentTestRule.mesa(partida: Partida?): MesaViewModel {
    val cache = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
    val almacen = Almacen(File(cache, "prueba-${System.nanoTime()}").apply { mkdirs() })
    if (partida != null) almacen.guardar(partida)
    val vm = MesaViewModel(almacen, System::currentTimeMillis, Random(1), Dispatchers.IO.limitedParallelism(1))
    setContent { App(vm) }
    return vm
}

/** Un punto de la pantalla en unidades de la maqueta (1280 × 800). */
fun TouchInjectionScope.punto(x: Int, y: Int) = Offset(x.toFloat(), y.toFloat()) * (width / ANCHO.toFloat())

fun ComposeContentTestRule.enMesa(gesto: TouchInjectionScope.() -> Unit) =
    onNodeWithTag("lienzo").performTouchInput(gesto)

fun ComposeContentTestRule.toque(x: Int, y: Int) = enMesa { click(punto(x, y)) }

fun SemanticsNodeInteractionsProvider.pulsar(descripcion: String): SemanticsNodeInteraction =
    onNodeWithContentDescription(descripcion).performTouchInput { click() }

/** Comprueba las vidas que se ven en el panel de un jugador, contando desde 1. */
fun SemanticsNodeInteractionsProvider.vidas(jugador: Int, esperadas: String) {
    onNodeWithTag("vida$jugador").assertTextEquals(esperadas)
}

/** Toca un nodo por el sitio que ocupa en la pantalla: en los paneles girados, hacerlo desde el nodo falla el punto. */
fun ComposeContentTestRule.tocarEn(nodo: SemanticsNodeInteraction, mantener: Boolean = false) {
    waitForIdle()
    val lienzo = onNodeWithTag("lienzo").fetchSemanticsNode().boundsInRoot
    val sitio = nodo.fetchSemanticsNode().boundsInRoot.center - lienzo.topLeft
    enMesa { if (mantener) longClick(sitio, 700) else click(sitio) }
}

fun ComposeContentTestRule.tocarEn(descripcion: String, mantener: Boolean = false) =
    tocarEn(onNodeWithContentDescription(descripcion), mantener)
