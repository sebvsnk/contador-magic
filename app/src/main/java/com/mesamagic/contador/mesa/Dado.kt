package com.mesamagic.contador.mesa

import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.dp
import com.mesamagic.contador.R
import com.mesamagic.contador.dibujo.COLORES
import com.mesamagic.contador.dibujo.Caja
import com.mesamagic.contador.dibujo.CaraDado
import com.mesamagic.contador.dibujo.Cuerpo
import com.mesamagic.contador.dibujo.EJE_X
import com.mesamagic.contador.dibujo.EJE_Y
import com.mesamagic.contador.dibujo.EJE_Z
import com.mesamagic.contador.dibujo.Giro
import com.mesamagic.contador.dibujo.PLOMO
import com.mesamagic.contador.dibujo.Pose
import com.mesamagic.contador.dibujo.Sitio
import com.mesamagic.contador.dibujo.Vec
import com.mesamagic.contador.dibujo.cuerpo
import com.mesamagic.contador.dibujo.dibujo
import com.mesamagic.contador.dibujo.giro
import com.mesamagic.contador.dibujo.rueda
import com.mesamagic.contador.dibujo.salto
import com.mesamagic.contador.dibujo.tono
import com.mesamagic.contador.juego.Azar
import com.mesamagic.contador.juego.Tirada
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/** Lo que mide de radio parado, y a qué distancia se mira: cuanto más cerca, más se nota lo que sobresale. */
private const val RADIO_DADO = 80f
private const val OJO = 4.4f
private val LUZ = Vec(-0.5f, 0.62f, 0.6f).unitario()
private val BRILLO = (LUZ + EJE_Z).unitario()

/** Un cristal o una moneda que se ha lanzado: por dónde va y de qué color es. */
private class Lanzado(val que: Azar, val vidrio: Long, val tinta: Long, val vuelo: (Float) -> Pose)

/** Entra por el borde de quien tira y se para mirando hacia su sitio. */
private fun lanzar(tirada: Tirada, sitio: Sitio, mesa: Caja, centro: Pair<Float, Float>): Lanzado {
    val (vidrio, tinta) = COLORES[sitio.jugador]
    val haciaSuSitio = giro(EJE_Z, if (sitio.abajo) 0f else PI.toFloat())
    if (tirada.que == Azar.MONEDA) {
        val lado = giro(EJE_X, -0.3f) * giro(EJE_Y, if (tirada.resultado == 1) 0f else PI.toFloat())
        return Lanzado(tirada.que, ORO, tinta, salto(centro, haciaSuSitio * lado))
    }
    val azar = Random.Default
    val x = sitio.x + sitio.ancho / 2 + (azar.nextFloat() - 0.5f) * sitio.ancho * 0.3f
    val y = if (sitio.abajo) mesa.abajo + RADIO_DADO else mesa.y - RADIO_DADO
    val parado = haciaSuSitio * cuerpo(tirada.que).parado(tirada.resultado)
    return Lanzado(tirada.que, vidrio, tinta, rueda(x to y, centro, parado, azar))
}

/** Del centro al borde del recuadro en que se dibuja, con sitio para la sombra cuando está en lo más alto. */
private val Azar.margen get() = if (this == Azar.MONEDA) 320 else 260

/**
 * Lo lanzado, por encima de la mesa. No recibe toques: mientras rueda se puede seguir contando. El recuadro viaja con
 * él y recorta, para que en cada fotograma solo se repinte ese trozo y no la mesa entera.
 */
@Composable
fun Rodando(salida: Salida, sitios: List<Sitio>, turno: Int, mesa: Caja, centro: Pair<Float, Float>) {
    // El color y el sitio son los de cuando se tiró.
    val lanzado = remember(salida.tirada.id) { lanzar(salida.tirada, sitios.first { it.jugador == turno }, mesa, centro) }
    val numeros = numeros()
    val pincel = remember { Path() }
    val margen = lanzado.que.margen
    Canvas(
        Modifier.offset((-margen).dp, (-margen).dp).size((2 * margen).dp).graphicsLayer {
            val pose = lanzado.vuelo(salida.vuelo())
            translationX = pose.x.dp.toPx()
            translationY = pose.y.dp.toPx()
            clip = true
        },
    ) {
        scale(density, Offset.Zero) { translate(margen.toFloat(), margen.toFloat()) {
            val pose = lanzado.vuelo(salida.vuelo())
            sombra(pose, lanzado.vidrio)
            val vista = Vista(pose, pincel)
            if (lanzado.que == Azar.MONEDA) moneda(vista) else dado(vista, cuerpo(lanzado.que), lanzado.vidrio, lanzado.tinta, numeros)
        } }
    }
}

private const val LETRA_NUMEROS = 100f

/** Los números del 1 al 20 como trazos, centrados: tumbados sobre una cara se ven nítidos a cualquier tamaño. */
@Composable
private fun numeros(): List<Path> {
    val recursos = LocalResources.current
    return remember(recursos) {
        val letra = Paint().apply {
            typeface = recursos.getFont(R.font.grenze_700)
            textSize = LETRA_NUMEROS
            fontFeatureSettings = "lnum"
        }
        List(20) {
            val trazo = android.graphics.Path()
            val texto = "${it + 1}"
            letra.getTextPath(texto, 0, texto.length, 0f, 0f, trazo)
            val caja = RectF().also { c -> trazo.computeBounds(c, true) }
            trazo.offset(-caja.centerX(), -caja.centerY())
            trazo.asComposePath()
        }
    }
}

/** Pasa del cuerpo al recuadro, con el centro del dado en 0, 0. [camino] se reutiliza en cada trazo. */
private class Vista(val pose: Pose, val camino: Path, talla: Float = 1f) {
    val radio = RADIO_DADO * (1 + pose.alto * 0.42f) * talla
    private val y = -pose.alto * 26

    fun con(talla: Float) = Vista(pose, camino, talla)

    fun plano(v: Vec): Offset {
        val k = radio * OJO / (OJO - v.z)
        return Offset(v.x * k, y - v.y * k)
    }

    /** Si una cara que mira hacia [normal] y pasa por [punto] se ve desde arriba. */
    fun seVe(normal: Vec, punto: Vec) = normal.punto(EJE_Z * OJO - punto) > 0

    fun traza(puntos: List<Offset>): Path {
        camino.rewind()
        puntos.forEachIndexed { i, p -> if (i == 0) camino.moveTo(p.x, p.y) else camino.lineTo(p.x, p.y) }
        camino.close()
        return camino
    }

    /** Pone el papel sobre una cara: lo que se dibuje después sale tumbado con ella. */
    fun papel(centro: Vec, derecha: Vec, arriba: Vec, escala: Float): Matrix {
        val e = 0.02f
        val o = plano(centro)
        val x = (plano(centro + derecha * e) - o) * (escala / e)
        val y = (o - plano(centro + arriba * e)) * (escala / e)
        return Matrix().apply {
            this[0, 0] = x.x
            this[0, 1] = x.y
            this[1, 0] = y.x
            this[1, 1] = y.y
            this[3, 0] = o.x
            this[3, 1] = o.y
        }
    }
}

private fun borde(ancho: Float) = Stroke(ancho, join = StrokeJoin.Round)

private fun DrawScope.dado(mesa: Vista, cuerpo: Cuerpo, vidrio: Long, tinta: Long, numeros: List<Path>) {
    val vista = mesa.con(cuerpo.talla)
    val giro = mesa.pose.giro
    val r = vista.radio
    val (delante, detras) = cuerpo.caras.partition { vista.seVe(giro * it.normal, giro * it.centro) }
    // Es vidrio: las de detrás se adivinan a través de las de delante.
    for (cara in detras) {
        val trazo = vista.traza(cara.vertices.map { vista.plano(giro * it) })
        drawPath(trazo, Color(tono(vidrio, -0.62)))
        drawPath(trazo, Color(PLOMO), style = borde(r * 0.03f))
    }
    val base = if (cuerpo.caras.size == 4) -0.2 else -0.42
    for (cara in delante) {
        cristal(vista, giro, cara, vidrio, base)
        for (marca in cara.marcas) {
            val arriba = giro * marca.arriba
            val papel = vista.papel(giro * marca.centro, arriba.cruz(giro * cara.normal), arriba, marca.cuerpo / LETRA_NUMEROS)
            withTransform({ transform(papel) }) {
                val numero = numeros[marca.numero - 1]
                drawPath(numero, Color(tinta))
                // Para no confundir el 6 con el 9.
                if (cuerpo.caras.size > 8 && (marca.numero == 6 || marca.numero == 9)) {
                    drawRect(Color(tinta), Offset(-20f, numero.getBounds().bottom + 8), Size(40f, 8f))
                }
            }
        }
        drawPath(vista.traza(cara.vertices.map { vista.plano(giro * it) }), Color(PLOMO), style = borde(r * 0.045f))
    }
}

/** Una cara de delante: más clara hacia la luz, con su brillo y un canto fino por dentro del plomo. */
private fun DrawScope.cristal(vista: Vista, giro: Giro, cara: CaraDado, vidrio: Long, base: Double) {
    val normal = giro * cara.normal
    val luz = normal.punto(LUZ)
    val t = base + maxOf(-0.2f, luz) * 0.62
    val puntos = cara.vertices.map { vista.plano(giro * it) }
    val desde = puntos.minBy { it.x * 0.6f + it.y }
    val hasta = puntos.maxBy { it.x * 0.6f + it.y }
    val trazo = vista.traza(puntos)
    drawPath(
        trazo,
        Brush.linearGradient(
            0f to Color(tono(vidrio, t + 0.13)).copy(alpha = 0.94f),
            0.55f to Color(tono(vidrio, t)).copy(alpha = 0.9f),
            1f to Color(tono(vidrio, t + 0.09)).copy(alpha = 0.84f),
            start = desde, end = hasta,
        ),
    )
    val brillo = maxOf(0f, normal.punto(BRILLO)).pow(18) * 0.24f
    if (brillo > 0.01f) {
        drawPath(trazo, Brush.linearGradient(0f to Color.White.copy(alpha = brillo), 0.6f to Color.Transparent, start = desde, end = hasta))
    }
    val medio = vista.plano(giro * cara.centro)
    drawPath(
        vista.traza(puntos.map { medio + (it - medio) * 0.93f }),
        Color.White.copy(alpha = 0.1f + maxOf(0f, luz) * 0.3f),
        style = borde(vista.radio * 0.014f),
    )
}

private const val ORO = 0xFFE0A526
private const val CANTO = 0.1f
private val BORDE_MONEDA = List(44) { (it * 2 * PI / 44).let { g -> cos(g).toFloat() to sin(g).toFloat() } }

private fun DrawScope.moneda(mesa: Vista) {
    val vista = mesa.con(0.92f)
    val giro = mesa.pose.giro
    val r = vista.radio
    val eje = giro * EJE_Z
    val cara = vista.seVe(eje, eje * CANTO)
    val s = if (cara) 1f else -1f
    fun aro(z: Float) = BORDE_MONEDA.map { (x, y) -> vista.plano(giro * Vec(x, y, z)) }
    val detras = aro(-CANTO * s)
    val delante = aro(CANTO * s)
    for (aro in listOf(detras, delante)) drawPath(vista.traza(aro), Color(PLOMO), style = borde(r * 0.09f))
    for (i in delante.indices) {
        val j = (i + 1) % delante.size
        val color = Color(if (i % 2 == 0) 0xFFC98B2C else 0xFF9A6430)
        val trozo = vista.traza(listOf(detras[i], detras[j], delante[j], delante[i]))
        drawPath(trozo, color)
        drawPath(trozo, color, style = borde(0.6f))
    }
    val luz = maxOf(0f, (eje * s).punto(LUZ))
    // Es el mismo dibujo del botón, de 32 × 32 y con el aro a 14 del centro.
    withTransform({
        transform(vista.papel(eje * (CANTO * s), giro * EJE_X * s, giro * EJE_Y, 1 / 14f))
        translate(-16f, -16f)
    }) {
        for (capa in dibujo(Azar.MONEDA, if (cara) 1 else 2).capas) {
            drawPath(capa.camino, Color(tono(capa.color!!, luz * 0.5 - 0.32)))
            drawPath(capa.camino, Color(PLOMO), style = borde(capa.borde * 0.6f))
        }
    }
}

/** Su sombra, y la luz de color que pasa por el vidrio. Al subir se aleja y se difumina. */
private fun DrawScope.sombra(pose: Pose, vidrio: Long) {
    val h = pose.alto
    val ancho = 1 + h * 0.9f
    fun mancha(dx: Float, dy: Float, radio: Float, color: Color) {
        val centro = Offset(RADIO_DADO * dx, RADIO_DADO * dy)
        drawCircle(Brush.radialGradient(0.35f to color, 1f to color.copy(alpha = 0f), center = centro, radius = radio), radio, centro)
    }
    mancha(0.14f + h * 0.8f, 0.2f + h * 1.1f, RADIO_DADO * 1.12f * ancho, Color.Black.copy(alpha = 0.62f / ancho))
    mancha(0.34f + h, 0.46f + h * 1.3f, RADIO_DADO * 0.8f * ancho, Color(vidrio).copy(alpha = 0.5f / ancho))
}
