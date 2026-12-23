package com.mesamagic.contador.mesa

import androidx.test.platform.app.InstrumentationRegistry
import dalvik.system.PathClassLoader
import org.junit.Assert.assertEquals
import org.junit.Test

/** El menú de los tres puntos y los nombres de los contadores se necesitan mutuamente: ha de dar igual cuál se use antes. */
class OpcionTest {
    private val opcion = "com.mesamagic.contador.mesa.Opcion"
    private val nombres = "com.mesamagic.contador.mesa.FichasKt"
    private val contador = "com.mesamagic.contador.juego.Contador"

    /** Como en una app recién abierta: sin nada cargado de antes. */
    private fun enFrio(que: (ClassLoader) -> Unit) {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.packageCodePath
        que(PathClassLoader(app, ClassLoader.getSystemClassLoader().parent))
    }

    private fun ClassLoader.opciones() = Class.forName(opcion, true, this).enumConstants.map { it.toString() }

    private fun ClassLoader.nombre(cual: String): Any? {
        val tipo = Class.forName(contador, true, this)
        val uno = tipo.enumConstants.first { it.toString() == cual }
        return Class.forName(nombres, true, this).getMethod("getTitulo", tipo).invoke(null, uno)
    }

    @Test fun elMenuAntesQueLosNombres() = enFrio {
        assertEquals(Opcion.entries.map { it.name }, it.opciones())
        assertEquals("Tesoros", it.nombre("TESOROS"))
    }

    @Test fun losNombresAntesQueElMenu() = enFrio {
        assertEquals("Tesoros", it.nombre("TESOROS"))
        assertEquals(Opcion.entries.map { it.name }, it.opciones())
    }
}
