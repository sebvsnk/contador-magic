package com.mesamagic.contador.mesa

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.mesamagic.contador.dibujo.Icono
import com.mesamagic.contador.dibujo.MANAS
import com.mesamagic.contador.dibujo.PLOMO
import com.mesamagic.contador.dibujo.Sitio
import com.mesamagic.contador.dibujo.camino
import com.mesamagic.contador.dibujo.dibujo
import com.mesamagic.contador.dibujo.mezcla
import com.mesamagic.contador.dibujo.tarta
import com.mesamagic.contador.juego.Contador
import com.mesamagic.contador.juego.EstadoJugador
import com.mesamagic.contador.juego.Mana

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

/** Todos los contadores que se pueden añadir, en dos filas. Los que ya están llevan su valor. */
@Composable
fun Menu(sitio: Sitio, contadores: List<Contador>, jugador: EstadoJugador, nombre: String, alElegir: (Contador) -> Unit, cerrar: () -> Unit) {
    val columnas = (contadores.size + 2) / 2
    // Solo en vertical hay ancho para poner el nombre al lado del icono.
    val alLado = sitio.ancho > 700 && sitio.medidas.grande
    val letra = letra(if (alLado) 18 else if (sitio.medidas.grande) 16 else 13, FontWeight.ExtraBold, linea = if (alLado) 19 else 15)
    Column(Modifier.fillMaxSize(), Arrangement.spacedBy(HUECO.dp)) {
        for (fila in (contadores + null).chunked(columnas)) Row(Modifier.weight(1f), Arrangement.spacedBy(HUECO.dp)) {
            for (contador in fila) {
                if (contador == null) {
                    Boton("Cerrar", cerrar, Modifier.weight(1f).fillMaxHeight(), fondo = CREMA, margen = 0, tamano = 17)
                    continue
                }
                val elegido = contador in jugador.elegidos
                val valor = jugador.valor(contador)
                val casilla = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(Esquina)
                    .background(Color(if (elegido) BORDE else PLOMO))
                    .clickable(role = Role.Button) { alElegir(contador) }
                    .semantics {
                        selected = elegido
                        contentDescription = "${contador.titulo} para $nombre" + if (elegido) ": $valor" else ""
                    }
                val titulo = if (contador == Contador.MANA && (elegido || !alLado)) "Maná" else contador.titulo
                if (alLado) {
                    Row(casilla.padding(start = 9.dp), Arrangement.spacedBy(7.dp), Alignment.CenterVertically) {
                        Icono(iconoDe(contador, jugador), 34.dp)
                        Column {
                            BasicText(titulo, style = letra)
                            if (elegido) Linea("$valor", cifra(28, 28))
                        }
                    }
                } else {
                    Column(casilla, Arrangement.spacedBy(2.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icono(iconoDe(contador, jugador), 34.dp)
                            if (elegido) Linea("$valor", cifra(28, 28))
                        }
                        Linea(titulo, letra)
                    }
                }
            }
        }
    }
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
