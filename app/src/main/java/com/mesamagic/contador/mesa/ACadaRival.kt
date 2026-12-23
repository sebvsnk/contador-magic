package com.mesamagic.contador.mesa

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mesamagic.contador.dibujo.CREMA
import com.mesamagic.contador.dibujo.PLOMO
import com.mesamagic.contador.juego.CadaRival
import com.mesamagic.contador.juego.Gana
import com.mesamagic.contador.juego.total

private const val HUECO = 4
private const val MAXIMO = 99

/** Cuánto pierde cada uno de los [rivales] y cuánto gana quien lo hace. No cambia nada hasta «Aplicar». */
@Composable
fun ACadaRival(ultimo: CadaRival?, rivales: Int, radio: Float, aplicar: (Int, Gana) -> Unit, cerrar: () -> Unit) {
    var cantidad by remember { mutableIntStateOf(ultimo?.cantidad ?: 1) }
    var gana by remember { mutableStateOf(ultimo?.comoGana ?: Gana.NADA) }
    val varios = rivales > 1
    // Si van cayendo hasta quedar uno, lo de todos es lo de uno.
    val elegida = if (!varios && gana == Gana.LO_DE_TODOS) Gana.LO_DE_UNO else gana
    val sumar = { n: Int -> cantidad = (cantidad + n).coerceIn(1, MAXIMO) }
    val dentro = radio - RELLENO
    Row(Modifier.fillMaxSize(), Arrangement.spacedBy(HUECO.dp)) {
        Column(Modifier.weight(1f), Arrangement.spacedBy(HUECO.dp)) {
            Franja(Modifier.weight(1f), radio) {
                val signo = Modifier.width(56.dp).fillMaxHeight()
                SignoDeVidrio("−", "Uno menos", { sumar(-1) }, signo, dentro, VAHO, alMantener = { sumar(-10) })
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    val titulo = if (varios) "Cada rival pierde" else "El rival pierde"
                    Linea(titulo, letra(15, linea = 17, alinear = TextAlign.Center))
                    Linea("$cantidad", cifra(38, 36), Modifier.testTag("cada rival"))
                }
                SignoDeVidrio("+", "Uno más", { sumar(1) }, signo, dentro, VAHO, alMantener = { sumar(10) })
            }
            Franja(Modifier.weight(1f), radio) {
                Linea("Tú ganas", letra(16, linea = 18), Modifier.weight(1f).padding(start = 8.dp))
                for (opcion in if (varios) Gana.entries else Gana.entries - Gana.LO_DE_TODOS) {
                    val cuanto = opcion.total(cantidad, rivales)
                    val esta = opcion == elegida
                    Box(
                        Modifier
                            .width(if (varios) 54.dp else 72.dp)
                            .fillMaxHeight()
                            .casilla(if (esta) Color(CREMA) else VAHO, dentro)
                            .clickable(role = Role.Button) { gana = opcion }
                            .semantics { selected = esta; contentDescription = "Tú ganas $cuanto" },
                        Alignment.Center,
                    ) { Linea("$cuanto", cifra(32, 32, if (esta) PLOMO else CREMA)) }
                }
            }
        }
        Column(Modifier.width(92.dp), Arrangement.spacedBy(HUECO.dp)) {
            val boton = Modifier.weight(1f).fillMaxWidth()
            BotonClaro("Aplicar", { aplicar(cantidad, elegida); cerrar() }, boton, radio, tamano = 19)
            BotonDeVidrio("Cancelar", cerrar, boton, radio)
        }
    }
}

private const val RELLENO = 4

@Composable
private fun Franja(modifier: Modifier, radio: Float, contenido: @Composable RowScope.() -> Unit) = Row(
    modifier.fillMaxWidth().casilla(HUMO, radio).padding(RELLENO.dp),
    Arrangement.spacedBy(6.dp),
    Alignment.CenterVertically,
    contenido,
)
