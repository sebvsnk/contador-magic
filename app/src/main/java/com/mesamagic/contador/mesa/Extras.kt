package com.mesamagic.contador.mesa

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mesamagic.contador.MesaViewModel
import com.mesamagic.contador.dibujo.CREMA
import com.mesamagic.contador.dibujo.Caja
import com.mesamagic.contador.dibujo.Capa
import com.mesamagic.contador.dibujo.Dibujo
import com.mesamagic.contador.dibujo.Icono
import com.mesamagic.contador.dibujo.MANAS
import com.mesamagic.contador.dibujo.PLOMO
import com.mesamagic.contador.dibujo.Reparto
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
fun Puntos(modifier: Modifier, nombre: String, fondo: Color, radio: Float, alPulsar: () -> Unit) = Canvas(
    modifier
        .casilla(fondo, radio)
        .clickable(role = Role.Button, onClick = alPulsar)
        .semantics { contentDescription = "Más contadores para $nombre" },
) {
    enUnidades { for (x in listOf(-11f, 0f, 11f)) drawCircle(Color(CREMA), 3.5f, Offset(size.width / density / 2 + x, size.height / density / 2)) }
}

/** Con qué se cambia cada contador: el maná tiene su propia tira, por colores. */
fun tira(contador: Contador): Abierto = if (contador == Contador.MANA) Abierto.Mana else Abierto.Contar(contador, null)

/** Lo que hay en los tres puntos, por orden: lo más usado primero. */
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

/**
 * Lo que pasa al tocar una. Está en este archivo, y no con las fichas, porque [Opcion] usa [titulo] al crearse: si los
 * dos `when` compartieran archivo, cada uno esperaría a que el otro terminara de cargarse y la app se cerraría.
 */
fun elegir(opcion: Opcion, jugador: Int, vm: MesaViewModel, abrir: (Abierto?) -> Unit) {
    when (opcion) {
        Opcion.MONARCA -> vm.tomar(jugador, Titulo.MONARCA)
        Opcion.INICIATIVA -> vm.tomar(jugador, Titulo.INICIATIVA)
        Opcion.MOMENTO -> vm.cambiarMomento()
        else -> if (opcion.contador != null) vm.elegir(jugador, opcion.contador)
    }
    abrir(if (opcion == Opcion.CADA_RIVAL) Abierto.ACadaRival else opcion.contador?.let(::tira))
}

/** Todo lo que se puede añadir, de una vez. Lo que ya está se ve encendido, y los contadores, con su valor. */
@Composable
fun Menu(
    sitio: Sitio,
    reparto: Reparto,
    caja: Caja,
    opciones: List<Opcion>,
    estado: Estado,
    nombre: String,
    alElegir: (Opcion) -> Unit,
    cerrar: () -> Unit,
) {
    val jugador = estado.jugadores[sitio.jugador]
    val medidas = sitio.medidas
    val hueco = reparto.hueco
    val columnas = reparto.columnas
    Column(Modifier.fillMaxSize(), Arrangement.spacedBy(hueco.dp)) {
        // Con una más, que es «Cerrar», y que ocupa todo lo que quede de la última fila.
        for (fila in 0..opciones.size / columnas) Row(Modifier.weight(1f), Arrangement.spacedBy(hueco.dp)) {
            val estas = opciones.drop(fila * columnas).take(columnas)
            for (opcion in estas) {
                val valor = opcion.contador?.takeIf { it in jugador.elegidos }?.let(jugador::valor)
                val encendida = valor != null || when (opcion) {
                    Opcion.MONARCA -> estado.titulos[Titulo.MONARCA] == sitio.jugador
                    Opcion.INICIATIVA -> estado.titulos[Titulo.INICIATIVA] == sitio.jugador
                    Opcion.MOMENTO -> estado.momento != null
                    else -> false
                }
                Casilla(
                    if (opcion == Opcion.MANA) "Maná" else opcion.titulo,
                    if (opcion.contador != null) iconoDe(opcion.contador, jugador) else opcion.dibujo.capas,
                    if (opcion == Opcion.MOMENTO) opcion.titulo else "${opcion.titulo} para $nombre" + if (valor != null) ": $valor" else "",
                    if (!medidas.grande) 13 else if (sitio.ancho > 700) 17 else 14,
                    if (medidas.grande) 36 else 28,
                    medidas.radioFicha,
                    encendida,
                    valor,
                ) { alElegir(opcion) }
            }
            if (estas.size < columnas) {
                val quedan = columnas - estas.size
                val columna = (caja.ancho - 2 * RELLENO_HOJA - hueco * (columnas - 1)) / columnas
                BotonClaro("Cerrar", cerrar, Modifier.weight(quedan + (quedan - 1) * hueco / columna).fillMaxHeight(), medidas.radioFicha, tamano = 17)
            }
        }
    }
}

@Composable
private fun RowScope.Casilla(
    titulo: String,
    icono: List<Capa>,
    descripcion: String,
    tamano: Int,
    dibujo: Int,
    radio: Float,
    encendida: Boolean,
    valor: Int?,
    alPulsar: () -> Unit,
) {
    val tinta = if (encendida) PLOMO else CREMA
    Column(
        Modifier
            .weight(1f)
            .fillMaxHeight()
            .casilla(if (encendida) Color(CREMA) else HUMO, radio)
            .clickable(role = Role.Button, onClick = alPulsar)
            .semantics {
                selected = encendida
                contentDescription = descripcion
            },
        Arrangement.spacedBy(1.dp, Alignment.CenterVertically),
        Alignment.CenterHorizontally,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icono(icono, dibujo.dp)
            if (valor != null) Linea("$valor", cifra(26, 26, tinta))
        }
        Linea(titulo, letra(tamano, FontWeight.Bold, tinta, tamano + 2))
    }
}

/** El maná por colores: tocar uno lo añade; el «−» de debajo lo gasta. */
@Composable
fun ManaFlotante(
    sitio: Sitio,
    jugador: EstadoJugador,
    apilado: Boolean,
    alCambiar: (Mana, Int) -> Unit,
    vaciar: () -> Unit,
    quitar: () -> Unit,
    cerrar: () -> Unit,
) {
    val radio = sitio.medidas.radioFicha
    val entre = Arrangement.spacedBy(HUECO.dp)
    val botones: @Composable (Modifier) -> Unit = { parte ->
        val hay = jugador.valor(Contador.MANA) > 0
        BotonDeVidrio(if (hay) "Vaciar" else "Quitar", if (hay) vaciar else quitar, parte, radio, tamano = 17)
        BotonClaro("Listo", cerrar, parte, radio)
    }
    if (apilado) Column(Modifier.fillMaxSize(), entre) {
        for (tres in Mana.entries.chunked(3)) Row(Modifier.weight(1f), entre) {
            for (color in tres) UnColor(color, jugador.mana[color.ordinal], true, radio, Modifier.weight(1f)) { alCambiar(color, it) }
        }
        Row(Modifier.height(48.dp), entre) { botones(Modifier.fillMaxHeight().weight(1f)) }
    } else Row(Modifier.fillMaxSize(), entre) {
        for (color in Mana.entries) UnColor(color, jugador.mana[color.ordinal], false, radio, Modifier.weight(1f)) { alCambiar(color, it) }
        Column(Modifier.width(if (sitio.medidas.grande) 104.dp else 62.dp), entre) { botones(Modifier.fillMaxWidth().weight(1f)) }
    }
}

/** Si es [bajo], el símbolo va al lado del número, y no encima. */
@Composable
private fun UnColor(color: Mana, cuanto: Int, bajo: Boolean, radio: Float, modifier: Modifier, alCambiar: (Int) -> Unit) {
    val nombre = color.name.lowercase()
    val (fondo, trazo) = MANAS[color.ordinal]
    val simbolo = remember { camino(trazo) }
    val dentro: @Composable () -> Unit = {
        Canvas(Modifier.size(if (bajo) 20.dp else 28.dp)) { scale(size.width / 32f, Offset.Zero) { drawPath(simbolo, Color(PLOMO)) } }
        Linea("$cuanto", if (bajo) cifra(30, 30, PLOMO) else cifra(34, 32, PLOMO))
    }
    Column(modifier, Arrangement.spacedBy(HUECO.dp)) {
        val casilla = Modifier
            .weight(1f)
            .fillMaxWidth()
            .casilla(Color(if (cuanto > 0) fondo else mezcla(fondo, PLOMO, 0.35)), radio, filo = 0.75f)
            .clickable(role = Role.Button) { alCambiar(1) }
            .semantics { contentDescription = "Añadir maná $nombre: $cuanto" }
        if (bajo) Row(casilla, Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) { dentro() }
        else Column(casilla, Arrangement.spacedBy(2.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) { dentro() }
        SignoDeVidrio("−", "Gastar maná $nombre", { alCambiar(-1) }, Modifier.fillMaxWidth().height(if (bajo) 40.dp else 46.dp), radio)
    }
}
