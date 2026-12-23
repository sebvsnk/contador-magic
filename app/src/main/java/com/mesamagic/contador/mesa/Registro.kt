package com.mesamagic.contador.mesa

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.mesamagic.contador.MesaViewModel
import com.mesamagic.contador.Pantalla
import com.mesamagic.contador.dibujo.COLORES
import com.mesamagic.contador.dibujo.CREMA
import com.mesamagic.contador.dibujo.Dibujo
import com.mesamagic.contador.dibujo.Icono
import com.mesamagic.contador.dibujo.dibujo
import com.mesamagic.contador.juego.Ajuste
import com.mesamagic.contador.juego.Azar
import com.mesamagic.contador.juego.CadaRival
import com.mesamagic.contador.juego.Cambio
import com.mesamagic.contador.juego.CambioDeMomento
import com.mesamagic.contador.juego.Contador
import com.mesamagic.contador.juego.Deshacer
import com.mesamagic.contador.juego.Elegido
import com.mesamagic.contador.juego.GrupoTurno
import com.mesamagic.contador.juego.Linea
import com.mesamagic.contador.juego.Marca
import com.mesamagic.contador.juego.Marcado
import com.mesamagic.contador.juego.Molida
import com.mesamagic.contador.juego.Partida
import com.mesamagic.contador.juego.Tirada
import com.mesamagic.contador.juego.Tomado
import com.mesamagic.contador.juego.Turno
import com.mesamagic.contador.juego.Vaciado
import com.mesamagic.contador.juego.estado
import com.mesamagic.contador.juego.historial
import com.mesamagic.contador.juego.nombre
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private const val APAGADO = 0xFF8C929E
private const val FONDO_LINEA = 0xFF1A1D23
private const val FONDO_TABLA = 0xFF22262D
private const val RAYA_TABLA = 0xFF2A2E36
private const val DANO_ALTO = 0xFFF2B938

/** Desde este daño de un mismo comandante, la tabla avisa con otro color. */
private const val AVISO_COMANDANTE = 12
private const val ANCHO_TABLA = 460
private const val ANCHO_RECIBE = 156

private val HORA = DateTimeFormatter.ofPattern("HH:mm")

private fun Cambio.aLasHoras(): String = HORA.format(Instant.ofEpochMilli(hora).atZone(ZoneId.systemDefault()))

private fun TextStyle.tachado(si: Boolean) = if (si) copy(textDecoration = TextDecoration.LineThrough) else this

@Composable
fun Registro(partida: Partida, vm: MesaViewModel) {
    var girado by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().rotate(if (girado) 180f else 0f).padding(horizontal = 48.dp, vertical = 40.dp),
        Arrangement.spacedBy(28.dp),
    ) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Linea("Historial", cifra(56, 56))
            Spacer(Modifier.weight(1f))
            Boton("Deshacer lo último", vm::deshacer, alto = 56, margen = 20)
            Boton("Girar al otro lado", { girado = !girado }, alto = 56, margen = 20)
            Boton("Volver a la mesa", { vm.ir(Pantalla.MESA) }, fondo = CREMA, alto = 56, margen = 24)
        }
        Row(Modifier.fillMaxWidth().weight(1f), Arrangement.spacedBy(48.dp)) {
            Cambios(partida, Modifier.weight(1f).fillMaxHeight())
            if (Contador.COMANDANTE in partida.config.formato.contadores) Recibido(partida)
        }
    }
}

@Composable
private fun Cambios(partida: Partida, modifier: Modifier) {
    val grupos = remember(partida) { partida.historial() }
    if (grupos.isEmpty()) {
        BasicText(
            "Aún no hay cambios. Cada vida, veneno o daño que toquéis quedará anotado aquí.",
            modifier,
            letra(21, linea = 27),
        )
        return
    }
    LazyColumn(modifier.testTag("registro"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (grupo in grupos) {
            item { Encabezado(grupo, partida.config.nombre(grupo.jugador)) }
            items(grupo.lineas, key = { it.cambio.id }) { Renglon(it) }
        }
    }
}

@Composable
private fun Encabezado(grupo: GrupoTurno, nombre: String) = Row(
    Modifier.padding(top = 12.dp, bottom = 4.dp).alpha(if (grupo.anulado) 0.5f else 1f),
    Arrangement.spacedBy(12.dp),
    Alignment.CenterVertically,
) {
    Box(
        Modifier.size(22.dp).clip(CircleShape).background(Color(APAGADO)).padding(2.dp)
            .clip(CircleShape).background(Color(COLORES[grupo.jugador].first)),
    )
    Linea("Ronda ${grupo.ronda}, turno de $nombre", letra(20, FontWeight.ExtraBold).tachado(grupo.anulado))
}

@Composable
private fun Renglon(linea: Linea) {
    val hora = linea.cambio.aLasHoras()
    val valores = linea.antes?.let { it to linea.despues!! }
    val leido = listOfNotNull(linea.texto, valores?.let { (a, b) -> "de $a a $b" }, "a las $hora").joinToString()
    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .heightIn(min = 56.dp)
            .alpha(if (linea.anulada) 0.5f else 1f)
            .clip(Esquina)
            .background(Color(FONDO_LINEA))
            .padding(end = 16.dp)
            .clearAndSetSemantics { contentDescription = if (linea.anulada) "Deshecho: $leido" else leido },
        Arrangement.spacedBy(16.dp),
        Alignment.CenterVertically,
    ) {
        Box(Modifier.width(14.dp).fillMaxHeight().background(Color(jugador(linea.cambio)?.let { COLORES[it].first } ?: APAGADO)))
        Icono(icono(linea.cambio), 30.dp)
        BasicText(
            linea.texto,
            Modifier.weight(1f).padding(vertical = 6.dp),
            letra(21, linea = 25).tachado(linea.anulada),
        )
        Linea(hora, letra(16, color = APAGADO))
        valores?.let { (a, b) -> Linea("$a → $b", cifra(34, 36).tachado(linea.anulada)) }
    }
}

/** Nulo en la moneda, los dados, el día y la noche, que no son de nadie. */
private fun jugador(cambio: Cambio): Int? = when (cambio) {
    is Ajuste -> cambio.jugador
    is Molida -> cambio.jugador
    is Marcado -> cambio.jugador
    is Elegido -> cambio.jugador
    is Vaciado -> cambio.jugador
    is Tirada -> cambio.resultado.takeIf { cambio.que == Azar.RIVAL }
    is Tomado -> cambio.jugador
    is CadaRival -> cambio.jugador
    is CambioDeMomento -> null
    is Turno, is Deshacer -> error("No tienen línea propia")
}

private fun icono(cambio: Cambio): Dibujo = when (cambio) {
    is Ajuste -> dibujo(cambio.contador)
    is Molida -> Dibujo.RADIACION
    is Marcado -> if (cambio.marca == Marca.SALE) Dibujo.ROTO else Dibujo.VIDA
    is Elegido -> dibujo(cambio.contador)
    is Vaciado -> Dibujo.MANA
    is Tirada -> dibujo(cambio.que, cambio.resultado)
    is Tomado -> dibujo(cambio.titulo)
    is CadaRival -> Dibujo.CADA_RIVAL
    is CambioDeMomento -> Dibujo.MOMENTO
    is Turno, is Deshacer -> error("No tienen línea propia")
}

/** Quién ha recibido cuánto de cada comandante. */
@Composable
private fun Recibido(partida: Partida) = Column(Modifier.width(ANCHO_TABLA.dp)) {
    val estado = remember(partida) { partida.estado() }
    val config = partida.config
    val todos = config.jugadores.indices
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icono(Dibujo.COMANDANTE, 28.dp)
        Linea("Daño de comandante", letra(22, FontWeight.ExtraBold))
    }
    Linea("Cada fila es quien lo recibe. Con 21 del mismo, pierde.", letra(19), Modifier.padding(top = 4.dp, bottom = 14.dp))
    Column(Modifier.fillMaxWidth().clip(Esquina)) {
        Row(Modifier.height(42.dp)) {
            Titulo("Recibe", FONDO_TABLA, CREMA, Modifier.width(ANCHO_RECIBE.dp), Alignment.CenterStart)
            for (j in todos) Titulo("J${j + 1}", COLORES[j].first, COLORES[j].second, Modifier.weight(1f), Alignment.Center)
        }
        for (i in todos) Row(Modifier.height(54.dp)) {
            val (fondo, tinta) = COLORES[i]
            val rotulo = "J${i + 1} ${config.jugadores[i].nombre}".trim()
            Titulo(rotulo, fondo, tinta, Modifier.width(ANCHO_RECIBE.dp), Alignment.CenterStart)
            for (j in todos) Celda(
                if (i == j) null else estado.jugadores[i].dano[j],
                "${config.nombre(i)} recibe de ${config.nombre(j)}",
                Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun Titulo(texto: String, fondo: Long, tinta: Long, modifier: Modifier, donde: Alignment) =
    Box(modifier.fillMaxHeight().background(Color(fondo)).padding(horizontal = 12.dp), donde) {
        Linea(texto, letra(17, FontWeight.ExtraBold, tinta))
    }

@Composable
private fun Celda(dano: Int?, descripcion: String, modifier: Modifier) = Box(
    modifier
        .fillMaxHeight()
        .drawBehind {
            val y = size.height - 1.dp.toPx() / 2
            drawLine(Color(RAYA_TABLA), Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
        }
        .clearAndSetSemantics { if (dano != null) contentDescription = "$descripcion: $dano" },
    contentAlignment = Alignment.Center,
) {
    if (dano != null) {
        Linea("$dano", cifra(28, 28, if (dano >= AVISO_COMANDANTE) DANO_ALTO else if (dano > 0) CREMA else APAGADO))
    }
}
