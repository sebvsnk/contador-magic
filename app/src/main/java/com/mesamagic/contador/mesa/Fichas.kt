package com.mesamagic.contador.mesa

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mesamagic.contador.MesaViewModel
import com.mesamagic.contador.dibujo.AMARILLO
import com.mesamagic.contador.dibujo.COLORES
import com.mesamagic.contador.dibujo.CREMA
import com.mesamagic.contador.dibujo.Caja
import com.mesamagic.contador.dibujo.Capa
import com.mesamagic.contador.dibujo.Dibujo
import com.mesamagic.contador.dibujo.Hoja
import com.mesamagic.contador.dibujo.Icono
import com.mesamagic.contador.dibujo.PLOMO
import com.mesamagic.contador.dibujo.Reparto
import com.mesamagic.contador.dibujo.camino
import com.mesamagic.contador.dibujo.dibujo
import com.mesamagic.contador.dibujo.mezcla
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

/** Para lo que va sobre las pantallas de siempre, que no son de vidrio. */
const val GRIS_BOTON = 0xFF2A2E36
private const val ALFA_A_CERO = 0.72f

/** Lo que alguien tiene abierto en su panel. */
sealed interface Abierto {
    data class Contar(val contador: Contador, val origen: Int?) : Abierto
    data object Menu : Abierto
    data object Mana : Abierto
    data object ACadaRival : Abierto
    data object Moler : Abierto
    data object Eliminado : Abierto
    data object Nombre : Abierto

    val hoja: Hoja
        get() = when (this) {
            Menu -> Hoja.MENU
            Mana -> Hoja.MANA
            ACadaRival -> Hoja.CADA_RIVAL
            is Contar, Moler, Eliminado, Nombre -> Hoja.EDITOR
        }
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

/** Quienes tienen el vidrio claro, y encima la letra oscura. */
private fun claro(jugador: Int) = jugador in 2..4

/** El fondo de las casillas de alguien: sobre el vidrio crema hace falta más oscuro. */
private fun humo(jugador: Int) = if (jugador == 4) HUMO_DENSO else HUMO

/** El vidrio de su muelle y de las hojas que se abren en él. */
private fun tinteDeMuelle(jugador: Int) = Color(COLORES[jugador].first).let {
    Tinte(it.copy(alpha = 0.42f), it.copy(alpha = 0.62f), luz = if (claro(jugador)) 1.1f else 0.9f)
}

private val SU_TURNO = Tinte(Color(0xF0F8F4EA))
private val EN_AVISO = Tinte(Color(AMARILLO))
private val ELIMINADO = Tinte(Color(0xB30C0E11), luz = 0.62f)
private val TITULO_SUYO = Tinte(Color(0xF0F5F1E6))
private val TITULO_AJENO = Tinte(Color(0x52090B0E))
private val BURBUJA = Tinte(Color(0x80090B0E))

private fun tinteDeNombre(jugador: Int) = Color(COLORES[jugador].first).let {
    if (claro(jugador)) Tinte(lerp(it, Color.White, 0.12f).copy(alpha = 0.82f), luz = 1.2f)
    else Tinte(it.copy(alpha = 0.72f), luz = 0.62f)
}

/** Todo lo que va sobre el vidrio de un panel: el nombre y los contadores o lo que se esté cambiando. */
@Composable
fun Fichas(
    cristal: Cristal,
    reparto: Reparto,
    partida: Partida,
    estado: Estado,
    abierto: Abierto?,
    tapa: Caja?,
    abrir: (Abierto?) -> Unit,
    vm: MesaViewModel,
) {
    val sitio = reparto.sitio
    val i = sitio.jugador
    val jugador = estado.jugadores[i]
    val formato = partida.config.formato
    val nombre = partida.config.nombre(i)
    val muele = if (estado.turno == i) estado.muele else 0
    val cerrar = { abrir(null) }
    if (tapa == null) {
        Nombre(cristal, reparto, partida, estado, preguntando = abierto == Abierto.Moler, abrir)
        val sobran = jugador.elegidos.drop(reparto.enMuelle)
        for ((k, contador) in sobran.withIndex()) {
            val enCinta = k - reparto.enNombre
            Burbuja(
                cristal, if (enCinta < 0) reparto.burbuja(k) else reparto.cinta(enCinta), contador, jugador, nombre, muele,
                sitio.medidas.grande,
            ) { abrir(tira(contador)) }
        }
        if (jugador.causa == null) Marcas(cristal, reparto, estado.titulos, nombre, sitio.medidas.grande) { vm.tomar(i, it) }
    }
    if (abierto == null) {
        Muelle(cristal, reparto, partida, jugador, nombre, muele, abrir)
        return
    }
    val opciones = if (abierto == Abierto.Menu) opciones(formato, estado, i) else emptyList()
    val caja = tapa ?: reparto.hoja(abierto.hoja)
    Placa(cristal, caja, tinteDeMuelle(i), radio = sitio.medidas.radio, lente = LENTE_PLACA) {
        val radio = sitio.medidas.radioFicha
        Box(Modifier.fillMaxSize().padding(RELLENO_HOJA.dp)) {
            when (abierto) {
                Abierto.Menu -> Menu(sitio, reparto, caja, opciones, estado, nombre, { elegir(it, i, vm, abrir) }, cerrar)
                Abierto.Mana -> ManaFlotante(
                    sitio, jugador, { color, n -> vm.tocar(i, Contador.MANA, n, color.ordinal) },
                    vaciar = { vm.vaciarMana(i) }, quitar = { vm.quitar(i, Contador.MANA); cerrar() }, cerrar,
                )
                Abierto.ACadaRival -> ACadaRival(
                    remember { partida.ultimoCadaRival(i) }, estado.rivales(i).size, radio,
                    { cantidad, gana -> vm.quitarACadaRival(i, cantidad, gana) }, cerrar,
                )
                is Abierto.Contar -> Contar(
                    partida, jugador, abierto, radio, cerrar,
                    quitar = if (abierto.contador !in formato.extras) null else ({ vm.quitar(i, abierto.contador) }),
                ) { vm.tocar(i, abierto.contador, it, abierto.origen) }
                Abierto.Moler -> Moler(estado.muele, radio) { vm.moler(it); cerrar() }
                Abierto.Eliminado -> {
                    val marca = if (jugador.marca == null) Marca.SIGUE else null
                    Elegir(if (marca == null) "Vuelve a contar" else "Sigue en juego", radio, cerrar) { vm.marcar(i, marca) }
                }
                Abierto.Nombre -> Elegir("Sale de la partida", radio, cerrar) { vm.marcar(i, Marca.SALE) }
            }
        }
    }
}

const val RELLENO_HOJA = 6

private fun elegir(opcion: Opcion, jugador: Int, vm: MesaViewModel, abrir: (Abierto?) -> Unit) {
    when (opcion) {
        Opcion.MONARCA -> vm.tomar(jugador, Titulo.MONARCA)
        Opcion.INICIATIVA -> vm.tomar(jugador, Titulo.INICIATIVA)
        Opcion.MOMENTO -> vm.cambiarMomento()
        else -> if (opcion.contador != null) vm.elegir(jugador, opcion.contador)
    }
    abrir(if (opcion == Opcion.CADA_RIVAL) Abierto.ACadaRival else opcion.contador?.let(::tira))
}

/**
 * El nombre y, debajo, lo que le pasa: si está eliminado, si tiene el turno, si muele… Si no le pasa nada, su comandante.
 * Tocarlo abre lo que se pueda hacer con ello, y mantenerlo pulsado, salir de la partida.
 */
@Composable
private fun Nombre(
    cristal: Cristal,
    reparto: Reparto,
    partida: Partida,
    estado: Estado,
    preguntando: Boolean,
    abrir: (Abierto?) -> Unit,
) {
    val i = reparto.sitio.jugador
    val jugador = estado.jugadores[i]
    val nombre = partida.config.nombre(i)
    val grande = reparto.sitio.medidas.grande
    val causa = jugador.causa
    val suTurno = estado.turno == i && causa == null && !estado.terminada
    val muele = if (suTurno) estado.muele else 0
    val gana = estado.ganador == i
    val sigue = jugador.marca == Marca.SIGUE
    val situacion = when {
        preguntando -> "¿Cuántas no eran tierra?"
        causa != null -> "Eliminado ${causa.porQue}"
        gana -> "Gana la partida"
        muele > 0 -> if (reparto.nombre.ancho > 205) "Muele $muele por radiación" else "Muele $muele"
        sigue -> if (suTurno) "Su turno, sigue en juego" else "Sigue en juego"
        suTurno -> "Su turno"
        else -> null
    }
    val tinta = when {
        causa != null -> CREMA
        suTurno || gana -> PLOMO
        claro(i) -> 0xFF14110C
        else -> 0xFFF6F2E8
    }
    Placa(
        cristal, reparto.nombre,
        when {
            causa != null -> ELIMINADO
            muele > 0 || gana -> EN_AVISO
            suTurno -> SU_TURNO
            else -> tinteDeNombre(i)
        },
        Modifier.tocarOMantener(
            "Nombre de $nombre",
            { if (muele > 0) abrir(Abierto.Moler) else if (causa != null || sigue) abrir(Abierto.Eliminado) },
            { abrir(Abierto.Nombre) },
        ),
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = if (grande) 24.dp else 18.dp), Arrangement.Center) {
            val alto = if (grande) 26 else 21
            Linea(nombre, letra(alto, FontWeight.ExtraBold, tinta, alto + 2), Modifier.testTag("nombre${i + 1}"))
            val segunda = situacion ?: partida.config.jugadores[i].comandante
            if (segunda.isNotEmpty()) {
                val estilo = letra(if (grande) 18 else 15, if (situacion == null) FontWeight.Medium else FontWeight.ExtraBold, tinta, if (grande) 20 else 17)
                Linea(segunda, estilo, Modifier.testTag("situacion${i + 1}").then(if (suTurno) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier))
            }
        }
    }
}

/** Una por cada título que haya salido, encendida si es suyo. Tocar una apagada se lo pasa. */
@Composable
private fun Marcas(cristal: Cristal, reparto: Reparto, titulos: Map<Titulo, Int>, nombre: String, grande: Boolean, tomar: (Titulo) -> Unit) =
    Titulo.entries.filter { it in titulos }.forEachIndexed { k, titulo ->
        val suyo = titulos[titulo] == reparto.sitio.jugador
        val que = if (titulo == Titulo.MONARCA) "monarca" else "iniciativa"
        Placa(
            cristal, reparto.marca(k), if (suyo) TITULO_SUYO else TITULO_AJENO,
            Modifier
                .then(if (suyo) Modifier else Modifier.clickable(role = Role.Button) { tomar(titulo) })
                .semantics { contentDescription = if (suyo) "$nombre tiene: $que" else "Pasar a $nombre: $que" },
        ) { Icono(dibujo(titulo), if (grande) 38.dp else 32.dp, alfa = if (suyo) 1f else 0.5f) }
    }

/** Un contador de los que no caben en el muelle. */
@Composable
private fun Burbuja(
    cristal: Cristal,
    caja: Caja,
    contador: Contador,
    jugador: EstadoJugador,
    nombre: String,
    muele: Int,
    grande: Boolean,
    alPulsar: () -> Unit,
) {
    val valor = jugador.valor(contador)
    val encendida = contador == Contador.RADIACION && muele > 0
    val justa = caja.ancho < 52
    Placa(
        cristal, caja, if (encendida) EN_AVISO else BURBUJA,
        Modifier
            .clickable(role = Role.Button, onClick = alPulsar)
            .semantics { contentDescription = "${contador.titulo} de $nombre: $valor" },
    ) {
        val alfa = if (valor == 0) ALFA_A_CERO else 1f
        Row(Modifier.alpha(alfa), Arrangement.spacedBy(if (justa) 1.dp else 3.dp), Alignment.CenterVertically) {
            Icono(iconoDe(contador, jugador), if (grande) 34.dp else if (justa) 18.dp else 24.dp)
            val tamano = if (grande) 32 else if (justa) 20 else 27
            Linea("$valor", cifra(tamano, tamano, if (encendida) PLOMO else CREMA))
        }
    }
}

/** La placa de abajo: el daño de cada rival, el impuesto, los contadores que quepan y los tres puntos. */
@Composable
private fun Muelle(
    cristal: Cristal,
    reparto: Reparto,
    partida: Partida,
    jugador: EstadoJugador,
    nombre: String,
    muele: Int,
    abrir: (Abierto) -> Unit,
) {
    val sitio = reparto.sitio
    val fijos = partida.config.formato.fijos
    Placa(cristal, reparto.muelle, tinteDeMuelle(sitio.jugador), radio = sitio.medidas.radio, lente = LENTE_PLACA) {
        Box(Modifier.fillMaxSize().padding(reparto.relleno.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(reparto.hueco.dp)) {
                if (Contador.COMANDANTE in fijos) {
                    for (rival in 0 until sitio.jugadores) if (rival != sitio.jugador) {
                        val dano = jugador.dano[rival]
                        val que = "Daño de comandante de ${partida.config.nombre(rival)} a $nombre: $dano"
                        Rival(reparto, rival, dano, que) { abrir(Abierto.Contar(Contador.COMANDANTE, rival)) }
                    }
                    Spacer(Modifier.width(Reparto.SEPARACION.dp))
                }
                for (contador in fijos - Contador.COMANDANTE + jugador.elegidos.take(reparto.enMuelle)) {
                    val que = if (contador == Contador.IMPUESTO) "Impuesto de comandante" else contador.titulo
                    val valor = jugador.valor(contador) * if (contador == Contador.IMPUESTO) 2 else 1
                    Ficha(
                        reparto,
                        iconoDe(contador, jugador),
                        texto(contador, jugador.valor(contador)),
                        encendida = contador == Contador.RADIACION && muele > 0,
                        descripcion = "$que de $nombre: $valor",
                        apagada = valor == 0,
                    ) { abrir(tira(contador)) }
                }
            }
            Puntos(reparto, nombre, humo(sitio.jugador), Modifier.align(Alignment.CenterEnd)) { abrir(Abierto.Menu) }
        }
    }
}

private fun texto(contador: Contador, valor: Int) = if (contador == Contador.IMPUESTO) "+${valor * 2}" else "$valor"

private val ESPADAS = camino("M4 4l13 13M20 4L7 17M4 15l5 5M20 15l-5 5")

@Composable
private fun Rival(reparto: Reparto, rival: Int, dano: Int, descripcion: String, alPulsar: () -> Unit) {
    val (color, tintaClara) = COLORES[rival]
    val fondo = if (dano > 0) Color(color) else Color(mezcla(color, PLOMO, 0.5)).copy(alpha = 0.86f)
    val tinta = if (dano > 0) tintaClara else CREMA
    val medidas = reparto.sitio.medidas
    val contenido: @Composable () -> Unit = {
        Canvas(Modifier.size(if (medidas.grande) 30.dp else 17.dp)) {
            scale(size.width / 24f, Offset.Zero) {
                drawPath(ESPADAS, Color(tinta), if (dano > 0) 0.95f else 0.6f, Stroke(2.4f, cap = StrokeCap.Round))
            }
        }
        Linea("$dano", if (medidas.grande) cifra(48, 48, tinta) else cifra(34, 34, tinta))
    }
    val modifier = Modifier
        .size(reparto.anchoRival.dp, (medidas.altoMuelle - 2 * reparto.relleno).dp)
        .casilla(fondo, medidas.radioFicha, filo = 0.5f)
        .clickable(role = Role.Button, onClick = alPulsar)
        .semantics { contentDescription = descripcion }
    if (medidas.grande) Row(modifier, Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) { contenido() }
    else Column(modifier, Arrangement.Center, Alignment.CenterHorizontally) { contenido() }
}

@Composable
private fun Ficha(
    reparto: Reparto,
    icono: List<Capa>,
    texto: String,
    encendida: Boolean,
    descripcion: String,
    apagada: Boolean,
    alPulsar: () -> Unit,
) {
    val medidas = reparto.sitio.medidas
    Column(
        Modifier
            .size(reparto.anchoFicha.dp, (medidas.altoMuelle - 2 * reparto.relleno).dp)
            .casilla(if (encendida) Color(AMARILLO) else humo(reparto.sitio.jugador), medidas.radioFicha)
            .clickable(role = Role.Button, onClick = alPulsar)
            .semantics { contentDescription = descripcion }
            .alpha(if (apagada) ALFA_A_CERO else 1f),
        Arrangement.Center,
        Alignment.CenterHorizontally,
    ) {
        Icono(icono, if (medidas.grande) 40.dp else 29.dp)
        val tinta = if (encendida) PLOMO else CREMA
        Linea(texto, if (medidas.grande) cifra(36, 36, tinta) else cifra(28, 28, tinta))
    }
}

/** Una hoja de una sola fila. */
@Composable
private fun Tira(contenido: @Composable RowScope.() -> Unit) =
    Row(Modifier.fillMaxSize(), Arrangement.spacedBy(6.dp), Alignment.CenterVertically, contenido)

@Composable
private fun RowScope.Cuenta(icono: Dibujo, radio: Float, contenido: @Composable () -> Unit) = Row(
    Modifier.weight(1f).fillMaxHeight().casilla(HUMO, radio),
    Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    Alignment.CenterVertically,
) {
    Icono(icono, 38.dp)
    contenido()
}

@Composable
private fun Contar(
    partida: Partida,
    jugador: EstadoJugador,
    que: Abierto.Contar,
    radio: Float,
    cerrar: () -> Unit,
    quitar: (() -> Unit)?,
    alTocar: (Int) -> Unit,
) = Tira {
    val lado = Modifier.fillMaxHeight()
    if (quitar != null && jugador.valor(que.contador) == 0) BotonDeVidrio("Quitar", { quitar(); cerrar() }, lado.width(72.dp), radio)
    else SignoDeVidrio("−", "Quitar uno", { alTocar(-1) }, lado.width(60.dp), radio)
    Cuenta(dibujo(que.contador), radio) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val titulo = que.origen?.let { "De ${partida.config.nombre(it)}" } ?: que.contador.titulo
            Linea(titulo, letra(15, linea = 17, alinear = TextAlign.Center))
            Linea(texto(que.contador, jugador.valor(que.contador, que.origen)), cifra(36, 34))
        }
    }
    SignoDeVidrio("+", "Añadir uno", { alTocar(1) }, lado.width(60.dp), radio)
    BotonClaro("Listo", cerrar, lado.width(72.dp), radio)
}

@Composable
private fun Moler(muele: Int, radio: Float, alAcabar: (Int) -> Unit) = Tira {
    var noTierras by remember { mutableIntStateOf(0) }
    val valor = noTierras.coerceAtMost(muele)
    val lado = Modifier.fillMaxHeight()
    SignoDeVidrio("−", "Quitar uno", { noTierras = maxOf(0, valor - 1) }, lado.width(60.dp), radio)
    Cuenta(Dibujo.RADIACION, radio) { Linea("$valor", cifra(44, 44), Modifier.testTag("molidas")) }
    SignoDeVidrio("+", "Añadir uno", { noTierras = minOf(muele, valor + 1) }, lado.width(60.dp), radio)
    BotonClaro("Listo", { alAcabar(valor) }, lado.width(72.dp), radio)
}

@Composable
private fun Elegir(opcion: String, radio: Float, cerrar: () -> Unit, alElegir: () -> Unit) = Tira {
    BotonClaro(opcion, { alElegir(); cerrar() }, Modifier.weight(1f).fillMaxHeight(), radio, tamano = 20)
    BotonDeVidrio("Cerrar", cerrar, Modifier.width(96.dp).fillMaxHeight(), radio)
}
