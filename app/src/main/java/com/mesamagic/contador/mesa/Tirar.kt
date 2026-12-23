package com.mesamagic.contador.mesa

import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mesamagic.contador.dibujo.COLORES
import com.mesamagic.contador.dibujo.CREMA
import com.mesamagic.contador.dibujo.Caja
import com.mesamagic.contador.dibujo.Dibujo
import com.mesamagic.contador.dibujo.Disposicion
import com.mesamagic.contador.dibujo.Icono
import com.mesamagic.contador.dibujo.PLOMO
import com.mesamagic.contador.dibujo.dibujo
import com.mesamagic.contador.dibujo.isla
import com.mesamagic.contador.dibujo.petalos
import com.mesamagic.contador.juego.Azar
import com.mesamagic.contador.juego.Config
import com.mesamagic.contador.juego.Estado
import com.mesamagic.contador.juego.Partida
import com.mesamagic.contador.juego.Tirada
import com.mesamagic.contador.juego.nombre

private const val GIRO_MS = 630
private const val VUELTAS = 9
private const val FONDO_RESULTADO = 0xFF1B1E24
private val DADOS = Azar.entries - Azar.MONEDA - Azar.RIVAL

/** Lo que enseña el centro de la mesa. Mientras gira, [valor] va cambiando y no tiene que ver con el que saldrá. */
class Salida(val que: Azar, val valor: Int, val girando: Boolean) {
    /** El rival que se está sorteando o que ya ha salido. */
    val rival: Int? get() = valor.takeIf { que == Azar.RIVAL }
}

/** La última tirada desde que esto está en pantalla. Ya está apuntada cuando empieza a girar. */
@Composable
fun salida(partida: Partida, estado: Estado): Salida? {
    val ultima = partida.cambios.lastOrNull { it is Tirada } as Tirada?
    val deAntes = remember { ultima?.id }
    val giro = avance(paso(ultima?.id), GIRO_MS, LinearEasing)
    val vuelta by remember(giro) { derivedStateOf { (giro.value * VUELTAS).toInt() } }
    if (ultima == null || ultima.id == deAntes) return null
    val girando = vuelta < VUELTAS
    val valor = remember(ultima.id, vuelta) {
        // Puede quedarse sin rivales a mitad del giro, si alguien cae.
        if (girando) estado.posibles(ultima.que).randomOrNull() ?: ultima.resultado else ultima.resultado
    }
    return Salida(ultima.que, valor, girando)
}

/** La isla y el centro de la mesa mientras se tira. */
@Composable
fun Tirar(
    config: Config,
    estado: Estado,
    salida: Salida?,
    disposicion: Disposicion,
    cristal: Cristal,
    zona: Caja,
    alTirar: (Azar) -> Unit,
    cerrar: () -> Unit,
) {
    // Hasta que se para no se puede repetir: un doble toque no debe apuntar dos tiradas.
    val tirar: (Azar) -> Unit = { if (salida?.girando != true) alTirar(it) }
    val hueco = Arrangement.spacedBy(5.dp)
    Flotante(cristal, zona, isla(disposicion, dados = true)) {
        Row(Modifier.weight(1f), hueco) {
            val boton = Modifier.fillMaxHeight()
            BotonClaro("Cerrar", cerrar, boton.width(84.dp), RADIO_BOTON)
            Lanzar(Azar.MONEDA, "Moneda", salida, tirar, boton.weight(1f))
            if (estado.posibles(Azar.RIVAL).size > 1) Lanzar(Azar.RIVAL, "Rival al azar", salida, tirar, boton.weight(1.35f))
        }
        Box(Modifier.width(VACIO_CENTRAL.dp))
        val columnas = if (disposicion == Disposicion.VERTICAL) 3 else DADOS.size
        Column(Modifier.weight(1f), hueco) {
            for (fila in DADOS.chunked(columnas)) Row(Modifier.weight(1f), hueco) {
                for (dado in fila) Lanzar(
                    dado, dado.name, salida, tirar,
                    Modifier.weight(1f).fillMaxHeight().semantics { contentDescription = "Lanzar un dado de ${dado.caras}" },
                    icono = if (columnas == 3) 26 else 22,
                )
            }
        }
    }
    val (x, y) = when (disposicion) {
        Disposicion.FILAS -> 530 to 290
        Disposicion.VERTICAL -> 290 to 530
        Disposicion.LADO -> 530 to 0
    }
    Resultado(config, estado, salida, Modifier.offset(x.dp, y.dp), unSentido = disposicion == Disposicion.LADO) {
        if (salida != null) tirar(salida.que)
    }
}

/** Lo que ocupa el resultado en medio de la isla. */
private const val VACIO_CENTRAL = 236

@Composable
private fun Lanzar(que: Azar, texto: String, salida: Salida?, tirar: (Azar) -> Unit, modifier: Modifier, icono: Int = 30) = Row(
    modifier
        .casilla(if (salida?.que == que) VAHO_ENCENDIDO else VAHO, RADIO_BOTON)
        .clickable(role = Role.Button) { tirar(que) },
    Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
    Alignment.CenterVertically,
) {
    Icono(dibujo(que), icono.dp)
    Linea(texto, letra(if (icono < 26) 16 else 18, FontWeight.ExtraBold))
}

/**
 * El resultado, en grande donde está el micrófono y rodeado del mismo rosetón. Se escribe hacia los dos lados de la
 * mesa, o una sola vez si todos la ven del mismo ([unSentido]).
 */
@Composable
private fun Resultado(
    config: Config,
    estado: Estado,
    salida: Salida?,
    modifier: Modifier,
    unSentido: Boolean,
    alPulsar: () -> Unit,
) {
    val encendido = salida?.rival ?: estado.turno
    val petalos = remember(estado.jugadores.size, encendido) { petalos(estado.jugadores.size, encendido, dentro = 66) }
    val (fondo, tinta) = salida?.rival?.let { COLORES[it] } ?: (FONDO_RESULTADO to CREMA)
    val texto = when (salida?.que) {
        null -> ""
        Azar.MONEDA -> if (salida.valor == 1) "Cara" else "Sello"
        Azar.RIVAL -> config.nombre(salida.valor)
        else -> "${salida.valor}"
    }
    Box(
        modifier
            .size(220.dp)
            .clip(CircleShape)
            .background(Color(PLOMO))
            .clickable(role = Role.Button, onClick = alPulsar)
            .semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = when {
                    salida == null -> "Elige qué lanzar"
                    salida.girando -> "Girando"
                    else -> "$texto. Lanzar otra vez"
                }
            },
        Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            scale(size.width / 160f, Offset.Zero) {
                rotate(if (unSentido) 90f else 0f, Offset(80f, 80f)) {
                    for (p in petalos) {
                        drawPath(p.camino, Color(p.color))
                        drawPath(p.camino, Color(PLOMO), style = Stroke(4f, join = StrokeJoin.Miter))
                    }
                }
            }
        }
        Column(
            Modifier.size(176.dp).clip(CircleShape).background(Color(fondo)),
            Arrangement.Center,
            Alignment.CenterHorizontally,
        ) {
            when {
                salida == null -> Icono(Dibujo.D20, 96.dp)
                unSentido -> {
                    Icono(dibujo(salida.que, salida.valor), 52.dp)
                    Linea(texto, if (salida.que == Azar.MONEDA) cifra(56, 56) else cifra(100, 84))
                }
                else -> {
                    Media(salida, texto, tinta, Modifier.rotate(180f))
                    Box(Modifier.size(176.dp, 4.dp).background(Color(PLOMO)))
                    Media(salida, texto, tinta)
                }
            }
        }
    }
}

/** Media esfera, con el resultado para quien está de ese lado. */
@Composable
private fun Media(salida: Salida, texto: String, tinta: Long, modifier: Modifier = Modifier) = Row(
    // Hacia el centro, donde el círculo es más ancho.
    modifier.size(176.dp, 86.dp).padding(bottom = 18.dp),
    Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
    Alignment.CenterVertically,
) {
    if (salida.que == Azar.RIVAL) {
        BasicText(
            texto,
            Modifier.widthIn(max = 134.dp),
            style = cifra(34, 40, tinta),
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 16.sp, maxFontSize = 34.sp, stepSize = 1.sp),
        )
    } else {
        Icono(dibujo(salida.que, salida.valor), 38.dp)
        // Las cifras de esta letra quedan bajas en su línea.
        if (salida.que == Azar.MONEDA) Linea(texto, cifra(40, 44, tinta))
        else Linea(texto, cifra(74, 64, tinta), Modifier.offset(y = (-5).dp))
    }
}
