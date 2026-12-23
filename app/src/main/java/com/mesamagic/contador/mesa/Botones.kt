package com.mesamagic.contador.mesa

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.isOutOfBounds
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import com.mesamagic.contador.dibujo.Alegreya
import com.mesamagic.contador.dibujo.BORDE
import com.mesamagic.contador.dibujo.CREMA
import com.mesamagic.contador.dibujo.Grenze
import com.mesamagic.contador.dibujo.PLOMO
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

const val MANTENER_MS = 550L
val Esquina = RoundedCornerShape(3.dp)

/** Letra de los textos. */
fun letra(
    tamano: Int,
    peso: FontWeight = FontWeight.Medium,
    color: Long = CREMA,
    linea: Int? = null,
    familia: FontFamily = Alegreya,
    alinear: TextAlign = TextAlign.Unspecified,
) = TextStyle(
    color = Color(color),
    fontSize = tamano.sp,
    fontWeight = peso,
    fontFamily = familia,
    fontFeatureSettings = "lnum",
    lineHeight = linea?.sp ?: TextUnit.Unspecified,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    textAlign = alinear,
)

/** Letra gótica de las cifras y los títulos. */
fun cifra(tamano: Int, linea: Int, color: Long = CREMA) =
    letra(tamano, FontWeight.Bold, color, linea, Grenze, TextAlign.Center)

/**
 * Una sola línea; si no cabe, acaba en puntos suspensivos. Ocupa justo el interlineado del estilo:
 * por su cuenta, Compose lo ignora cuando es menor que la altura natural de la letra.
 */
@Composable
fun Linea(texto: String, estilo: TextStyle, modifier: Modifier = Modifier) = BasicText(
    texto,
    if (estilo.lineHeight.isSpecified) modifier.height(estilo.lineHeight.value.dp).wrapContentHeight(unbounded = true)
    else modifier,
    estilo,
    overflow = TextOverflow.Ellipsis,
    softWrap = false,
    maxLines = 1,
)

/** Botón de texto: relleno con [fondo], o solo con borde si es nulo. */
@Composable
fun Boton(
    texto: String,
    alPulsar: () -> Unit,
    modifier: Modifier = Modifier,
    fondo: Long? = null,
    tinta: Long = if (fondo == null) CREMA else PLOMO,
    alto: Int = 48,
    margen: Int = 16,
    tamano: Int = 18,
    icono: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(
        modifier
            .height(alto.dp)
            .clip(Esquina)
            .then(if (fondo == null) Modifier.border(1.dp, Color(BORDE), Esquina) else Modifier.background(Color(fondo)))
            .clickable(role = Role.Button, onClick = alPulsar)
            .padding(horizontal = margen.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icono?.invoke(this)
        Linea(texto, letra(tamano, if (fondo == null) FontWeight.Bold else FontWeight.ExtraBold, tinta))
    }
}

/** Botón cuadrado con un signo. Con [alMantener], mantenerlo pulsado hace otra cosa. */
@Composable
fun BotonSigno(
    signo: String,
    descripcion: String,
    alPulsar: () -> Unit,
    modifier: Modifier = Modifier,
    fondo: Long? = null,
    alMantener: (() -> Unit)? = null,
) {
    Box(
        modifier
            .size(56.dp)
            .clip(Esquina)
            .then(if (fondo == null) Modifier.border(1.dp, Color(BORDE), Esquina) else Modifier.background(Color(fondo)))
            .then(
                if (alMantener != null) Modifier.tocarOMantener(descripcion, alPulsar, alMantener)
                else Modifier.clickable(role = Role.Button, onClick = alPulsar).semantics { contentDescription = descripcion },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Linea(signo, letra(30, FontWeight.ExtraBold))
    }
}

/**
 * Tocar o mantener pulsado, nunca las dos cosas. Cada dedo cuenta por su cuenta: dos personas, o una
 * con dos dedos, pueden tocar la misma zona a la vez. Salirse de ella antes de soltar lo anula.
 */
@Composable
fun Modifier.tocarOMantener(descripcion: String, alTocar: () -> Unit, alMantener: () -> Unit): Modifier {
    val tocar by rememberUpdatedState(alTocar)
    val mantener by rememberUpdatedState(alMantener)
    return semantics {
        role = Role.Button
        contentDescription = descripcion
        onClick { tocar(); true }
        onLongClick { mantener(); true }
    }.pointerInput(Unit) {
        coroutineScope {
            awaitPointerEventScope {
                val esperas = mutableMapOf<PointerId, Job>()
                while (true) {
                    for (dedo in awaitPointerEvent().changes) {
                        if (dedo.changedToDown()) {
                            dedo.consume()
                            esperas[dedo.id] = launch {
                                delay(MANTENER_MS)
                                esperas.remove(dedo.id)
                                mantener()
                            }
                        } else if (dedo.changedToUp()) {
                            dedo.consume()
                            esperas.remove(dedo.id)?.let { it.cancel(); tocar() }
                        } else if (dedo.isConsumed || dedo.isOutOfBounds(size, extendedTouchPadding)) {
                            esperas.remove(dedo.id)?.cancel()
                        }
                    }
                }
            }
        }
    }
}

/** Lo que va encima del vidrio: oscuro para lo que se lee, claro para lo que solo se toca. */
val HUMO = Color(0x8F090B0E)
val HUMO_DENSO = Color(0xC2090B0E)
val VAHO = Color(0x21FFFFFF)
val VAHO_ENCENDIDO = Color(0x57FFFFFF)

/** Una casilla encima del vidrio, con su filo de luz. */
fun Modifier.casilla(fondo: Color, radio: Float, filo: Float = 0.2f) = RoundedCornerShape(radio.dp).let { forma ->
    clip(forma)
        .background(fondo)
        .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = filo), Color.White.copy(alpha = filo * 0.4f))), forma)
}

/** Botón de texto encima del vidrio. Claro si es lo que se espera que toquen. */
@Composable
fun BotonClaro(texto: String, alPulsar: () -> Unit, modifier: Modifier, radio: Float, tamano: Int = 18, fondo: Color = Color(CREMA)) =
    BotonDeVidrio(texto, alPulsar, modifier, radio, tamano, fondo, PLOMO)

@Composable
fun BotonDeVidrio(
    texto: String,
    alPulsar: () -> Unit,
    modifier: Modifier,
    radio: Float,
    tamano: Int = 18,
    fondo: Color = HUMO,
    tinta: Long = CREMA,
) = Box(
    modifier.casilla(fondo, radio).clickable(role = Role.Button, onClick = alPulsar).padding(horizontal = 4.dp),
    Alignment.Center,
) { Linea(texto, letra(tamano, FontWeight.ExtraBold, tinta)) }

/** «−» o «+» encima del vidrio. Con [alMantener], mantenerlo pulsado hace otra cosa. */
@Composable
fun SignoDeVidrio(
    signo: String,
    descripcion: String,
    alPulsar: () -> Unit,
    modifier: Modifier,
    radio: Float,
    fondo: Color = HUMO,
    alMantener: (() -> Unit)? = null,
) = Box(
    modifier.casilla(fondo, radio).then(
        if (alMantener != null) Modifier.tocarOMantener(descripcion, alPulsar, alMantener)
        else Modifier.clickable(role = Role.Button, onClick = alPulsar).semantics { contentDescription = descripcion },
    ),
    Alignment.Center,
) { Linea(signo, letra(30, FontWeight.ExtraBold)) }
