package com.mesamagic.contador.dibujo

import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.PathParser
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Un trozo de cristal: su contorno, en el formato de trazados de SVG, y su color. */
class Pieza(val trazo: String, val color: Long) {
    val camino: Path by lazy { camino(trazo) }
}

fun camino(trazo: String): Path = PathParser().parsePathString(trazo).toPath()

/** Las piezas de un panel. El origen está arriba, en el centro del número. */
class Vidrio(
    val facetas: List<Pieza>,
    val forma: Pieza,
    val luna: Pieza?,
    val grieta: String,
    val astilla: String,
    val esquirlas: List<Pieza>,
)

/** La silueta de cada jugador: agua, fuego, bosque, sol, ala y luna. */
private val FORMA = listOf(
    "M-190 212C-150 90-70 10 40 14C120 18 165 80 150 150C148 180 160 200 190 212Z",
    "M-172 212L-156 108L-128 140L-108 34L-56 56L0 0L50 52L108 32L128 138L158 94L174 212Z",
    "M-160 212C-175 110-90 30 0-6C90 30 175 110 160 212Z",
    "M-136 150A136 136 0 1 1 136 150A136 136 0 1 1-136 150Z",
    "M-152 212V90C-152 40-95 12-60 30C-50-8 50-8 60 30C95 12 152 40 152 90V212Z",
    "M-158 150A150 150 0 1 1 142 150A150 150 0 1 1-158 150Z",
)
private const val LUNA = "M-122 144A130 130 0 1 1 138 144A130 130 0 1 1-122 144Z"

/** Ángulos en grados donde se corta la mitad de arriba del cristal de cada jugador. */
private val CORTE = listOf(
    listOf(172, 197, 214, 238, 262, 291, 318, 342, 368),
    listOf(172, 192, 219, 236, 259, 281, 303, 327, 349, 368),
    listOf(172, 205, 232, 258, 283, 309, 336, 368),
    listOf(172, 187, 200, 213, 226, 239, 252, 265, 278, 291, 304, 317, 330, 343, 356, 368),
    listOf(172, 202, 225, 247, 270, 293, 315, 338, 368),
    listOf(172, 194, 228, 250, 276, 297, 331, 352, 368),
)

/** Los de debajo, iguales para todos: cierran la vuelta. */
private val CORTE_DE_ABAJO = listOf(393, 419, 446, 471, 499, 532)
private val TONO = listOf(0.12, -0.08, 0.05, -0.16, 0.09, -0.04, 0.15, -0.12)

/** Cada nivel de grieta se añade al anterior. */
private val GRIETA = listOf(
    "",
    "M128 52l-22-14l-9-24M128 52l30-20l14-32M128 52l34 14l60-6M128 52l12 34l-6 30l16 26M128 52l-30 8l-26-10",
    "M-120 176l-26-24l-54-6M-120 176l-10-38l12-30l-10-32l8-40M-120 176l34-10l30 10l36-8l30 12M-120 176l-34 12l-50-8M-120 176l22 24l40 12",
)
private val ASTILLA = listOf(
    "",
    "M128 52L106 38L98 60ZM128 52L158 32L162 66ZM140 86L134 116L124 84ZM172 0L158 32L188 60L222 60Z",
    "M-120 176L-146 152L-130 138ZM-120 176L-86 166L-98 200ZM-118 108L-130 138L-146 152L-200 146ZM-154 188L-204 180L-160 210Z",
)
private val ESQUIRLA = listOf(
    "M-90 40l50-20l-10 60Z",
    "M-30 30l60-26l6 52l-40 20Z",
    "M40 40l60 6l-24 54Z",
    "M-120 110l56-24l14 60l-50 20Z",
    "M-40 96l64-10l-12 70l-44 4Z",
    "M34 92l70 14l-30 60l-44-20Z",
    "M-80 176l70-14l20 40h-84Z",
    "M20 170l80-6l10 42h-80Z",
)

private const val CAIDO = 0xFF4A4D54
private const val HUECO_NEGRO = 0xFF16181D
private const val LEJOS = 1600

fun vidrio(jugador: Int, caido: Boolean, grieta: Int): Vidrio {
    val base = if (caido) CAIDO else COLORES[jugador].first
    val claro = !caido && jugador in 2..4
    val cortes = CORTE[jugador] + CORTE_DE_ABAJO
    fun punto(grados: Double, radio: Int): String {
        val a = grados * PI / 180
        return "${Math.round(radio * cos(a))} ${Math.round(150 + radio * sin(a))}"
    }
    val facetas = cortes.zipWithNext().flatMapIndexed { k, (de, a) ->
        val medio = (de + a) / 2.0
        val radio = 214 + k % 3 * 16
        val radioSiguiente = 214 + (k + 1) % 3 * 16
        val desde = de.toDouble()
        val hasta = a.toDouble()
        listOf(
            Pieza(
                "M0 150L${punto(desde, LEJOS)}L${punto(hasta, LEJOS)}Z",
                if (caido && k % 3 != 0) HUECO_NEGRO else tono(base, TONO[(k + 3) % 8]),
            ),
            Pieza(
                "M0 150L${punto(desde, radio)}L${punto(medio, radio + 26)}L${punto(hasta, radioSiguiente)}Z",
                if (caido && k % 2 != 0) HUECO_NEGRO else tono(base, TONO[k % 8]),
            ),
        )
    }
    val conLuna = jugador == 5
    return Vidrio(
        facetas = facetas,
        forma = Pieza(FORMA[jugador], tono(base, if (claro) 0.16 else if (conLuna) 0.3 else -0.2)),
        luna = if (conLuna) Pieza(LUNA, tono(base, -0.3)) else null,
        grieta = GRIETA.take(grieta + 1).joinToString(""),
        astilla = ASTILLA.take(grieta + 1).joinToString(""),
        esquirlas = ESQUIRLA.mapIndexed { k, d -> Pieza(d, tono(COLORES[jugador].first, TONO[k])) },
    )
}

/**
 * El rosetón del micrófono, en un cuadro de 160 × 160: un pétalo por jugador, encendido el de [activo] o, si es nulo, todos.
 * [dentro] es el radio del hueco del centro.
 */
fun petalos(n: Int, activo: Int?, dentro: Int = 40): List<Pieza> {
    val filaAbajo = (n + 1) / 2
    fun punto(a: Double, r: Int) = String.format(Locale.ROOT, "%.1f %.1f", 80 + r * cos(a), 80 + r * sin(a))
    return List(n) { i ->
        val paso = PI / if (i < filaAbajo) filaAbajo else n - filaAbajo
        val de = if (i < filaAbajo) i * paso else PI + (i - filaAbajo) * paso
        val a = de + paso
        val color = COLORES[i].first
        Pieza(
            "M${punto(de, dentro)}L${punto(de, 75)}A75 75 0 0 1 ${punto(a, 75)}" +
                "L${punto(a, dentro)}A$dentro $dentro 0 0 0 ${punto(de, dentro)}Z",
            if (activo == null || i == activo) color else mezcla(color, PLOMO, 0.62),
        )
    }
}
