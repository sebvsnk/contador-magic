package com.mesamagic.contador.mesa

import android.graphics.PathMeasure
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.mesamagic.contador.dibujo.COLORES
import com.mesamagic.contador.dibujo.CREMA
import com.mesamagic.contador.dibujo.Medidas
import com.mesamagic.contador.dibujo.PLOMO
import com.mesamagic.contador.dibujo.Sitio
import com.mesamagic.contador.dibujo.Vidrio
import com.mesamagic.contador.dibujo.camino
import com.mesamagic.contador.dibujo.encuadre
import com.mesamagic.contador.dibujo.mezcla
import com.mesamagic.contador.dibujo.vidrio
import com.mesamagic.contador.juego.EstadoJugador
import kotlinx.coroutines.launch
import kotlin.math.abs

private const val TINTA_CAIDO = 0xFFD6D2C8
private const val FONDO_CAIDO = 0xFF16181D

/** Lo que miden, en los trazados, el alto del cristal y el ancho que ocupan las siluetas. */
private const val ALTO_VIDRIO = 212f
private const val ANCHO_VIDRIO = 380f
private const val ESQUIRLA_MS = 620
private const val ENTRE_ESQUIRLAS_MS = 45
private const val LLEGADA_MS = 500

/** Sobre una ilustración, los números se leen por el borde: la mitad queda por fuera de la letra. */
private const val BORDE_VIDA = 14
private const val BORDE_AVISO = 7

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
private fun cuerpo(vida: String, hueco: Float, m: Medidas): Int {
    if (vida.length <= 2) return m.cuerpo
    val ancho = vida.sumOf { if (it.isDigit()) 0.504 else 0.606 }
    return minOf(m.cuerpoLargo, ((hueco - 10) / ancho).toInt())
}

fun signo(n: Int): String = if (n < 0) "−${abs(n)}" else "$n"

/**
 * El sitio de un jugador, girado hacia él. [pie] es lo que va bajo la repisa: contadores y nombre.
 * Con [enciende], el cristal aparece a oscuras y se ilumina al llegarle la vez. [cuadro] sustituye al cristal
 * mientras el jugador siga en pie. [oscuro], de 0 a 1, es lo que se apaga si no es su momento.
 */
@Composable
fun Panel(
    sitio: Sitio,
    jugador: EstadoJugador,
    oscuro: Float,
    nombre: String,
    aviso: Int?,
    enciende: Boolean,
    cuadro: Cuadro?,
    alTocar: (Int) -> Unit,
    pie: @Composable BoxScope.(tinta: Long) -> Unit,
) {
    val caido = jugador.causa != null
    val (fondo, tinta) = if (caido) FONDO_CAIDO to TINTA_CAIDO else COLORES[sitio.jugador]
    val arte = cuadro.takeIf { !caido }
    val vida = signo(jugador.vida)
    val vidrio = remember(sitio.jugador, caido, jugador.grieta) { vidrio(sitio.jugador, caido, jugador.grieta) }
    val cambioVida = paso(jugador.vida)
    val numero = avance(cambioVida, 340, LLEGA)
    val velo = velo(oscuro, enciende, turno = sitio.jugador)
    val medio = sitio.medio
    val medidas = sitio.medidas
    val signoIzq = maxOf(sitio.izquierda(138f) + medidas.margenSigno, medio - medidas.alcanceSigno)
    val signoDer = minOf(sitio.derecha(138f) - medidas.margenSigno, medio + medidas.alcanceSigno) - medidas.ladoSigno
    val cuerpo = cuerpo(vida, hueco = 2 * minOf(medio - signoIzq - medidas.ladoSigno, signoDer - medio), medidas)
        .let { if (arte == null) it else (it * 0.8f).toInt() }
    val tintaNumero = if (arte == null) tinta else CREMA
    Box(
        Modifier
            .offset(sitio.x.dp, sitio.y.dp)
            .size(sitio.ancho.dp, medidas.alto.dp)
            .rotate(if (sitio.abajo) 0f else 180f)
            .clip(remember(sitio) { contorno(sitio) })
            .background(Color(fondo))
            .semantics { isTraversalGroup = true; contentDescription = nombre },
    ) {
        Cristal(sitio, vidrio, caido, jugador.grieta, velo, arte)
        Destello(sitio, cambioVida)
        Estallido(sitio, vidrio, caido)
        if (arte != null) Credito(sitio, arte.artista)
        Box(
            Modifier
                // Tan grande como permite el panel: mientras el número no es opaco, lo que sale de esta caja se corta.
                .offset((medio - sitio.ancho / 2).dp, (medidas.yNumero(cuerpo, conArte = arte != null) - 100).dp)
                .size(sitio.ancho.dp, 344.dp)
                .graphicsLayer {
                    val falta = 1 - numero.value
                    translationY = (if (cambioVida.ahora > cambioVida.antes) 22 else -22).dp.toPx() * falta
                    alpha = (if (caido) 0.55f else 1f) * (1 - 0.65f * falta)
                },
            contentAlignment = Alignment.Center,
        ) {
            val estilo = cifra(cuerpo, 144, tintaNumero)
            if (arte != null) Borde(vida, estilo, BORDE_VIDA)
            BasicText(
                vida,
                Modifier.wrapContentSize(unbounded = true).testTag("vida${sitio.jugador + 1}"),
                estilo,
                overflow = TextOverflow.Visible,
                softWrap = false,
            )
        }
        if (aviso != null && !caido) {
            val texto = if (aviso > 0) "+$aviso" else signo(aviso)
            val estilo = letra(26, FontWeight.ExtraBold, tintaNumero, 26, alinear = TextAlign.Center)
            Box(Modifier.offset((medio - 130).dp, medidas.yAviso(cuerpo).dp).size(260.dp, 26.dp), Alignment.Center) {
                if (arte != null) Borde(texto, estilo, BORDE_AVISO)
                BasicText(texto, Modifier.fillMaxSize().semantics { liveRegion = LiveRegionMode.Polite }, estilo)
            }
        }
        Mitad(medidas, 0f, medio, signoIzq, "Restar 1 vida a $nombre", { alTocar(-1) }, { alTocar(-10) }, "menos${sitio.jugador + 1}", suma = false)
        Mitad(medidas, medio, sitio.ancho, signoDer, "Sumar 1 vida a $nombre", { alTocar(1) }, { alTocar(10) }, "mas${sitio.jugador + 1}", suma = true)
        pie(tinta)
    }
}

/** El contorno oscuro de un texto, para dibujar debajo de él. No se lee en voz alta: ya se lee el de encima. */
@Composable
private fun Borde(texto: String, estilo: TextStyle, ancho: Int) = BasicText(
    texto,
    Modifier.wrapContentSize(unbounded = true).clearAndSetSemantics {},
    estilo.copy(
        color = Color(PLOMO),
        drawStyle = Stroke(with(LocalDensity.current) { ancho.dp.toPx() }, join = StrokeJoin.Round),
    ),
    overflow = TextOverflow.Visible,
    softWrap = false,
)

private val PINCEL = camino("M15 1L7 8.5L9 10.5ZM6 9.5C3.5 9.5 4 13 1 14.5C5 15.5 8.5 14.5 8 11.5Z")

/** Quién pintó la ilustración: Scryfall pide nombrarlo. */
@Composable
private fun Credito(sitio: Sitio, artista: String) {
    val y = sitio.medidas.cristal - 24
    val x = sitio.izquierda(y, y + 20) + 7
    Row(
        Modifier
            .offset(x.dp, y.dp)
            .widthIn(max = (sitio.medio - x).dp)
            .clip(RoundedCornerShape(2.dp))
            .background(Color(PLOMO))
            .padding(horizontal = 5.dp)
            .clearAndSetSemantics { contentDescription = "Ilustración de $artista" },
        Arrangement.spacedBy(4.dp),
        Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(11.dp)) { enUnidades { scale(11 / 16f, Offset.Zero) { drawPath(PINCEL, Color(CREMA)) } } }
        Linea(artista, letra(13, linea = 18))
    }
}

@Composable
private fun Mitad(
    medidas: Medidas,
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
            .size((hasta - desde).dp, medidas.cristal.dp)
            .tocarOMantener(descripcion, alTocar, alMantener),
    ) {
        Canvas(
            Modifier
                .offset((xSigno - desde).dp, medidas.ySigno.dp)
                .size(medidas.ladoSigno.dp)
                .testTag(marca),
        ) {
            scale(size.width / 52f, Offset.Zero) {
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

/** La vidriera, o la ilustración en su lugar; encima, la repisa, el velo de quien no tiene el turno y las grietas. */
@Composable
private fun Cristal(sitio: Sitio, v: Vidrio, caido: Boolean, grieta: Int, velo: State<Float>, arte: Cuadro?) {
    val oscuro = Color(if (caido) PLOMO else mezcla(COLORES[sitio.jugador].first, 0xFF1A1408, 0.55))
    val llega = avance(paso(arte), LLEGADA_MS, SUAVE) { it.ahora != null }
    val roto = remember(v) { camino(v.grieta) }
    val largo = remember(roto) { rayaMasLarga(roto) }
    val astillas = remember(v) { camino(v.astilla) }
    val crece = avance(paso(grieta), 420, LLEGA) { it.ahora > it.antes }
    Canvas(Modifier.fillMaxSize()) {
        enPanel(sitio) {
            enVidrio(sitio) { facetas(v) }
            if (arte != null) ilustracion(sitio, arte.imagen, llega.value)
            repisa(sitio.medidas, v)
        }
    }
    Canvas(Modifier.fillMaxSize()) {
        // Cada raya sale del golpe hacia fuera: un guion tan largo como la mayor, que va entrando.
        val guion = crece.value.takeIf { it < 1f && largo > 0f }
            ?.let { PathEffect.dashPathEffect(floatArrayOf(largo, largo), largo * (1 - it)) }
        enPanel(sitio) {
            // El velo lleva el color del jugador, que teñiría la ilustración: sobre ella es solo oscuro.
            val arriba = if (arte == null) oscuro else lerp(oscuro, Color(PLOMO), llega.value)
            val (alto, cristal) = sitio.medidas.run { alto to cristal }
            drawRect(arriba, Offset(-900f, 0f), Size(1800f, cristal), velo.value)
            drawRect(oscuro, Offset(-900f, cristal), Size(1800f, alto - cristal), velo.value)
            enVidrio(sitio) {
                drawPath(astillas, Color.White, 0.26f)
                drawPath(astillas, Color.White, 0.45f, Stroke(1f))
                drawPath(roto, Color(PLOMO), 0.6f, Stroke(5f, join = StrokeJoin.Bevel, pathEffect = guion))
                drawPath(roto, Color.White, 0.9f, Stroke(1.8f, join = StrokeJoin.Bevel, pathEffect = guion))
            }
        }
    }
}

/** Agrandada por igual a lo ancho y a lo alto: Scryfall pide no deformarlas. */
private fun DrawScope.ilustracion(sitio: Sitio, imagen: ImageBitmap, alfa: Float) {
    val e = encuadre(sitio, imagen.width, imagen.height)
    val tamano = IntSize(imagen.width, imagen.height)
    clipRect(-900f, 0f, 900f, sitio.medidas.cristal) {
        translate(e.x, e.y) {
            scale(e.ancho / imagen.width, Offset.Zero) {
                drawImage(imagen, srcSize = tamano, dstSize = tamano, alpha = alfa, filterQuality = FilterQuality.High)
            }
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
            scale(sitio.medidas.cristal / ALTO_VIDRIO, Offset.Zero) {
                translate(-420f + 940f * t, 0f) { drawPath(HAZ, Color.White, 0.8f * minOf(t, 1 - t)) }
            }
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
        enPanel(sitio) { enVidrio(sitio) { esquirlas(v, caida.value * total) } }
    }
}

private fun DrawScope.esquirlas(v: Vidrio, ms: Float) = v.esquirlas.forEachIndexed { k, trozo ->
    val t = SALE.transform(((ms - ENTRE_ESQUIRLAS_MS * k) / ESQUIRLA_MS).coerceIn(0f, 1f))
    val alfa = ((1 - t) / 0.3f).coerceAtMost(1f)
    val par = k % 2 == 0
    translate((if (par) -30f else 26f) * t, 260f * t) {
        rotate((if (par) -55f else 70f) * t, trozo.camino.getBounds().center) {
            drawPath(trozo.camino, Color(trozo.color), alfa)
            drawPath(trozo.camino, Color(PLOMO), alfa, Stroke(2f))
        }
    }
}

/** Con el origen arriba, en el centro del número, como los trazados de la maqueta. */
private fun DrawScope.enPanel(sitio: Sitio, que: DrawScope.() -> Unit) =
    enUnidades { translate(sitio.medio, 0f, que) }

/** Los trazados del cristal son para uno de 212 de alto: en las mesas de dos se agrandan, apoyados en la repisa. */
private fun DrawScope.enVidrio(sitio: Sitio, que: DrawScope.() -> Unit) {
    if (!sitio.medidas.grande) return que()
    val cristal = sitio.medidas.cristal
    val escala = minOf(cristal / ALTO_VIDRIO, sitio.ancho / ANCHO_VIDRIO)
    translate(0f, cristal - ALTO_VIDRIO * escala) { scale(escala, Offset.Zero, que) }
}

private val BRILLO = Color.White.copy(alpha = 0.28f)

private fun DrawScope.facetas(v: Vidrio) {
    val plomo = Color(PLOMO)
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
    translate(0f, 4f) { drawPath(v.forma.camino, BRILLO, style = Stroke(1.5f)) }
}

private fun DrawScope.repisa(m: Medidas, v: Vidrio) {
    drawRect(Color(v.repisa), Offset(-900f, m.cristal), Size(1800f, 170f))
    drawRect(Color(PLOMO), Offset(-900f, m.cristal), Size(1800f, 170f), style = Stroke(5f))
    drawLine(BRILLO, Offset(-900f, m.cristal + 4.5f), Offset(900f, m.cristal + 4.5f), 1.5f)
}
