package com.mesamagic.contador.mesa

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mesamagic.contador.ANCHO
import com.mesamagic.contador.MesaViewModel
import com.mesamagic.contador.Pantalla
import com.mesamagic.contador.Ui
import com.mesamagic.contador.dibujo.AMARILLO
import com.mesamagic.contador.dibujo.CREMA
import com.mesamagic.contador.dibujo.DORADO
import com.mesamagic.contador.dibujo.Dibujo
import com.mesamagic.contador.dibujo.Icono
import com.mesamagic.contador.dibujo.PLOMO
import com.mesamagic.contador.dibujo.camino
import com.mesamagic.contador.dibujo.petalos
import com.mesamagic.contador.dibujo.sitios
import com.mesamagic.contador.juego.Contador
import com.mesamagic.contador.juego.Estado
import com.mesamagic.contador.juego.Partida
import com.mesamagic.contador.juego.aviso
import com.mesamagic.contador.juego.estado
import com.mesamagic.contador.juego.nombre
import kotlinx.coroutines.delay

private const val REPASO_MS = 300L
private const val MENSAJE_MS = 3000L

/** Con [enciende], los cristales se iluminan uno a uno al aparecer. */
@Composable
fun Mesa(partida: Partida, ui: Ui, vm: MesaViewModel, galeria: Galeria, enciende: Boolean) {
    val estado = remember(partida) { partida.estado() }
    val sitios = remember(estado.jugadores.size) { sitios(estado.jugadores.size) }
    val avisos = avisos(partida, vm)
    // Cada jugador tiene lo suyo abierto. Nadie más se lo cierra: los toques que siguieran caerían en otro contador.
    val abiertos = remember(partida.config) { mutableStateMapOf<Int, Abierto>() }
    for (sitio in sitios) {
        val i = sitio.jugador
        val jugador = estado.jugadores[i]
        val nombre = partida.config.nombre(i)
        val activo = estado.turno == i && jugador.causa == null
        val cuadro = galeria.elegida(partida.config.jugadores[i].arte?.takeIf { ui.ilustraciones })
        Panel(sitio, jugador, activo, nombre, avisos[i], enciende, cuadro, { vm.tocar(i, Contador.VIDA, it) }) { tinta ->
            val suyo = abiertos[i]
            val vigente = suyo?.takeIf { it.tieneSentido(i, estado) }
            // Se quita, no solo se esconde: si no, volvería a salir más adelante sin que nadie la pidiera.
            if (suyo != vigente) SideEffect { abiertos.remove(i) }
            val abrir: (Abierto?) -> Unit = { que -> if (que == null) abiertos.remove(i) else abiertos[i] = que }
            Fichas(sitio, partida, estado, vigente, abrir, vm, tinta)
        }
    }
    Barra(partida, estado, ui, vm) { abiertos[estado.turno] = Abierto.Moler }
}

/** Una pregunta puede quedarse sin motivo estando abierta: al deshacer, al pasar el turno o si el jugador revive. */
private fun Abierto.tieneSentido(jugador: Int, estado: Estado): Boolean = when (this) {
    is Abierto.Contar, Abierto.Nombre -> true
    Abierto.Moler -> estado.turno == jugador && estado.muele > 0
    Abierto.Eliminado -> estado.jugadores[jugador].let { it.causa != null || it.marca != null }
}

/** El «+5» de cada jugador, mientras se pueda seguir sumando al mismo cambio. */
@Composable
private fun avisos(partida: Partida, vm: MesaViewModel): List<Int?> {
    var repaso by remember { mutableIntStateOf(0) }
    val avisos = remember(partida, repaso) {
        val ahora = vm.ahora()
        partida.config.jugadores.indices.map { partida.aviso(it, ahora) }
    }
    if (avisos.any { it != null }) {
        LaunchedEffect(repaso, partida) {
            delay(REPASO_MS)
            repaso++
        }
    }
    return avisos
}

@Composable
private fun Barra(partida: Partida, estado: Estado, ui: Ui, vm: MesaViewModel, preguntarRadiacion: () -> Unit) {
    var arbitro by remember { mutableStateOf(false) }
    if (arbitro) {
        LaunchedEffect(Unit) {
            delay(MENSAJE_MS)
            arbitro = false
        }
    }
    Box(Modifier.offset(0.dp, 368.dp).size(ANCHO.dp, 64.dp).background(Color(PLOMO)))
    Row(
        Modifier.offset(14.dp, 376.dp).size(530.dp, 48.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Boton("Deshacer", vm::deshacer) { Trazo("M7 3 3 7l4 4M3 7h9a5 5 0 0 1 0 10H7") }
        Boton("Historial", { vm.ir(Pantalla.HISTORIAL) }) { Trazo("M3 5h14M3 10h14M3 15h9") }
        if (ui.sinGuardar) {
            Linea("No se puede guardar", aLaDerecha(AMARILLO), Modifier.weight(1f).padding(end = 8.dp))
        } else {
            val texto = "${partida.config.formato.titulo}, ronda ${estado.ronda}"
            Linea(texto, aLaDerecha(CREMA), Modifier.weight(1f).padding(end = 8.dp))
        }
    }
    Row(
        Modifier.offset(736.dp, 376.dp).size(530.dp, 48.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite }) {
            val ganador = estado.ganador
            when {
                arbitro -> BasicText("El árbitro llegará en la próxima versión", style = letra(20, linea = 23))
                ganador != null -> Linea("Gana ${partida.config.nombre(ganador)}", letra(26, FontWeight.ExtraBold))
                estado.terminada -> Linea("Nadie queda en pie", letra(26, FontWeight.ExtraBold))
                else -> Linea("Turno de ${partida.config.nombre(estado.turno)}", letra(20, linea = 23))
            }
            if (estado.muele > 0 && !estado.terminada && !arbitro) AvisoRadiacion(estado.muele, preguntarRadiacion)
        }
        if (!estado.terminada) Boton("Pasar turno", vm::pasarTurno, fondo = CREMA, margen = 18)
        Boton("Nueva partida", { vm.ir(Pantalla.NUEVA) }, fondo = if (estado.terminada) DORADO else null)
    }
    Roseton(estado) { arbitro = true }
}

@Composable
private fun AvisoRadiacion(muele: Int, alPulsar: () -> Unit) = Row(
    Modifier.clickable(role = Role.Button, onClick = alPulsar),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Icono(Dibujo.RADIACION, 20.dp)
    Linea("Muele $muele por radiación", letra(19, FontWeight.ExtraBold, AMARILLO, 25))
}

private fun aLaDerecha(color: Long) = letra(20, FontWeight.Medium, color, alinear = TextAlign.End)

/** Icono de línea de los botones de la barra. */
@Composable
private fun Trazo(trazo: String) {
    val camino = remember(trazo) { camino(trazo) }
    Canvas(Modifier.size(20.dp)) { enUnidades { drawPath(camino, Color(CREMA), style = Stroke(2f)) } }
}

private val MICROFONO = camino("M80 60a7 7 0 0 1 7 7v12a7 7 0 0 1-14 0V67a7 7 0 0 1 7-7ZM66 78a14 14 0 0 0 28 0M80 92v8")

/** El micrófono, rodeado de un cristal por jugador con el del turno encendido. */
@Composable
private fun Roseton(estado: Estado, alPulsar: () -> Unit) {
    val petalos = remember(estado.jugadores.size, estado.turno) { petalos(estado.jugadores.size, estado.turno) }
    val colores = petalos.map { animateColorAsState(Color(it.color), tween(500, easing = SUAVE)) }
    Canvas(
        Modifier
            .offset(560.dp, 320.dp)
            .size(160.dp)
            .clip(CircleShape)
            .background(Color(PLOMO))
            .clickable(role = Role.Button, onClick = alPulsar)
            .semantics { contentDescription = "Preguntar al árbitro" },
    ) {
        enUnidades {
            val plomo = Color(PLOMO)
            petalos.forEachIndexed { i, p ->
                drawPath(p.camino, colores[i].value)
                drawPath(p.camino, plomo, style = Stroke(5f, join = StrokeJoin.Miter))
            }
            drawCircle(Color(CREMA), 37f, Offset(80f, 80f))
            drawCircle(plomo, 37f, Offset(80f, 80f), style = Stroke(5f))
            drawPath(MICROFONO, plomo, style = Stroke(4f, cap = StrokeCap.Round))
        }
    }
}
