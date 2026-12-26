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
import androidx.compose.foundation.layout.height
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

/**
 * Cuánto pierde cada uno de los [rivales] y cuánto gana quien lo hace. No cambia nada hasta «Aplicar». Si es [apilada],
 * cada rótulo va encima de lo suyo, y los botones, debajo de todo.
 */
@Composable
fun ACadaRival(ultimo: CadaRival?, rivales: Int, apilada: Boolean, radio: Float, aplicar: (Int, Gana) -> Unit, cerrar: () -> Unit) {
    var cantidad by remember { mutableIntStateOf(ultimo?.cantidad ?: 1) }
    var gana by remember { mutableStateOf(ultimo?.comoGana ?: Gana.NADA) }
    val varios = rivales > 1
    // Si van cayendo hasta quedar uno, lo de todos es lo de uno.
    val elegida = if (!varios && gana == Gana.LO_DE_TODOS) Gana.LO_DE_UNO else gana
    val sumar = { n: Int -> cantidad = (cantidad + n).coerceIn(1, MAXIMO) }
    val dentro = radio - RELLENO
    val pierde = if (varios) "Cada rival pierde" else "El rival pierde"
    val cuantas: @Composable RowScope.(rotulo: Boolean) -> Unit = { rotulo ->
        val signo = Modifier.width(if (apilada) 44.dp else 56.dp).fillMaxHeight()
        SignoDeVidrio("−", "Uno menos", { sumar(-1) }, signo, dentro, VAHO, alMantener = { sumar(-10) })
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            if (rotulo) Linea(pierde, letra(15, linea = 17, alinear = TextAlign.Center))
            Linea("$cantidad", cifra(38, 36), Modifier.testTag("cada rival"))
        }
        SignoDeVidrio("+", "Uno más", { sumar(1) }, signo, dentro, VAHO, alMantener = { sumar(10) })
    }
    val ganancias: @Composable RowScope.(parte: Modifier) -> Unit = { parte ->
        for (opcion in if (varios) Gana.entries else Gana.entries - Gana.LO_DE_TODOS) {
            val cuanto = opcion.total(cantidad, rivales)
            val esta = opcion == elegida
            Box(
                parte
                    .fillMaxHeight()
                    .casilla(if (esta) Color(CREMA) else VAHO, dentro)
                    .clickable(role = Role.Button) { gana = opcion }
                    .semantics { selected = esta; contentDescription = "Tú ganas $cuanto" },
                Alignment.Center,
            ) { Linea("$cuanto", cifra(32, 32, if (esta) PLOMO else CREMA)) }
        }
    }
    val alAplicar = { aplicar(cantidad, elegida); cerrar() }
    val entre = Arrangement.spacedBy(HUECO.dp)
    if (apilada) Column(Modifier.fillMaxSize(), entre) {
        Rotulada(pierde, Modifier.weight(1f), radio) { cuantas(false) }
        Rotulada("Tú ganas", Modifier.weight(1f), radio) { ganancias(Modifier.weight(1f)) }
        Row(Modifier.height(46.dp), entre) {
            val boton = Modifier.weight(1f).fillMaxHeight()
            BotonDeVidrio("Cancelar", cerrar, boton, radio)
            BotonClaro("Aplicar", alAplicar, boton, radio)
        }
    } else Row(Modifier.fillMaxSize(), entre) {
        Column(Modifier.weight(1f), entre) {
            Franja(Modifier.weight(1f), radio) { cuantas(true) }
            Franja(Modifier.weight(1f), radio) {
                Linea("Tú ganas", letra(16, linea = 18), Modifier.weight(1f).padding(start = 8.dp))
                ganancias(Modifier.width(if (varios) 54.dp else 72.dp))
            }
        }
        Column(Modifier.width(92.dp), entre) {
            val boton = Modifier.weight(1f).fillMaxWidth()
            BotonClaro("Aplicar", alAplicar, boton, radio, tamano = 19)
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

/** Una franja con su rótulo encima, para cuando no caben uno al lado del otro. */
@Composable
private fun Rotulada(rotulo: String, modifier: Modifier, radio: Float, contenido: @Composable RowScope.() -> Unit) = Column(
    modifier.fillMaxWidth().casilla(HUMO, radio).padding(RELLENO.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
) {
    Linea(rotulo, letra(15, linea = 18, alinear = TextAlign.Center))
    Row(Modifier.weight(1f), Arrangement.spacedBy(HUECO.dp), Alignment.CenterVertically, contenido)
}
