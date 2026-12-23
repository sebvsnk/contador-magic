package com.mesamagic.contador.mesa

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mesamagic.contador.MesaViewModel
import com.mesamagic.contador.dibujo.AMARILLO
import com.mesamagic.contador.dibujo.COLORES
import com.mesamagic.contador.dibujo.CREMA
import com.mesamagic.contador.dibujo.Dibujo
import com.mesamagic.contador.dibujo.Icono
import com.mesamagic.contador.dibujo.PLOMO
import com.mesamagic.contador.dibujo.Sitio
import com.mesamagic.contador.dibujo.dibujo
import com.mesamagic.contador.juego.Causa
import com.mesamagic.contador.juego.Contador
import com.mesamagic.contador.juego.Estado
import com.mesamagic.contador.juego.EstadoJugador
import com.mesamagic.contador.juego.Marca
import com.mesamagic.contador.juego.Partida
import com.mesamagic.contador.juego.nombre

private const val GRIS_BOTON = 0xFF2A2E36
private const val APAGADO = 0.6f
private const val ALTO_FICHA = 74

/** Lo que alguien tiene abierto en su panel. Solo hay uno en toda la mesa. */
sealed interface Abierto {
    data class Contar(val contador: Contador, val origen: Int?) : Abierto
    data object Moler : Abierto
    data object Eliminado : Abierto
    data object Nombre : Abierto
}

val Contador.titulo: String
    get() = when (this) {
        Contador.VIDA -> "Vidas"
        Contador.COMANDANTE -> "Daño de comandante"
        Contador.VENENO -> "Veneno"
        Contador.RADIACION -> "Radiación"
        Contador.IMPUESTO -> "Impuesto"
        Contador.TESOROS -> "Tesoros"
        Contador.MANA -> "Maná flotante"
        Contador.ENERGIA -> "Energía"
        Contador.EXPERIENCIA -> "Experiencia"
        Contador.PISTAS -> "Pistas"
        Contador.COMIDA -> "Comida"
        Contador.TORMENTA -> "Tormenta"
    }

private val Causa.porQue: String
    get() = when (this) {
        Causa.SIN_VIDAS -> "sin vidas"
        Causa.VENENO -> "por veneno"
        Causa.COMANDANTE -> "por comandante"
        Causa.SALE -> "porque sale"
    }

private val Causa.dibujo: Dibujo
    get() = when (this) {
        Causa.VENENO -> Dibujo.VENENO
        Causa.COMANDANTE -> Dibujo.COMANDANTE
        Causa.SIN_VIDAS, Causa.SALE -> Dibujo.ROTO
    }

/** Todo lo que va bajo la repisa: contadores, o lo que se esté editando, y el nombre. */
@Composable
fun Fichas(
    sitio: Sitio,
    partida: Partida,
    estado: Estado,
    abierto: Abierto?,
    abrir: (Abierto?) -> Unit,
    vm: MesaViewModel,
    tinta: Long,
) {
    val i = sitio.jugador
    val jugador = estado.jugadores[i]
    Box(Modifier.offset(sitio.xFichas.dp, 224.dp).size(sitio.anchoFichas.dp, ALTO_FICHA.dp)) {
        when (abierto) {
            null -> Contadores(sitio, partida, jugador, tinta, if (estado.turno == i) estado.muele else 0, abrir)
            is Abierto.Contar -> Contar(partida, jugador, abierto, { abrir(null) }) {
                vm.tocar(i, abierto.contador, it, abierto.origen)
            }
            Abierto.Moler -> Moler(estado.muele) { vm.moler(it); abrir(null) }
            Abierto.Eliminado -> {
                val marca = if (jugador.marca == null) Marca.SIGUE else null
                Elegir(if (marca == null) "Vuelve a contar" else "Sigue en juego", { abrir(null) }) { vm.marcar(i, marca) }
            }
            Abierto.Nombre -> Elegir("Sale de la partida", { abrir(null) }) { vm.marcar(i, Marca.SALE) }
        }
    }
    Row(
        Modifier.offset(sitio.xFichas.dp, 304.dp).size(sitio.anchoFichas.dp, 52.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (abierto == Abierto.Moler) {
            Linea("¿Cuántas no eran tierra?", letra(24, FontWeight.ExtraBold, tinta))
        } else {
            val nombre = partida.config.nombre(i)
            Column(
                Modifier.weight(1f).tocarOMantener("Nombre de $nombre", {}, { abrir(Abierto.Nombre) }),
            ) {
                Linea(nombre, letra(26, FontWeight.ExtraBold, tinta, 29), Modifier.testTag("nombre${i + 1}"))
                val comandante = partida.config.jugadores[i].comandante
                if (comandante.isNotEmpty()) Linea(comandante, letra(18, color = tinta, linea = 20))
            }
            Situacion(jugador, activo = estado.turno == i, Modifier.testTag("etiqueta${i + 1}")) {
                abrir(Abierto.Eliminado)
            }
        }
    }
}

/** A la derecha del nombre: eliminado, indultado o con el turno. */
@Composable
private fun Situacion(jugador: EstadoJugador, activo: Boolean, modifier: Modifier, alPulsar: () -> Unit) {
    val causa = jugador.causa
    when {
        causa != null -> Row(
            modifier
                .clip(Esquina)
                .background(Color(PLOMO))
                .clickable(role = Role.Button, onClick = alPulsar)
                .semantics { contentDescription = "Eliminado ${causa.porQue}" }
                .padding(start = 8.dp, top = 5.dp, end = 12.dp, bottom = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icono(causa.dibujo, 28.dp)
            Linea("Eliminado", letra(19, FontWeight.ExtraBold))
        }
        jugador.marca == Marca.SIGUE ->
            Etiqueta("Sigue en juego", PLOMO, CREMA, modifier.clip(Esquina).clickable(role = Role.Button, onClick = alPulsar))
        activo -> Etiqueta("Su turno", CREMA, PLOMO, modifier)
    }
}

@Composable
private fun Etiqueta(texto: String, fondo: Long, tinta: Long, modifier: Modifier) = Linea(
    texto,
    letra(19, FontWeight.ExtraBold, tinta),
    modifier.clip(Esquina).background(Color(fondo)).padding(horizontal = 12.dp, vertical = 6.dp),
)

@Composable
private fun Contadores(
    sitio: Sitio,
    partida: Partida,
    jugador: EstadoJugador,
    tinta: Long,
    muele: Int,
    abrir: (Abierto) -> Unit,
) {
    val n = sitio.jugadores
    val nombre = partida.config.nombre(sitio.jugador)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        val contadores = partida.config.formato.contadores
        if (Contador.COMANDANTE in contadores) {
            val ancho = if (n > 5) 40 else maxOf(50, (175 - 3 * (n - 2)) / (n - 1))
            Box {
                Row(Modifier.height(24.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                    Icono(Dibujo.COMANDANTE, 24.dp)
                    Linea(Contador.COMANDANTE.titulo, letra(16, FontWeight.ExtraBold, tinta, 18))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    for (rival in 0 until n) if (rival != sitio.jugador) {
                        val dano = jugador.dano[rival]
                        val que = "Daño de comandante de ${partida.config.nombre(rival)} a $nombre: $dano"
                        Rival(rival, dano, ancho, que) { abrir(Abierto.Contar(Contador.COMANDANTE, rival)) }
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            for (contador in contadores) if (contador != Contador.COMANDANTE) {
                val que = if (contador == Contador.IMPUESTO) "Impuesto de comandante" else contador.titulo
                val valor = jugador.valor(contador) * if (contador == Contador.IMPUESTO) 2 else 1
                Ficha(
                    contador,
                    texto(contador, jugador.valor(contador)),
                    encendida = contador == Contador.RADIACION && muele > 0,
                    ancho = if (n > 4) 46 else 58,
                    descripcion = "$que de $nombre: $valor",
                    apagada = valor == 0,
                ) { abrir(Abierto.Contar(contador, null)) }
            }
        }
    }
}

private fun texto(contador: Contador, valor: Int) = if (contador == Contador.IMPUESTO) "+${valor * 2}" else "$valor"

@Composable
private fun Rival(rival: Int, dano: Int, ancho: Int, descripcion: String, alPulsar: () -> Unit) {
    val (fondo, tinta) = COLORES[rival]
    Box(
        Modifier
            .size(ancho.dp, ALTO_FICHA.dp)
            .clickable(role = Role.Button, onClick = alPulsar)
            .semantics { contentDescription = descripcion }
            .padding(top = 28.dp)
            .clip(Esquina)
            .background(Color(fondo))
            .border(2.dp, Color(PLOMO), Esquina),
        contentAlignment = Alignment.Center,
    ) {
        Linea("$dano", cifra(29, 42, tinta))
    }
}

@Composable
private fun Ficha(
    contador: Contador,
    texto: String,
    encendida: Boolean,
    ancho: Int,
    descripcion: String,
    apagada: Boolean,
    alPulsar: () -> Unit,
) {
    Column(
        Modifier
            .size(ancho.dp, ALTO_FICHA.dp)
            .clip(Esquina)
            .background(Color(if (encendida) AMARILLO else PLOMO))
            .border(2.dp, Color(PLOMO), Esquina)
            .clickable(role = Role.Button, onClick = alPulsar)
            .semantics { contentDescription = descripcion }
            .padding(top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(1.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icono(dibujo(contador), 34.dp, alfa = if (apagada) APAGADO else 1f)
        Linea(texto, cifra(28, 30, if (encendida) PLOMO else CREMA))
    }
}

/** La tira negra que sustituye a los contadores mientras se edita algo. */
@Composable
private fun Tira(contenido: @Composable RowScope.() -> Unit) = Row(
    Modifier.fillMaxWidth().height(72.dp).clip(Esquina).background(Color(PLOMO)).padding(8.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
    content = contenido,
)

@Composable
private fun Contar(
    partida: Partida,
    jugador: EstadoJugador,
    que: Abierto.Contar,
    cerrar: () -> Unit,
    alTocar: (Int) -> Unit,
) = Tira {
    BotonSigno("−", "Quitar uno", { alTocar(-1) }, fondo = GRIS_BOTON)
    Icono(dibujo(que.contador), 36.dp)
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
        val titulo = que.origen?.let { "De ${partida.config.nombre(it)}" } ?: que.contador.titulo
        Linea(titulo, letra(16, linea = 18, alinear = TextAlign.Center))
        Linea(texto(que.contador, jugador.valor(que.contador, que.origen)), cifra(32, 32))
    }
    BotonSigno("+", "Añadir uno", { alTocar(1) }, fondo = GRIS_BOTON)
    Listo(cerrar)
}

@Composable
private fun Moler(muele: Int, alAcabar: (Int) -> Unit) = Tira {
    var noTierras by remember { mutableIntStateOf(0) }
    val valor = noTierras.coerceAtMost(muele)
    BotonSigno("−", "Quitar uno", { noTierras = maxOf(0, valor - 1) }, fondo = GRIS_BOTON)
    Icono(Dibujo.RADIACION, 36.dp)
    Linea("$valor", cifra(40, 48), Modifier.weight(1f).testTag("molidas"))
    BotonSigno("+", "Añadir uno", { noTierras = minOf(muele, valor + 1) }, fondo = GRIS_BOTON)
    Listo { alAcabar(valor) }
}

@Composable
private fun Elegir(opcion: String, cerrar: () -> Unit, alElegir: () -> Unit) = Tira {
    Boton(opcion, { alElegir(); cerrar() }, Modifier.weight(1f), fondo = CREMA, alto = 56, margen = 8, tamano = 20)
    Boton("Cerrar", cerrar, Modifier.width(96.dp), fondo = GRIS_BOTON, tinta = CREMA, alto = 56, margen = 8)
}

@Composable
private fun Listo(alPulsar: () -> Unit) =
    Boton("Listo", alPulsar, Modifier.width(72.dp), fondo = CREMA, alto = 56, margen = 4)
