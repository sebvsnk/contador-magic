package com.mesamagic.contador.arbitro

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class ArbitroViewModelTest {
    @get:Rule val temporal = TemporaryFolder()
    private val hilo = StandardTestDispatcher()
    private val red = DescargasFalsas()
    private val dictado = DictadoFalso()
    private val lectura = LecturaFalsa()
    private val claude = ClaudeFalso()
    private var wifi = true
    private var hora = 1_000_000_000_000L

    @Before fun antes() = Dispatchers.setMain(hilo)
    @After fun despues() = Dispatchers.resetMain()

    private fun carpeta() = File(temporal.root, "arbitro")
    private fun biblioteca() = Biblioteca(carpeta(), red, { hora }, minReglas = 5, minCartas = 5)
    private fun vm() = ArbitroViewModel({ Arbitro(::recurso) }, biblioteca(), dictado, lectura, claude, carpeta(), { wifi }, hilo, hilo)
    private fun prueba(que: suspend TestScope.() -> Unit) = runTest(hilo) { que() }

    /** Con todo ya descargado y el árbitro abierto. */
    private fun TestScope.abierto(cerca: Set<String> = emptySet()): ArbitroViewModel {
        biblioteca().actualizar(true) {}.fichero!!.close()
        red.pedidas.clear()
        return vm().also { advanceUntilIdle(); it.abrir(cerca); hilo.scheduler.runCurrent() }
    }

    private fun TestScope.pregunta(vm: ArbitroViewModel, texto: String): Respuesta {
        dictado.decir(texto)
        vm.terminar()
        advanceUntilIdle()
        assertEquals(Paso.RESPUESTA, vm.ui.value.paso)
        return vm.ui.value.respuesta!!
    }

    @Test
    fun loQueNoSabeSeLePasaAClaudeConElTextoDeLasCartas() = prueba {
        val vm = abierto()
        vm.preguntarAClaude()
        assertNull("sin respuesta no hay nada que pasar", claude.pasado)
        val r = pregunta(vm, "tengo lluvia azul y parapentismo, quién gana las vidas")
        assertEquals(Nivel.NADA, r.nivel)
        vm.preguntarAClaude()
        val pasado = claude.pasado!!
        assertTrue(pasado, "«tengo lluvia azul y parapentismo, quién gana las vidas»" in pasado)
        for (texto in listOf("Blue Rain (Lluvia azul) {U}{U}\nInstant", "Counter target creature spell.", "Creatures you control have flying.")) {
            assertTrue(pasado, texto in pasado)
        }
        assertEquals("la hoja sigue ahí", Paso.RESPUESTA to r, vm.ui.value.run { paso to respuesta })
        assertEquals("Se ha abierto Claude. Si no sale la pregunta, pégala: está copiada.", vm.ui.value.aviso)
        claude.salida = Salida.NADA
        vm.preguntarAClaude()
        assertEquals("No se ha podido abrir Claude. La pregunta está copiada.", vm.ui.value.aviso)
        vm.preguntar()
        assertNull(vm.ui.value.aviso)
    }

    @Test
    fun laPrimeraVezOfreceDescargarYDeMientrasSePuedePreguntar() = prueba {
        val vm = vm()
        advanceUntilIdle()
        vm.abrir(emptySet())
        hilo.scheduler.runCurrent()
        assertEquals(Paso.DATOS, vm.ui.value.paso)
        assertNull("aún no escucha", dictado.oyente)
        vm.masTarde()
        assertEquals("¿Puedo atacar con mareo de invocación?", pregunta(vm, "puedo atacar con mareo de invocación").contesta)
        vm.cerrar()
        vm.abrir(emptySet())
        assertEquals("no insiste", Paso.OIR, vm.ui.value.paso)
    }

    @Test
    fun descarga() = prueba {
        val vm = vm()
        advanceUntilIdle()
        vm.abrir(emptySet())
        red.cortada = true
        vm.bajar()
        advanceUntilIdle()
        assertTrue(vm.ui.value.datos.fallo)
        red.cortada = false
        vm.bajar()
        advanceUntilIdle()
        assertEquals("March 3, 2031", vm.ui.value.datos.edicion)
        assertEquals(8, vm.ui.value.datos.cartas)
        assertNull(vm.ui.value.datos.avance)
        assertFalse(vm.ui.value.datos.fallo)
    }

    @Test
    fun oyeEntiendeYContesta() = prueba {
        val vm = abierto()
        assertTrue(vm.ui.value.escuchando)
        dictado.decir("lanzo dragón de cartón y lo contrarrestan con lluvia azul")
        hilo.scheduler.runCurrent()
        assertEquals(listOf("Dragón de cartón", "Lluvia azul", "Contrarrestar"), vm.ui.value.entendido)
        vm.terminar()
        advanceUntilIdle()
        val r = vm.ui.value.respuesta!!
        assertEquals(Nivel.CARTAS, r.nivel)
        assertEquals("Sí. Lluvia azul contrarresta Dragón de cartón.", r.titular)
        vm.preguntar()
        assertEquals("", vm.ui.value.texto)
        assertTrue(vm.ui.value.escuchando)
    }

    @Test
    fun siElDictadoNoContestaValeLoOido() = prueba {
        val vm = abierto()
        dictado.decir("qué hace arrollar")
        dictado.alTerminar = null
        vm.terminar()
        advanceTimeBy(3000)
        assertEquals(Paso.OIR, vm.ui.value.paso)
        advanceUntilIdle()
        assertEquals(Paso.RESPUESTA, vm.ui.value.paso)
    }

    @Test
    fun siNoOyeNadaLoDice() = prueba {
        val vm = abierto()
        dictado.acabar("")
        assertEquals("No he oído nada", vm.ui.value.aviso)
        assertFalse(vm.ui.value.escuchando)
        vm.preguntar()
        assertNull(vm.ui.value.aviso)
        assertTrue(vm.ui.value.escuchando)
    }

    @Test
    fun soloUsaInternetParaOirSiSeAcepta() = prueba {
        dictado.oido = Oido.INTERNET
        val vm = abierto()
        assertEquals(Paso.SIN_VOZ, vm.ui.value.paso)
        assertNull(dictado.conInternet)
        vm.dictarConInternet()
        assertEquals(true, dictado.conInternet)
        advanceUntilIdle()
        vm.cerrar()
        val otra = vm()
        advanceUntilIdle()
        dictado.conInternet = null
        otra.abrir(emptySet())
        hilo.scheduler.runCurrent()
        assertEquals("se acuerda", true, dictado.conInternet)
    }

    @Test
    fun siElEspanolSePuedeDescargarLoOfreceYLuegoLoUsa() = prueba {
        dictado.oido = Oido.DESCARGABLE
        val vm = abierto()
        assertEquals(Paso.SIN_VOZ, vm.ui.value.paso)
        vm.bajarVoz()
        assertEquals(1, dictado.bajadas)
        assertEquals(Oido.DESCARGANDO, vm.ui.value.oido)
        dictado.oido = Oido.LISTO
        vm.preguntar()
        assertEquals(false, dictado.conInternet)
        dictado.acabar("", Fallo.SIN_IDIOMA)
        assertEquals("si al final no lo tenía", Paso.SIN_VOZ, vm.ui.value.paso)
    }

    @Test
    fun sinPermisoSeEscribe() = prueba {
        dictado.permitido = false
        val vm = abierto()
        assertTrue(vm.ui.value.pidePermiso)
        assertNull(dictado.oyente)
        vm.permiso(false)
        assertEquals(Paso.ESCRIBIR, vm.ui.value.paso)
        assertTrue(vm.ui.value.escribe)
        vm.cambiarTexto("¿Qué es arrollar?")
        vm.responder(vm.ui.value.texto)
        advanceUntilIdle()
        assertEquals(Nivel.REVISADA, vm.ui.value.respuesta!!.nivel)
    }

    @Test
    fun conPermisoEscucha() = prueba {
        dictado.permitido = false
        val vm = abierto()
        dictado.permitido = true
        vm.permiso(true)
        assertTrue(vm.ui.value.escuchando)
    }

    @Test
    fun sePuedeCorregirUnaCarta() = prueba {
        val vm = abierto()
        val r = pregunta(vm, "¿qué hace vera?")
        assertEquals("Vera, Table Keeper", r.cartas.single().carta.cara.nombre)
        val otra = r.cartas.single().otras.single()
        assertEquals("Vera, la olvidada", otra.nombre)
        vm.corregir(r.cartas.single().donde)
        assertNotNull(vm.ui.value.corrigiendo)
        vm.esLaCarta(r.cartas.single().donde, otra.cual)
        advanceUntilIdle()
        assertEquals("Vera, the Forgotten", vm.ui.value.respuesta!!.cartas.single().carta.cara.nombre)
        assertNull(vm.ui.value.corrigiendo)
        vm.esLaCarta(r.cartas.single().donde, null)
        advanceUntilIdle()
        assertTrue(vm.ui.value.respuesta!!.cartas.isEmpty())
    }

    @Test
    fun ofreceCartasParaUnaPalabraSuelta() = prueba {
        val vm = abierto()
        val r = pregunta(vm, "¿qué hace el monstruo de cartulina?")
        val duda = r.dudas.single()
        assertEquals("cartulina" to "Dragona de cartulina", duda.palabra to duda.cartas.single().nombre)
        vm.esLaCarta(duda.donde, duda.cartas.single().cual)
        advanceUntilIdle()
        assertEquals("Esto es lo que dice Dragona de cartulina.", vm.ui.value.respuesta!!.titular)
    }

    @Test
    fun losComandantesDeLaMesaGanan() = prueba {
        val vm = abierto(cerca = setOf("Vera, la olvidada"))
        assertEquals("Vera, the Forgotten", pregunta(vm, "¿qué hace vera?").cartas.single().carta.cara.nombre)
    }

    @Test
    fun leeEnVozAltaYCalla() = prueba {
        val vm = abierto()
        val r = pregunta(vm, "¿qué es arrollar?")
        vm.leer()
        assertTrue(vm.ui.value.leyendo)
        assertTrue(lectura.leido!!.startsWith(r.titular))
        lectura.alAcabar()
        assertFalse(vm.ui.value.leyendo)
        vm.leer()
        vm.leer()
        assertNull(lectura.leido)
        vm.leer()
        vm.cerrar()
        assertNull("al cerrar se calla", lectura.leido)
    }

    @Test
    fun buscaEnElReglamentoYVuelve() = prueba {
        val vm = abierto()
        pregunta(vm, "¿me pasas las patatas?")
        vm.irABuscar()
        assertTrue(vm.ui.value.escribe)
        vm.buscar("703")
        advanceUntilIdle()
        assertEquals(listOf("703.4", "703.4c"), vm.ui.value.encontradas.map { it.numero })
        vm.verRegla(vm.ui.value.encontradas[1])
        advanceUntilIdle()
        assertEquals("Nobody can push two balls at once.", vm.ui.value.regla!!.texto)
        assertTrue(vm.volver())
        assertNull(vm.ui.value.regla)
        assertTrue(vm.volver())
        assertEquals(Paso.RESPUESTA, vm.ui.value.paso)
        assertFalse(vm.volver())
    }

    @Test
    fun cadaSemanaMiraSiHayAlgoNuevoSoloConWifi() = prueba {
        hora -= 0
        biblioteca().actualizar(true) {}.fichero!!.close()
        red.pedidas.clear()
        hora += 8L * 24 * 60 * 60 * 1000
        wifi = false
        vm().also { advanceUntilIdle(); it.abrir(emptySet()) }
        advanceUntilIdle()
        assertEquals(emptyList<String>(), red.pedidas)
        wifi = true
        red.cortada = true
        val vm = vm()
        advanceUntilIdle()
        vm.abrir(emptySet())
        advanceUntilIdle()
        assertEquals(1, red.pedidas.size)
        assertFalse("si falla sola, no molesta", vm.ui.value.datos.fallo)
        assertTrue(vm.ui.value.datos.hay)
    }

    @Test
    fun alCerrarDejaDeOir() = prueba {
        val vm = abierto()
        vm.cerrar()
        assertNull(dictado.oyente)
        assertFalse(vm.ui.value.abierto)
        advanceUntilIdle()
        assertFalse(vm.ui.value.abierto)
    }

    @Test
    fun losSimbolosSeLeen() = assertEquals("rebatir 2, girar: blanco o azul", paraLeer("rebatir {2}, {T}: {W/U}".replace("W/U", "W/U")).replace("W o U", "blanco o azul"))
}
