package com.mesamagic.contador.mesa

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.mesamagic.contador.Lienzo
import com.mesamagic.contador.R
import com.mesamagic.contador.dibujo.DORADO
import com.mesamagic.contador.dibujo.PLOMO
import com.mesamagic.contador.dibujo.RELEVO_MS
import com.mesamagic.contador.dibujo.giro
import com.mesamagic.contador.dibujo.ladoDelRoseton
import com.mesamagic.contador.dibujo.tomas
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/** Lo que se tarda en cruzar el rosetón, hasta quedar a oscuras. */
const val SALIDA_MS = 500

/** Lo que tarda después en verse lo que hay detrás. */
const val TELON_MS = 250

private const val DIAMETRO = 340

/** Los cristales pequeños del borde del botón. */
private const val PIEZAS = 16
private const val TINTA_EMPEZAR = 0xFF1C1710
private const val ORO_CLARO = 0xFFFFDF8E
private const val ORO_VIEJO = 0xFFB67A12

/** Rosetones redondos, sin arriba ni abajo: se ven bien desde cualquier lado de la mesa y giren lo que giren. */
private val VIDRIERAS = listOf(
    R.drawable.roseton_dragones,
    R.drawable.roseton_mar,
    R.drawable.roseton_bosque,
    R.drawable.roseton_luz,
    R.drawable.roseton_noche,
)

/**
 * Lo primero que se ve al abrir la app. Sin [seguir] no hay partida a la que volver. Al irse, [salida] va de 0 a 1: se
 * pasa a través del rosetón hasta quedar a oscuras.
 */
@Composable
fun Portada(salida: State<Float>, empezar: () -> Unit, seguir: (() -> Unit)?) {
    Box(
        Modifier.fillMaxSize().background(Color(PLOMO)).graphicsLayer {
            alpha = 1 - salida.value
            (1 + 1.4f * salida.value).let { scaleX = it; scaleY = it }
        },
    ) {
        Rosetones(Modifier.fillMaxSize().testTag("rosetones"))
        Lienzo(fondo = Color.Transparent) { Botones(empezar, seguir) }
    }
}

@Composable
private fun BoxScope.Botones(empezar: () -> Unit, seguir: (() -> Unit)?) {
    val quieto = quieto()
    val llegada = remember { Animatable(if (quieto) 1f else 0f) }
    LaunchedEffect(llegada) { llegada.animateTo(1f, tween(1100, delayMillis = 250, easing = LLEGA)) }
    val llega = Modifier.graphicsLayer {
        alpha = llegada.value.coerceIn(0f, 1f)
        (0.8f + 0.2f * llegada.value).let { scaleX = it; scaleY = it }
    }
    Box(
        Modifier
            .align(Alignment.Center)
            .then(llega)
            .size(DIAMETRO.dp)
            .drawBehind { medallon() }
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = empezar),
        Alignment.Center,
    ) { Linea("Empezar", cifra(66, 66, TINTA_EMPEZAR)) }
    if (seguir != null) BotonDeVidrio(
        "Seguir la partida",
        seguir,
        // Por fuera del aro del rosetón, que crece al acercarse.
        Modifier.align(Alignment.Center).offset(y = 312.dp).then(llega).size(252.dp, 64.dp),
        radio = 32f,
        tamano = 24,
        fondo = HUMO_DENSO,
    )
}

/** El centro del rosetón: un cristal de oro emplomado, rodeado de otros más pequeños. */
private fun DrawScope.medallon() {
    val fuera = size.minDimension / 2
    val dentro = fuera * 0.8f
    val plomo = Color(PLOMO)
    val aura = Brush.radialGradient(0.7f to Color(DORADO).copy(alpha = 0.5f), 1f to Color.Transparent, center = center, radius = fuera * 1.3f)
    drawCircle(aura, fuera * 1.3f)
    for (k in 0 until PIEZAS) {
        val tono = listOf(ORO_CLARO, DORADO, ORO_VIEJO, DORADO)[k % 4]
        drawArc(Color(tono), 360f * k / PIEZAS, 360f / PIEZAS, useCenter = true)
    }
    val sombra = Brush.radialGradient(0.8f to Color.Transparent, 1f to plomo.copy(alpha = 0.45f), center = center, radius = fuera)
    drawCircle(sombra, fuera)
    for (k in 0 until PIEZAS) rotate(360f * k / PIEZAS) {
        drawLine(plomo, center + Offset(dentro, 0f), center + Offset(fuera, 0f), 5.dp.toPx())
    }
    val vidrio = Brush.radialGradient(
        0f to Color(ORO_CLARO), 0.6f to Color(DORADO), 1f to Color(ORO_VIEJO),
        center = center - Offset(dentro * 0.25f, dentro * 0.35f), radius = dentro * 1.5f,
    )
    drawCircle(vidrio, dentro)
    drawCircle(Color.White, dentro - 6.dp.toPx(), alpha = 0.3f, style = Stroke(1.5.dp.toPx()))
    drawCircle(plomo, dentro, style = Stroke(8.dp.toPx()))
    drawCircle(plomo, fuera, style = Stroke(9.dp.toPx()))
}

/** Las vidrieras, una tras otra: giran sin parar mientras se acercan. Con las animaciones quitadas, solo la primera y quieta. */
@Composable
private fun Rosetones(modifier: Modifier) {
    val recursos = LocalContext.current.resources
    val quieto = quieto()
    val listas = remember { mutableStateListOf<ImageBitmap>() }
    var ms by remember { mutableLongStateOf(if (quieto) RELEVO_MS.toLong() else 0L) }
    LaunchedEffect(Unit) {
        val opciones = BitmapFactory.Options().apply {
            inScaled = false
            // Va derecha a la memoria gráfica: así no da un tirón la primera vez que se dibuja.
            inPreferredConfig = Bitmap.Config.HARDWARE
        }
        for (v in VIDRIERAS) listas += withContext(Dispatchers.IO) { BitmapFactory.decodeResource(recursos, v, opciones) }.asImageBitmap()
    }
    val hayUna = listas.isNotEmpty()
    LaunchedEffect(hayUna) {
        if (!hayUna || quieto) return@LaunchedEffect
        val desde = withInfiniteAnimationFrameMillis { it }
        while (true) withInfiniteAnimationFrameMillis { ms = it - desde }
    }
    Canvas(modifier) {
        drawRect(Color(PLOMO))
        val lado = ladoDelRoseton(size.width, size.height).roundToInt()
        val esquina = IntOffset(((size.width - lado) / 2).roundToInt(), ((size.height - lado) / 2).roundToInt())
        rotate(giro(ms)) {
            for (t in tomas(ms, VIDRIERAS.size)) listas.getOrNull(t.vidriera)?.let { vidriera ->
                scale(t.escala) {
                    drawImage(vidriera, dstOffset = esquina, dstSize = IntSize(lado, lado), alpha = t.alfa, filterQuality = FilterQuality.Medium)
                }
            }
        }
        // La luz entra por el centro.
        drawRect(Brush.radialGradient(0.35f to Color.Transparent, 1f to Color(PLOMO).copy(alpha = 0.5f), center = center, radius = lado / 2f))
    }
}
