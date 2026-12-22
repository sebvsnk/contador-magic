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
import com.mesamagic.contador.juego.Contador

/** Una capa del icono, en un cuadro de 32 × 32. Sin [color] solo se dibuja el borde; con [borde] 0, solo el relleno. */
class Capa(trazo: String, val color: Long?, val borde: Float) {
    val camino by lazy { camino(trazo) }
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
}

fun dibujo(contador: Contador): Dibujo = when (contador) {
    Contador.VIDA -> Dibujo.VIDA
    Contador.COMANDANTE -> Dibujo.COMANDANTE
    Contador.VENENO -> Dibujo.VENENO
    Contador.RADIACION -> Dibujo.RADIACION
    Contador.IMPUESTO -> Dibujo.IMPUESTO
}

@Composable
fun Icono(dibujo: Dibujo, lado: Dp, modifier: Modifier = Modifier, alfa: Float = 1f) {
    Canvas(modifier.size(lado)) {
        scale(size.width / 32f, Offset.Zero) {
            for (capa in dibujo.capas) {
                if (capa.color != null) drawPath(capa.camino, Color(capa.color), alfa)
                if (capa.borde > 0) {
                    drawPath(capa.camino, Color(PLOMO), alfa, Stroke(capa.borde, join = StrokeJoin.Round))
                }
            }
        }
    }
}
