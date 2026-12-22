package com.mesamagic.contador.cartas

import org.junit.Assert.assertEquals
import org.junit.Test
import java.net.ServerSocket
import kotlin.concurrent.thread

class InternetTest {
    /** El que Android pone por su cuenta lleva el modelo de la tablet y su versión. */
    @Test fun noDiceQuienPregunta() {
        ServerSocket(0).use { servidor ->
            val cabeceras = mutableMapOf<String, String>()
            val hilo = thread {
                servidor.accept().use { s ->
                    s.getInputStream().bufferedReader().run {
                        generateSequence { readLine() }.drop(1).takeWhile { it.isNotEmpty() }
                            .forEach { cabeceras[it.substringBefore(':').lowercase()] = it.substringAfter(": ") }
                    }
                    s.getOutputStream().write("HTTP/1.1 200 OK\r\nContent-Length: 4\r\nConnection: close\r\n\r\nhola".toByteArray())
                }
            }
            val r = Internet.pedir("http://localhost:${servidor.localPort}/")
            hilo.join()
            assertEquals("hola", r.cuerpo.decodeToString())
            assertEquals("LifeCounter/1.0", cabeceras["user-agent"])
            assertEquals(setOf("user-agent", "accept", "host", "connection"), cabeceras.keys)
        }
    }
}
