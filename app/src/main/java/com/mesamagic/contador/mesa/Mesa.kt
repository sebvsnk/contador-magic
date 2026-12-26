package com.mesamagic.contador.mesa

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.mesamagic.contador.MesaViewModel
import com.mesamagic.contador.Ui
import com.mesamagic.contador.arbitro.ArbitroViewModel
import com.mesamagic.contador.arbitro.UiArbitro
import com.mesamagic.contador.dibujo.ALTO_MESA
import com.mesamagic.contador.dibujo.ANCHO_MESA
import com.mesamagic.contador.dibujo.Caja
import com.mesamagic.contador.dibujo.Disposicion
import com.mesamagic.contador.dibujo.Hoja
import com.mesamagic.contador.dibujo.Reparto
import com.mesamagic.contador.dibujo.disposicion
import com.mesamagic.contador.dibujo.isla
import com.mesamagic.contador.dibujo.microfono
import com.mesamagic.contador.dibujo.sitios
import com.mesamagic.contador.juego.Config
import com.mesamagic.contador.juego.Contador
import com.mesamagic.contador.juego.Estado
import com.mesamagic.contador.juego.Mana
import com.mesamagic.contador.juego.Partida
import com.mesamagic.contador.juego.aviso
import com.mesamagic.contador.juego.estado
import com.mesamagic.contador.juego.fijos
import com.mesamagic.contador.juego.nombre
import kotlinx.coroutines.delay

private const val REPASO_MS = 300L

/** Cuánto se apaga cada panel. */
private const val VELO_CAIDO = 0.35f
private const val VELO_SORTEO = 0.7f

/** Con [enciende], los cristales se iluminan uno a uno al aparecer. */
@Composable
fun Mesa(partida: Partida, ui: Ui, vm: MesaViewModel, galeria: Galeria, enciende: Boolean, uiArbitro: UiArbitro, arbitro: ArbitroViewModel) {
    val estado = remember(partida) { partida.estado() }
    val disposicion = disposicion(estado.jugadores.size, ui.vertical, ui.haciaAbajo, ui.enUnaFila)
    val sitios = remember(estado.jugadores.size, disposicion) { sitios(estado.jugadores.size, disposicion) }
    val avisos = avisos(partida, vm)
    // Cada jugador tiene lo suyo abierto. Nadie más se lo cierra: los toques que siguieran caerían en otro contador.
    val abiertos = remember(partida.config) { mutableStateMapOf<Int, Abierto>() }
    var tirando by remember(partida.config) { mutableStateOf(false) }
    val salida = if (tirando) salida(partida, estado) else null
    val velos = sitios.map { sitio ->
        val i = sitio.jugador
        when {
            // Hasta que se sabe quién ha salido, todos a oscuras.
            salida?.elegido != null -> if (salida.elegido == i && !salida.girando) 0f else VELO_SORTEO
            estado.jugadores[i].causa != null -> VELO_CAIDO
            else -> 0f
        }
    }
    val estampas = sitios.map { sitio ->
        val i = sitio.jugador
        key(i) {
            val cuadro = galeria.elegida(partida.config.jugadores[i].arte?.takeIf { ui.ilustraciones })
            estampa(sitio, estado.jugadores[i], velos[i], enciende, cuadro)
        }
    }
    val mesa = todaLaMesa(disposicion)
    val ganador = estado.ganador
    val victoria = key(partida.config) { victoria(ganador) }
    var yGanador = 0f
    Box(Modifier.enZona(mesa).background(SUELO))
    val formato = partida.config.formato
    for (estampa in estampas) key(estampa.sitio.jugador) {
        val sitio = estampa.sitio
        val i = sitio.jugador
        val jugador = estado.jugadores[i]
        val marcas = if (jugador.causa == null) estado.titulos.size else 0
        val suyo = abiertos[i]
        val abierto = suyo?.takeIf { it.tieneSentido(i, estado) }
        val editando = abierto?.hoja == Hoja.EDITOR || abierto == null && jugador.duda
        val reparto = remember(sitio, jugador.elegidos.size, marcas, formato, editando) {
            Reparto(
                sitio, jugador.elegidos.size, marcas, Contador.COMANDANTE in formato.fijos, Contador.IMPUESTO in formato.fijos, editando,
            )
        }
        // Se quita, no solo se esconde: si no, volvería a salir más adelante sin que nadie la pidiera.
        if (suyo != abierto) SideEffect { abiertos.remove(i) }
        val abrir: (Abierto?) -> Unit = { que -> if (que == null) abiertos.remove(i) else abiertos[i] = que }
        val tapa = abierto?.hoja?.takeIf { it != Hoja.EDITOR }?.let { reparto.hoja(it, opciones(formato, estado, i).size) }
        val numero = reparto.numero(signo(jugador.vida), tapa, tirando)
        if (i == ganador) yGanador = numero.y
        Panel(
            estampa, jugador, reparto, numero, reparto.zona(tapa), signos = tapa == null, partida.config.nombre(i), avisos[i],
            gana = i == ganador, victoria, { vm.tocar(i, Contador.VIDA, it) },
        ) { Fichas(estampa.cristal, reparto, partida, estado, abierto, tapa, tirando, abrir, vm) }
    }
    if (ganador != null) Cristales(sitios.first { it.jugador == ganador }, yGanador, mesa, victoria)
    val zona = remember(disposicion) { alrededor(isla(disposicion, dados = true), microfono(disposicion)) }
    val fondo = remember(zona, estampas, velos) { copiarCentro(zona, estampas, velos) }
    val cristal = remember(fondo) { Cristal(fondo, girado = false) { Color.Transparent } }
    if (tirando) Tirar(partida.config, estado, salida, disposicion, cristal, zona, vm::tirar) { tirando = false }
    else Isla(partida, estado, ui, vm, disposicion, cristal, zona, { tirando = true }) { arbitro.abrir(partida.config.comandantes()) }
    if (uiArbitro.abierto) {
        val vertical = disposicion == Disposicion.VERTICAL
        val detras = remember(vertical, estampas, velos) { copiarCentro(cajaArbitro(vertical), estampas, velos) }
        PlacaArbitro(uiArbitro, arbitro, detras, vertical, estado.jugadores.size)
    }
}

private fun Config.comandantes() = jugadores.map { it.comandante }.filterTo(HashSet()) { it.isNotBlank() }

fun todaLaMesa(disposicion: Disposicion) =
    if (disposicion == Disposicion.VERTICAL) Caja(0f, 0f, ALTO_MESA, ANCHO_MESA) else Caja(0f, 0f, ANCHO_MESA, ALTO_MESA)

/** Lo que ocupan las dos, y algo más: el canto del vidrio mira un poco más allá de su borde. */
private fun alrededor(a: Caja, b: Caja): Caja {
    val (x, y) = minOf(a.x, b.x) - MIRADA to minOf(a.y, b.y) - MIRADA
    return Caja(x, y, maxOf(a.derecha, b.derecha) + MIRADA - x, maxOf(a.abajo, b.abajo) + MIRADA - y)
}

private const val MIRADA = 4f

fun Modifier.enZona(zona: Caja) = offset(zona.x.dp, zona.y.dp).size(zona.ancho.dp, zona.alto.dp)

/** Una pregunta puede quedarse sin motivo estando abierta: al deshacer o si el jugador revive. */
private fun Abierto.tieneSentido(jugador: Int, estado: Estado): Boolean = when (this) {
    is Abierto.Contar, Abierto.Menu, Abierto.Mana, Abierto.Nombre -> true
    Abierto.ACadaRival -> estado.jugadores[jugador].causa == null && estado.rivales(jugador).isNotEmpty()
    Abierto.Moler -> estado.jugadores[jugador].run { causa == null && radiacion > 0 }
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
