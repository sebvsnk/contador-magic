package com.mesamagic.contador.mesa

import android.graphics.BitmapShader
import android.graphics.Paint
import android.graphics.RuntimeShader
import android.graphics.Shader
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.mesamagic.contador.dibujo.Caja
import kotlin.math.ceil

/** Hasta dónde llega la sombra alrededor de una placa. */
private const val SOMBRA = 24f

/**
 * Una placa de vidrio en una sola pasada: lo de detrás, desenfocado y doblado junto al canto; el tinte; el filo de luz,
 * que viene de arriba a la izquierda, y la sombra. Todo en unidades de la maqueta.
 */
private const val VIDRIO = """
uniform shader fondo;
uniform float2 origen;
uniform float2 tamano;
uniform float radio;
uniform float canto;
uniform float fuerza;
uniform float luz;
uniform float sentido;
uniform float escala;
uniform float4 arriba;
uniform float4 abajo;
uniform float4 velo;

float borde(float2 p) {
    float2 q = abs(p - tamano * 0.5) - tamano * 0.5 + radio;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - radio;
}

float3 detras(float2 p) {
    float3 c = fondo.eval(p).rgb * 0.2;
    c += fondo.eval(p + float2(2.4, 0.0)).rgb * 0.1;
    c += fondo.eval(p - float2(2.4, 0.0)).rgb * 0.1;
    c += fondo.eval(p + float2(0.0, 2.4)).rgb * 0.1;
    c += fondo.eval(p - float2(0.0, 2.4)).rgb * 0.1;
    c += fondo.eval(p + float2(1.7, 1.7)).rgb * 0.1;
    c += fondo.eval(p - float2(1.7, 1.7)).rgb * 0.1;
    c += fondo.eval(p + float2(1.7, -1.7)).rgb * 0.1;
    c += fondo.eval(p - float2(1.7, -1.7)).rgb * 0.1;
    return c;
}

half4 main(float2 p) {
    float d = borde(p);
    float dentro = clamp(0.5 - d * escala, 0.0, 1.0);
    float lejos = borde(p - float2(0.0, 8.0 * sentido)) + 6.0;
    float sombra = max(0.6 * (1.0 - smoothstep(-20.0, 20.0, lejos)), 0.22 * (1.0 - smoothstep(0.5, 1.5, d)));
    if (dentro <= 0.0) return half4(0.0, 0.0, 0.0, half(sombra));

    float2 n = float2(borde(p + float2(0.5, 0.0)) - borde(p - float2(0.5, 0.0)),
                      borde(p + float2(0.0, 0.5)) - borde(p - float2(0.0, 0.5)));
    n /= max(length(n), 0.001);
    float k = smoothstep(0.0, 1.0, 1.0 + d / canto);
    float3 c = detras(origen + p - n * fuerza * k);
    c = mix(c, velo.rgb, velo.a);
    c = clamp(mix(float3(dot(c, float3(0.2126, 0.7152, 0.0722))), c, 1.45) * luz, 0.0, 1.0);
    float4 tinte = mix(arriba, abajo, p.y / tamano.y);
    c = mix(c, tinte.rgb, tinte.a);

    float cara = -dot(n, float2(0.6, 0.8)) * sentido;
    float filo = 1.0 - smoothstep(0.6, 2.0, -d);
    float brillo = filo * (0.2 + 0.62 * max(cara, 0.0) + 0.24 * max(-cara, 0.0)) + 0.13 * exp(d / 5.0);
    c = mix(c, float3(1.0), clamp(brillo, 0.0, 1.0));
    return half4(half3(c) * half(dentro), half(mix(sombra, 1.0, dentro)));
}
"""

/** Uno para todas las placas: se dibujan de una en una, siempre en el mismo hilo. */
private val vidrio by lazy { RuntimeShader(VIDRIO) }
private val pintura by lazy { Paint() }

/** Lo que se ve a través del vidrio: una copia pequeña de lo de detrás, con un píxel por unidad. */
class Fondo(val imagen: ImageBitmap) {
    val lector = BitmapShader(imagen.asAndroidBitmap(), Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
        filterMode = BitmapShader.FILTER_MODE_LINEAR
    }
}

fun copiar(ancho: Float, alto: Float, dibujar: DrawScope.() -> Unit): Fondo {
    val imagen = ImageBitmap(ceil(ancho).toInt(), ceil(alto).toInt())
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(imagen), Size(ancho, alto), dibujar)
    return Fondo(imagen)
}

/** El color del vidrio, que puede ir de uno a otro de arriba abajo. [luz] aclara u oscurece lo que se ve a través. */
class Tinte(val arriba: Color, val abajo: Color = arriba, val luz: Float = 1f)

/** Cuánto dobla el canto lo que tiene detrás: hasta qué profundidad y con qué fuerza. */
class Lente(val canto: Float, val fuerza: Float)

/** La de las placas grandes, la de las cápsulas y la de una gota redonda. */
val LENTE_PLACA = Lente(26f, 32f)
val LENTE_CAPSULA = Lente(20f, 22f)
fun lenteDeGota(lado: Float) = Lente(0.44f * lado, 0.55f * lado)

/** Dónde está el vidrio: qué tiene detrás, a oscuras según [velo], y si quien lo mira está al otro lado de la mesa. */
class Cristal(val fondo: Fondo, val girado: Boolean, val velo: () -> Color)

/** Dibuja la placa detrás del contenido. [caja] va en las mismas unidades que el fondo de [cristal]. */
fun Modifier.vidrio(cristal: Cristal, caja: Caja, radio: Float, tinte: Tinte, lente: Lente) = drawBehind {
    val velo = cristal.velo()
    vidrio.run {
        setInputShader("fondo", cristal.fondo.lector)
        setFloatUniform("origen", caja.x, caja.y)
        setFloatUniform("tamano", caja.ancho, caja.alto)
        setFloatUniform("radio", minOf(radio, caja.ancho / 2, caja.alto / 2))
        setFloatUniform("canto", lente.canto)
        setFloatUniform("fuerza", lente.fuerza)
        setFloatUniform("luz", tinte.luz)
        setFloatUniform("sentido", if (cristal.girado) -1f else 1f)
        setFloatUniform("escala", density)
        color("arriba", tinte.arriba)
        color("abajo", tinte.abajo)
        color("velo", velo)
    }
    pintura.shader = vidrio
    drawIntoCanvas {
        val lienzo = it.nativeCanvas
        val antes = lienzo.save()
        lienzo.scale(density, density)
        lienzo.drawRect(-SOMBRA, -SOMBRA, caja.ancho + SOMBRA, caja.alto + SOMBRA, pintura)
        lienzo.restoreToCount(antes)
    }
}

private fun RuntimeShader.color(nombre: String, c: Color) = setFloatUniform(nombre, c.red, c.green, c.blue, c.alpha)

/** Una placa de vidrio en su sitio, con lo que lleve encima. */
@Composable
fun Placa(
    cristal: Cristal,
    caja: Caja,
    tinte: Tinte,
    modifier: Modifier = Modifier,
    radio: Float = caja.alto / 2,
    lente: Lente = LENTE_CAPSULA,
    contenido: @Composable BoxScope.() -> Unit = {},
) = Box(
    Modifier
        .offset(caja.x.dp, caja.y.dp)
        .size(caja.ancho.dp, caja.alto.dp)
        .vidrio(cristal, caja, radio, tinte, lente)
        .clip(RoundedCornerShape(radio.dp))
        .then(modifier),
    Alignment.Center,
    content = contenido,
)
