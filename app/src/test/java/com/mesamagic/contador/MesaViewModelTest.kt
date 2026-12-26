package com.mesamagic.contador

import com.mesamagic.contador.cartas.Candidato
import com.mesamagic.contador.cartas.Ilustraciones
import com.mesamagic.contador.cartas.PAGINA_DE_ACCESO
import com.mesamagic.contador.cartas.RedFalsa
import com.mesamagic.contador.cartas.Scryfall
import com.mesamagic.contador.cartas.arte
import com.mesamagic.contador.cartas.carta
import com.mesamagic.contador.cartas.pagina
import com.mesamagic.contador.guardado.Almacen
import com.mesamagic.contador.juego.Azar
import com.mesamagic.contador.juego.Contador.RADIACION
import com.mesamagic.contador.juego.Contador.VIDA
import com.mesamagic.contador.juego.Formato.BRAWL
import com.mesamagic.contador.juego.Formato.MODERN
import com.mesamagic.contador.juego.Jugador
import com.mesamagic.contador.juego.Marca
import com.mesamagic.contador.juego.Reciente
import com.mesamagic.contador.juego.ajustar
import com.mesamagic.contador.juego.estado
import com.mesamagic.contador.juego.mesa
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import kotlin.random.Random

class MesaViewModelTest {
    @get:Rule val carpeta = TemporaryFolder()
    private val almacen by lazy { Almacen(carpeta.root) }
    private var ahora = 0L

    private val red = RedFalsa { pagina(carta(1, "Ondra, Tide Caller"), carta(2, "Ondra, Last Light")) }

    private fun TestScope.vm(almacen: Almacen = this@MesaViewModelTest.almacen): MesaViewModel {
        val hilo = StandardTestDispatcher(testScheduler)
        return MesaViewModel(
            almacen, { ahora }, Random(1), hilo, Scryfall(red, hilo) { currentTime },
            Ilustraciones(File(carpeta.root, "elegidas"), File(carpeta.root, "vistas"), red, hilo),
        )
    }

    private fun MesaViewModel.jugador(i: Int) = ui.value.borrador.jugadores[i]

    private val MesaViewModel.partida get() = ui.value.partida!!

    @Test fun sinPartidaAbreNueva() = runTest { assertEquals(Pantalla.NUEVA, vm().ui.value.pantalla) }

    @Test fun conPartidaGuardadaAbreLaMesa() = runTest {
        almacen.guardar(mesa(3))
        assertEquals(Pantalla.MESA to mesa(3), vm().ui.value.run { pantalla to partida })
    }

    @Test fun seisJugadoresTocandoALaVezNoPierdenToques() = runTest {
        almacen.guardar(mesa(6))
        val vm = vm()
        repeat(600) { vm.tocar(it % 6, VIDA, -1); ahora += 5 }
        advanceUntilIdle()
        assertEquals(List(6) { -60 }, vm.partida.estado().jugadores.map { it.vida })
        assertEquals(vm.partida, almacen.leer())
    }

    @Test fun soloTirarNoEmpiezaLaPartida() = runTest {
        almacen.guardar(mesa(3))
        val vm = vm()
        vm.tirar(Azar.D20)
        advanceUntilIdle()
        assertEquals(1, almacen.leer()!!.cambios.size)
        vm.empezar()
        advanceUntilIdle()
        assertFalse("No hay partida que perder", vm.ui.value.confirmar)
        assertFalse("Ni que guardar como anterior", vm.ui.value.hayAnterior)
        assertEquals(0, vm.partida.cambios.size)
    }

    @Test fun cambiarFormatoOJugadoresPoneSusVidas() = runTest {
        val vm = vm()
        vm.editar(vm.ui.value.borrador.copy(formato = BRAWL, n = 2))
        assertEquals(25, vm.ui.value.borrador.vidas)
        vm.editar(vm.ui.value.borrador.copy(n = 3))
        assertEquals(30, vm.ui.value.borrador.vidas)
        vm.editar(vm.ui.value.borrador.copy(vidas = 35))
        assertEquals(35, vm.ui.value.borrador.vidas)
    }

    @Test fun quitarJugadoresDesmarcaAQuienYaNoEsta() = runTest {
        val vm = vm()
        vm.editar(vm.ui.value.borrador.copy(empieza = 3))
        vm.editar(vm.ui.value.borrador.copy(n = 3))
        assertEquals(null, vm.ui.value.borrador.empieza)
    }

    @Test fun empezarSorteaSiNadieEstaMarcado() = runTest {
        val vm = vm()
        fun empieza(marcado: Int?): Int {
            vm.editar(vm.ui.value.borrador.copy(n = 3, empieza = marcado))
            vm.empezar()
            return vm.partida.config.empieza
        }
        assertEquals(setOf(0, 1, 2), (1..200).map { empieza(null) }.toSet())
        assertEquals(setOf(2), (1..20).map { empieza(2) }.toSet())
    }

    @Test fun empezarConUnaEnCursoPideConfirmar() = runTest {
        almacen.guardar(mesa())
        val vm = vm()
        vm.tocar(0, VIDA, -1)
        val enCurso = vm.partida
        vm.empezar()
        assertTrue(vm.ui.value.confirmar)
        assertEquals(enCurso, vm.partida)
        vm.confirmarEmpezar()
        advanceUntilIdle()
        assertFalse(vm.ui.value.confirmar)
        assertEquals(emptyList<Any>(), vm.partida.cambios)
        assertTrue(vm.ui.value.hayAnterior)
        vm.recuperarAnterior()
        advanceUntilIdle()
        assertEquals(enCurso, vm.partida)
        assertEquals(enCurso, almacen.leer())
    }

    @Test fun sinCambiosOTerminadaNoPregunta() = runTest {
        almacen.guardar(mesa(2))
        val vm = vm()
        vm.empezar()
        assertFalse(vm.ui.value.confirmar)
        assertFalse("Una partida sin tocar no sustituye a la anterior", vm.ui.value.hayAnterior)
        repeat(vm.partida.config.jugadores.size - 1) { vm.tocar(it, VIDA, -40); vm.marcar(it, Marca.PIERDE) }
        vm.empezar()
        assertFalse(vm.ui.value.confirmar)
        assertTrue(vm.ui.value.hayAnterior)
    }

    @Test fun losNombresPasanALaSiguiente() = runTest {
        val vm = vm()
        val ana = Jugador("Ana", "Atraxa")
        vm.editar(vm.ui.value.borrador.run { copy(jugadores = jugadores.toMutableList().also { it[0] = ana }) })
        vm.empezar()
        assertEquals(ana, vm.ui.value.borrador.jugadores[0])
        assertEquals(ana, vm.partida.config.jugadores[0])
        advanceUntilIdle()
        assertEquals("También tras cerrar la app", ana, vm().ui.value.borrador.jugadores[0])
        vm.editar(vm.ui.value.borrador.copy(formato = MODERN))
        vm.empezar()
        assertEquals("Modern no tiene comandante", Jugador("Ana"), vm.partida.config.jugadores[0])
    }

    @Test fun molerNuncaPasaDeLoQueQueda() = runTest {
        almacen.guardar(mesa().ajustar(1, RADIACION, 2, 0))
        val vm = vm()
        vm.moler(1, 5)
        assertEquals(38 to 0, vm.partida.estado().jugadores[1].run { vida to radiacion })
    }

    @Test fun siNoSePuedeGuardarSeAvisaYSeReintenta() = runTest {
        val carpetaQueFalta = File(carpeta.root, "partidas")
        val vm = vm(Almacen(carpetaQueFalta))
        vm.empezar()
        advanceUntilIdle()
        assertTrue(vm.ui.value.sinGuardar)
        carpetaQueFalta.mkdir()
        vm.tocar(0, VIDA, -1)
        advanceUntilIdle()
        assertFalse(vm.ui.value.sinGuardar)
        assertEquals(vm.partida, Almacen(carpetaQueFalta).leer())
    }

    @Test fun unaPartidaConTodoDeshechoNoSustituyeALaAnterior() = runTest {
        val larga = mesa(2).ajustar(0, VIDA, -7, 0)
        almacen.guardar(larga)
        almacen.archivar()
        almacen.guardar(mesa(3))
        val vm = vm()
        vm.tocar(0, VIDA, 1)
        vm.deshacer()
        vm.empezar()
        advanceUntilIdle()
        assertFalse(vm.ui.value.confirmar)
        vm.recuperarAnterior()
        advanceUntilIdle()
        assertEquals(larga, vm.partida)
    }

    @Test fun siNoSePuedeArchivarLaPartidaViejaSigueEnElDisco() = runTest {
        val vieja = mesa(2).ajustar(0, VIDA, -7, 0)
        almacen.guardar(vieja)
        val vm = vm()
        val estorbo = File(carpeta.root, "anterior.json").apply { mkdir() }
        val dentro = File(estorbo, "algo").apply { writeText("x") }
        vm.confirmarEmpezar()
        vm.tocar(0, VIDA, -1)
        advanceUntilIdle()
        assertEquals(vieja, Almacen(carpeta.root).leer())
        assertTrue(vm.ui.value.sinGuardar)

        dentro.delete()
        estorbo.delete()
        vm.tocar(0, VIDA, -1)
        advanceUntilIdle()
        assertFalse(vm.ui.value.sinGuardar)
        assertEquals(vm.partida, almacen.leer())
        assertEquals(vieja, almacen.recuperarAnterior())
    }

    @Test fun escribirDeprisaHaceUnaSolaBusqueda() = runTest {
        val vm = vm()
        for (texto in listOf("ond", "ondr", "ondra")) {
            vm.escribirComandante(1, texto)
            advanceTimeBy(200)
        }
        assertEquals(Fase.BUSCANDO, vm.ui.value.busqueda!!.fase)
        advanceUntilIdle()
        assertEquals(1, red.pedidas.size)
        assertTrue(red.pedidas[0], "q=ondra+is" in red.pedidas[0])
        vm.ui.value.busqueda!!.run {
            assertEquals(1 to Fase.HECHA, jugador to fase)
            assertEquals(listOf("Ondra, Tide Caller", "Ondra, Last Light"), candidatos.map { it.nombre })
        }
        assertNull("Nunca se elige sola", vm.jugador(1).arte)
    }

    @Test fun conMenosDeTresLetrasNoSeBusca() = runTest {
        val vm = vm()
        for (texto in listOf("o", "on", "on --")) {
            vm.escribirComandante(0, texto)
            advanceUntilIdle()
            assertNull(vm.ui.value.busqueda)
        }
        assertEquals(emptyList<String>(), red.pedidas)
    }

    @Test fun borrarMientrasSeBuscaNoDejaCandidatos() = runTest {
        val vm = vm()
        vm.escribirComandante(0, "ondra")
        advanceTimeBy(351)
        vm.escribirComandante(0, "")
        advanceUntilIdle()
        assertNull(vm.ui.value.busqueda)
    }

    @Test fun mientrasSeBuscaSiguenLosDeAntesPeroNoLosDeOtroJugador() = runTest {
        val vm = vm()
        vm.escribirComandante(0, "ondra")
        advanceUntilIdle()
        vm.escribirComandante(0, "ondra t")
        assertEquals(Fase.BUSCANDO to 2, vm.ui.value.busqueda!!.run { fase to candidatos.size })
        vm.escribirComandante(1, "ondra")
        assertEquals(Fase.BUSCANDO to 0, vm.ui.value.busqueda!!.run { fase to candidatos.size })
    }

    @Test fun elegirPoneSuNombreYLlegaALaMesa() = runTest {
        val vm = vm()
        vm.escribirComandante(0, "ondra")
        advanceUntilIdle()
        vm.elegir(0, vm.ui.value.busqueda!!.candidatos[1])
        assertNull(vm.ui.value.busqueda)
        assertEquals(Jugador("", "Ondra, Last Light", arte(2)), vm.jugador(0))
        vm.empezar()
        advanceUntilIdle()
        assertEquals(Jugador("", "Ondra, Last Light", arte(2)), almacen.leer()!!.config.jugadores[0])
        assertEquals("Pasa a la siguiente", arte(2), vm().jugador(0).arte)
    }

    @Test fun cambiarElNombreQuitaLaIlustracionPeroUnEspacioNo() = runTest {
        val vm = vm()
        vm.elegir(0, Candidato("Ondra", arte(1)))
        vm.escribirComandante(0, "Ondra ")
        advanceUntilIdle()
        assertEquals(arte(1), vm.jugador(0).arte)
        assertNull("Ya está elegida", vm.ui.value.busqueda)
        vm.escribirComandante(0, "Ondr")
        advanceUntilIdle()
        assertNull(vm.jugador(0).arte)
        assertEquals(Fase.HECHA, vm.ui.value.busqueda!!.fase)
    }

    @Test fun volverAlCampoEnsenaOtraVezLosCandidatos() = runTest {
        val vm = vm()
        vm.escribirComandante(0, "ondra")
        advanceUntilIdle()
        vm.dejarDeBuscar()
        assertNull(vm.ui.value.busqueda)
        vm.buscarComandante(0)
        advanceUntilIdle()
        assertEquals(2, vm.ui.value.busqueda!!.candidatos.size)
        vm.elegir(0, Candidato("Ondra", arte(1)))
        vm.buscarComandante(0)
        advanceUntilIdle()
        assertNull("Ya está elegida", vm.ui.value.busqueda)
    }

    @Test fun alTocarElCampoSalenLosJugadosHacePoco() = runTest {
        val vm = vm()
        vm.elegir(0, Candidato("Ondra", arte(1)))
        vm.escribirComandante(1, "Vito")
        vm.empezar()
        advanceUntilIdle()
        val jugados = listOf(Reciente("Ondra", arte(1)), Reciente("Vito"))
        assertEquals(jugados, vm.ui.value.recientes)
        val otra = vm()
        assertEquals("También tras cerrar la app", jugados, otra.ui.value.recientes)
        otra.buscarComandante(0)
        assertEquals("Aunque ya haya una carta puesta", Fase.RECIENTES, otra.ui.value.busqueda!!.fase)
        otra.elegir(0, jugados[1])
        assertNull(otra.ui.value.busqueda)
        assertEquals(Jugador("", "Vito"), otra.jugador(0))
        otra.elegir(1, jugados[0])
        assertEquals(Jugador("", "Ondra", arte(1)), otra.jugador(1))
        red.pedidas.clear()
        otra.escribirComandante(2, "on")
        assertEquals("Con pocas letras siguen", Fase.RECIENTES, otra.ui.value.busqueda!!.fase)
        otra.escribirComandante(2, "ond")
        assertEquals("Con más, se busca", Fase.BUSCANDO, otra.ui.value.busqueda!!.fase)
        advanceUntilIdle()
        assertEquals(1, red.pedidas.size)
    }

    @Test fun losMazosGuardadosSalenAlTocarElCampo() = runTest {
        val vm = vm()
        vm.buscarComandante(0)
        assertNull("Todavía no hay nada que enseñar", vm.ui.value.busqueda)
        vm.guardarMazo(Reciente("Vito"), true)
        vm.guardarMazo(Reciente("Ondra", arte(1)), true)
        advanceUntilIdle()
        val otra = vm()
        assertEquals("También tras cerrar la app", listOf(Reciente("Ondra", arte(1)), Reciente("Vito")), otra.ui.value.mazos)
        otra.buscarComandante(1)
        assertEquals("Aunque no se haya jugado con ninguno", Fase.RECIENTES, otra.ui.value.busqueda!!.fase)
        otra.elegir(1, otra.ui.value.mazos[0])
        assertEquals(Jugador("", "Ondra", arte(1)), otra.jugador(1))
        otra.guardarMazo(Reciente("vito"), false)
        advanceUntilIdle()
        assertEquals(listOf("Ondra"), vm().ui.value.mazos.map { it.comandante })
    }

    @Test fun laXQuitaElComandanteYVuelvenLosMazos() = runTest {
        almacen.guardarMazos(listOf(Reciente("Vito")))
        val vm = vm()
        vm.elegir(0, Candidato("Ondra", arte(1)))
        vm.borrarComandante(0)
        assertEquals(Jugador(), vm.jugador(0))
        assertNull("Sin estar en el campo no se abre nada", vm.ui.value.busqueda)
        vm.escribirComandante(0, "ondra")
        vm.borrarComandante(0)
        advanceUntilIdle()
        assertEquals(Jugador(), vm.jugador(0))
        assertEquals(Fase.RECIENTES, vm.ui.value.busqueda!!.fase)
        assertEquals("Lo que se iba a buscar ya no hace falta", emptyList<String>(), red.pedidas)
    }

    @Test fun losRecientesSalenTambienSinIlustraciones() = runTest {
        almacen.guardarRecientes(listOf(Reciente("Ondra", arte(1))))
        val vm = vm()
        vm.ponerIlustraciones(false)
        vm.buscarComandante(0)
        assertEquals(Fase.RECIENTES, vm.ui.value.busqueda!!.fase)
        vm.escribirComandante(0, "ondra")
        advanceUntilIdle()
        assertNull(vm.ui.value.busqueda)
        assertEquals(emptyList<String>(), red.pedidas)
    }

    @Test fun sinConexionSeAvisaYSePuedeEmpezar() = runTest {
        val vm = vm()
        vm.escribirComandante(0, "ondra")
        advanceUntilIdle()
        red.cortada = true
        vm.escribirComandante(0, "ondra t")
        advanceUntilIdle()
        assertEquals(Fase.SIN_RED to 0, vm.ui.value.busqueda!!.run { fase to candidatos.size })
        red.cortada = false
        red.responder = { PAGINA_DE_ACCESO }
        vm.escribirComandante(0, "ondra ti")
        advanceUntilIdle()
        assertEquals(Fase.SIN_RED, vm.ui.value.busqueda!!.fase)
        vm.empezar()
        advanceUntilIdle()
        assertEquals(Pantalla.MESA, vm.ui.value.pantalla)
        assertNull(vm.ui.value.busqueda)
        assertEquals(Jugador("", "ondra ti"), almacen.leer()!!.config.jugadores[0])
    }

    @Test fun empezarYGuardarNoEsperanALaBusqueda() = runTest {
        val vm = vm()
        vm.escribirComandante(0, "ondra")
        vm.empezar()
        assertEquals(Pantalla.MESA, vm.ui.value.pantalla)
        testScheduler.runCurrent()
        assertEquals("ondra", almacen.leer()!!.config.jugadores[0].comandante)
        advanceUntilIdle()
        assertNull(vm.ui.value.busqueda)
        assertEquals("Ya no hace falta", emptyList<String>(), red.pedidas)
    }

    @Test fun sinIlustracionesNoSePideNadaYSeRecuerda() = runTest {
        val vm = vm()
        vm.elegir(1, Candidato("Ondra", arte(1)))
        vm.escribirComandante(0, "ondra")
        vm.ponerIlustraciones(false)
        assertNull(vm.ui.value.busqueda)
        vm.escribirComandante(0, "ondra t")
        advanceUntilIdle()
        assertNull(vm.ui.value.busqueda)
        assertEquals(emptyList<String>(), red.pedidas)
        assertFalse(vm.ui.value.ilustraciones)
        assertFalse("También tras cerrar la app", vm().ui.value.ilustraciones)
        assertEquals("La elegida no se pierde", arte(1), vm.jugador(1).arte)
        vm.ponerIlustraciones(true)
        advanceUntilIdle()
        assertTrue(vm().ui.value.ilustraciones)
    }

    @Test fun girarLaMesaSeRecuerdaSinTocarLasIlustraciones() = runTest {
        val vm = vm()
        assertTrue(vm.ui.value.vertical)
        vm.editar(vm.ui.value.borrador.copy(n = 2))
        vm.empezar()
        vm.ponerIlustraciones(false)
        vm.girarMesa()
        advanceUntilIdle()
        assertEquals(false to false, vm().ui.value.run { vertical to ilustraciones })
        vm.girarMesa()
        advanceUntilIdle()
        assertEquals(true to false, vm().ui.value.run { vertical to ilustraciones })
    }

    /** Quien pone a todos hacia abajo no espera que cambie también la mesa de dos, ni al revés. */
    @Test fun laMesaDeDosYLaDeMasSeGiranPorSeparado() = runTest {
        val vm = vm()
        fun Ui.mesas() = vertical to haciaAbajo
        assertEquals("Al principio, enfrentados", true to false, vm.ui.value.mesas())
        vm.editar(vm.ui.value.borrador.copy(n = 4))
        vm.empezar()
        vm.girarMesa()
        advanceUntilIdle()
        assertEquals(true to true, vm.ui.value.mesas())
        assertEquals("También tras cerrar la app", true to true, vm().ui.value.mesas())
        vm.editar(vm.ui.value.borrador.copy(n = 2))
        vm.empezar()
        vm.girarMesa()
        advanceUntilIdle()
        assertEquals(false to true, vm().ui.value.mesas())
        vm.editar(vm.ui.value.borrador.copy(n = 6))
        vm.empezar()
        vm.girarMesa()
        advanceUntilIdle()
        assertEquals("Hacia abajo, de izquierda a derecha", false to true, vm().ui.value.mesas())
        assertTrue(vm().ui.value.enUnaFila)
        vm.girarMesa()
        advanceUntilIdle()
        assertEquals("Y otra vez enfrentados", false to false, vm().ui.value.mesas())
        assertFalse(vm().ui.value.enUnaFila)
    }

    @Test fun enFormatosSinComandanteNoQuedaIlustracion() = runTest {
        val vm = vm()
        vm.elegir(0, Candidato("Ondra", arte(1)))
        vm.escribirComandante(1, "ondra")
        vm.editar(vm.ui.value.borrador.copy(formato = MODERN))
        advanceUntilIdle()
        assertNull(vm.ui.value.busqueda)
        vm.empezar()
        assertEquals(Jugador(), vm.partida.config.jugadores[0])
    }

    @Test fun quitarAlJugadorCierraSuBusqueda() = runTest {
        val vm = vm()
        vm.escribirComandante(3, "ondra")
        advanceUntilIdle()
        vm.editar(vm.ui.value.borrador.copy(n = 3))
        assertNull(vm.ui.value.busqueda)
    }
}
