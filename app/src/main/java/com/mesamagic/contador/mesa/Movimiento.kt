package com.mesamagic.contador.mesa

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.MotionDurationScale

val LLEGA: Easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
val SALE: Easing = CubicBezierEasing(0.55f, 0f, 1f, 0.45f)
val CAMARA: Easing = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)
val SUAVE: Easing = CubicBezierEasing(0.45f, 0f, 0.55f, 1f)

/** Si la tablet tiene las animaciones quitadas. */
@Composable
fun quieto(): Boolean = rememberCoroutineScope().coroutineContext[MotionDurationScale]?.scaleFactor == 0f

/** El valor de antes y el de ahora. */
class Paso<T>(val antes: T, val ahora: T)

private class Ultimo<T>(var paso: Paso<T>)

/** Cambia cuando cambia [valor]. Al aparecer, antes y ahora son iguales: así no se anima lo que ya estaba. */
@Composable
fun <T> paso(valor: T): Paso<T> {
    val ultimo = remember { Ultimo(Paso(valor, valor)) }
    if (ultimo.paso.ahora != valor) ultimo.paso = Paso(ultimo.paso.ahora, valor)
    return ultimo.paso
}

/** Va de 0 a 1 en [ms] tras cada [paso] que cumpla [si]. El resto del tiempo vale 1. */
@Composable
fun <T> avance(paso: Paso<T>, ms: Int, curva: Easing, si: (Paso<T>) -> Boolean = { true }): State<Float> {
    val quieto = quieto()
    val avance = remember(paso) { Animatable(if (!quieto && paso.antes != paso.ahora && si(paso)) 0f else 1f) }
    LaunchedEffect(avance) { if (avance.value < 1f) avance.animateTo(1f, tween(ms, easing = curva)) }
    return avance.asState()
}
