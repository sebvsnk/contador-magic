package com.mesamagic.contador.mesa

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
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
import kotlin.math.abs

/** Alto de la zona que suma y resta; debajo van los contadores y el nombre. */
private const val ALTO_TOQUE = 212
private const val TINTA_CAIDO = 0xFFD6D2C8
private const val FONDO_CAIDO = 0xFF16181D
private const val LADO_SIGNO = 52

/** El contorno inclinado. Recorta también los toques, así cada uno va al panel que se ve bajo el dedo. */
fun contorno(s: Sitio) = GenericShape { tamano, _ ->
    val u = tamano.width / s.ancho
    moveTo(s.arribaIzq * u, 0f)
    lineTo(s.arribaDer * u, 0f)
    lineTo(s.abajoDer * u, tamano.height)
    lineTo(s.abajoIzq * u, tamano.height)
    close()
}

fun signo(n: Int): String = if (n < 0) "−${abs(n)}" else "$n"

/** El sitio de un jugador, girado hacia él. [pie] es lo que va bajo la repisa: contadores y nombre. */
@Composable
fun Panel(
    sitio: Sitio,
    jugador: EstadoJugador,
    activo: Boolean,
    nombre: String,
    aviso: Int?,
    alTocar: (Int) -> Unit,
    pie: @Composable BoxScope.() -> Unit,
) {
    val caido = jugador.causa != null
    val (fondo, tinta) = if (caido) FONDO_CAIDO to TINTA_CAIDO else COLORES[sitio.jugador]
    val vida = signo(jugador.vida)
    val cuerpo = when (vida.length) {
        1, 2 -> 214
        3 -> 150
        else -> 112
    }
    val medio = sitio.medio
    Box(
        Modifier
            .offset(sitio.x.dp, sitio.y.dp)
            .size(sitio.ancho.dp, ALTO_PANEL.dp)
            .rotate(if (sitio.abajo) 0f else 180f)
            .clip(remember(sitio) { contorno(sitio) })
            .background(Color(fondo))
            .semantics { isTraversalGroup = true; contentDescription = nombre },
    ) {
        Cristal(sitio, caido, jugador.grieta, velo = if (caido) 0.35f else if (activo) 0f else 0.3f)
        Box(
            Modifier
                .offset((medio - 130).dp, (130 - 0.372f * cuerpo).dp)
                .size(260.dp, 144.dp)
                .alpha(if (caido) 0.55f else 1f),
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
        val signoIzq = maxOf(sitio.izquierda(138f) + 10, medio - 290)
        val signoDer = minOf(sitio.derecha(138f) - 10, medio + 290) - LADO_SIGNO
        Mitad(0f, medio, signoIzq, "Restar 1 vida a $nombre", { alTocar(-1) }, { alTocar(-10) }, suma = false)
        Mitad(medio, sitio.ancho, signoDer, "Sumar 1 vida a $nombre", { alTocar(1) }, { alTocar(10) }, suma = true)
        pie()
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
                .testTag(if (suma) "mas" else "menos"),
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

/** La vidriera: facetas, silueta, repisa, velo de quien no tiene el turno y grietas. */
@Composable
private fun Cristal(sitio: Sitio, caido: Boolean, grieta: Int, velo: Float) {
    val v = remember(sitio.jugador, caido, grieta) { vidrio(sitio.jugador, caido, grieta) }
    val oscuro = if (caido) PLOMO else mezcla(COLORES[sitio.jugador].first, 0xFF1A1408, 0.55)
    val roto = remember(v) { camino(v.grieta) }
    val astillas = remember(v) { camino(v.astilla) }
    Canvas(Modifier.fillMaxSize()) { enPanel(sitio) { facetas(v) } }
    Canvas(Modifier.fillMaxSize()) {
        enPanel(sitio) {
            drawRect(Color(oscuro), Offset(-900f, 0f), Size(1800f, ALTO_PANEL), velo)
            drawPath(astillas, Color.White, 0.26f)
            drawPath(astillas, Color.White, 0.45f, Stroke(1f))
            drawPath(roto, Color(PLOMO), 0.6f, Stroke(5f, join = StrokeJoin.Bevel))
            drawPath(roto, Color.White, 0.9f, Stroke(1.8f, join = StrokeJoin.Bevel))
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

/** Nombre, comandante y, si le toca, «Su turno». */
@Composable
fun BoxScope.Rotulo(sitio: Sitio, nombre: String, comandante: String, tinta: Long, etiqueta: @Composable () -> Unit) {
    Row(
        Modifier.offset(sitio.xFichas.dp, 304.dp).size(sitio.anchoFichas.dp, 52.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Linea(nombre, letra(26, FontWeight.ExtraBold, tinta, 29))
            if (comandante.isNotEmpty()) Linea(comandante, letra(18, color = tinta, linea = 20))
        }
        etiqueta()
    }
}

/** Etiqueta pequeña a la derecha del nombre. */
@Composable
fun Etiqueta(texto: String, fondo: Long, tinta: Long, modifier: Modifier = Modifier) = BasicText(
    texto,
    modifier.clip(Esquina).background(Color(fondo)).padding(horizontal = 12.dp, vertical = 6.dp),
    letra(19, FontWeight.ExtraBold, tinta),
    maxLines = 1,
)
