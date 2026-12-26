package com.mesamagic.contador.mesa

import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mesamagic.contador.dibujo.COLORES
import com.mesamagic.contador.dibujo.CREMA
import com.mesamagic.contador.dibujo.Caja
import com.mesamagic.contador.dibujo.DORADO
import com.mesamagic.contador.dibujo.PLOMO
import com.mesamagic.contador.dibujo.Sitio
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private const val VICTORIA_MS = 4600

/** Antes caen los cristales de quien acaba de perder. */
private const val ESPERA_MS = 350f
private const val ORO_CLARO = 0xFFFFE9A8

/** De 0 a 1 mientras se celebra que alguien ha ganado. Al abrir una partida ya ganada no se celebra otra vez: vale 1. */
@Composable
fun victoria(ganador: Int?): State<Float> = avance(paso(ganador), VICTORIA_MS, LinearEasing) { it.ahora != null }

/** Por dónde va, de 0 a 1, lo que dura desde [de] hasta [a]. */
private fun entre(ms: Float, de: Float, a: Float) = ((ms - de) / (a - de)).coerceIn(0f, 1f)

/** Lo que se ve de algo que llega en [llega] y se va en [sale]. */
private fun presencia(t: Float, llega: Pair<Float, Float>, sale: Pair<Float, Float>): Float {
    val ms = t * VICTORIA_MS
    return LLEGA.transform(entre(ms, llega.first, llega.second)) * (1 - SUAVE.transform(entre(ms, sale.first, sale.second)))
}

private fun luz(t: Float) = presencia(t, ESPERA_MS to 1000f, 3500f to VICTORIA_MS.toFloat())

/** El letrero ocupa el lugar de las vidas, que mientras tanto no se ven. */
fun letrero(t: Float) = presencia(t, 550f to 1050f, 3400f to 3900f)

/** Un haz: una cuña que sale del centro, tan larga como haga falta. */
private const val HACES = 14
private val CUNA = Path().apply {
    val medio = (PI / HACES / 2).toFloat()
    moveTo(0f, 0f)
    lineTo(cos(medio), -sin(medio))
    lineTo(cos(medio), sin(medio))
    close()
}

/** La luz que sale de detrás de las vidas de quien gana, y su marco de oro, que se queda. [y] es la altura de las vidas. */
@Composable
fun Gloria(sitio: Sitio, y: Float, victoria: State<Float>) {
    val borde = remember(sitio) { silueta(sitio) }
    Canvas(Modifier.fillMaxSize().testTag("oro${sitio.jugador + 1}")) {
        val t = victoria.value
        val ms = t * VICTORIA_MS
        enUnidades {
            val centro = Offset(sitio.medio(y), y)
            val lejos = hypot(sitio.ancho, sitio.medidas.alto)
            val luz = luz(t)
            if (luz > 0f && t < 1f) {
                val haz = Brush.radialGradient(
                    0f to Color(ORO_CLARO).copy(alpha = 0.55f), 0.45f to Color(DORADO).copy(alpha = 0.28f), 1f to Color.Transparent,
                    center = Offset.Zero, radius = 1f,
                )
                translate(centro.x, centro.y) {
                    for (k in 0 until HACES) rotate(360f * k / HACES + 0.012f * ms, Offset.Zero) {
                        scale(lejos * 0.75f, Offset.Zero) { drawPath(CUNA, haz, luz, blendMode = BlendMode.Screen) }
                    }
                }
                val radio = minOf(sitio.ancho, sitio.medidas.alto) * (0.5f + 0.12f * luz)
                val halo = Brush.radialGradient(
                    0f to Color(ORO_CLARO).copy(alpha = 0.8f), 0.4f to Color(DORADO).copy(alpha = 0.45f), 1f to Color.Transparent,
                    center = centro, radius = radio,
                )
                drawCircle(halo, radio, centro, luz)
                // La onda que lo empieza todo.
                val onda = entre(ms, ESPERA_MS, 1250f)
                if (onda > 0f && onda < 1f) {
                    drawCircle(Color(ORO_CLARO), lejos * 0.7f * LLEGA.transform(onda), centro, 1 - onda, Stroke(10f * (1 - onda) + 1))
                }
            }
            val oro = if (t < 1f) entre(ms, ESPERA_MS, 1100f) else 1f
            drawPath(borde, Color(DORADO), oro, Stroke(18f, join = StrokeJoin.Round))
            drawPath(borde, Color(ORO_CLARO), oro, Stroke(7f, join = StrokeJoin.Round))
        }
    }
}

/** «Victoria», encima de las vidas de quien gana. */
@Composable
fun LetreroDeVictoria(sitio: Sitio, y: Float, victoria: State<Float>) {
    val aLaVista by remember(victoria) { derivedStateOf { victoria.value < 1f && letrero(victoria.value) > 0f } }
    if (!aLaVista) return
    val cuerpo = ((sitio.ancho - 34) / ANCHO_VICTORIA).coerceAtMost(if (sitio.medidas.grande) 190f else 132f).toInt()
    val alto = cuerpo * 1.5f
    Box(
        Modifier
            .offset((sitio.medio(y) - sitio.ancho / 2).dp, (y - 0.03f * cuerpo - alto / 2).dp)
            .size(sitio.ancho.dp, alto.dp)
            .graphicsLayer {
                val esta = letrero(victoria.value)
                val llegando = victoria.value < 0.5f
                alpha = esta
                (if (llegando) 0.55f + 0.45f * esta else 1f + 0.12f * (1 - esta)).let { scaleX = it; scaleY = it }
            },
        Alignment.Center,
    ) {
        val estilo = cifra(cuerpo, cuerpo, ORO_CLARO)
        Borde("Victoria", estilo, if (cuerpo > 80) 12 else 8)
        BasicText(
            "Victoria",
            Modifier.wrapContentSize(unbounded = true).testTag("victoria${sitio.jugador + 1}"),
            estilo,
            overflow = TextOverflow.Visible,
            softWrap = false,
        )
    }
}

/** Lo que mide de ancho «Victoria», en proporción al tamaño de la letra. */
private const val ANCHO_VICTORIA = 3.5f

/** Un trozo de cristal que salta. Distancias en unidades y segundos. */
private class Cristalito(val camino: Path, val color: Color, val vx: Float, val vy: Float, val giro: Float, val vuelco: Float, val nace: Float)

private const val CRISTALES = 116
private const val GRAVEDAD = 620f
private const val VUELO_S = 3.3f

/** Siempre los mismos: así todas las victorias son igual de vistosas. */
private val CRISTALITOS: List<Cristalito> by lazy {
    val azar = Random(20)
    fun de(a: Float, b: Float) = a + (b - a) * azar.nextFloat()
    val colores = COLORES.map { it.first } + listOf(DORADO, ORO_CLARO, CREMA)
    List(CRISTALES) { k ->
        val lados = 3 + k % 2
        val radio = de(11f, 27f)
        val camino = Path().apply {
            for (l in 0 until lados) {
                val a = 2 * PI.toFloat() * (l + de(-0.28f, 0.28f)) / lados
                val r = radio * de(0.65f, 1.15f)
                if (l == 0) moveTo(r * cos(a), r * sin(a)) else lineTo(r * cos(a), r * sin(a))
            }
            close()
        }
        val rumbo = de(-PI.toFloat() * 0.96f, -PI.toFloat() * 0.04f)
        val fuerza = de(260f, 980f)
        Cristalito(
            camino, Color(colores[k % colores.size]), fuerza * cos(rumbo), fuerza * sin(rumbo),
            giro = de(-320f, 320f), vuelco = de(3f, 9f), nace = if (k % 4 < 2) de(0f, 0.3f) else de(0.3f, 0.9f),
        )
    }
}

/** Cristales de todos los colores que saltan desde el panel de quien gana, por encima de toda la [mesa]. */
@Composable
fun Cristales(sitio: Sitio, y: Float, mesa: Caja, victoria: State<Float>) {
    val volando by remember(victoria) { derivedStateOf { victoria.value < 1f && victoria.value * VICTORIA_MS >= ESPERA_MS } }
    if (!volando) return
    Canvas(Modifier.enZona(mesa).testTag("cristales")) {
        val s = (victoria.value * VICTORIA_MS - ESPERA_MS) / 1000
        // Caen hacia quien ha ganado: en su panel, arriba es lejos de esa persona.
        val x = sitio.medio(y)
        val origen = if (sitio.abajo) Offset(sitio.x + x, sitio.y + y)
        else Offset(sitio.x + sitio.ancho - x, sitio.y + sitio.medidas.alto - y)
        enUnidades {
            translate(origen.x, origen.y) { rotate(if (sitio.abajo) 0f else 180f, Offset.Zero) { for (c in CRISTALITOS) cristalito(c, s - c.nace) } }
        }
    }
}

private fun DrawScope.cristalito(c: Cristalito, s: Float) {
    if (s <= 0f || s >= VUELO_S) return
    val alfa = ((VUELO_S - s) / 0.7f).coerceAtMost(1f)
    translate(c.vx * s, c.vy * s + GRAVEDAD * s * s / 2) {
        rotate(c.giro * s, Offset.Zero) {
            // Al dar la vuelta en el aire se ve de canto.
            val canto = cos(c.vuelco * s)
            scale(1f, if (canto < 0) minOf(canto, -0.12f) else maxOf(canto, 0.12f), Offset.Zero) {
                drawPath(c.camino, c.color, alfa)
                drawPath(c.camino, Color(PLOMO), alfa, Stroke(2.5f, join = StrokeJoin.Round))
                drawPath(c.camino, Color.White, alfa * 0.45f * canto.coerceAtLeast(0f))
            }
        }
    }
}
