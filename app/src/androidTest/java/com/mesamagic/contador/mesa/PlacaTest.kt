package com.mesamagic.contador.mesa

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.mesamagic.contador.dibujo.CREMA
import com.mesamagic.contador.dibujo.Caja
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** El vidrio, fuera de la mesa. Las medidas van en unidades. */
class PlacaTest {
    @get:Rule val app = createComposeRule()

    private val nada = Tinte(Color.Transparent)

    private fun liso(color: Color) = copiar(300f, 200f) { drawRect(color) }
    private fun Fondo.cristal() = Cristal(this, girado = false) { Color.Transparent }

    private fun foto(): PixelMap = app.onNodeWithTag("fondo").captureToImage().toPixelMap()
    private operator fun PixelMap.get(x: Float, y: Float) = get((x * width / 300).toInt(), (y * height / 200).toInt())

    @Test fun desenfocaLoDeDetrasYSoloDentro() {
        val mitades = copiar(300f, 200f) {
            drawRect(Color.Black)
            drawRect(Color.White, Offset(150f, 0f), Size(150f, 200f))
        }
        app.setContent {
            Box(Modifier.size(300.dp, 200.dp).background(Color.Blue).testTag("fondo")) {
                Placa(mitades.cristal(), Caja(50f, 60f, 200f, 60f), nada) {}
            }
        }
        val f = foto()
        assertTrue("A la izquierda, oscuro: ${f[100f, 90f]}", f[100f, 90f].luminance() < 0.1f)
        assertTrue("A la derecha, claro: ${f[200f, 90f]}", f[200f, 90f].luminance() > 0.6f)
        assertTrue("En la junta, ni una cosa ni la otra: ${f[150f, 90f]}", f[150f, 90f].luminance() in 0.05f..0.8f)
        assertEquals("Lejos de la placa no cambia nada", Color.Blue, f[10f, 10f])
    }

    @Test fun siCambiaLoDeDetrasCambiaLaPlaca() {
        var fondo by mutableStateOf(liso(Color.Black))
        app.setContent {
            Box(Modifier.size(300.dp, 200.dp).testTag("fondo")) { Placa(fondo.cristal(), Caja(50f, 60f, 200f, 60f), nada) {} }
        }
        val antes = foto()[150f, 90f].luminance()
        fondo = liso(Color.White)
        app.waitForIdle()
        val despues = foto()[150f, 90f].luminance()
        assertTrue("De $antes a $despues", despues > antes + 0.4f)
    }

    private fun contraste(a: Color, b: Color): Float {
        val (claro, oscuro) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (claro + 0.05f) / (oscuro + 0.05f)
    }

    /** Una ilustración puede ser blanca o negra justo ahí: el nombre y las cifras se leen igual, en los seis colores. */
    @Test fun elNombreYLasCifrasSeLeenSobreCualquierIlustracion() {
        var fondo by mutableStateOf(liso(Color.White))
        var jugador by mutableStateOf(0)
        app.setContent {
            Box(Modifier.size(300.dp, 200.dp).background(Color.Gray).testTag("fondo")) {
                Placa(fondo.cristal(), Caja(50f, 20f, 200f, 46f), tinteDeNombre(jugador)) {}
                Placa(fondo.cristal(), Caja(50f, 100f, 200f, 72f), tinteDeMuelle(jugador), radio = 24f, lente = LENTE_PLACA) {
                    Box(Modifier.size(100.dp, 60.dp).casilla(humo(jugador), 18f))
                }
            }
        }
        val flojos = mutableListOf<String>()
        for (color in listOf(Color.White, Color.Black, Color.Gray)) for (i in 0..5) {
            fondo = liso(color)
            jugador = i
            app.waitForIdle()
            val f = foto()
            val nombre = contraste(f[150f, 43f], Color(tintaDeNombre(i)))
            val cifras = contraste(f[150f, 136f], Color(CREMA))
            if (nombre < 4.5f) flojos += "nombre de ${i + 1} sobre $color: $nombre"
            if (cifras < 4.5f) flojos += "cifras de ${i + 1} sobre $color: $cifras"
        }
        assertEquals(emptyList<String>(), flojos)
    }
}
