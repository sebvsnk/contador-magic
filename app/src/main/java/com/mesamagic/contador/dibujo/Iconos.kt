package com.mesamagic.contador.dibujo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Dp
import com.mesamagic.contador.juego.Azar
import com.mesamagic.contador.juego.Contador
import com.mesamagic.contador.juego.Mana
import com.mesamagic.contador.juego.Titulo
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Una capa del icono, en un cuadro de 32 × 32. Sin [color] solo se dibuja el borde; con [borde] 0, solo el relleno. */
class Capa(trazo: String, val color: Long?, val borde: Float) {
    val camino by lazy { camino(trazo) }
}

/** Color y símbolo de cada [Mana], en su orden. El símbolo va en un cuadro de 32 × 32. */
val MANAS: List<Pair<Long, String>> = listOf(
    0xFFF3E9C6 to
        "M16 9a7 7 0 1 0 0 14a7 7 0 0 0 0-14ZM14.500 2h3v5h-3ZM14.500 25h3v5h-3ZM2 14.500h5v3H2ZM25 14.500h5v3h-5ZM5 7.200L7.200 5l3.600 3.600-2.200 2.200ZM21.200 23.400l2.200-2.200 3.600 3.600-2.200 2.200ZM5 24.800l3.600-3.600 2.200 2.200L7.200 27ZM21.200 8.600L24.800 5 27 7.200l-3.600 3.600Z",
    0xFF5AA7E0 to
        "M16 3C21 11 25 15 25 20.500a9 9 0 0 1-18 0C7 15 11 11 16 3Z",
    0xFF9C8FAE to
        "M16 4C9.500 4 5.500 8 5.500 13.500c0 3.500 1.500 6 4.500 7.500v6h12v-6c3-1.500 4.500-4 4.500-7.500C26.500 8 22.500 4 16 4ZM11.500 11.500a2.800 2.800 0 1 1 0 5.600a2.800 2.800 0 0 1 0-5.600ZM20.500 11.500a2.800 2.800 0 1 1 0 5.600a2.800 2.800 0 0 1 0-5.600Z",
    0xFFEC6A50 to
        "M18 2c1 7 7.500 10 7.500 17.500a9.500 9.500 0 0 1-19 0c0-5 2.500-7.500 5-10.500 0 3.500.8 5 2.300 6C16.500 11.500 18 8 18 2Z",
    0xFF6DBA7E to
        "M16 2l9.500 11h-4.500l6 8h-8.500v8h-5v-8H5l6-8H6.500Z",
    0xFFC5CAD2 to
        "M16 2.500l9 13.500-9 13.500L7 16Z",
)

/** Un círculo repartido entre los colores de los que hay [mana]. Si no hay de ninguno, los cinco. */
fun tarta(mana: List<Int>): List<Capa> {
    val hay = mana.indices.filter { mana[it] > 0 }.ifEmpty { Mana.entries.indices - Mana.INCOLORO.ordinal }
    if (hay.size == 1) return listOf(Capa("M2 16a14 14 0 1 0 28 0a14 14 0 1 0-28 0Z", MANAS[hay[0]].first, 1.6f))
    fun punto(k: Int): String {
        val a = 2 * PI * k / hay.size
        return String.format(Locale.ROOT, "%.2f %.2f", 16 + 14 * sin(a), 16 - 14 * cos(a))
    }
    return hay.mapIndexed { k, i -> Capa("M16 16L${punto(k)}A14 14 0 0 1 ${punto(k + 1)}Z", MANAS[i].first, 1.6f) }
}

enum class Dibujo(val capas: List<Capa>) {
    COMANDANTE(
        listOf(
            Capa(
                "M29 3L23.5 4.5L9.5 18.5L13.5 22.5L27.5 8.5Z",
                0xFFB9C0CC, 1.6f,
            ),
            Capa(
                "M16.5 24L14.2 26.3L5.699999999999999 17.8L8 15.5Z",
                0xFFE0A526, 1.6f,
            ),
            Capa(
                "M10.2 24.2L7.800000000000001 21.8L2.5 27L5 29.5Z",
                0xFF8A5A2B, 1.6f,
            ),
            Capa(
                "M3 3L8.5 4.5L22.5 18.5L18.5 22.5L4.5 8.5Z",
                0xFFEEF1F5, 1.6f,
            ),
            Capa(
                "M15.5 24L17.8 26.3L26.3 17.8L24 15.5Z",
                0xFFE0A526, 1.6f,
            ),
            Capa(
                "M21.8 24.2L24.2 21.8L29.5 27L27 29.5Z",
                0xFF8A5A2B, 1.6f,
            ),
        ),
    ),
    VENENO(
        listOf(
            Capa(
                "M9.500 .8h13l-1.500 5.700h-10Z",
                0xFFA9B0BC, 1.6f,
            ),
            Capa(
                "M10.500 6.500h11v3c0 2 9.500 4 9.500 12 0 5-1.600 8-3.200 9.700H4.200C2.600 29.500 1 26.500 1 21.500 1 13.500 10.500 11.500 10.500 9.500Z",
                0xFFB02D24, 1.6f,
            ),
            Capa(
                "M3.500 18.500c3.500-2.500 7 1 12.500-.5s9-2 12.500.5c.8 4.500 0 8.500-1.700 10.800H5.200C3.500 27 2.700 23 3.500 18.500Z",
                0xFFEE5344, 0f,
            ),
            Capa(
                "M16 13c-5.500 0-8.500 3-8.500 6.800 0 2.300 1.300 4 3.300 4.600v4h10.400v-4c2-.6 3.300-2.300 3.300-4.600C24.500 16 21.500 13 16 13Z",
                0xFFF7F3E8, 0f,
            ),
            Capa(
                "M10.2 20a2.2 2.2 0 1 0 4.4 0a2.2 2.2 0 1 0 -4.4 0ZM17.400000000000002 20a2.2 2.2 0 1 0 4.4 0a2.2 2.2 0 1 0 -4.4 0ZM14.300 25.600h1.100v2.800h-1.100ZM16.900 25.600H18v2.800h-1.100Z",
                0xFF0E1013, 0f,
            ),
        ),
    ),
    RADIACION(
        listOf(
            Capa(
                "M1.4000000000000004 16a14.6 14.6 0 1 0 29.2 0a14.6 14.6 0 1 0 -29.2 0Z",
                0xFFF2CB1D, 1.6f,
            ),
            Capa(
                "M13.70 12.02L10.10 5.78A11.8 11.8 0 0 1 21.90 5.78L18.30 12.02A4.6 4.6 0 0 0 13.70 12.02ZM20.60 16.00L27.80 16.00A11.8 11.8 0 0 1 21.90 26.22L18.30 19.98A4.6 4.6 0 0 0 20.60 16.00ZM13.70 19.98L10.10 26.22A11.8 11.8 0 0 1 4.20 16.00L11.40 16.00A4.6 4.6 0 0 0 13.70 19.98ZM13.1 16a2.9 2.9 0 1 0 5.8 0a2.9 2.9 0 1 0 -5.8 0Z",
                0xFF0E1013, 0f,
            ),
        ),
    ),
    IMPUESTO(
        listOf(
            Capa(
                "M2.500 8.500L9.500 16 16 3.500V24H6Z",
                0xFFF0E3BE, 1.6f,
            ),
            Capa(
                "M29.500 8.500L22.500 16 16 3.500V24H26Z",
                0xFFCDB886, 1.6f,
            ),
            Capa(
                "M6 24h20v5H6Z",
                0xFFB23A26, 1.6f,
            ),
        ),
    ),
    VIDA(
        listOf(
            Capa(
                "M16 28.500C8 22.500 3 17.500 3 11.500 3 7.200 6.200 4.500 9.700 4.500c2.700 0 5 1.400 6.300 3.800C17.300 5.900 19.600 4.500 22.300 4.500 25.800 4.500 29 7.200 29 11.500 29 17.500 24 22.500 16 28.500Z",
                0xFFD8483A, 1.6f,
            ),
            Capa(
                "M6.300 12.500C6 9.500 8 7.600 10.300 7.700c-1.500 1-2.300 2.500-2.300 4.800Z",
                0xFFF8A093, 0f,
            ),
        ),
    ),
    ROTO(
        listOf(
            Capa(
                "M16 28.500C8 22.500 3 17.500 3 11.500 3 7.200 6.200 4.500 9.700 4.500c2.700 0 5 1.400 6.300 3.800C17.300 5.900 19.600 4.500 22.300 4.500 25.800 4.500 29 7.200 29 11.500 29 17.500 24 22.500 16 28.500Z",
                0xFFD8483A, 1.6f,
            ),
            Capa(
                "M16 8L12.500 14.500l5.500 3-4.500 5L16 28.500",
                null, 3f,
            ),
        ),
    ),
    TESOROS(
        listOf(
            Capa(
                "M3 14C3 8 7 5 16 5s13 3 13 9v1H3Z",
                0xFFD79A35, 1.6f,
            ),
            Capa(
                "M3 15h26v12H3Z",
                0xFF9A6430, 1.6f,
            ),
            Capa(
                "M12.500 12h7v8h-7Z",
                0xFFF7D34A, 1.6f,
            ),
            Capa(
                "M15 15h2v3h-2Z",
                0xFF0E1013, 0f,
            ),
        ),
    ),
    ENERGIA(
        listOf(
            Capa(
                "M19 2L6 18h8l-3.500 12L26 12.500h-9.500Z",
                0xFF5CC9F0, 1.6f,
            ),
        ),
    ),
    EXPERIENCIA(
        listOf(
            Capa(
                "M16 2.500l4.100 8.900 9.700 1.100-7.200 6.600 2 9.600L16 23.800l-8.600 4.900 2-9.600L2.200 12.500l9.700-1.100Z",
                0xFFA78BE8, 1.6f,
            ),
        ),
    ),
    PISTAS(
        listOf(
            Capa(
                "M18.500 21.500l3-3 8.500 8.500-3 3Z",
                0xFF9A6430, 1.6f,
            ),
            Capa(
                "M4 13a9 9 0 1 0 18 0a9 9 0 1 0-18 0Z",
                0xFFD9E6EE, 1.6f,
            ),
            Capa(
                "M8 12.500a5 5 0 0 1 4-4.500",
                null, 2.2f,
            ),
        ),
    ),
    COMIDA(
        listOf(
            Capa(
                "M16 10C12.500 6.500 4 8 4 17c0 7 4.500 12 8 12 1.800 0 2.300-1 4-1s2.200 1 4 1c3.500 0 8-5 8-12 0-9-8.500-10.500-12-7Z",
                0xFFE2574A, 1.6f,
            ),
            Capa(
                "M16 9.500c0-4.500 3-7 7.500-7C23.500 7 20.500 9.500 16 9.500Z",
                0xFF5BAF6E, 1.6f,
            ),
        ),
    ),
    TORMENTA(
        listOf(
            Capa(
                "M5 13a7 7 0 0 1 7-8c3 0 5 1.500 6 3.500 5-1.500 9.500 1.500 9.500 6 0 3.500-2.500 5.500-5.500 5.500H9c-3.500 0-6-3-4-7Z",
                0xFFC9D2DC, 1.6f,
            ),
            Capa(
                "M17 17l-6 8h4.500l-1.500 6 7.500-9H17l2.500-5Z",
                0xFFF2CB1D, 1.6f,
            ),
        ),
    ),
    MANA(tarta(emptyList())),
    CARA(
        listOf(
            Capa(
                "M2 16a14 14 0 1 0 28 0a14 14 0 1 0-28 0Z",
                0xFFD79A35, 1.6f,
            ),
            Capa(
                "M5.500 16a10.500 10.500 0 1 0 21 0a10.500 10.500 0 1 0-21 0Z",
                0xFFF7D34A, 1.0f,
            ),
            Capa(
                "M12.200 13a3.800 3.800 0 1 0 7.600 0a3.800 3.800 0 1 0-7.600 0ZM9.500 23.500c0-3.800 3-5.300 6.500-5.300s6.500 1.500 6.500 5.300a10 10 0 0 1-13 0Z",
                0xFF9A6430, 1.0f,
            ),
        ),
    ),
    SELLO(
        listOf(
            Capa(
                "M2 16a14 14 0 1 0 28 0a14 14 0 1 0-28 0Z",
                0xFFD79A35, 1.6f,
            ),
            Capa(
                "M5.500 16a10.500 10.500 0 1 0 21 0a10.500 10.500 0 1 0-21 0Z",
                0xFFF7D34A, 1.0f,
            ),
            Capa(
                "M11 10.500h10v5.500c0 4-2.500 6-5 7.500-2.500-1.500-5-3.500-5-7.500Z",
                0xFF9A6430, 1.0f,
            ),
        ),
    ),
    AL_AZAR(
        listOf(
            Capa(
                "M16 16L16 2A14 14 0 0 1 28.120 23Z",
                0xFF1D5C91, 1.6f,
            ),
            Capa(
                "M16 16L28.120 23A14 14 0 0 1 3.880 23Z",
                0xFFB53A27, 1.6f,
            ),
            Capa(
                "M16 16L3.880 23A14 14 0 0 1 16 2Z",
                0xFF4F9E64, 1.6f,
            ),
        ),
    ),
    D4(
        listOf(
            Capa(
                "M16 4L29 27H3Z",
                0xFFF0EBDF, 1.6f,
            ),
            Capa(
                "M16 4L29 27H20Z",
                0xFFA9A394, 1.6f,
            ),
        ),
    ),
    D6(
        listOf(
            Capa(
                "M16 3L28 9.500V22.500L16 29L4 22.500V9.500Z",
                0xFFA9A394, 1.6f,
            ),
            Capa(
                "M16 3L28 9.500L16 16L4 9.500Z",
                0xFFF0EBDF, 1.6f,
            ),
            Capa(
                "M16 16L28 9.500V22.500L16 29Z",
                0xFF7E796D, 1.6f,
            ),
        ),
    ),
    D8(
        listOf(
            Capa(
                "M16 2.500L28 16L16 29.500L4 16Z",
                0xFFA9A394, 1.6f,
            ),
            Capa(
                "M16 2.500L23.500 19H8.500Z",
                0xFFF0EBDF, 1.6f,
            ),
        ),
    ),
    D10(
        listOf(
            Capa(
                "M16 3L29 14V18L16 29L3 18V14Z",
                0xFFA9A394, 1.6f,
            ),
            Capa(
                "M16 3L22.500 17L16 21L9.500 17Z",
                0xFFF0EBDF, 1.6f,
            ),
        ),
    ),
    D12(
        listOf(
            Capa(
                "M16 2.500L24 5L29 12V20L24 27L16 29.500L8 27L3 20V12L8 5Z",
                0xFFA9A394, 1.6f,
            ),
            Capa(
                "M16 8.500L23 13.600L20.300 21.800H11.700L9 13.600Z",
                0xFFF0EBDF, 1.6f,
            ),
        ),
    ),
    D20(
        listOf(
            Capa(
                "M16 2.500L28 9.300V22.700L16 29.500L4 22.700V9.300Z",
                0xFFA9A394, 1.6f,
            ),
            Capa(
                "M16 8.500L23.500 21.500H8.500Z",
                0xFFF0EBDF, 1.6f,
            ),
        ),
    ),
    MONARCA(
        listOf(
            Capa(
                "M2.500 8.500L9 14.500 16 4l7 10.500 6.500-6L26.500 23h-21Z",
                0xFFF2B91D, 1.6f,
            ),
            Capa(
                "M5.500 23h21v5h-21Z",
                0xFFD79A35, 1.6f,
            ),
            Capa(
                "M14 18.500l2-2.700 2 2.700-2 2.700Z",
                0xFFD8483A, 1.0f,
            ),
        ),
    ),
    INICIATIVA(
        listOf(
            Capa(
                "M12.500 20h7l-1.500 10h-4Z",
                0xFF8A5A2B, 1.6f,
            ),
            Capa(
                "M8.500 16h15l-2 5h-11Z",
                0xFFA9B0BC, 1.6f,
            ),
            Capa(
                "M16.500 1.500c.5 4 6 5.500 6 10.500 0 2-.8 3.200-1.700 4H11.200c-1-.8-1.700-2-1.700-4 0-3 2-4 2.500-6.500 1.300.5 2 1.500 2.300 2.500 1.500-1.500 2.400-3.500 2.200-6.500Z",
                0xFFF0812C, 1.6f,
            ),
            Capa(
                "M16 9.500c1.500 1.800 2.700 2.600 2.700 4.400 0 .9-.3 1.600-.7 2.100h-4c-.5-.5-.8-1.200-.8-2.100 0-1.800 1.800-2.600 2.800-4.400Z",
                0xFFF7D34A, 0f,
            ),
        ),
    ),
    CADA_RIVAL(
        listOf(
            Capa(
                "M16 28.500C8 22.500 3 17.500 3 11.500 3 7.200 6.200 4.500 9.700 4.500c2.700 0 5 1.400 6.300 3.800C17.300 5.900 19.600 4.500 22.300 4.500 25.800 4.500 29 7.200 29 11.500 29 17.500 24 22.500 16 28.500Z",
                0xFFD8483A, 1.6f,
            ),
            Capa(
                "M9 13h14v4.500H9Z",
                0xFFF0EBDF, 1.4f,
            ),
        ),
    ),
    MOMENTO(
        listOf(
            Capa(
                "M11 5.500a7.500 7.500 0 1 0 0 15a7.500 7.500 0 0 0 0-15Z",
                0xFFF2CB1D, 1.6f,
            ),
            Capa(
                "M24 9.500a9.500 9.500 0 1 0 6 13.500A8.500 8.500 0 0 1 24 9.500Z",
                0xFF8FA6E8, 1.6f,
            ),
        ),
    ),
    MAS(
        listOf(
            Capa(
                "M13 4h6v9h9v6h-9v9h-6v-9H4v-6h9Z",
                0xFFF0EBDF, 1.6f,
            ),
        ),
    ),
    VOLVER(
        listOf(
            Capa(
                "M13 5L3 16l10 11v-7h16v-8H13Z",
                0xFFF0EBDF, 1.6f,
            ),
        ),
    ),
}

fun dibujo(contador: Contador): Dibujo = when (contador) {
    Contador.VIDA -> Dibujo.VIDA
    Contador.COMANDANTE -> Dibujo.COMANDANTE
    Contador.VENENO -> Dibujo.VENENO
    Contador.RADIACION -> Dibujo.RADIACION
    Contador.IMPUESTO -> Dibujo.IMPUESTO
    Contador.TESOROS -> Dibujo.TESOROS
    Contador.MANA -> Dibujo.MANA
    Contador.ENERGIA -> Dibujo.ENERGIA
    Contador.EXPERIENCIA -> Dibujo.EXPERIENCIA
    Contador.PISTAS -> Dibujo.PISTAS
    Contador.COMIDA -> Dibujo.COMIDA
    Contador.TORMENTA -> Dibujo.TORMENTA
}

fun dibujo(titulo: Titulo): Dibujo = if (titulo == Titulo.MONARCA) Dibujo.MONARCA else Dibujo.INICIATIVA

/** La moneda enseña el lado que ha salido; sin [resultado], la cara. */
fun dibujo(que: Azar, resultado: Int = 1): Dibujo = when (que) {
    Azar.MONEDA -> if (resultado == 1) Dibujo.CARA else Dibujo.SELLO
    Azar.JUGADOR -> Dibujo.AL_AZAR
    Azar.D4 -> Dibujo.D4
    Azar.D6 -> Dibujo.D6
    Azar.D8 -> Dibujo.D8
    Azar.D10 -> Dibujo.D10
    Azar.D12 -> Dibujo.D12
    Azar.D20 -> Dibujo.D20
}

@Composable
fun Icono(dibujo: Dibujo, lado: Dp, modifier: Modifier = Modifier, alfa: Float = 1f) =
    Icono(dibujo.capas, lado, modifier, alfa)

@Composable
fun Icono(capas: List<Capa>, lado: Dp, modifier: Modifier = Modifier, alfa: Float = 1f) {
    Canvas(modifier.size(lado)) {
        scale(size.width / 32f, Offset.Zero) {
            for (capa in capas) {
                if (capa.color != null) drawPath(capa.camino, Color(capa.color), alfa)
                if (capa.borde > 0) {
                    drawPath(capa.camino, Color(PLOMO), alfa, Stroke(capa.borde, join = StrokeJoin.Round))
                }
            }
        }
    }
}
