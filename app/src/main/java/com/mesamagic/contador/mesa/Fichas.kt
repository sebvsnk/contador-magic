package com.mesamagic.contador.mesa

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.mesamagic.contador.dibujo.Capa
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
import com.mesamagic.contador.juego.Titulo
import com.mesamagic.contador.juego.extras
import com.mesamagic.contador.juego.fijos
import com.mesamagic.contador.juego.nombre
import com.mesamagic.contador.juego.ultimoCadaRival

const val GRIS_BOTON = 0xFF2A2E36
const val ALFA_A_CERO = 0.6f

/** Ancho de las tiras en las mesas de dos, donde la fila es mucho más ancha. */
private const val ANCHO_TIRA = 400
private const val ANCHO_A_CADA_RIVAL = 440f

/** Lo que alguien tiene abierto en su panel. */
sealed interface Abierto {
    data class Contar(val contador: Contador, val origen: Int?) : Abierto
    data object Menu : Abierto
    data object Mana : Abierto
    data object ACadaRival : Abierto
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
    val medidas = sitio.medidas
    val formato = partida.config.formato
    val nombre = partida.config.nombre(i)
    val muele = if (estado.turno == i) estado.muele else 0
    val caben = sitio.caben(Contador.COMANDANTE in formato.fijos, Contador.IMPUESTO in formato.fijos)
    val encima = jugador.elegidos.drop(caben).take(medidas.sobreElCristal)
    if (encima.isNotEmpty()) SobreElCristal(sitio, encima, jugador, nombre, muele, abrir)
    if (abierto == Abierto.Menu || abierto == Abierto.Mana || abierto == Abierto.ACadaRival) {
        // Ocupan toda la repisa, también el sitio del nombre.
        val y = medidas.cristal + 10
        val ancho = if (abierto == Abierto.ACadaRival) minOf(sitio.anchoFichas, ANCHO_A_CADA_RIVAL) else sitio.anchoFichas
        val x = sitio.xFichas + (sitio.anchoFichas - ancho) / 2
        Box(Modifier.offset(x.dp, y.dp).size(ancho.dp, (medidas.alto - y - if (medidas.grande) 10 else 6).dp)) {
            val cerrar = { abrir(null) }
            when (abierto) {
                Abierto.Menu -> Menu(sitio, formato, estado, nombre, { elegir(it, i, vm, abrir) }, cerrar)
                Abierto.Mana -> ManaFlotante(
                    sitio, jugador, { color, n -> vm.tocar(i, Contador.MANA, n, color.ordinal) },
                    vaciar = { vm.vaciarMana(i) }, quitar = { vm.quitar(i, Contador.MANA); cerrar() }, cerrar,
                )
                else -> ACadaRival(
                    remember { partida.ultimoCadaRival(i) }, estado.rivales(i).size,
                    { cantidad, gana -> vm.quitarACadaRival(i, cantidad, gana) }, cerrar,
                )
            }
        }
        return
    }
    val ancho = if (abierto != null && medidas.grande) ANCHO_TIRA.toFloat() else sitio.anchoFichas
    val x = sitio.xFichas + (sitio.anchoFichas - ancho) / 2
    Box(Modifier.offset(x.dp, (medidas.cristal + 12).dp).size(ancho.dp, medidas.altoFicha.dp)) {
        when (abierto) {
            null, Abierto.Menu, Abierto.Mana, Abierto.ACadaRival ->
                Contadores(sitio, partida, jugador, jugador.elegidos.take(caben), tinta, muele, abrir)
            is Abierto.Contar -> Contar(
                partida, jugador, abierto, { abrir(null) },
                quitar = if (abierto.contador !in formato.extras) null else ({ vm.quitar(i, abierto.contador) }),
            ) { vm.tocar(i, abierto.contador, it, abierto.origen) }
            Abierto.Moler -> Moler(estado.muele) { vm.moler(it); abrir(null) }
            Abierto.Eliminado -> {
                val marca = if (jugador.marca == null) Marca.SIGUE else null
                Elegir(if (marca == null) "Vuelve a contar" else "Sigue en juego", { abrir(null) }) { vm.marcar(i, marca) }
            }
            Abierto.Nombre -> Elegir("Sale de la partida", { abrir(null) }) { vm.marcar(i, Marca.SALE) }
        }
    }
    Row(
        Modifier.offset(sitio.xFichas.dp, medidas.yNombre.dp).size(sitio.anchoFichas.dp, 52.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (abierto == Abierto.Moler) {
            Linea("¿Cuántas no eran tierra?", letra(24, FontWeight.ExtraBold, tinta))
        } else {
            Column(
                Modifier.weight(1f).tocarOMantener("Nombre de $nombre", {}, { abrir(Abierto.Nombre) }),
            ) {
                Linea(nombre, letra(26, FontWeight.ExtraBold, tinta, 29), Modifier.testTag("nombre${i + 1}"))
                val comandante = partida.config.jugadores[i].comandante
                if (comandante.isNotEmpty()) Linea(comandante, letra(18, color = tinta, linea = 20))
            }
            if (jugador.causa == null && estado.titulos.isNotEmpty()) Marcas(estado.titulos, i, nombre) { vm.tomar(i, it) }
            Situacion(jugador, activo = estado.turno == i, Modifier.testTag("etiqueta${i + 1}")) {
                abrir(Abierto.Eliminado)
            }
        }
    }
}

private fun elegir(opcion: Opcion, jugador: Int, vm: MesaViewModel, abrir: (Abierto?) -> Unit) {
    when (opcion) {
        Opcion.MONARCA -> vm.tomar(jugador, Titulo.MONARCA)
        Opcion.INICIATIVA -> vm.tomar(jugador, Titulo.INICIATIVA)
        Opcion.MOMENTO -> vm.cambiarMomento()
        else -> if (opcion.contador != null) vm.elegir(jugador, opcion.contador)
    }
    abrir(if (opcion == Opcion.CADA_RIVAL) Abierto.ACadaRival else opcion.contador?.let(::tira))
}

/** Una por cada título que haya salido, encendida si es suyo. Tocar una apagada se lo pasa. */
@Composable
private fun Marcas(titulos: Map<Titulo, Int>, jugador: Int, nombre: String, tomar: (Titulo) -> Unit) =
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (titulo in Titulo.entries) {
            val quien = titulos[titulo] ?: continue
            val suyo = quien == jugador
            val que = if (titulo == Titulo.MONARCA) "monarca" else "iniciativa"
            Box(
                Modifier
                    .size(46.dp)
                    .clip(Esquina)
                    .then(
                        if (suyo) Modifier.background(Color(CREMA)).border(2.dp, Color(PLOMO), Esquina)
                        else Modifier.clickable(role = Role.Button) { tomar(titulo) }.alpha(0.55f).drawBehind { trazos() },
                    )
                    .semantics { contentDescription = if (suyo) "$nombre tiene: $que" else "Pasar a $nombre: $que" },
                Alignment.Center,
            ) { Icono(dibujo(titulo), 34.dp) }
        }
    }

/** Un borde a trazos: el sitio está, pero vacío. */
private fun DrawScope.trazos() = enUnidades {
    val trazos = PathEffect.dashPathEffect(floatArrayOf(6f, 4f))
    drawRoundRect(Color(PLOMO), Offset(1f, 1f), Size(44f, 44f), CornerRadius(2f), Stroke(2f, pathEffect = trazos))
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
    elegidos: List<Contador>,
    tinta: Long,
    muele: Int,
    abrir: (Abierto) -> Unit,
) {
    val nombre = partida.config.nombre(sitio.jugador)
    val fijos = partida.config.formato.fijos
    Row {
        if (Contador.COMANDANTE in fijos) {
            Box {
                Row(Modifier.height(24.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                    Icono(Dibujo.COMANDANTE, 24.dp)
                    Linea(Contador.COMANDANTE.titulo, letra(16, FontWeight.ExtraBold, tinta, 18))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    for (rival in 0 until sitio.jugadores) if (rival != sitio.jugador) {
                        val dano = jugador.dano[rival]
                        val que = "Daño de comandante de ${partida.config.nombre(rival)} a $nombre: $dano"
                        Rival(sitio, rival, dano, que) { abrir(Abierto.Contar(Contador.COMANDANTE, rival)) }
                    }
                }
            }
        }
        if (Contador.COMANDANTE in fijos) Spacer(Modifier.width(Sitio.HUECO_DANO.dp))
        Row(Modifier.weight(1f), Arrangement.spacedBy(sitio.medidas.huecoFichas.dp)) {
            for (contador in fijos - Contador.COMANDANTE + elegidos) {
                val que = if (contador == Contador.IMPUESTO) "Impuesto de comandante" else contador.titulo
                val valor = jugador.valor(contador) * if (contador == Contador.IMPUESTO) 2 else 1
                Ficha(
                    sitio,
                    iconoDe(contador, jugador),
                    texto(contador, jugador.valor(contador)),
                    encendida = contador == Contador.RADIACION && muele > 0,
                    descripcion = "$que de $nombre: $valor",
                    apagada = valor == 0,
                ) { abrir(tira(contador)) }
            }
        }
        Puntos(sitio, nombre, tinta) { abrir(Abierto.Menu) }
    }
}

private fun texto(contador: Contador, valor: Int) = if (contador == Contador.IMPUESTO) "+${valor * 2}" else "$valor"

@Composable
private fun Rival(sitio: Sitio, rival: Int, dano: Int, descripcion: String, alPulsar: () -> Unit) {
    val (fondo, tinta) = COLORES[rival]
    Box(
        Modifier
            .size(sitio.anchoRival.dp, sitio.medidas.altoFicha.dp)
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
    sitio: Sitio,
    icono: List<Capa>,
    texto: String,
    encendida: Boolean,
    descripcion: String,
    apagada: Boolean,
    alPulsar: () -> Unit,
) {
    val grande = sitio.medidas.grande
    Column(
        Modifier
            .size(sitio.anchoFicha.dp, sitio.medidas.altoFicha.dp)
            .clip(Esquina)
            .background(Color(if (encendida) AMARILLO else PLOMO))
            .border(2.dp, Color(PLOMO), Esquina)
            .clickable(role = Role.Button, onClick = alPulsar)
            .semantics { contentDescription = descripcion }
            .padding(top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(1.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icono(icono, if (grande) 42.dp else 34.dp, alfa = if (apagada) ALFA_A_CERO else 1f)
        Linea(texto, cifra(if (grande) 32 else 28, if (grande) 33 else 30, if (encendida) PLOMO else CREMA))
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
    quitar: (() -> Unit)?,
    alTocar: (Int) -> Unit,
) = Tira {
    if (quitar != null && jugador.valor(que.contador) == 0) {
        Boton("Quitar", { quitar(); cerrar() }, Modifier.width(72.dp), fondo = GRIS_BOTON, tinta = CREMA, alto = 56, margen = 4)
    } else {
        BotonSigno("−", "Quitar uno", { alTocar(-1) }, fondo = GRIS_BOTON)
    }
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
