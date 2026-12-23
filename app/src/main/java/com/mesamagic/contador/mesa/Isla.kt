package com.mesamagic.contador.mesa

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mesamagic.contador.MesaViewModel
import com.mesamagic.contador.Pantalla
import com.mesamagic.contador.Ui
import com.mesamagic.contador.dibujo.AMARILLO
import com.mesamagic.contador.dibujo.CREMA
import com.mesamagic.contador.dibujo.Caja
import com.mesamagic.contador.dibujo.DORADO
import com.mesamagic.contador.dibujo.Disposicion
import com.mesamagic.contador.dibujo.LADO_MICROFONO
import com.mesamagic.contador.dibujo.MANAS
import com.mesamagic.contador.dibujo.PLOMO
import com.mesamagic.contador.dibujo.camino
import com.mesamagic.contador.dibujo.isla
import com.mesamagic.contador.dibujo.microfono
import com.mesamagic.contador.dibujo.petalos
import com.mesamagic.contador.juego.Estado
import com.mesamagic.contador.juego.Mana
import com.mesamagic.contador.juego.Momento
import com.mesamagic.contador.juego.Partida
import com.mesamagic.contador.juego.nombre

/** Los botones de la isla miden 48, y dejan 6 a cada lado. */
const val RADIO_ISLA = 30f
const val RADIO_BOTON = 24f
val VIDRIO_ISLA = Tinte(Color(0x80101216), luz = 0.8f)
private val VIDRIO_MICROFONO = Tinte(Color(0x73101216), luz = 0.8f)

/** El centro de la mesa, por encima de los paneles: lo que se ve a través de la isla. [zona] va en unidades de la mesa. */
fun copiarCentro(zona: Caja, estampas: List<Estampa>, velos: List<Float>): Fondo = copiar(zona.ancho, zona.alto) {
    drawRect(SUELO)
    estampas.forEachIndexed { i, e ->
        val s = e.sitio
        val tamano = Size(s.ancho, s.medidas.alto)
        translate(s.x - zona.x, s.y - zona.y) {
            rotate(if (s.abajo) 0f else 180f, Offset(tamano.width / 2, tamano.height / 2)) {
                clipPath(silueta(s)) {
                    drawImage(e.fondo.imagen)
                    drawRect(SOMBRA_VELO, size = tamano, alpha = velos[i])
                }
            }
        }
    }
}

/** Una placa que flota sobre los paneles. Los toques que caen entre sus botones no pasan al de debajo. */
@Composable
fun Flotante(cristal: Cristal, zona: Caja, caja: Caja, contenido: @Composable RowScope.() -> Unit) =
    Box(Modifier.enZona(zona)) {
        Placa(
            cristal, caja.copy(x = caja.x - zona.x, y = caja.y - zona.y), VIDRIO_ISLA,
            Modifier.pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } },
            radio = if (caja.alto > 80) 34f else RADIO_ISLA, lente = LENTE_PLACA,
        ) { Row(Modifier.fillMaxSize().padding(6.dp), content = contenido) }
    }

private const val VACIO_CENTRAL = 108

/** La isla del centro: la ronda, los botones de la mesa y el micrófono. */
@Composable
fun Isla(
    partida: Partida,
    estado: Estado,
    ui: Ui,
    vm: MesaViewModel,
    disposicion: Disposicion,
    cristal: Cristal,
    zona: Caja,
    abrirDados: () -> Unit,
    abrirArbitro: () -> Unit,
) {
    var mas by remember { mutableStateOf(false) }
    val boton = Modifier.fillMaxHeight()
    val momento = estado.momento
    Flotante(cristal, zona, isla(disposicion, dados = false)) {
        Row(Modifier.weight(1f), Arrangement.spacedBy(5.dp), Alignment.CenterVertically) {
            if (mas) {
                BotonDeVidrio("Nueva partida", { vm.ir(Pantalla.NUEVA) }, boton.weight(1f), RADIO_BOTON, 19, VAHO)
            } else {
                Ronda(partida, estado, ui.sinGuardar, Modifier.weight(1f))
                BotonTrazo("Deshacer", DESHACER, 24, 20, alPulsar = vm::deshacer)
                BotonTrazo("Historial", HISTORIAL, 24, 20) { vm.ir(Pantalla.HISTORIAL) }
                BotonTrazo("Girar la mesa", alGirar(disposicion), 30, 28, alPulsar = vm::girarMesa)
                if (momento != null && !estado.terminada) SolOLuna(momento, vm::cambiarMomento)
            }
        }
        Box(Modifier.width(VACIO_CENTRAL.dp))
        Row(Modifier.weight(1f), Arrangement.spacedBy(5.dp), Alignment.CenterVertically) {
            when {
                mas -> BotonClaro("Cerrar", { mas = false }, boton.weight(1f), RADIO_BOTON, 19)
                else -> {
                    BotonTrazo("Moneda y dados", DADO, 30, 28, alPulsar = abrirDados)
                    if (estado.terminada) BotonClaro("Nueva partida", { vm.ir(Pantalla.NUEVA) }, boton.weight(1f), RADIO_BOTON, 19, Color(DORADO))
                    else BotonClaro("Pasar turno", vm::pasarTurno, boton.weight(1f), RADIO_BOTON, 19)
                    BotonTrazo("Más opciones de la mesa", MAS, 26, 20, grueso = 4f) { mas = true }
                }
            }
        }
    }
    Microfono(estado, cristal, zona, microfono(disposicion), girado = disposicion == Disposicion.LADO, abrirArbitro)
}

/** La ronda, o lo que haya que saber en su lugar: que ya ha acabado o que no se está guardando. */
@Composable
private fun Ronda(partida: Partida, estado: Estado, sinGuardar: Boolean, modifier: Modifier) {
    val ganador = estado.ganador
    val (arriba, abajo) = when {
        sinGuardar -> "No se puede" to "guardar"
        ganador != null -> "Gana" to partida.config.nombre(ganador)
        estado.terminada -> "Nadie queda" to "en pie"
        else -> "Ronda" to "${estado.ronda}"
    }
    val turno = if (estado.terminada) "" else ". Turno de ${partida.config.nombre(estado.turno)}"
    Column(
        modifier.semantics(mergeDescendants = true) {
            liveRegion = LiveRegionMode.Polite
            contentDescription = "$arriba $abajo$turno"
        },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (sinGuardar || estado.terminada) {
            val color = if (sinGuardar) AMARILLO else CREMA
            Linea(arriba, letra(15, FontWeight.Bold, color, 18))
            Linea(abajo, letra(19, FontWeight.ExtraBold, color, 22))
        } else {
            Linea(arriba, letra(14, FontWeight.Bold, linea = 15))
            Linea(abajo, cifra(29, 27))
        }
    }
}

private const val DESHACER = "M7 3 3 7l4 4M3 7h9a5 5 0 0 1 0 10H7"
private const val HISTORIAL = "M3 5h14M3 10h14M3 15h9"
private const val MAS = "M4 10h.01M10 10h.01M16 10h.01"

/** Los dos jugadores, y una flecha que gira. */
private const val DE_LADO =
    "M5 11H23a2 2 0 0 1 2 2V23a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V13a2 2 0 0 1 2-2ZM14 11V25M7 7a9 9 0 0 1 14 0M21 2.5V7H16.5"
private const val DE_FRENTE =
    "M5 3H15a2 2 0 0 1 2 2V23a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2ZM3 14H17M21 7a9 9 0 0 1 0 14M25.5 21H21V16.5"

/** Las dos filas, con una flecha hacia el lado desde el que se lee cada una. */
private const val DOS_FILAS = "M6 2.5H22a2 2 0 0 1 2 2V23.5a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V4.5a2 2 0 0 1 2-2ZM4 14H24M10 18l4 4 4-4"
private const val HACIA_ABAJO = "${DOS_FILAS}M10 6.3l4 4 4-4"
private const val ENFRENTADAS = "${DOS_FILAS}M10 10.2l4-4 4 4"

/** Cómo quedará la mesa al pulsar «Girar la mesa». */
private fun alGirar(disposicion: Disposicion) = when (disposicion) {
    Disposicion.FILAS -> HACIA_ABAJO
    Disposicion.ABAJO -> ENFRENTADAS
    Disposicion.VERTICAL -> DE_LADO
    Disposicion.LADO -> DE_FRENTE
}

private const val DADO =
    "M14 2.5L24 8.2V19.8L14 25.5L4 19.8V8.2ZM14 8L20 18H8ZM14 2.5V8M24 8.2L20 18L24 19.8M4 8.2L8 18L4 19.8"

/** Botón redondo de la isla, con un dibujo de línea de [cuadro] unidades que ocupa [lado]. */
@Composable
private fun BotonTrazo(descripcion: String, trazo: String, lado: Int, cuadro: Int, grueso: Float = 2f, alPulsar: () -> Unit) = Box(
    Modifier
        .size(48.dp)
        .casilla(VAHO, RADIO_BOTON)
        .clickable(role = Role.Button, onClick = alPulsar)
        .semantics { contentDescription = descripcion },
    Alignment.Center,
) {
    val camino = remember(trazo) { camino(trazo) }
    Canvas(Modifier.size(lado.dp)) {
        scale(size.width / cuadro, Offset.Zero) {
            drawPath(camino, Color(CREMA), style = Stroke(grueso, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

private const val NOCHE = 0xFF2F4185
private val SOL = camino(MANAS[Mana.BLANCO.ordinal].second)
private val LUNA = camino("M20.5 3.5a13 13 0 1 0 8.5 17.5A11 11 0 0 1 20.5 3.5Z")

@Composable
private fun SolOLuna(momento: Momento, cambiar: () -> Unit) {
    val dia = momento == Momento.DIA
    Box(
        Modifier
            .size(48.dp)
            .casilla(Color(if (dia) AMARILLO else NOCHE), RADIO_BOTON)
            .clickable(role = Role.Button, onClick = cambiar)
            .semantics { contentDescription = if (dia) "Es de día. Pasar a la noche" else "Es de noche. Pasar al día" },
        Alignment.Center,
    ) {
        Canvas(Modifier.size(32.dp)) {
            scale(size.width / 32f, Offset.Zero) { drawPath(if (dia) SOL else LUNA, Color(if (dia) PLOMO else CREMA)) }
        }
    }
}

private val MICROFONO = camino("M80 57a8 8 0 0 1 8 8v13a8 8 0 0 1-16 0V65a8 8 0 0 1 8-8ZM64 77a16 16 0 0 0 32 0M80 93v9")

/** El micrófono, rodeado de un cristal por jugador con el del turno encendido. [girado]: el primero, a la izquierda. */
@Composable
private fun Microfono(estado: Estado, cristal: Cristal, zona: Caja, caja: Caja, girado: Boolean, alPulsar: () -> Unit) {
    val petalos = remember(estado.jugadores.size, estado.turno) { petalos(estado.jugadores.size, estado.turno, dentro = 46) }
    val colores = petalos.map { animateColorAsState(Color(it.color), tween(500, easing = SUAVE)) }
    Box(Modifier.enZona(zona)) {
        Placa(
            cristal, caja.copy(x = caja.x - zona.x, y = caja.y - zona.y), VIDRIO_MICROFONO,
            Modifier
                .clickable(role = Role.Button, onClick = alPulsar)
                .semantics { contentDescription = "Preguntar al árbitro" },
            lente = Lente(35f, 40f),
        ) {
            Canvas(Modifier.size(LADO_MICROFONO.dp)) {
                scale(size.width / 160f, Offset.Zero) {
                    val plomo = Color(PLOMO)
                    rotate(if (girado) 90f else 0f, Offset(80f, 80f)) {
                        petalos.forEachIndexed { i, p ->
                            drawPath(p.camino, colores[i].value)
                            drawPath(p.camino, plomo, 0.75f, Stroke(4f, join = StrokeJoin.Miter))
                        }
                    }
                    drawCircle(Color(CREMA), 41f, Offset(80f, 80f))
                    drawPath(MICROFONO, plomo, style = Stroke(5f, cap = StrokeCap.Round))
                }
            }
        }
    }
}
