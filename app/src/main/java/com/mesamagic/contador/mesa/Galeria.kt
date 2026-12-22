package com.mesamagic.contador.mesa

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.mesamagic.contador.MAX_JUGADORES
import com.mesamagic.contador.cartas.Ilustraciones
import com.mesamagic.contador.juego.Arte
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

private const val REINTENTO_MS = 30_000L

/** La ilustración del comandante de un jugador, lista para dibujar. */
class Cuadro(val imagen: ImageBitmap, val artista: String)

/** Las últimas se quedan en memoria: volver a la mesa no las carga otra vez. */
class Galeria(private val ilustraciones: Ilustraciones) {
    private val cuadros = LruCache<String, Cuadro>(2 * MAX_JUGADORES)
    private val miniaturas = LruCache<String, Cuadro>(40)

    /** Nulo mientras no la haya. Sin conexión lo vuelve a intentar cada poco: la wifi puede volver a media partida. */
    @Composable
    fun elegida(arte: Arte?): Cuadro? = cuadro(arte, cuadros) {
        var cuadro: Cuadro? = null
        while (cuadro == null) {
            try {
                cuadro = cargar(it, 1) { ilustraciones.elegida(it) } ?: break
            } catch (_: IOException) {
                delay(REINTENTO_MS)
            }
        }
        cuadro
    }

    @Composable
    fun miniatura(arte: Arte): Cuadro? = cuadro(arte, miniaturas) {
        try {
            cargar(it, 2) { ilustraciones.miniatura(it) }
        } catch (_: IOException) {
            null
        }
    }

    @Composable
    private fun cuadro(arte: Arte?, listos: LruCache<String, Cuadro>, cargar: suspend (Arte) -> Cuadro?): Cuadro? {
        var cuadro by remember(arte) { mutableStateOf(arte?.let { listos[it.id] }) }
        LaunchedEffect(arte) {
            if (arte != null && cuadro == null) cuadro = cargar(arte)?.also { listos.put(arte.id, it) }
        }
        return cuadro
    }

    /** Con [reduccion] 2 ocupa la cuarta parte de la memoria. Nulo si la ilustración ya no existe. */
    private suspend fun cargar(arte: Arte, reduccion: Int, traer: suspend () -> File?): Cuadro? {
        val archivo = traer() ?: return null
        val opciones = BitmapFactory.Options().apply { inSampleSize = reduccion }
        val imagen = withContext(Dispatchers.IO) { BitmapFactory.decodeFile(archivo.path, opciones) }
        if (imagen != null) return Cuadro(imagen.asImageBitmap(), arte.artista)
        // Quedó a medias, por ejemplo por un corte de batería: se tira para descargarla de nuevo.
        ilustraciones.olvidar(arte)
        throw IOException("Ilustración dañada")
    }
}
