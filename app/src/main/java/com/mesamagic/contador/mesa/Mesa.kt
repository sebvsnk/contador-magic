package com.mesamagic.contador.mesa

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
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
import com.mesamagic.contador.dibujo.BORDE
import com.mesamagic.contador.dibujo.CREMA
import com.mesamagic.contador.dibujo.DORADO
import com.mesamagic.contador.dibujo.Dibujo
import com.mesamagic.contador.dibujo.Disposicion
import com.mesamagic.contador.dibujo.Icono
import com.mesamagic.contador.dibujo.MANAS
import com.mesamagic.contador.dibujo.PLOMO
import com.mesamagic.contador.dibujo.camino
import com.mesamagic.contador.dibujo.disposicion
import com.mesamagic.contador.dibujo.petalos
import com.mesamagic.contador.dibujo.sitios
import com.mesamagic.contador.juego.Contador
import com.mesamagic.contador.juego.Estado
import com.mesamagic.contador.juego.Mana
import com.mesamagic.contador.juego.Momento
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
    val disposicion = disposicion(estado.jugadores.size, ui.vertical)
    val sitios = remember(estado.jugadores.size, disposicion) { sitios(estado.jugadores.size, disposicion) }
    val avisos = avisos(partida, vm)
    // Cada jugador tiene lo suyo abierto. Nadie más se lo cierra: los toques que siguieran caerían en otro contador.
    val abiertos = remember(partida.config) { mutableStateMapOf<Int, Abierto>() }
    var tirando by remember(partida.config) { mutableStateOf(false) }
    val salida = if (tirando) salida(partida, estado) else null
    for (sitio in sitios) {
        val i = sitio.jugador
        val jugador = estado.jugadores[i]
        val nombre = partida.config.nombre(i)
        val oscuro = when {
            // Hasta que se sabe qué rival ha salido, todos a oscuras.
            salida?.rival != null -> if (salida.rival == i && !salida.girando) 0f else 0.7f
            jugador.causa != null -> 0.35f
            else -> if (estado.turno == i) 0f else 0.3f
        }
        val cuadro = galeria.elegida(partida.config.jugadores[i].arte?.takeIf { ui.ilustraciones })
        Panel(sitio, jugador, oscuro, nombre, avisos[i], enciende, cuadro, { vm.tocar(i, Contador.VIDA, it) }) { tinta ->
            val suyo = abiertos[i]
            val vigente = suyo?.takeIf { it.tieneSentido(i, estado) }
            // Se quita, no solo se esconde: si no, volvería a salir más adelante sin que nadie la pidiera.
            if (suyo != vigente) SideEffect { abiertos.remove(i) }
            val abrir: (Abierto?) -> Unit = { que -> if (que == null) abiertos.remove(i) else abiertos[i] = que }
            Fichas(sitio, partida, estado, vigente, abrir, vm, tinta)
        }
    }
    val vertical = disposicion == Disposicion.VERTICAL
    Box(
        Modifier
            .offset(0.dp, disposicion.yBarra.dp)
            .size(if (vertical) 800.dp else ANCHO.dp, if (vertical) 96.dp else 64.dp)
            .background(Color(PLOMO)),
    )
    if (tirando) Tirar(partida.config, estado, salida, disposicion, vm::tirar) { tirando = false }
    else Barra(partida, estado, ui, vm, disposicion, { tirando = true }) { abiertos[estado.turno] = Abierto.Moler }
}

val Disposicion.yBarra: Int
    get() = when (this) {
        Disposicion.FILAS -> 368
        Disposicion.VERTICAL -> 592
        Disposicion.LADO -> 0
    }

/** Una pregunta puede quedarse sin motivo estando abierta: al deshacer, al pasar el turno o si el jugador revive. */
private fun Abierto.tieneSentido(jugador: Int, estado: Estado): Boolean = when (this) {
    is Abierto.Contar, Abierto.Menu, Abierto.Mana, Abierto.Nombre -> true
    Abierto.ACadaRival -> estado.jugadores[jugador].causa == null && estado.rivales(jugador).isNotEmpty()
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
private fun Barra(
    partida: Partida,
    estado: Estado,
    ui: Ui,
    vm: MesaViewModel,
    disposicion: Disposicion,
    abrirDados: () -> Unit,
    preguntarRadiacion: () -> Unit,
) {
    var arbitro by remember { mutableStateOf(false) }
    if (arbitro) {
        LaunchedEffect(Unit) {
            delay(MENSAJE_MS)
            arbitro = false
        }
    }
    val vertical = disposicion == Disposicion.VERTICAL
    val margen = if (vertical) 9 else 16
    val momento = estado.momento
    val formato: @Composable (Modifier, TextAlign) -> Unit = { modifier, alinear ->
        // De izquierda a derecha, con el sol o la luna no queda sitio para la frase entera.
        val corto = disposicion == Disposicion.LADO && momento != null
        val (texto, color) = when {
            ui.sinGuardar -> (if (corto) "Sin guardar" else "No se puede guardar") to AMARILLO
            corto -> "Ronda ${estado.ronda}" to CREMA
            else -> "${partida.config.formato.titulo}, ronda ${estado.ronda}" to CREMA
        }
        Linea(texto, letra(20, FontWeight.Medium, color, if (vertical) 26 else null, alinear = alinear), modifier)
    }
    val turno: @Composable () -> Unit = {
        val ganador = estado.ganador
        val fin = letra(if (vertical) 24 else 26, FontWeight.ExtraBold, linea = if (vertical) 26 else null)
        when {
            arbitro -> BasicText("El árbitro llegará en la próxima versión", style = letra(if (vertical) 16 else 20, linea = 23))
            ganador != null -> Linea("Gana ${partida.config.nombre(ganador)}", fin)
            estado.terminada -> Linea("Nadie queda en pie", fin)
            // En vertical solo hay una línea: la radiación dice también de quién es el turno, porque muele quien lo tiene.
            vertical && estado.muele > 0 -> AvisoRadiacion(estado.muele, preguntarRadiacion)
            else -> Linea("Turno de ${partida.config.nombre(estado.turno)}", letra(20, linea = if (vertical) 26 else 23))
        }
        if (!vertical && estado.muele > 0 && !estado.terminada && !arbitro) AvisoRadiacion(estado.muele, preguntarRadiacion)
    }
    val izquierda: @Composable () -> Unit = {
        if (vertical && momento != null) BotonTrazo("Deshacer", DESHACER, 20, vm::deshacer)
        else Boton("Deshacer", vm::deshacer, margen = margen) { Trazo(DESHACER) }
        Boton("Historial", { vm.ir(Pantalla.HISTORIAL) }, margen = margen) { Trazo("M3 5h14M3 10h14M3 15h9") }
        if (disposicion != Disposicion.FILAS) BotonTrazo("Girar la mesa", GIRAR, 26, vm::girarMesa)
        if (momento != null) SolOLuna(momento, vm::cambiarMomento)
    }
    val derecha: @Composable () -> Unit = {
        BotonTrazo("Moneda y dados", DADO, 28, abrirDados)
        if (!estado.terminada) Boton("Pasar turno", vm::pasarTurno, fondo = CREMA, margen = if (vertical) 9 else 14)
        val fondo = if (estado.terminada) DORADO else null
        Boton("Nueva partida", { vm.ir(Pantalla.NUEVA) }, fondo = fondo, margen = if (vertical) 9 else 12)
    }
    if (vertical) {
        Box(Modifier.offset(14.dp, 597.dp).size(296.dp, 26.dp)) { formato(Modifier, TextAlign.Start) }
        Box(Modifier.offset(490.dp, 597.dp).size(296.dp, 26.dp).viva(), Alignment.CenterEnd) { turno() }
        Row(Modifier.offset(14.dp, 630.dp).size(296.dp, 48.dp), Arrangement.spacedBy(8.dp)) { izquierda() }
        Row(Modifier.offset(490.dp, 630.dp).size(296.dp, 48.dp), Arrangement.spacedBy(8.dp, Alignment.End)) { derecha() }
    } else {
        val y = disposicion.yBarra
        val fila = Arrangement.spacedBy(8.dp)
        Row(Modifier.offset(14.dp, (y + 8).dp).size(530.dp, 48.dp), fila, Alignment.CenterVertically) {
            izquierda()
            formato(Modifier.weight(1f).padding(end = 8.dp), TextAlign.End)
        }
        Row(Modifier.offset(728.dp, (y + 8).dp).size(538.dp, 48.dp), fila, Alignment.CenterVertically) {
            Column(Modifier.weight(1f).viva()) { turno() }
            derecha()
        }
    }
    val (x, y) = when (disposicion) {
        Disposicion.FILAS -> 560 to 320
        Disposicion.VERTICAL -> 320 to 560
        Disposicion.LADO -> 560 to 0
    }
    Roseton(estado, Modifier.offset(x.dp, y.dp), girado = disposicion == Disposicion.LADO) { arbitro = true }
}

private fun Modifier.viva() = semantics { liveRegion = LiveRegionMode.Polite }

private const val DESHACER = "M7 3 3 7l4 4M3 7h9a5 5 0 0 1 0 10H7"

/** Cambia entre las dos mesas de dos jugadores: frente a frente en vertical, o los dos del mismo lado. */
private const val GIRAR = "M3 9h9v14H3ZM12 15h11v8H12M9 4h6a5 5 0 0 1 5 5v2M16.5 8 20 11.5 23.5 8"
private const val DADO =
    "M14 2.5L24 8.2V19.8L14 25.5L4 19.8V8.2ZM14 8L20 18H8ZM14 2.5V8M24 8.2L20 18L24 19.8M4 8.2L8 18L4 19.8"

/** Botón cuadrado de la barra, solo con un dibujo de línea en un cuadro de [lado] unidades. */
@Composable
private fun BotonTrazo(descripcion: String, trazo: String, lado: Int, alPulsar: () -> Unit) = Box(
    Modifier
        .size(48.dp)
        .clip(Esquina)
        .border(1.dp, Color(BORDE), Esquina)
        .clickable(role = Role.Button, onClick = alPulsar)
        .semantics { contentDescription = descripcion },
    Alignment.Center,
) { Trazo(trazo, lado) }

private const val NOCHE = 0xFF2F4185
private val SOL = camino(MANAS[Mana.BLANCO.ordinal].second)
private val LUNA = camino("M20.5 3.5a13 13 0 1 0 8.5 17.5A11 11 0 0 1 20.5 3.5Z")

@Composable
private fun SolOLuna(momento: Momento, cambiar: () -> Unit) {
    val dia = momento == Momento.DIA
    Box(
        Modifier
            .size(48.dp)
            .clip(Esquina)
            .background(Color(if (dia) AMARILLO else NOCHE))
            .clickable(role = Role.Button, onClick = cambiar)
            .semantics { contentDescription = if (dia) "Es de día. Pasar a la noche" else "Es de noche. Pasar al día" },
        Alignment.Center,
    ) {
        Canvas(Modifier.size(34.dp)) {
            scale(size.width / 32f, Offset.Zero) { drawPath(if (dia) SOL else LUNA, Color(if (dia) PLOMO else CREMA)) }
        }
    }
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

/** Icono de línea de los botones de la barra. */
@Composable
private fun Trazo(trazo: String, lado: Int = 20) {
    val camino = remember(trazo) { camino(trazo) }
    Canvas(Modifier.size(lado.dp)) { enUnidades { drawPath(camino, Color(CREMA), style = Stroke(2f)) } }
}

private val MICROFONO = camino("M80 60a7 7 0 0 1 7 7v12a7 7 0 0 1-14 0V67a7 7 0 0 1 7-7ZM66 78a14 14 0 0 0 28 0M80 92v8")

/** El micrófono, rodeado de un cristal por jugador con el del turno encendido. [girado]: el primero, a la izquierda. */
@Composable
private fun Roseton(estado: Estado, modifier: Modifier, girado: Boolean, alPulsar: () -> Unit) {
    val petalos = remember(estado.jugadores.size, estado.turno) { petalos(estado.jugadores.size, estado.turno) }
    val colores = petalos.map { animateColorAsState(Color(it.color), tween(500, easing = SUAVE)) }
    Canvas(
        modifier
            .size(160.dp)
            .clip(CircleShape)
            .background(Color(PLOMO))
            .clickable(role = Role.Button, onClick = alPulsar)
            .semantics { contentDescription = "Preguntar al árbitro" },
    ) {
        enUnidades {
            val plomo = Color(PLOMO)
            rotate(if (girado) 90f else 0f, Offset(80f, 80f)) {
                petalos.forEachIndexed { i, p ->
                    drawPath(p.camino, colores[i].value)
                    drawPath(p.camino, plomo, style = Stroke(5f, join = StrokeJoin.Miter))
                }
            }
            drawCircle(Color(CREMA), 37f, Offset(80f, 80f))
            drawCircle(plomo, 37f, Offset(80f, 80f), style = Stroke(5f))
            drawPath(MICROFONO, plomo, style = Stroke(4f, cap = StrokeCap.Round))
        }
    }
}
