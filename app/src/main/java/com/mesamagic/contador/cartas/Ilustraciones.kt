package com.mesamagic.contador.cartas

import com.mesamagic.contador.juego.Arte
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING

/**
 * Las ilustraciones descargadas. Las [elegidas] se guardan para siempre; las [vistas] en la lista de candidatos,
 * donde Android pueda borrarlas. Todo lanza [IOException] si merece la pena reintentarlo.
 */
class Ilustraciones(
    private val elegidas: File,
    private val vistas: File,
    private val red: Red,
    private val io: CoroutineDispatcher,
) {
    /** Nulo si esa ilustración ya no existe. */
    suspend fun miniatura(arte: Arte): File? = withContext(io) {
        elegidas.de(arte).takeIf { it.exists() } ?: vistas.de(arte).takeIf { it.exists() } ?: descargar(arte, vistas)
    }

    /** Nulo si esa ilustración ya no existe. */
    suspend fun elegida(arte: Arte): File? = withContext(io) {
        val vista = vistas.de(arte)
        elegidas.de(arte).takeIf { it.exists() }
            ?: if (vista.exists()) escribir(arte, elegidas, vista.readBytes()) else descargar(arte, elegidas)
    }

    /** Para una que se ha guardado mal: la próxima vez se descarga otra vez. */
    suspend fun olvidar(arte: Arte) = withContext(io) {
        elegidas.de(arte).delete()
        vistas.de(arte).delete()
        Unit
    }

    private fun File.de(arte: Arte) = File(this, "${arte.id}.jpg")

    private fun descargar(arte: Arte, carpeta: File): File? {
        val r = red.pedir(arte.url)
        if (r.codigo == 404 || r.codigo == 410) return null
        if (r.codigo != 200 || !r.cuerpo.esJpeg()) throw IOException("Ha respondido ${r.codigo} sin imagen")
        return escribir(arte, carpeta, r.cuerpo)
    }

    /** Se escribe aparte y se cambia de golpe, para que nunca se lea una a medias. */
    private fun escribir(arte: Arte, carpeta: File, imagen: ByteArray): File {
        carpeta.mkdirs()
        val temporal = File.createTempFile("arte", null, carpeta)
        try {
            temporal.writeBytes(imagen)
            Files.move(temporal.toPath(), carpeta.de(arte).toPath(), ATOMIC_MOVE, REPLACE_EXISTING)
        } finally {
            temporal.delete()
        }
        return carpeta.de(arte)
    }
}

private fun ByteArray.esJpeg() = size > 3 && this[0] == 0xFF.toByte() && this[1] == 0xD8.toByte()
