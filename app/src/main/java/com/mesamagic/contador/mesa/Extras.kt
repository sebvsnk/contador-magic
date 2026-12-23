package com.mesamagic.contador.mesa

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mesamagic.contador.dibujo.AMARILLO
import com.mesamagic.contador.dibujo.BORDE
import com.mesamagic.contador.dibujo.CREMA
import com.mesamagic.contador.dibujo.Capa
import com.mesamagic.contador.dibujo.Dibujo
import com.mesamagic.contador.dibujo.Icono
import com.mesamagic.contador.dibujo.MANAS
import com.mesamagic.contador.dibujo.PLOMO
import com.mesamagic.contador.dibujo.Sitio
import com.mesamagic.contador.dibujo.camino
import com.mesamagic.contador.dibujo.dibujo
import com.mesamagic.contador.dibujo.mezcla
import com.mesamagic.contador.dibujo.tarta
import com.mesamagic.contador.juego.Contador
import com.mesamagic.contador.juego.Estado
import com.mesamagic.contador.juego.EstadoJugador
import com.mesamagic.contador.juego.Formato
import com.mesamagic.contador.juego.Mana
import com.mesamagic.contador.juego.Titulo
import com.mesamagic.contador.juego.extras

private const val HUECO = 4

/** El icono de un contador en el panel de alguien: el del maná enseña los colores que tiene. */
@Composable
fun iconoDe(contador: Contador, jugador: EstadoJugador): List<Capa> =
    if (contador == Contador.MANA) remember(jugador.mana) { tarta(jugador.mana) } else dibujo(contador).capas

/** Los tres puntos, que abren el [Menu]. */
@Composable
fun Puntos(sitio: Sitio, nombre: String, tinta: Long, alPulsar: () -> Unit) = Box(
    Modifier
        .size(sitio.anchoFicha.dp, sitio.medidas.altoFicha.dp)
        .clip(Esquina)
        .border(2.dp, Color(PLOMO), Esquina)
        .clickable(role = Role.Button, onClick = alPulsar)
        .semantics { contentDescription = "Más contadores para $nombre" },
    contentAlignment = Alignment.Center,
) {
    Canvas(Modifier.size(32.dp)) {
        enUnidades { for (x in listOf(6f, 16f, 26f)) drawCircle(Color(tinta), 3.4f, Offset(x, 16f)) }
    }
}

/** Los contadores elegidos que no caben en la fila, sobre la esquina del cristal. */
@Composable
fun SobreElCristal(sitio: Sitio, contadores: List<Contador>, jugador: EstadoJugador, nombre: String, muele: Int, abrir: (Abierto) -> Unit) {
    val y = sitio.medidas.cristal - 46
    val ancho = contadores.size * (66 + HUECO) - HUECO
    Row(
        Modifier.offset((sitio.derecha(y, y + 40) - 7 - ancho).dp, y.dp),
        horizontalArrangement = Arrangement.spacedBy(HUECO.dp),
    ) {
        for (contador in contadores) {
            val valor = jugador.valor(contador)
            val encendida = contador == Contador.RADIACION && muele > 0
            Row(
                Modifier
                    .size(66.dp, 40.dp)
                    .clip(Esquina)
                    .background(Color(if (encendida) AMARILLO else PLOMO))
                    .clickable(role = Role.Button) { abrir(tira(contador)) }
                    .semantics { contentDescription = "${contador.titulo} de $nombre: $valor" },
                Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                Alignment.CenterVertically,
            ) {
                Icono(iconoDe(contador, jugador), 26.dp, alfa = if (valor == 0) ALFA_A_CERO else 1f)
                Linea("$valor", cifra(28, 40, if (encendida) PLOMO else CREMA))
            }
        }
    }
}

/** Con qué se cambia cada contador: el maná tiene su propia tira, por colores. */
fun tira(contador: Contador): Abierto = if (contador == Contador.MANA) Abierto.Mana else Abierto.Contar(contador, null)

/** Lo que hay en los tres puntos, por orden: lo más usado primero, para que quede en la hoja que se ve al abrir. */
enum class Opcion(val titulo: String, val dibujo: Dibujo, val contador: Contador? = null) {
    TESOROS(Contador.TESOROS),
    MANA(Contador.MANA),
    VENENO(Contador.VENENO),
    RADIACION(Contador.RADIACION),
    ENERGIA(Contador.ENERGIA),
    EXPERIENCIA(Contador.EXPERIENCIA),
    MONARCA("Monarca", Dibujo.MONARCA),
    CADA_RIVAL("A cada rival", Dibujo.CADA_RIVAL),
    INICIATIVA("Iniciativa", Dibujo.INICIATIVA),
    MOMENTO("Día y noche", Dibujo.MOMENTO),
    PISTAS(Contador.PISTAS),
    COMIDA(Contador.COMIDA),
    TORMENTA(Contador.TORMENTA),
    ;

    constructor(contador: Contador) : this(contador.titulo, dibujo(contador), contador)
}

/** Las que puede usar [jugador]: quien está eliminado no toma nada ni quita vidas a los demás. */
fun opciones(formato: Formato, estado: Estado, jugador: Int): List<Opcion> {
    val sigue = estado.jugadores[jugador].causa == null
    return Opcion.entries.filter {
        when (it) {
            Opcion.MONARCA, Opcion.INICIATIVA -> sigue
            Opcion.CADA_RIVAL -> sigue && estado.rivales(jugador).isNotEmpty()
            Opcion.MOMENTO -> true
            else -> it.contador in formato.extras
        }
    }
}

private const val COLUMNAS = 5

/**
 * Todo lo que se puede añadir, en dos filas. Lo que ya está se ve encendido, y los contadores, con su valor.
 * Con tres jugadores o más no cabe entero, y «Más» abre una segunda hoja.
 */
@Composable
fun Menu(sitio: Sitio, formato: Formato, estado: Estado, nombre: String, alElegir: (Opcion) -> Unit, cerrar: () -> Unit) {
    val opciones = opciones(formato, estado, sitio.jugador)
    var segunda by remember { mutableStateOf(false) }
    val grande = sitio.medidas.grande
    val enDos = !grande && opciones.size >= 2 * COLUMNAS
    val primeras = 2 * COLUMNAS - 2
    val tamano = if (!grande) 13 else if (sitio.ancho > 700) 17 else 15
    val opcion: @Composable RowScope.(Opcion) -> Unit = {
        val jugador = estado.jugadores[sitio.jugador]
        val valor = it.contador?.takeIf { c -> c in jugador.elegidos }?.let(jugador::valor)
        val encendida = valor != null || when (it) {
            Opcion.MONARCA -> estado.titulos[Titulo.MONARCA] == sitio.jugador
            Opcion.INICIATIVA -> estado.titulos[Titulo.INICIATIVA] == sitio.jugador
            Opcion.MOMENTO -> estado.momento != null
            else -> false
        }
        val titulo = if (it == Opcion.MANA) "Maná" else it.titulo
        val icono = if (it.contador != null) iconoDe(it.contador, jugador) else it.dibujo.capas
        val descripcion = if (it == Opcion.MOMENTO) titulo else "${it.titulo} para $nombre" + if (valor != null) ": $valor" else ""
        Casilla(titulo, icono, descripcion, tamano, Modifier.weight(1f), encendida, valor) { alElegir(it) }
    }
    val salir: @Composable RowScope.() -> Unit = {
        Boton("Cerrar", cerrar, Modifier.weight(1f).fillMaxHeight(), fondo = CREMA, margen = 0, tamano = 17)
    }
    Column(Modifier.fillMaxSize(), Arrangement.spacedBy(HUECO.dp)) {
        val fila = Modifier.weight(1f)
        val hueco = Arrangement.spacedBy(HUECO.dp)
        if (!enDos) {
            val columnas = (opciones.size + 2) / 2
            Row(fila, hueco) { for (o in opciones.take(columnas)) opcion(o) }
            Row(fila, hueco) { for (o in opciones.drop(columnas)) opcion(o); salir() }
        } else if (!segunda) {
            Row(fila, hueco) { for (o in opciones.take(COLUMNAS)) opcion(o) }
            Row(fila, hueco) {
                for (o in opciones.subList(COLUMNAS, primeras)) opcion(o)
                Casilla("Más", Dibujo.MAS.capas, "Más opciones para $nombre", tamano, Modifier.weight(1f), fondo = GRIS_BOTON) { segunda = true }
                salir()
            }
        } else {
            Row(fila, hueco) { for (o in opciones.drop(primeras)) opcion(o) }
            Row(fila, hueco) {
                // Tan ancha como cuatro columnas y los tres huecos entre ellas.
                val columna = (sitio.anchoFichas - HUECO * (COLUMNAS - 1)) / COLUMNAS
                Casilla("Volver", Dibujo.VOLVER.capas, "Volver", tamano, Modifier.weight(4 + 3 * HUECO / columna), fondo = GRIS_BOTON) { segunda = false }
                salir()
            }
        }
    }
}

@Composable
private fun Casilla(
    titulo: String,
    icono: List<Capa>,
    descripcion: String,
    tamano: Int,
    modifier: Modifier,
    encendida: Boolean = false,
    valor: Int? = null,
    fondo: Long = PLOMO,
    alPulsar: () -> Unit,
) = Column(
    modifier
        .fillMaxHeight()
        .clip(Esquina)
        .background(Color(if (encendida) BORDE else fondo))
        .clickable(role = Role.Button, onClick = alPulsar)
        .semantics {
            selected = encendida
            contentDescription = descripcion
        },
    Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    Alignment.CenterHorizontally,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        Icono(icono, 34.dp)
        if (valor != null) Linea("$valor", cifra(28, 28))
    }
    Linea(titulo, letra(tamano, FontWeight.ExtraBold, linea = tamano + 2))
}

/** El maná por colores: tocar uno lo añade; el «−» de debajo lo gasta. */
@Composable
fun ManaFlotante(sitio: Sitio, jugador: EstadoJugador, alCambiar: (Mana, Int) -> Unit, vaciar: () -> Unit, quitar: () -> Unit, cerrar: () -> Unit) {
    val grande = sitio.medidas.grande
    val ancho = if (!grande) 62 else if (sitio.ancho > 700) 120 else 104
    Row(Modifier.fillMaxSize(), Arrangement.spacedBy(if (grande) 6.dp else HUECO.dp)) {
        for (color in Mana.entries) {
            val cuanto = jugador.mana[color.ordinal]
            val nombre = color.name.lowercase()
            Column(Modifier.weight(1f), Arrangement.spacedBy(HUECO.dp)) {
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(Esquina)
                        .background(Color(MANAS[color.ordinal].first.let { if (cuanto > 0) it else mezcla(it, PLOMO, 0.35) }))
                        .border(2.dp, Color(PLOMO), Esquina)
                        .clickable(role = Role.Button) { alCambiar(color, 1) }
                        .semantics { contentDescription = "Añadir maná $nombre: $cuanto" },
                    Alignment.Center,
                ) {
                    val simbolo = remember { camino(MANAS[color.ordinal].second) }
                    val dentro: @Composable () -> Unit = {
                        Canvas(Modifier.size(28.dp)) { scale(size.width / 32f, Offset.Zero) { drawPath(simbolo, Color(PLOMO)) } }
                        Linea("$cuanto", cifra(32, 32, PLOMO))
                    }
                    if (grande) Row(Modifier, Arrangement.spacedBy(5.dp), Alignment.CenterVertically) { dentro() }
                    else Column(horizontalAlignment = Alignment.CenterHorizontally) { dentro() }
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(Esquina)
                        .background(Color(GRIS_BOTON))
                        .clickable(role = Role.Button) { alCambiar(color, -1) }
                        .semantics { contentDescription = "Gastar maná $nombre" },
                    Alignment.Center,
                ) { Linea("−", letra(28, FontWeight.ExtraBold, alinear = TextAlign.Center)) }
            }
        }
        Column(Modifier.width(ancho.dp), Arrangement.spacedBy(HUECO.dp)) {
            val hay = jugador.valor(Contador.MANA) > 0
            Boton(
                if (hay) "Vaciar" else "Quitar", if (hay) vaciar else quitar,
                Modifier.fillMaxWidth().weight(1f), fondo = GRIS_BOTON, tinta = CREMA, margen = 0,
            )
            Boton("Listo", cerrar, Modifier.fillMaxWidth(), fondo = CREMA, alto = 60, margen = 0)
        }
    }
}
