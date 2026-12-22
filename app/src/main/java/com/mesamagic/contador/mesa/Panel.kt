package com.mesamagic.contador.mesa

import android.graphics.PathMeasure
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mesamagic.contador.dibujo.ALTO_PANEL
import com.mesamagic.contador.dibujo.COLORES
import com.mesamagic.contador.dibujo.CREMA
import com.mesamagic.contador.dibujo.PLOMO
import com.mesamagic.contador.dibujo.Sitio
import com.mesamagic.contador.dibujo.Vidrio
import com.mesamagic.contador.dibujo.camino
import com.mesamagic.contador.dibujo.mezcla
import com.mesamagic.contador.dibujo.vidrio
import com.mesamagic.contador.juego.EstadoJugador
import kotlinx.coroutines.launch
import kotlin.math.abs

/** Alto de la zona que suma y resta; debajo van los contadores y el nombre. */
private const val ALTO_TOQUE = 212
private const val TINTA_CAIDO = 0xFFD6D2C8
private const val FONDO_CAIDO = 0xFF16181D
private const val LADO_SIGNO = 52
private const val ESQUIRLA_MS = 620
private const val ENTRE_ESQUIRLAS_MS = 45

/** El contorno inclinado. Recorta también los toques, así cada uno va al panel que se ve bajo el dedo. */
fun contorno(s: Sitio) = GenericShape { tamano, _ ->
    val u = tamano.width / s.ancho
    moveTo(s.arribaIzq * u, 0f)
    lineTo(s.arribaDer * u, 0f)
    lineTo(s.abajoDer * u, tamano.height)
    lineTo(s.abajoIzq * u, tamano.height)
    close()
}

/** Tamaño de las vidas para que quepan entre los botones − y +, que en los paneles centrales están muy juntos. */
private fun cuerpo(vida: String, hueco: Float): Int {
    if (vida.length <= 2) return 214
    val ancho = vida.sumOf { if (it.isDigit()) 0.504 else 0.606 }
    return minOf(150, ((hueco - 10) / ancho).toInt())
}

fun signo(n: Int): String = if (n < 0) "−${abs(n)}" else "$n"

/**
 * El sitio de un jugador, girado hacia él. [pie] es lo que va bajo la repisa: contadores y nombre.
 * Con [enciende], el cristal aparece a oscuras y se ilumina al llegarle la vez.
 */
@Composable
fun Panel(
    sitio: Sitio,
    jugador: EstadoJugador,
    activo: Boolean,
    nombre: String,
    aviso: Int?,
    enciende: Boolean,
    alTocar: (Int) -> Unit,
    pie: @Composable BoxScope.(tinta: Long) -> Unit,
) {
    val caido = jugador.causa != null
    val (fondo, tinta) = if (caido) FONDO_CAIDO to TINTA_CAIDO else COLORES[sitio.jugador]
    val vida = signo(jugador.vida)
    val vidrio = remember(sitio.jugador, caido, jugador.grieta) { vidrio(sitio.jugador, caido, jugador.grieta) }
    val cambioVida = paso(jugador.vida)
    val numero = avance(cambioVida, 340, LLEGA)
    val velo = velo(if (caido) 0.35f else if (activo) 0f else 0.3f, enciende, turno = sitio.jugador)
    val medio = sitio.medio
    val signoIzq = maxOf(sitio.izquierda(138f) + 10, medio - 290)
    val signoDer = minOf(sitio.derecha(138f) - 10, medio + 290) - LADO_SIGNO
    val cuerpo = cuerpo(vida, hueco = 2 * minOf(medio - signoIzq - LADO_SIGNO, signoDer - medio))
    Box(
        Modifier
            .offset(sitio.x.dp, sitio.y.dp)
            .size(sitio.ancho.dp, ALTO_PANEL.dp)
            .rotate(if (sitio.abajo) 0f else 180f)
            .clip(remember(sitio) { contorno(sitio) })
            .background(Color(fondo))
            .semantics { isTraversalGroup = true; contentDescription = nombre },
    ) {
        Cristal(sitio, vidrio, caido, jugador.grieta, velo)
        Destello(sitio, cambioVida)
        Estallido(sitio, vidrio, caido)
        Box(
            Modifier
                .offset((medio - 130).dp, (130 - 0.372f * cuerpo).dp)
                .size(260.dp, 144.dp)
                .graphicsLayer {
                    val falta = 1 - numero.value
                    translationY = (if (cambioVida.ahora > cambioVida.antes) 22 else -22).dp.toPx() * falta
                    alpha = (if (caido) 0.55f else 1f) * (1 - 0.65f * falta)
                },
            contentAlignment = Alignment.Center,
        ) {
            BasicText(
                vida,
                Modifier.wrapContentSize(unbounded = true).testTag("vida${sitio.jugador + 1}"),
                cifra(cuerpo, 144, tinta),
                overflow = TextOverflow.Visible,
                softWrap = false,
            )
        }
        if (aviso != null && !caido) {
            BasicText(
                if (aviso > 0) "+$aviso" else signo(aviso),
                Modifier
                    .offset((medio - 130).dp, 47.dp)
                    .size(260.dp, 26.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                letra(26, FontWeight.ExtraBold, tinta, 26, alinear = TextAlign.Center),
            )
        }
        Mitad(0f, medio, signoIzq, "Restar 1 vida a $nombre", { alTocar(-1) }, { alTocar(-10) }, "menos${sitio.jugador + 1}", suma = false)
        Mitad(medio, sitio.ancho, signoDer, "Sumar 1 vida a $nombre", { alTocar(1) }, { alTocar(10) }, "mas${sitio.jugador + 1}", suma = true)
        pie(tinta)
    }
}

@Composable
private fun Mitad(
    desde: Float,
    hasta: Float,
    xSigno: Float,
    descripcion: String,
    alTocar: () -> Unit,
    alMantener: () -> Unit,
    marca: String,
    suma: Boolean,
) {
    Box(
        Modifier
            .offset(desde.dp, 0.dp)
            .size((hasta - desde).dp, ALTO_TOQUE.dp)
            .tocarOMantener(descripcion, alTocar, alMantener),
    ) {
        Canvas(
            Modifier
                .offset((xSigno - desde).dp, 112.dp)
                .size(LADO_SIGNO.dp)
                .testTag(marca),
        ) {
            enUnidades {
                drawCircle(Color(PLOMO), 24f, Offset(26f, 26f))
                drawLine(Color(CREMA), Offset(15f, 26f), Offset(37f, 26f), 5f)
                if (suma) drawLine(Color(CREMA), Offset(26f, 15f), Offset(26f, 37f), 5f)
            }
        }
    }
}

/** Dibuja con las medidas de la maqueta. */
fun DrawScope.enUnidades(que: DrawScope.() -> Unit) = scale(density, Offset.Zero, que)

/** Lo oscuro que está el cristal de quien no tiene el turno. Al empezar, se encienden uno detrás de otro. */
@Composable
private fun velo(destino: Float, enciende: Boolean, turno: Int): State<Float> {
    val quieto = quieto()
    val velo = remember { Animatable(if (enciende && !quieto) 1f else destino) }
    LaunchedEffect(destino) {
        val espera = velo.value == 1f
        velo.animateTo(destino, if (espera) tween(480, 120 + 110 * turno, CAMARA) else tween(500, easing = SUAVE))
    }
    return velo.asState()
}

/** La vidriera: facetas, silueta, repisa, velo de quien no tiene el turno y grietas. */
@Composable
private fun Cristal(sitio: Sitio, v: Vidrio, caido: Boolean, grieta: Int, velo: State<Float>) {
    val oscuro = if (caido) PLOMO else mezcla(COLORES[sitio.jugador].first, 0xFF1A1408, 0.55)
    val roto = remember(v) { camino(v.grieta) }
    val largo = remember(roto) { rayaMasLarga(roto) }
    val astillas = remember(v) { camino(v.astilla) }
    val crece = avance(paso(grieta), 420, LLEGA) { it.ahora > it.antes }
    Canvas(Modifier.fillMaxSize()) { enPanel(sitio) { facetas(v) } }
    Canvas(Modifier.fillMaxSize()) {
        // Cada raya sale del golpe hacia fuera: un guion tan largo como la mayor, que va entrando.
        val guion = crece.value.takeIf { it < 1f && largo > 0f }
            ?.let { PathEffect.dashPathEffect(floatArrayOf(largo, largo), largo * (1 - it)) }
        enPanel(sitio) {
            drawRect(Color(oscuro), Offset(-900f, 0f), Size(1800f, ALTO_PANEL), velo.value)
            drawPath(astillas, Color.White, 0.26f)
            drawPath(astillas, Color.White, 0.45f, Stroke(1f))
            drawPath(roto, Color(PLOMO), 0.6f, Stroke(5f, join = StrokeJoin.Bevel, pathEffect = guion))
            drawPath(roto, Color.White, 0.9f, Stroke(1.8f, join = StrokeJoin.Bevel, pathEffect = guion))
        }
    }
}

private fun rayaMasLarga(camino: Path): Float {
    val medida = PathMeasure(camino.asAndroidPath(), false)
    var largo = medida.length
    while (medida.nextContour()) largo = maxOf(largo, medida.length)
    return largo
}

private val HAZ = camino("M-60 -10H60L-40 380H-160Z")

/** Un haz de luz que cruza el cristal al ganar vidas. Si ya hay uno cruzando, no empieza otro. */
@Composable
private fun Destello(sitio: Sitio, vida: Paso<Int>) {
    val haz = remember { Animatable(1f) }
    val ambito = rememberCoroutineScope()
    val quieto = quieto()
    LaunchedEffect(vida) {
        if (vida.ahora > vida.antes && !quieto && !haz.isRunning) ambito.launch {
            haz.snapTo(0f)
            haz.animateTo(1f, tween(620, easing = CAMARA))
        }
    }
    Canvas(Modifier.fillMaxSize()) {
        val t = haz.value
        if (t < 1f) enPanel(sitio) {
            translate(-420f + 940f * t, 0f) { drawPath(HAZ, Color.White, 0.8f * minOf(t, 1 - t)) }
        }
    }
}

/** Los trozos de cristal que caen cuando alguien queda eliminado. */
@Composable
private fun Estallido(sitio: Sitio, v: Vidrio, caido: Boolean) {
    val total = ESQUIRLA_MS + ENTRE_ESQUIRLAS_MS * (v.esquirlas.size - 1)
    val caida = avance(paso(caido), total, LinearEasing) { it.ahora }
    val cayendo by remember(caida) { derivedStateOf { caida.value < 1f } }
    if (!cayendo) return
    Canvas(Modifier.fillMaxSize().testTag("esquirlas${sitio.jugador + 1}")) {
        enPanel(sitio) {
            v.esquirlas.forEachIndexed { k, trozo ->
                val t = SALE.transform(((caida.value * total - ENTRE_ESQUIRLAS_MS * k) / ESQUIRLA_MS).coerceIn(0f, 1f))
                val alfa = ((1 - t) / 0.3f).coerceAtMost(1f)
                val par = k % 2 == 0
                translate((if (par) -30f else 26f) * t, 260f * t) {
                    rotate((if (par) -55f else 70f) * t, trozo.camino.getBounds().center) {
                        drawPath(trozo.camino, Color(trozo.color), alfa)
                        drawPath(trozo.camino, Color(PLOMO), alfa, Stroke(2f))
                    }
                }
            }
        }
    }
}

/** Con el origen arriba, en el centro del número, como los trazados de la maqueta. */
private fun DrawScope.enPanel(sitio: Sitio, que: DrawScope.() -> Unit) =
    enUnidades { translate(sitio.medio, 0f, que) }

private fun DrawScope.facetas(v: Vidrio) {
    val plomo = Color(PLOMO)
    val brillo = Color.White.copy(alpha = 0.28f)
    for (f in v.facetas) {
        drawPath(f.camino, Color(f.color))
        drawPath(f.camino, plomo, style = Stroke(4f, join = StrokeJoin.Round))
    }
    drawPath(v.forma.camino, Color(v.forma.color))
    drawPath(v.forma.camino, plomo, style = Stroke(5f, join = StrokeJoin.Round))
    v.luna?.let {
        drawPath(it.camino, Color(it.color))
        drawPath(it.camino, plomo, style = Stroke(4f, join = StrokeJoin.Round))
    }
    translate(0f, 4f) { drawPath(v.forma.camino, brillo, style = Stroke(1.5f)) }
    drawRect(Color(v.repisa), Offset(-900f, 212f), Size(1800f, 170f))
    drawRect(plomo, Offset(-900f, 212f), Size(1800f, 170f), style = Stroke(5f))
    drawLine(brillo, Offset(-900f, 216.5f), Offset(900f, 216.5f), 1.5f)
}
