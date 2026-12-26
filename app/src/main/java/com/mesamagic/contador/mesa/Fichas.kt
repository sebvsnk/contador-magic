package com.mesamagic.contador.mesa

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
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
import com.mesamagic.contador.dibujo.Caja
import com.mesamagic.contador.dibujo.Capa
import com.mesamagic.contador.dibujo.Dibujo
import com.mesamagic.contador.dibujo.Hoja
import com.mesamagic.contador.dibujo.Icono
import com.mesamagic.contador.dibujo.PLOMO
import com.mesamagic.contador.dibujo.Reparto
import com.mesamagic.contador.dibujo.Sitio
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
import com.mesamagic.contador.juego.empezada
import com.mesamagic.contador.juego.extras
import com.mesamagic.contador.juego.fijos
import com.mesamagic.contador.juego.nombre
import com.mesamagic.contador.juego.ultimoCadaRival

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
fun claro(jugador: Int) = jugador in 2..4

/** El fondo de las casillas de alguien: sobre el vidrio crema hace falta más oscuro. */
fun humo(jugador: Int) = if (jugador == 4) HUMO_DENSO else HUMO

/** El vidrio de su muelle y de las hojas que se abren en él. */
fun tinteDeMuelle(jugador: Int) = Color(COLORES[jugador].first).let {
    Tinte(it.copy(alpha = 0.42f), it.copy(alpha = 0.62f), luz = if (claro(jugador)) 1.1f else 0.9f)
}

private val EMPIEZA = Tinte(Color(0xF0F8F4EA))
private val EN_AVISO = Tinte(Color(AMARILLO))
private val ELIMINADO = Tinte(Color(0xB30C0E11), luz = 0.62f)
private val TITULO_SUYO = Tinte(Color(0xF0F5F1E6))
private val TITULO_AJENO = Tinte(Color(0x52090B0E))
private val BURBUJA = Tinte(Color(0x80090B0E))

fun tintaDeNombre(jugador: Int) = if (claro(jugador)) 0xFF14110C else 0xFFF6F2E8

fun tinteDeNombre(jugador: Int) = Color(COLORES[jugador].first).let {
    if (claro(jugador)) Tinte(lerp(it, Color.White, 0.12f).copy(alpha = 0.82f), luz = 1.2f)
    else Tinte(it.copy(alpha = 0.76f), luz = 0.62f)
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
    tirando: Boolean,
    abrir: (Abierto?) -> Unit,
    vm: MesaViewModel,
) {
    val sitio = reparto.sitio
    val i = sitio.jugador
    val jugador = estado.jugadores[i]
    val formato = partida.config.formato
    val nombre = partida.config.nombre(i)
    val cerrar = { abrir(null) }
    val oferta = if (jugador.duda) Oferta(PREGUNTA, cerrar) else (abierto as? Abierto.Contar)?.takeIf { jugador.causa == null && !estado.terminada }?.let {
        val valor = jugador.valor(it.contador, it.origen)
        when {
            valor == 0 -> null
            it.contador == Contador.RADIACION ->
                Oferta(if (reparto.nombre.ancho > 205) "Muele $valor por radiación" else "Muele $valor") { abrir(Abierto.Moler) }
            it.contador == Contador.TORMENTA -> Oferta("Poner a 0") { vm.tocar(i, Contador.TORMENTA, -valor) }
            else -> null
        }
    }
    if (tapa == null) {
        Nombre(cristal, reparto, partida, estado, preguntando = abierto == Abierto.Moler, oferta, abrir)
        val sobran = jugador.elegidos.drop(reparto.enMuelle)
        for ((k, contador) in sobran.withIndex()) {
            val enCinta = k - reparto.enNombre
            if (enCinta >= 0 && !reparto.cintaALaVista(tirando)) break
            Burbuja(
                cristal, if (enCinta < 0) reparto.burbuja(k) else reparto.cinta(enCinta), contador, jugador, nombre,
                sitio.medidas.grande,
            ) { abrir(tira(contador)) }
        }
        if (jugador.causa == null) Marcas(cristal, reparto, estado.titulos, nombre, sitio.medidas.grande) { vm.tomar(i, it) }
    }
    if (abierto == null) {
        if (jugador.duda) Placa(cristal, reparto.hoja(Hoja.EDITOR), tinteDeMuelle(i), radio = sitio.medidas.radio, lente = LENTE_PLACA) {
            Box(Modifier.fillMaxSize().padding(RELLENO_HOJA.dp)) { Pregunta(nombre, reparto.apilado, sitio.medidas.radioFicha) { vm.marcar(i, it) } }
        } else Muelle(cristal, reparto, partida, jugador, nombre, abrir)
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
                    sitio, jugador, reparto.apilado, { color, n -> vm.tocar(i, Contador.MANA, n, color.ordinal) },
                    vaciar = { vm.vaciarMana(i) }, quitar = { vm.quitar(i, Contador.MANA); cerrar() }, cerrar,
                )
                Abierto.ACadaRival -> ACadaRival(
                    remember { partida.ultimoCadaRival(i) }, estado.rivales(i).size, reparto.apilado, radio,
                    { cantidad, gana -> vm.quitarACadaRival(i, cantidad, gana) }, cerrar,
                )
                is Abierto.Contar -> Contar(
                    partida, jugador, abierto, reparto.apilado, radio, cerrar,
                    quitar = if (abierto.contador !in formato.extras) null else ({ vm.quitar(i, abierto.contador) }),
                ) { vm.tocar(i, abierto.contador, it, abierto.origen) }
                Abierto.Moler -> Moler(jugador.radiacion, reparto.apilado, radio) { vm.moler(i, it); cerrar() }
                Abierto.Eliminado -> {
                    val (que, marca) = when {
                        jugador.marca == Marca.PIERDE -> "Sigue en juego" to Marca.SIGUE
                        jugador.marca == Marca.SIGUE && jugador.motivo != null -> "Ha perdido" to Marca.PIERDE
                        else -> "Vuelve a contar" to null
                    }
                    Elegir(que, reparto.apilado, radio, cerrar) { vm.marcar(i, marca) }
                }
                Abierto.Nombre -> Elegir("Sale de la partida", reparto.apilado, radio, cerrar) { vm.marcar(i, Marca.SALE) }
            }
        }
    }
}

const val RELLENO_HOJA = 6
private const val PREGUNTA = "¿Sigue en juego?"

/** Lo que se puede hacer de un toque en la placa del nombre con el contador que alguien tiene abierto. */
private class Oferta(val texto: String, val alPulsar: () -> Unit)

/**
 * El nombre y, debajo, lo que le pasa: si está eliminado, si gana, si empieza… Si no le pasa nada, su comandante.
 * Tocarlo hace lo que diga la [oferta] o abre lo que se pueda hacer, y mantenerlo pulsado, salir de la partida.
 */
@Composable
private fun Nombre(
    cristal: Cristal,
    reparto: Reparto,
    partida: Partida,
    estado: Estado,
    preguntando: Boolean,
    oferta: Oferta?,
    abrir: (Abierto?) -> Unit,
) {
    val i = reparto.sitio.jugador
    val jugador = estado.jugadores[i]
    val nombre = partida.config.nombre(i)
    val grande = reparto.sitio.medidas.grande
    val causa = jugador.causa
    // Solo hace falta saberlo al principio.
    val empieza = partida.config.empieza == i && !partida.empezada()
    val gana = estado.ganador == i
    val sigue = jugador.marca == Marca.SIGUE
    val situacion = when {
        preguntando -> "¿Cuántas no eran tierra?"
        causa != null -> "Eliminado ${causa.porQue}"
        gana -> "Gana la partida"
        oferta != null -> oferta.texto
        sigue -> "Sigue en juego"
        empieza -> "Empieza"
        else -> null
    }
    val tinta = when {
        causa != null -> CREMA
        oferta != null || gana || empieza -> PLOMO
        else -> tintaDeNombre(i)
    }
    Placa(
        cristal, reparto.nombre,
        when {
            causa != null -> ELIMINADO
            oferta != null || gana -> EN_AVISO
            empieza -> EMPIEZA
            else -> tinteDeNombre(i)
        },
        Modifier.tocarOMantener(
            listOfNotNull("Nombre de $nombre", situacion).joinToString(". "),
            { if (oferta != null && !preguntando) oferta.alPulsar() else if (causa != null || sigue) abrir(Abierto.Eliminado) },
            { abrir(Abierto.Nombre) },
        ),
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = if (grande) 24.dp else if (reparto.apilado) 10.dp else 18.dp), Arrangement.Center, Alignment.CenterHorizontally) {
            val alto = if (grande) 26 else 21
            Linea(nombre, letra(alto, FontWeight.ExtraBold, tinta, alto + 2), Modifier.testTag("nombre${i + 1}"))
            val segunda = situacion ?: partida.config.jugadores[i].comandante
            if (segunda.isNotEmpty()) {
                val estilo = letra(if (grande) 18 else 15, if (situacion == null) FontWeight.Medium else FontWeight.ExtraBold, tinta, if (grande) 20 else 17)
                Linea(segunda, estilo, Modifier.testTag("situacion${i + 1}"))
            }
        }
    }
}

/** Una por cada título que haya salido, encendida si es suyo. Tocar una apagada se lo pasa. */
@Composable
private fun Marcas(cristal: Cristal, reparto: Reparto, titulos: Map<Titulo, Int?>, nombre: String, grande: Boolean, tomar: (Titulo) -> Unit) =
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
    grande: Boolean,
    alPulsar: () -> Unit,
) {
    val valor = jugador.valor(contador)
    val justa = caja.ancho < 52
    Placa(
        cristal, caja, BURBUJA,
        Modifier
            .clickable(role = Role.Button, onClick = alPulsar)
            .semantics { contentDescription = "${contador.titulo} de $nombre: $valor" },
    ) {
        val alfa = if (valor == 0) ALFA_A_CERO else 1f
        Row(Modifier.alpha(alfa), Arrangement.spacedBy(if (justa) 1.dp else 3.dp), Alignment.CenterVertically) {
            Icono(iconoDe(contador, jugador), if (grande) 34.dp else if (justa) 18.dp else 24.dp)
            val tamano = if (grande) 32 else if (justa) 20 else 27
            Linea("$valor", cifra(tamano, tamano, CREMA))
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
    abrir: (Abierto) -> Unit,
) {
    val sitio = reparto.sitio
    val fijos = partida.config.formato.fijos
    Placa(cristal, reparto.muelle, tinteDeMuelle(sitio.jugador), radio = sitio.medidas.radio, lente = LENTE_PLACA) {
        fun en(c: Caja) = Modifier.offset((c.x - reparto.muelle.x).dp, (c.y - reparto.muelle.y).dp).size(c.ancho.dp, c.alto.dp)
        Box(Modifier.fillMaxSize()) {
            val rivales = if (Contador.COMANDANTE in fijos) (0 until sitio.jugadores) - sitio.jugador else emptyList()
            rivales.forEachIndexed { k, rival ->
                val dano = jugador.dano[rival]
                val que = "Daño de comandante de ${partida.config.nombre(rival)} a $nombre: $dano"
                val casilla = reparto.casillas[k]
                Rival(en(casilla), casilla.ancho > ANCHO_EN_FILA, sitio, rival, dano, que) { abrir(Abierto.Contar(Contador.COMANDANTE, rival)) }
            }
            (fijos - Contador.COMANDANTE + jugador.elegidos.take(reparto.enMuelle)).forEachIndexed { k, contador ->
                val que = if (contador == Contador.IMPUESTO) "Impuesto de comandante" else contador.titulo
                val valor = jugador.valor(contador) * if (contador == Contador.IMPUESTO) 2 else 1
                Ficha(
                    en(reparto.casillas[rivales.size + k]),
                    sitio,
                    iconoDe(contador, jugador),
                    texto(contador, jugador.valor(contador)),
                    descripcion = "$que de $nombre: $valor",
                    apagada = valor == 0,
                ) { abrir(tira(contador)) }
            }
            Puntos(en(reparto.puntos), nombre, humo(sitio.jugador), sitio.medidas.radioFicha) { abrir(Abierto.Menu) }
        }
    }
}

private fun texto(contador: Contador, valor: Int) = if (contador == Contador.IMPUESTO) "+${valor * 2}" else "$valor"

private val ESPADAS = camino("M4 4l13 13M20 4L7 17M4 15l5 5M20 15l-5 5")

/** Desde este ancho, en la casilla de un rival caben las espadas al lado del número. */
private const val ANCHO_EN_FILA = 88

@Composable
private fun Rival(modifier: Modifier, enFila: Boolean, sitio: Sitio, rival: Int, dano: Int, descripcion: String, alPulsar: () -> Unit) {
    val (color, tintaClara) = COLORES[rival]
    val fondo = if (dano > 0) Color(color) else Color(mezcla(color, PLOMO, 0.5)).copy(alpha = 0.86f)
    val tinta = if (dano > 0) tintaClara else CREMA
    val medidas = sitio.medidas
    val contenido: @Composable () -> Unit = {
        Canvas(Modifier.size(if (medidas.grande) 30.dp else if (enFila) 24.dp else 17.dp)) {
            scale(size.width / 24f, Offset.Zero) {
                drawPath(ESPADAS, Color(tinta), if (dano > 0) 0.95f else 0.6f, Stroke(2.4f, cap = StrokeCap.Round))
            }
        }
        Linea("$dano", if (medidas.grande) cifra(48, 48, tinta) else if (enFila) cifra(42, 42, tinta) else cifra(34, 34, tinta))
    }
    val entera = modifier
        .casilla(fondo, medidas.radioFicha, filo = 0.5f)
        .clickable(role = Role.Button, onClick = alPulsar)
        .semantics { contentDescription = descripcion }
    if (medidas.grande || enFila) Row(entera, Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) { contenido() }
    else Column(entera, Arrangement.Center, Alignment.CenterHorizontally) { contenido() }
}

@Composable
private fun Ficha(
    modifier: Modifier,
    sitio: Sitio,
    icono: List<Capa>,
    texto: String,
    descripcion: String,
    apagada: Boolean,
    alPulsar: () -> Unit,
) {
    val medidas = sitio.medidas
    Column(
        modifier
            .casilla(humo(sitio.jugador), medidas.radioFicha)
            .clickable(role = Role.Button, onClick = alPulsar)
            .semantics { contentDescription = descripcion }
            .alpha(if (apagada) ALFA_A_CERO else 1f),
        Arrangement.Center,
        Alignment.CenterHorizontally,
    ) {
        Icono(icono, if (medidas.grande) 40.dp else 29.dp)
        Linea(texto, if (medidas.grande) cifra(36, 36) else cifra(28, 28))
    }
}

private val ENTRE_BOTONES = Arrangement.spacedBy(6.dp)
private val ENTRE_APILADOS = Arrangement.spacedBy(4.dp)

/** Botones uno al lado de otro o, si es [apilada], uno encima de otro. A cada uno se le da su parte. */
@Composable
private fun Botones(apilada: Boolean, uno: @Composable (Modifier) -> Unit, otro: @Composable (Modifier) -> Unit, anchoDelOtro: Int? = null) =
    if (apilada) Column(Modifier.fillMaxSize(), ENTRE_APILADOS) {
        val parte = Modifier.fillMaxWidth().weight(1f)
        uno(parte)
        otro(parte)
    } else Row(Modifier.fillMaxSize(), ENTRE_BOTONES) {
        val parte = Modifier.fillMaxHeight()
        uno(parte.weight(1f))
        otro(if (anchoDelOtro == null) parte.weight(1f) else parte.width(anchoDelOtro.dp))
    }

/** Se ha quedado sin vidas o tiene otro motivo para perder. Lo decide la mesa: hay cartas que lo impiden. */
@Composable
private fun Pregunta(nombre: String, apilada: Boolean, radio: Float, contestar: (Marca) -> Unit) = Botones(
    apilada,
    { BotonDeVidrio("Sigue en juego", { contestar(Marca.SIGUE) }, it.semantics { contentDescription = "$nombre sigue en juego" }, radio, tamano = 19) },
    { BotonClaro("Ha perdido", { contestar(Marca.PIERDE) }, it.semantics { contentDescription = "$nombre ha perdido" }, radio, tamano = 19) },
)

@Composable
private fun Elegir(opcion: String, apilada: Boolean, radio: Float, cerrar: () -> Unit, alElegir: () -> Unit) = Botones(
    apilada,
    { BotonClaro(opcion, { alElegir(); cerrar() }, it, radio, tamano = 20) },
    { BotonDeVidrio("Cerrar", cerrar, it, radio) },
    anchoDelOtro = 96,
)

/** Algo que se cuenta, con sus signos: todo seguido o, si es [apilada], con los botones debajo. */
@Composable
private fun Contable(
    apilada: Boolean,
    radio: Float,
    alSumar: (Int) -> Unit,
    listo: () -> Unit,
    quitar: (() -> Unit)? = null,
    cuenta: @Composable () -> Unit,
) {
    val lado = Modifier.fillMaxHeight()
    val signo = lado.width(if (apilada) 46.dp else 60.dp)
    val menos: @Composable () -> Unit = { SignoDeVidrio("−", "Quitar uno", { alSumar(-1) }, signo, radio) }
    val mas: @Composable () -> Unit = { SignoDeVidrio("+", "Añadir uno", { alSumar(1) }, signo, radio) }
    val numero: @Composable RowScope.() -> Unit = {
        Box(Modifier.weight(1f).fillMaxHeight().casilla(HUMO, radio), Alignment.Center) { cuenta() }
    }
    if (apilada) Column(Modifier.fillMaxSize(), ENTRE_APILADOS) {
        Row(Modifier.weight(1f), ENTRE_APILADOS) { menos(); numero(); mas() }
        Row(Modifier.weight(1f), ENTRE_APILADOS) {
            if (quitar != null) BotonDeVidrio("Quitar", quitar, lado.weight(1f), radio)
            BotonClaro("Listo", listo, lado.weight(1f), radio)
        }
    } else Row(Modifier.fillMaxSize(), ENTRE_BOTONES) {
        if (quitar != null) BotonDeVidrio("Quitar", quitar, lado.width(72.dp), radio) else menos()
        numero()
        mas()
        BotonClaro("Listo", listo, lado.width(72.dp), radio)
    }
}

@Composable
private fun Contar(
    partida: Partida,
    jugador: EstadoJugador,
    que: Abierto.Contar,
    apilada: Boolean,
    radio: Float,
    cerrar: () -> Unit,
    quitar: (() -> Unit)?,
    alTocar: (Int) -> Unit,
) {
    val alQuitar = quitar?.takeIf { jugador.valor(que.contador) == 0 }?.let { { it(); cerrar() } }
    Contable(apilada, radio, alTocar, cerrar, alQuitar) {
        val titulo = que.origen?.let { "De ${partida.config.nombre(it)}" } ?: que.contador.titulo
        val valor = texto(que.contador, jugador.valor(que.contador, que.origen))
        if (apilada) Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Linea(titulo, letra(14, linea = 16, alinear = TextAlign.Center))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Icono(dibujo(que.contador), 26.dp)
                Linea(valor, cifra(34, 34))
            }
        } else Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icono(dibujo(que.contador), 38.dp)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Linea(titulo, letra(15, linea = 17, alinear = TextAlign.Center))
                Linea(valor, cifra(36, 34))
            }
        }
    }
}

@Composable
private fun Moler(radiacion: Int, apilada: Boolean, radio: Float, alAcabar: (Int) -> Unit) {
    var noTierras by remember { mutableIntStateOf(0) }
    val valor = noTierras.coerceAtMost(radiacion)
    Contable(apilada, radio, { noTierras = (valor + it).coerceIn(0, radiacion) }, { alAcabar(valor) }) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icono(Dibujo.RADIACION, if (apilada) 28.dp else 38.dp)
            Linea("$valor", cifra(44, 44), Modifier.testTag("molidas"))
        }
    }
}
