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
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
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
import com.mesamagic.contador.dibujo.Caja
import com.mesamagic.contador.dibujo.Numero
import com.mesamagic.contador.dibujo.PLOMO
import com.mesamagic.contador.dibujo.RADIO_PANEL
import com.mesamagic.contador.dibujo.Reparto
import com.mesamagic.contador.dibujo.SUBE
import com.mesamagic.contador.dibujo.Sitio
import com.mesamagic.contador.dibujo.Vidrio
import com.mesamagic.contador.dibujo.camino
import com.mesamagic.contador.dibujo.encuadre
import com.mesamagic.contador.dibujo.mezcla
import com.mesamagic.contador.dibujo.vidrio
import com.mesamagic.contador.juego.EstadoJugador
import kotlin.math.abs
import kotlinx.coroutines.launch

private const val TINTA_CAIDO = 0xFFD6D2C8
private const val FONDO_CAIDO = 0xFF16181D

/** Lo que apaga los paneles de quien ha caído o no ha salido en el sorteo, y el suelo entre ellos. */
val SOMBRA_VELO = Color(0xFF08090C)
val SUELO = Color(0xFF050607)

/** Lo que baja un haz de luz en los trazados. */
private const val ALTO_HAZ = 370f
private const val ESQUIRLA_MS = 620
private const val ENTRE_ESQUIRLAS_MS = 45
private const val LLEGADA_MS = 500

/** Sobre una ilustración, los números se leen por el borde: la mitad queda por fuera de la letra. */
private const val BORDE_AVISO = 7
private const val TINTA_VIDAS = 0xFFF6F2E8

private val VIDRIO_SIGNO = Tinte(Color(0x4D0C0E12))

/** El contorno de un panel, con los lados inclinados y las esquinas redondas. */
private fun Path.contorno(s: Sitio, u: Float) {
    val alto = s.medidas.alto
    val p = listOf(Offset(s.arribaIzq, 0f), Offset(s.arribaDer, 0f), Offset(s.abajoDer, alto), Offset(s.abajoIzq, alto)).map { it * u }
    fun hacia(a: Offset, b: Offset) = a + (b - a) * (RADIO_PANEL * u / (b - a).getDistance())
    p.forEachIndexed { k, esquina ->
        val de = hacia(esquina, p[(k + 3) % 4])
        val a = hacia(esquina, p[(k + 1) % 4])
        if (k == 0) moveTo(de.x, de.y) else lineTo(de.x, de.y)
        quadraticTo(esquina.x, esquina.y, a.x, a.y)
    }
    close()
}

fun contorno(s: Sitio) = GenericShape { tamano, _ -> contorno(s, tamano.width / s.ancho) }
fun silueta(s: Sitio) = Path().apply { contorno(s, 1f) }

fun signo(n: Int): String = if (n < 0) "−${abs(n)}" else "$n"

/** Lo que se ve al fondo de un panel, y el vidrio que lo deja ver. Se comparte con la isla, que asoma sobre varios. */
class Estampa(val sitio: Sitio, val vidrio: Vidrio, val arte: Cuadro?, val fondo: Fondo, val velo: State<Float>) {
    val cristal = Cristal(fondo, girado = !sitio.abajo) { SOMBRA_VELO.copy(alpha = velo.value) }
}

/**
 * Con [enciende], el panel aparece a oscuras y se ilumina al llegarle la vez. [cuadro] sustituye al cristal mientras el
 * jugador siga en pie. [oscuro], de 0 a 1, es lo que se apaga.
 */
@Composable
fun estampa(sitio: Sitio, jugador: EstadoJugador, oscuro: Float, enciende: Boolean, cuadro: Cuadro?): Estampa {
    val caido = jugador.causa != null
    val arte = cuadro.takeIf { !caido }
    val velo = velo(oscuro, enciende, orden = sitio.jugador)
    val vidrio = remember(sitio.jugador, caido, jugador.grieta) { vidrio(sitio.jugador, caido, jugador.grieta) }
    val fondo = remember(sitio, vidrio, arte) {
        copiar(sitio.ancho, sitio.medidas.alto) {
            pared(sitio, vidrio, caido, arte?.imagen, 1f)
            enVidrio(sitio) { grietas(camino(vidrio.astilla), camino(vidrio.grieta), null) }
        }
    }
    return remember(fondo, velo) { Estampa(sitio, vidrio, arte, fondo, velo) }
}

/**
 * El sitio de un jugador, girado hacia él. [pie] es lo que va sobre el vidrio: contadores y nombre. [zona] es el alto de
 * lo que suma y resta, que sin [signos] no se marca: hay una hoja abierta y no caben. [victoria] es por dónde va la
 * celebración de quien [gana].
 */
@Composable
fun Panel(
    estampa: Estampa,
    jugador: EstadoJugador,
    reparto: Reparto,
    numero: Numero,
    zona: Float,
    signos: Boolean,
    nombre: String,
    aviso: Int?,
    gana: Boolean,
    victoria: State<Float>,
    alTocar: (Int) -> Unit,
    pie: @Composable BoxScope.() -> Unit,
) {
    val sitio = estampa.sitio
    val medidas = sitio.medidas
    val caido = jugador.causa != null
    val conArte = estampa.arte != null
    val vida = signo(jugador.vida)
    val cambioVida = paso(jugador.vida)
    val llegaNumero = avance(cambioVida, 340, LLEGA)
    val tinta = if (conArte) TINTA_VIDAS else if (caido) TINTA_CAIDO else COLORES[sitio.jugador].second
    val medio = sitio.medio
    val centro = sitio.medio(numero.y)
    Box(
        Modifier
            .offset(sitio.x.dp, sitio.y.dp)
            .size(sitio.ancho.dp, medidas.alto.dp)
            .rotate(if (sitio.abajo) 0f else 180f)
            // Recorta también los toques, así cada uno va al panel que se ve bajo el dedo.
            .clip(remember(sitio) { contorno(sitio) })
            .semantics { isTraversalGroup = true; contentDescription = nombre },
    ) {
        Pared(estampa, caido, jugador.grieta)
        Destello(sitio, cambioVida)
        Estallido(sitio, estampa.vidrio, caido)
        Marco(sitio)
        if (gana) Gloria(sitio, numero.y, victoria)
        if (estampa.arte != null) Credito(sitio, estampa.arte.artista)
        // Tan alta como la letra y lo que se desplaza: mientras el número no es opaco, lo que sale de esta caja se corta.
        val caja = numero.cuerpo + 90
        Box(
            Modifier
                // Las cifras de Grenze se dibujan algo por debajo del centro de su línea.
                .offset((centro - sitio.ancho / 2).dp, (numero.y - 0.03f * numero.cuerpo - caja / 2).dp)
                .size(sitio.ancho.dp, caja.dp)
                .graphicsLayer {
                    val falta = 1 - llegaNumero.value
                    translationY = (if (cambioVida.ahora > cambioVida.antes) 22 else -22).dp.toPx() * falta
                    alpha = (if (caido) 0.55f else 1f) * (1 - 0.65f * falta) * (if (gana && victoria.value < 1f) 1 - letrero(victoria.value) else 1f)
                },
            contentAlignment = Alignment.Center,
        ) {
            val estilo = cifra(numero.cuerpo, (numero.cuerpo * 0.7f).toInt(), tinta)
            if (conArte) Borde(vida, estilo, if (medidas.grande) 14 else 11)
            BasicText(
                vida,
                Modifier.wrapContentSize(unbounded = true).testTag("vida${sitio.jugador + 1}"),
                estilo,
                overflow = TextOverflow.Visible,
                softWrap = false,
            )
        }
        if (gana) LetreroDeVictoria(sitio, numero.y, victoria)
        if (aviso != null && !caido) {
            val texto = if (aviso > 0) "+$aviso" else signo(aviso)
            val alto = if (medidas.grande) 34 else 26
            val y = when {
                medidas.grande -> numero.y - numero.cuerpo * 0.3f - 40
                medidas.justo -> numero.y - numero.cuerpo * SUBE - alto - 2
                else -> if (sitio.centrado) 38f else 22f
            }
            val estilo = letra(alto, FontWeight.ExtraBold, CREMA, alto, alinear = TextAlign.Center)
            Box(Modifier.offset((centro - 130).dp, y.dp).size(260.dp, alto.dp), Alignment.Center) {
                Borde(texto, estilo, BORDE_AVISO)
                BasicText(texto, Modifier.fillMaxSize().semantics { liveRegion = LiveRegionMode.Polite }, estilo)
            }
        }
        val i = sitio.jugador + 1
        Box(
            Modifier.size(medio.dp, zona.dp)
                .tocarOMantener("Restar 1 vida a $nombre", { alTocar(-1) }, { alTocar(-10) }),
        )
        Box(
            Modifier.offset(medio.dp).size((sitio.ancho - medio).dp, zona.dp)
                .tocarOMantener("Sumar 1 vida a $nombre", { alTocar(1) }, { alTocar(10) }),
        )
        if (signos) {
            Signo(estampa.cristal, reparto.menos, Modifier.testTag("menos$i"), suma = false)
            Signo(estampa.cristal, reparto.mas, Modifier.testTag("mas$i"), suma = true)
        }
        pie()
    }
}

@Composable
private fun Signo(cristal: Cristal, caja: Caja, modifier: Modifier, suma: Boolean) =
    Placa(cristal, caja, VIDRIO_SIGNO, modifier, lente = lenteDeGota(caja.ancho)) {
        Canvas(Modifier.fillMaxSize()) {
            val brazo = size.width * 0.17f
            val grueso = size.width * 0.08f
            drawLine(Color.White, center - Offset(brazo, 0f), center + Offset(brazo, 0f), grueso, StrokeCap.Round)
            if (suma) drawLine(Color.White, center - Offset(0f, brazo), center + Offset(0f, brazo), grueso, StrokeCap.Round)
        }
    }

/** El contorno oscuro de un texto, para dibujar debajo de él. No se lee en voz alta: ya se lee el de encima. */
@Composable
fun Borde(texto: String, estilo: TextStyle, ancho: Int) = BasicText(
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

/** Con todos en una fila, la isla y el micrófono asoman sobre varios paneles. */
private const val BAJO_LA_ISLA_EN_FILA = 114f

/** Quién pintó la ilustración: Scryfall pide nombrarlo. */
@Composable
private fun Credito(sitio: Sitio, artista: String) {
    val (grande, enColumna) = sitio.medidas.run { grande to enColumna }
    // En los paneles de en medio, el micrófono está justo al lado: ahí un nombre largo va en dos líneas, entero.
    val enDosLineas = sitio.centrado || enColumna
    val alto = if (enDosLineas) 30f else 16f
    val y = if (enColumna) BAJO_LA_ISLA_EN_FILA else if (grande) sitio.medidas.tope + 10 else maxOf(sitio.medidas.tope - 4, 14f)
    val margen = if (grande) 20 else 13
    val desde = sitio.izquierda(y, y + alto) + margen
    val hasta = sitio.derecha(y, y + alto) - margen
    val ancho = when {
        // En los más anchos, las cifras son tan altas que lo que se acaba de sumar sale a su lado.
        enColumna -> if (sitio.ancho > 300) sitio.ancho / 2 - margen - 30 else sitio.ancho - 2 * margen
        sitio.centrado -> 94f
        else -> 220f
    }
    Box(
        Modifier.offset((if (sitio.creditoALaDerecha) hasta - ancho else desde).dp, y.dp).width(ancho.dp),
        if (sitio.creditoALaDerecha) Alignment.TopEnd else Alignment.TopStart,
    ) {
        Row(
            Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0x8C090B0E))
                .padding(horizontal = 6.dp)
                .clearAndSetSemantics { contentDescription = "Ilustración de $artista" }
                .testTag("credito${sitio.jugador + 1}"),
            Arrangement.spacedBy(3.dp),
        ) {
            Canvas(Modifier.padding(top = 3.5.dp).size(9.dp)) { enUnidades { scale(9 / 16f, Offset.Zero) { drawPath(PINCEL, Color(CREMA)) } } }
            BasicText(artista, style = letra(12, linea = 15), maxLines = if (enDosLineas) 2 else 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Dibuja con las medidas de la maqueta. */
fun DrawScope.enUnidades(que: DrawScope.() -> Unit) = scale(density, Offset.Zero, que)

/** Lo oscuro que está un cristal. Al empezar, se encienden uno detrás de otro. */
@Composable
private fun velo(destino: Float, enciende: Boolean, orden: Int): State<Float> {
    val quieto = quieto()
    val velo = remember { Animatable(if (enciende && !quieto) 1f else destino) }
    LaunchedEffect(destino) {
        val espera = velo.value == 1f
        velo.animateTo(destino, if (espera) tween(480, 120 + 110 * orden, CAMARA) else tween(500, easing = SUAVE))
    }
    return velo.asState()
}

/** La vidriera, o la ilustración en su lugar; encima, el velo y las grietas. */
@Composable
private fun Pared(estampa: Estampa, caido: Boolean, grieta: Int) {
    val (sitio, v, arte) = Triple(estampa.sitio, estampa.vidrio, estampa.arte)
    val llega = avance(paso(arte), LLEGADA_MS, SUAVE) { it.ahora != null }
    val roto = remember(v) { camino(v.grieta) }
    val largo = remember(roto) { rayaMasLarga(roto) }
    val astillas = remember(v) { camino(v.astilla) }
    val crece = avance(paso(grieta), 420, LLEGA) { it.ahora > it.antes }
    Canvas(Modifier.fillMaxSize()) { enUnidades { pared(sitio, v, caido, arte?.imagen, llega.value) } }
    Canvas(Modifier.fillMaxSize()) {
        // Cada raya sale del golpe hacia fuera: un guion tan largo como la mayor, que va entrando.
        val guion = crece.value.takeIf { it < 1f && largo > 0f }
            ?.let { PathEffect.dashPathEffect(floatArrayOf(largo, largo), largo * (1 - it)) }
        drawRect(SOMBRA_VELO, alpha = estampa.velo.value)
        enUnidades { enVidrio(sitio) { grietas(astillas, roto, guion) } }
    }
}

/** El fondo de un panel, sin velo. Mientras la ilustración llega, con su [alfa], se ve el cristal debajo. */
private fun DrawScope.pared(sitio: Sitio, v: Vidrio, caido: Boolean, imagen: ImageBitmap?, alfa: Float) {
    val m = sitio.medidas
    val todo = Size(sitio.ancho, m.alto)
    val base = Color(if (caido) FONDO_CAIDO else mezcla(COLORES[sitio.jugador].first, PLOMO, 0.55))
    fun suelo(vararg tramos: Pair<Float, Color>) = Brush.verticalGradient(*tramos, endY = m.alto)
    val nada = base.copy(alpha = 0f)
    drawRect(base, size = todo)
    if (imagen == null || alfa < 1f) {
        enVidrio(sitio) { facetas(v) }
        drawRect(suelo(0.52f to nada, 1f to base.copy(alpha = 0.35f)), size = todo)
    }
    if (imagen == null) return
    val e = encuadre(sitio, imagen.width, imagen.height)
    val tamano = IntSize(imagen.width, imagen.height)
    // Agrandada por igual a lo ancho y a lo alto: Scryfall pide no deformarlas.
    clipRect(0f, 0f, sitio.ancho, m.altoArte) {
        translate(e.x, e.y) {
            scale(e.ancho / imagen.width, Offset.Zero) {
                drawImage(imagen, srcSize = tamano, dstSize = tamano, alpha = alfa, filterQuality = FilterQuality.High)
            }
        }
    }
    // Donde la ilustración no llega hasta abajo, se funde con el color de su panel.
    val arte = m.altoArte / m.alto
    val hasta = if (arte < 1) suelo(0.6f * arte to nada, 0.975f * arte to base.copy(alpha = 0.9f), arte to base)
    else suelo(0.52f to nada, 1f to base.copy(alpha = 0.7f))
    drawRect(hasta, size = todo, alpha = alfa)
}

private fun DrawScope.grietas(astillas: Path, roto: Path, guion: PathEffect?) {
    drawPath(astillas, Color.White, 0.26f)
    drawPath(astillas, Color.White, 0.45f, Stroke(1f))
    drawPath(roto, Color(PLOMO), 0.6f, Stroke(5f, join = StrokeJoin.Bevel, pathEffect = guion))
    drawPath(roto, Color.White, 0.9f, Stroke(1.8f, join = StrokeJoin.Bevel, pathEffect = guion))
}

/** El borde del color del jugador. La mitad de fuera la corta el panel. */
@Composable
private fun Marco(sitio: Sitio) {
    val camino = remember(sitio) { silueta(sitio) }
    Canvas(Modifier.fillMaxSize()) {
        enUnidades {
            drawPath(camino, Color(COLORES[sitio.jugador].first), style = Stroke(10f))
            drawPath(camino, Color.White, 0.3f, Stroke(3f))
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
        if (t < 1f) enUnidades {
            translate(sitio.medio, 0f) {
                scale(sitio.medidas.alto / ALTO_HAZ, Offset.Zero) {
                    translate(-420f + 940f * t, 0f) { drawPath(HAZ, Color.White, 0.8f * minOf(t, 1 - t)) }
                }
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
        enUnidades { enVidrio(sitio) { esquirlas(v, caida.value * total) } }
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

/** El ancho de un panel en el que los trazados del cristal se ven enteros. */
private const val ANCHO_VIDRIO = 365f

/** Los trazados del cristal tienen el origen arriba, en el centro del número, que está 150 por debajo. */
private fun DrawScope.enVidrio(sitio: Sitio, que: DrawScope.() -> Unit) {
    val m = sitio.medidas
    val escala = if (m.enColumna) sitio.ancho / ANCHO_VIDRIO else if (m.grande) 1.9f else 1.16f
    translate(sitio.medio, m.yVidas - if (m.grande || m.enColumna) 150 * escala else 145f) { scale(escala, Offset.Zero, que) }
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
