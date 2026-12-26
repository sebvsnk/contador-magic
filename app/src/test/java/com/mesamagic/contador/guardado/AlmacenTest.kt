package com.mesamagic.contador.guardado

import com.mesamagic.contador.juego.Contador.COMANDANTE
import com.mesamagic.contador.juego.Contador.MANA
import com.mesamagic.contador.juego.Contador.RADIACION
import com.mesamagic.contador.juego.Contador.TESOROS
import com.mesamagic.contador.juego.Contador.VENENO
import com.mesamagic.contador.juego.Contador.VIDA
import com.mesamagic.contador.juego.Arte
import com.mesamagic.contador.juego.Azar
import com.mesamagic.contador.juego.Gana
import com.mesamagic.contador.juego.Jugador
import com.mesamagic.contador.juego.Marca
import com.mesamagic.contador.juego.Reciente
import com.mesamagic.contador.juego.Titulo
import com.mesamagic.contador.juego.ajustar
import com.mesamagic.contador.juego.cambiarMomento
import com.mesamagic.contador.juego.deshacer
import com.mesamagic.contador.juego.elegir
import com.mesamagic.contador.juego.estado
import com.mesamagic.contador.juego.historial
import com.mesamagic.contador.juego.marcar
import com.mesamagic.contador.juego.mesa
import com.mesamagic.contador.juego.moler
import com.mesamagic.contador.juego.quitar
import com.mesamagic.contador.juego.quitarACadaRival
import com.mesamagic.contador.juego.tirar
import com.mesamagic.contador.juego.tomar
import com.mesamagic.contador.juego.vaciarMana
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import kotlin.random.Random

class AlmacenTest {
    @get:Rule val carpeta = TemporaryFolder()
    private val almacen by lazy { Almacen(carpeta.root) }
    private fun archivo(nombre: String) = File(carpeta.root, nombre)

    @Test fun loGuardadoSeLeeIgual() {
        val p = mesa().ajustar(1, RADIACION, 3, 10).ajustar(0, COMANDANTE, 4, 20, origen = 2)
            .moler(1, 2, 40).marcar(3, Marca.SALE, 50).marcar(3, null, 60).deshacer(70)
            .elegir(1, TESOROS, 80).ajustar(1, MANA, 2, 90, origen = 1).vaciarMana(1, 100).quitar(1, MANA, 110)
            .tirar(Azar.D20, Random(1), 120).tirar(Azar.JUGADOR, Random(1), 130)
            .tomar(1, Titulo.MONARCA, 140).tomar(2, Titulo.INICIATIVA, 150).cambiarMomento(160)
            .quitarACadaRival(3, 2, Gana.LO_DE_TODOS, 170)
        almacen.guardar(p)
        assertEquals(p, almacen.leer())
    }

    /** Tal como la escribía la versión sin ilustraciones. */
    @Test fun lasPartidasDeLaVersionAnteriorSeLeen() {
        archivo("partida.json").writeText(
            """{"version":1,"partida":{"config":{"formato":"COMMANDER","vidas":40,"jugadores":[{"nombre":"Ana",""" +
                """"comandante":"Ondra"},{}],"empieza":1},"cambios":[{"type":"ajuste","id":0,"hora":5,"jugador":0,""" +
                """"contador":"VIDA","cantidad":-3},{"type":"ajuste","id":1,"hora":6,"jugador":1,""" +
                """"contador":"VENENO","cantidad":2}]}}""",
        )
        val p = almacen.leer()!!
        assertEquals(listOf(Jugador("Ana", "Ondra"), Jugador()), p.config.jugadores)
        assertEquals(37, p.estado().jugadores[0].vida)
        assertEquals("El veneno que ya tenía sigue a la vista", listOf(VENENO), p.estado().jugadores[1].elegidos)
        assertEquals(2, p.estado().jugadores[1].valor(VENENO))
    }

    /** Tal como las escribía la app cuando llevaba los turnos: la que haya a medias tiene que seguir donde estaba. */
    @Test fun lasPartidasConTurnosSeLeen() {
        archivo("partida.json").writeText(
            """{"version":1,"partida":{"config":{"formato":"COMMANDER","vidas":40,"jugadores":[{},{},{}],"empieza":1},""" +
                """"cambios":[{"type":"ajuste","id":1,"hora":5,"jugador":2,"contador":"RADIACION","cantidad":3},""" +
                """{"type":"titulo","id":2,"hora":6,"jugador":0,"titulo":"MONARCA"},""" +
                """{"type":"turno","id":3,"hora":7,"jugador":2},""" +
                """{"type":"molida","id":4,"hora":8,"jugador":2,"molidas":3,"noTierras":2},""" +
                """{"type":"tirada","id":5,"hora":9,"que":"RIVAL","resultado":1},""" +
                """{"type":"molida","id":6,"hora":10,"jugador":2,"molidas":1,"noTierras":0},""" +
                """{"type":"turno","id":7,"hora":11,"jugador":0}]}}""",
        )
        val p = almacen.leer()!!
        assertEquals(38 to 1, p.estado().jugadores[2].run { vida to radiacion })
        assertEquals(0, p.estado().titulos[Titulo.MONARCA])
        assertEquals(
            listOf(
                "Jugador 3 muele 1 por radiación y no pierde vidas", "Jugador al azar: Jugador 2",
                "Jugador 3 muele 3 por radiación y pierde 2 vidas", "Jugador 1 es monarca", "Jugador 3 recibe 3 de radiación",
            ),
            p.historial().map { it.texto },
        )
        almacen.guardar(p)
        assertEquals(p, almacen.leer())
    }

    @Test fun laCartaElegidaSeGuarda() {
        val ana = Jugador("Ana", "Ondra", Arte("id", "https://imagenes.invalid/1.jpg", "Alguien"))
        val p = mesa(2).run { copy(config = config.copy(jugadores = listOf(ana, Jugador()))) }
        almacen.guardar(p)
        assertEquals(p, almacen.leer())
    }

    @Test fun losAjustesSeRecuerdan() {
        assertEquals(Ajustes(ilustraciones = true), almacen.leerAjustes())
        almacen.guardarAjustes(Ajustes(ilustraciones = false, vertical = false))
        assertEquals(Ajustes(ilustraciones = false, vertical = false), Almacen(carpeta.root).leerAjustes())
        almacen.guardarAjustes(Ajustes(haciaAbajo = true))
        assertEquals(Ajustes(haciaAbajo = true), Almacen(carpeta.root).leerAjustes())
        almacen.guardarAjustes(Ajustes(haciaAbajo = true, enUnaFila = true))
        assertEquals(Ajustes(haciaAbajo = true, enUnaFila = true), Almacen(carpeta.root).leerAjustes())
        archivo("ajustes.json").writeText("""{"ilustraciones":true,"vertical":false,"haciaAbajo":true}""")
        assertEquals("Los de la 1.1", Ajustes(vertical = false, haciaAbajo = true, enUnaFila = false), almacen.leerAjustes())
        archivo("ajustes.json").writeText("""{"ilustraciones":false}""")
        assertEquals("Los de la versión anterior", Ajustes(ilustraciones = false, vertical = true, haciaAbajo = false), almacen.leerAjustes())
        archivo("ajustes.json").writeText("{")
        assertEquals("Dañado: los de fábrica", Ajustes(ilustraciones = true), almacen.leerAjustes())
    }

    /** Quien ya jugaba antes de que existieran los tiene desde el primer día. */
    @Test fun losRecientesSalenDeLasPartidasGuardadasHastaQueHayaArchivo() {
        assertEquals(emptyList<Reciente>(), almacen.leerRecientes())
        fun con(nombre: String) = mesa(2).run { copy(config = config.copy(jugadores = listOf(Jugador("Ana", nombre), Jugador()))) }
        almacen.guardar(con("Vito"))
        almacen.archivar()
        almacen.guardar(con("Ondra"))
        assertEquals(listOf("Ondra", "Vito"), almacen.leerRecientes().map { it.comandante })
        assertEquals("No se toca ninguna", con("Ondra") to true, almacen.leer() to almacen.hayAnterior())
        val otros = listOf(Reciente("Atraxa", Arte("id", "https://imagenes.invalid/1.jpg", "Alguien")))
        almacen.guardarRecientes(otros)
        assertEquals(otros, Almacen(carpeta.root).leerRecientes())
        archivo("recientes.json").writeText("[{")
        assertEquals("Dañado: ninguno", emptyList<Reciente>(), almacen.leerRecientes())
    }

    @Test fun losMazosSeGuardanAparte() {
        assertEquals(emptyList<Reciente>(), almacen.leerMazos())
        val mazos = listOf(Reciente("Atraxa", Arte("id", "https://imagenes.invalid/1.jpg", "Alguien")), Reciente("Vito"))
        almacen.guardarMazos(mazos)
        almacen.guardarRecientes(emptyList())
        assertEquals(mazos, Almacen(carpeta.root).leerMazos())
        archivo("mazos.json").writeText("[{")
        assertEquals("Dañado: ninguno", emptyList<Reciente>(), almacen.leerMazos())
        assertEquals("Pero no se pierde", "[{", archivo("mazos-rota.json").readText())
    }

    @Test fun sinArchivoDevuelveNull() {
        assertNull(almacen.leer())
        assertFalse(almacen.hayAnterior())
        assertNull(almacen.recuperarAnterior())
    }

    @Test fun unArchivoDanadoNoRompeYSeConserva() {
        archivo("partida.json").writeText("""{"version":1,"par""")
        assertNull(almacen.leer())
        assertEquals("""{"version":1,"par""", archivo("partida-rota.json").readText())
        assertFalse(archivo("partida.json").exists())
    }

    @Test fun unaPartidaImposibleCuentaComoDanada() {
        almacen.guardar(mesa(2).ajustar(1, VIDA, -1, 0))
        val texto = archivo("partida.json").readText()
        archivo("partida.json").writeText(texto.replace("\"jugador\":1", "\"jugador\":7"))
        assertNull(almacen.leer())
        assertTrue(archivo("partida-rota.json").exists())
    }

    @Test fun unTemporalAMediasNoAfecta() {
        almacen.guardar(mesa())
        archivo("partida.json.tmp").writeText("basura")
        assertEquals(mesa(), almacen.leer())
    }

    @Test fun archivarYRecuperarIntercambian() {
        val a = mesa(2).ajustar(0, VIDA, -1, 0)
        val b = mesa(3).ajustar(1, VIDA, -2, 0)
        almacen.guardar(a)
        almacen.archivar()
        assertTrue(almacen.hayAnterior())
        almacen.guardar(b)
        assertEquals(a, almacen.recuperarAnterior())
        assertEquals(a, almacen.leer())
        assertEquals(b, almacen.recuperarAnterior())
    }

    /** Con una carpeta en el sitio del archivo, la escritura falla como con el almacenamiento lleno. */
    @Test fun unFalloAlIntercambiarNoPierdeNingunaPartida() {
        val a = mesa(2).ajustar(0, VIDA, -1, 0)
        val b = mesa(3).ajustar(1, VIDA, -2, 0)
        for (estorbo in listOf("partida.json.tmp", "anterior.json.tmp", "cambio.json.tmp")) {
            almacen.guardar(a)
            almacen.archivar()
            almacen.guardar(b)
            archivo(estorbo).mkdir()
            runCatching { almacen.recuperarAnterior() }
            archivo(estorbo).delete()
            val despues = Almacen(carpeta.root)
            assertEquals(estorbo, setOf(a, b), setOf(despues.leer(), despues.recuperarAnterior()))
        }
    }

    @Test fun unIntercambioCortadoSeTerminaAlAbrir() {
        val a = mesa(2).ajustar(0, VIDA, -1, 0)
        val b = mesa(3).ajustar(1, VIDA, -2, 0)
        almacen.guardar(b)
        archivo("partida.json").renameTo(archivo("cambio.json"))
        almacen.guardar(a)
        assertEquals(a, almacen.leer())
        assertTrue(almacen.hayAnterior())
        assertEquals(b, almacen.recuperarAnterior())
    }
}
