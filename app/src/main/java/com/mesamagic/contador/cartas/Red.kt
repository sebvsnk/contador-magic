package com.mesamagic.contador.cartas

import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

private const val ESPERA_MS = 8000
private const val ESPERA_LARGA_MS = 20_000

/** [cuerpo] solo viene con el código 200. */
class Respuesta(val codigo: Int, val cuerpo: ByteArray = ByteArray(0))

/** Lo que la app pide por internet. */
fun interface Red {
    @Throws(IOException::class)
    fun pedir(url: String): Respuesta
}

/** Lo que es demasiado grande para tenerlo entero en memoria. */
fun interface Descargas {
    /** Lanza [IOException] si no responde con el archivo. */
    @Throws(IOException::class)
    fun abrir(url: String): Descarga
}

/** [largo] en bytes, o -1 si no lo dice. */
class Descarga(val flujo: InputStream, val largo: Long)

object Internet : Red, Descargas {
    override fun pedir(url: String): Respuesta {
        val conexion = URL(url).openConnection() as HttpURLConnection
        // Scryfall lo exige, y el que Android pone por su cuenta lleva el modelo de la tablet.
        conexion.setRequestProperty("User-Agent", "LifeCounter/1.0")
        conexion.setRequestProperty("Accept", "application/json, image/jpeg")
        conexion.connectTimeout = ESPERA_MS
        conexion.readTimeout = ESPERA_MS
        val codigo = conexion.responseCode
        if (codigo == 200) return Respuesta(codigo, conexion.inputStream.use { it.readBytes() })
        conexion.disconnect()
        return Respuesta(codigo)
    }

    override fun abrir(url: String): Descarga {
        val conexion = URL(url).openConnection() as HttpURLConnection
        conexion.setRequestProperty("User-Agent", "LifeCounter/1.0")
        // Si no, Android puede descomprimirlo por su cuenta y el largo ya no sirve.
        conexion.setRequestProperty("Accept-Encoding", "identity")
        conexion.connectTimeout = ESPERA_MS
        conexion.readTimeout = ESPERA_LARGA_MS
        val codigo = conexion.responseCode
        if (codigo == 200) return Descarga(conexion.inputStream, conexion.contentLengthLong)
        conexion.disconnect()
        throw IOException("Ha respondido $codigo")
    }
}
