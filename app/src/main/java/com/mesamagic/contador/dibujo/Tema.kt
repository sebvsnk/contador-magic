package com.mesamagic.contador.dibujo

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.mesamagic.contador.R
import kotlin.math.abs

const val PLOMO = 0xFF0E1013
const val CREMA = 0xFFF0EBDF
const val BORDE = 0xFF4A505C
const val DORADO = 0xFFE0A526
const val AMARILLO = 0xFFF2CB1D

/** Vidrio y tinta de cada jugador. */
val COLORES: List<Pair<Long, Long>> = listOf(
    0xFF1D5B8F to 0xFFF4F1E6,
    0xFFB23A26 to 0xFFFFF4EA,
    0xFF4E9B63 to 0xFF0F1710,
    0xFFE0A526 to 0xFF1C1710,
    0xFFE4DCC8 to 0xFF1C1710,
    0xFF3F3749 to 0xFFF4F1E6,
)

fun mezcla(a: Long, b: Long, t: Double): Long = listOf(16, 8, 0).fold(0xFFL) { total, bits ->
    (total shl 8) or Math.round(((a shr bits) and 0xFF) * (1 - t) + ((b shr bits) and 0xFF) * t)
}

/** Más claro con [t] positivo y más oscuro con negativo. */
fun tono(c: Long, t: Double): Long = mezcla(c, if (t < 0) PLOMO else 0xFFFFFFFF, abs(t))

val Grenze = FontFamily(
    Font(R.font.grenze_500, FontWeight.Medium),
    Font(R.font.grenze_700, FontWeight.Bold),
)
val Alegreya = FontFamily(
    Font(R.font.alegreya_500, FontWeight.Medium),
    Font(R.font.alegreya_700, FontWeight.Bold),
    Font(R.font.alegreya_800, FontWeight.ExtraBold),
)
