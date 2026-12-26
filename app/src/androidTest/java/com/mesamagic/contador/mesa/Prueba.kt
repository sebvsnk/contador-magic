package com.mesamagic.contador.mesa

import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.platform.app.InstrumentationRegistry
import com.mesamagic.contador.ANCHO
import com.mesamagic.contador.App
import com.mesamagic.contador.Inicio
import com.mesamagic.contador.MesaViewModel
import com.mesamagic.contador.arbitro.Arbitro
import com.mesamagic.contador.arbitro.ArbitroViewModel
import com.mesamagic.contador.arbitro.Biblioteca
import com.mesamagic.contador.arbitro.ClaudeFalso
import com.mesamagic.contador.arbitro.DescargasFalsas
import com.mesamagic.contador.arbitro.DictadoFalso
import com.mesamagic.contador.arbitro.LecturaFalsa
import com.mesamagic.contador.cartas.Ilustraciones
import com.mesamagic.contador.cartas.RedFalsa
import com.mesamagic.contador.cartas.Respuesta
import com.mesamagic.contador.cartas.Scryfall
import com.mesamagic.contador.cartas.arte
import com.mesamagic.contador.cartas.carta
import com.mesamagic.contador.cartas.pagina
import com.mesamagic.contador.guardado.Almacen
import com.mesamagic.contador.juego.Config
import com.mesamagic.contador.juego.Contador
import com.mesamagic.contador.juego.Formato
import com.mesamagic.contador.juego.Jugador
import com.mesamagic.contador.juego.Marca
import com.mesamagic.contador.juego.Partida
import com.mesamagic.contador.juego.ajustar
import com.mesamagic.contador.juego.marcar
import com.mesamagic.contador.juego.vidasIniciales
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertFalse

fun partida(n: Int = 6, f: Formato = Formato.COMMANDER, nombres: List<String> = emptyList()) =
    Partida(Config(f, f.vidasIniciales(n), List(n) { Jugador(nombres.getOrElse(it) { "" }) }, empieza = 0))

/** Se queda sin vidas y dice que ha perdido. */
fun Partida.cae(jugador: Int) = ajustar(jugador, Contador.VIDA, -config.vidas, 0).marcar(jugador, Marca.PIERDE, 0)

/** Con las cartas inventadas 1, 2… como comandantes de los jugadores [quienes]. */
fun Partida.conCartas(vararg quienes: Int) = copy(
    config = config.copy(
        jugadores = config.jugadores.mapIndexed { i, j ->
            if (i in quienes) j.copy(comandante = "Carta ${i + 1}", arte = arte(i + 1)) else j
        },
    ),
)

fun jpeg(color: Int): ByteArray = ByteArrayOutputStream().also {
    val imagen = Bitmap.createBitmap(626, 457, Bitmap.Config.ARGB_8888)
    imagen.eraseColor(color)
    imagen.compress(Bitmap.CompressFormat.JPEG, 95, it)
}.toByteArray()

const val MAGENTA = 0xFFFF00FF.toInt()

/** Encuentra siempre dos cartas inventadas, con ilustraciones de un solo color. */
fun redDePrueba() = RedFalsa { url ->
    if ("/cards/search" in url) pagina(carta(1, "Ondra, Tide Caller"), carta(2, "Ondra, Last Light"), carta(3, "Ondra the Third"))
    else Respuesta(200, jpeg(MAGENTA))
}

/** Un árbitro con el reglamento y las cartas inventados, ya descargados si [descargado], y un dictado al que se le dice qué oír. */
class ArbitroDePrueba(descargado: Boolean = true) {
    val red = DescargasFalsas()
    val dictado = DictadoFalso()
    val lectura = LecturaFalsa()
    val claude = ClaudeFalso()
    val vm: ArbitroViewModel

    init {
        val carpeta = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "arbitro-${System.nanoTime()}")
        val biblioteca = { Biblioteca(carpeta, red, System::currentTimeMillis, minReglas = 5, minCartas = 5) }
        if (descargado) biblioteca().actualizar(todo = true) {}.fichero!!.close()
        vm = ArbitroViewModel(
            { Arbitro { Arbitro::class.java.getResource("/arbitro/$it")!!.readText() } },
            biblioteca(), dictado, lectura, claude, carpeta, { true }, Dispatchers.IO.limitedParallelism(1), Dispatchers.Default.limitedParallelism(1),
        )
    }
}

/** Lo que necesita la app para abrirse con [partida] ya guardada, o sin ninguna. Nunca sale a internet. */
fun montar(
    partida: Partida?,
    red: RedFalsa = redDePrueba(),
    arbitro: ArbitroDePrueba = ArbitroDePrueba(),
): Pair<MesaViewModel, ArbitroViewModel> {
    val cache = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
    val carpeta = File(cache, "prueba-${System.nanoTime()}").apply { mkdirs() }
    val almacen = Almacen(carpeta)
    if (partida != null) almacen.guardar(partida)
    val vm = MesaViewModel(
        almacen, System::currentTimeMillis, Random(1), Dispatchers.IO.limitedParallelism(1),
        Scryfall(red, Dispatchers.IO, SystemClock::elapsedRealtime),
        Ilustraciones(File(carpeta, "elegidas"), File(carpeta, "vistas"), red, Dispatchers.IO),
    )
    return vm to arbitro.vm
}

/** Abre la app pasada la portada: en la mesa si hay [partida], y si no, en «Nueva partida». */
fun ComposeContentTestRule.mesa(partida: Partida?, red: RedFalsa = redDePrueba(), arbitro: ArbitroDePrueba = ArbitroDePrueba()): MesaViewModel {
    val (vm, vmArbitro) = montar(partida, red, arbitro)
    setContent { App(vm, vmArbitro) }
    return vm
}

/** Abre la app desde el principio. */
fun ComposeContentTestRule.portada(partida: Partida?): MesaViewModel {
    val (vm, arbitro) = montar(partida)
    setContent { Inicio(vm, arbitro) }
    return vm
}

/** Cómo ha quedado puesto el texto de este nodo. */
fun SemanticsNode.medidas(): TextLayoutResult =
    mutableListOf<TextLayoutResult>().also { config[SemanticsActions.GetTextLayoutResult].action!!(it) }.single()

/** Falla si el texto de este nodo no se lee entero. */
fun SemanticsNode.seLeeEntero() {
    val m = medidas()
    val ultima = m.lineCount - 1
    // Lo que mide la línea, no dónde acaba: un texto centrado se coloca en el ancho máximo, no en el suyo.
    val ancho = m.getLineRight(ultima) - m.getLineLeft(ultima)
    assertFalse("«${m.layoutInput.text}» no cabe", m.isLineEllipsized(ultima) || ancho > m.size.width + 1)
}

/** Lo que ocupan las cifras de verdad en un panel que no esté girado: la caja del texto es más alta que ellas. */
fun ComposeContentTestRule.tinta(tag: String): Rect {
    val nodo = onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode()
    val cuerpo = nodo.medidas().layoutInput.run { with(density) { style.fontSize.toPx() } }
    val (x, y) = nodo.positionInRoot
    val centro = y + nodo.size.height / 2
    return Rect(x, centro - 0.265f * cuerpo, x + nodo.size.width, centro + 0.395f * cuerpo)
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

/** Elige algo en los tres puntos de un jugador. Si es un contador, deja abierta su tira, en 1. */
fun ComposeContentTestRule.elegir(que: String, jugador: String) {
    tocarEn("Más contadores para $jugador")
    tocarEn("$que para $jugador")
}

/** Están los botones de la isla, y no los dados, el árbitro u otra pantalla. */
fun SemanticsNodeInteractionsProvider.seVeLaMesa() {
    onNodeWithContentDescription("Moneda y dados").assertIsDisplayed()
}

/** Contesta a la pregunta de quien se ha quedado sin vidas. */
fun ComposeContentTestRule.pierde(jugador: String) = tocarEn("$jugador ha perdido")

/** Está a la vista: detrás de los tres puntos no se encontraba. */
fun ComposeContentTestRule.girarLaMesa() = tocarEn("Girar la mesa")

/** Lo que solo hace falta de vez en cuando está detrás de los tres puntos de la isla. */
fun ComposeContentTestRule.irANuevaPartida() {
    tocarEn("Más opciones de la mesa")
    tocarEn(onNodeWithText("Nueva partida"))
}

fun ComposeContentTestRule.tocarEn(descripcion: String, mantener: Boolean = false) =
    tocarEn(onNodeWithContentDescription(descripcion), mantener)
