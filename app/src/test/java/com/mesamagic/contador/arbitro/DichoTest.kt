package com.mesamagic.contador.arbitro

import org.junit.Assert.assertEquals
import org.junit.Test

class DichoTest {
    private val dicho = Dicho()

    /** Así lo entrega el dictado sin internet de Android cuando se hace una pausa. */
    @Test fun juntaLosTrozosDeAntesYDespuesDeUnaPausa() {
        dicho.empieza()
        for (t in listOf("lanzo", "lanzó veredicto", "lanzó veredicto Supremo")) dicho.oye(t)
        assertEquals("lanzó veredicto Supremo", dicho.oye("lanzó veredicto Supremo"))
        dicho.empieza()
        assertEquals("lanzó veredicto Supremo", dicho.todo)
        assertEquals("lanzó veredicto Supremo se", dicho.oye("se"))
        assertEquals("lanzó veredicto Supremo se contrarresta", dicho.oye("se contrarresta"))
        assertEquals("lanzó veredicto Supremo se contrarresta", dicho.oye(" se contrarresta"))
        dicho.empieza()
        assertEquals("lanzó veredicto Supremo se contrarresta o no", dicho.oye("o no"))
    }

    @Test fun noRepiteLoQueElDictadoYaTrae() {
        dicho.empieza()
        dicho.oye("Lanzo veredicto supremo")
        dicho.empieza()
        assertEquals("lanzó veredicto supremo y me responden", dicho.oye("lanzó veredicto supremo y me responden"))
    }

    @Test fun loQueSeCorrigeSustituyeALoDeAntes() {
        dicho.oye("la")
        assertEquals("lanzo", dicho.oye("lanzo"))
        assertEquals("", Dicho().todo)
    }
}
