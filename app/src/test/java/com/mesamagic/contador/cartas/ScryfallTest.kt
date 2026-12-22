package com.mesamagic.contador.cartas

import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class ScryfallTest {
    private fun TestScope.scryfall(red: Red) = Scryfall(red, StandardTestDispatcher(testScheduler)) { currentTime }

    private suspend fun falla(que: suspend () -> Unit) = try {
        que()
        false
    } catch (_: IOException) {
        true
    }

    @Test fun pideComandantesEnCualquierIdiomaPorPopularidad() = runTest {
        val red = RedFalsa { pagina() }
        scryfall(red).buscar("Ñandú, el Veloz")
        assertEquals(
            listOf(
                "https://api.scryfall.com/cards/search?q=%C3%B1and%C3%BA+el+veloz+is%3Acommander+lang%3Aany" +
                    "&unique=cards&order=edhrec",
            ),
            red.pedidas,
        )
    }

    @Test fun elNombreVaEnEspanolSoloSiLaCartaLoEsta() = runTest {
        val red = RedFalsa {
            pagina(
                carta(1, "Ondra, Tide Caller"),
                carta(2, "Ondra, Hope of None", "es", "Ondra, esperanza de nadie"),
                carta(3, "Ondra, Last Light", "ja", "オンドラ"),
            )
        }
        assertEquals(
            listOf(
                Candidato("Ondra, Tide Caller", arte(1)),
                Candidato("Ondra, esperanza de nadie", arte(2)),
                Candidato("Ondra, Last Light", arte(3)),
            ),
            scryfall(red).buscar("ondra"),
        )
    }

    @Test fun deLasDeDosCarasSaleLaPrimera() = runTest {
        val red = RedFalsa { pagina(cartaDeDosCaras(5, "Vela, the Dawn", "Vela's Bridge")) }
        assertEquals(listOf(Candidato("Vela, the Dawn", arte(5))), scryfall(red).buscar("vela"))
    }

    @Test fun lasQueNoTienenIlustracionNoSalen() = runTest {
        val red = RedFalsa {
            pagina(
                carta(1, "Uno", estado = "placeholder"),
                carta(2, "Dos", estado = "missing"),
                carta(3, "Tres", estado = "lowres"),
            )
        }
        assertEquals(listOf("Tres"), scryfall(red).buscar("tres").map { it.nombre })
    }

    @Test fun comoMuchoVeinte() = runTest {
        val red = RedFalsa { pagina(*Array(30) { carta(it, "Carta $it") }) }
        assertEquals((0..19).map { "Carta $it" }, scryfall(red).buscar("carta").map { it.nombre })
    }

    @Test fun ningunaCartaNoEsUnFallo() = runTest {
        assertEquals(emptyList<Candidato>(), scryfall(RedFalsa { Respuesta(404) }).buscar("nadie"))
    }

    @Test fun loQueNoEsUnaRespuestaDeScryfallCuentaComoSinConexion() = runTest {
        for (r in listOf(Respuesta(500), Respuesta(429), PAGINA_DE_ACCESO)) {
            assertTrue("${r.codigo}", falla { scryfall(RedFalsa { r }).buscar("ondra") })
        }
    }

    @Test fun trasUnFalloSeVuelveAPedir() = runTest {
        val red = RedFalsa { pagina(carta(1, "Ondra")) }
        val scryfall = scryfall(red)
        red.cortada = true
        assertTrue(falla { scryfall.buscar("ondra") })
        red.cortada = false
        assertEquals(1, scryfall.buscar("ondra").size)
    }

    @Test fun lasBusquedasSeSeparan() = runTest {
        val horas = mutableListOf<Long>()
        val scryfall = scryfall(RedFalsa { horas += currentTime; Respuesta(404) })
        for (texto in listOf("uno", "dos", "tres")) launch { scryfall.buscar(texto) }
        advanceUntilIdle()
        assertEquals(listOf(0L, 550L, 1100L), horas)
    }

    @Test fun laMismaBusquedaNoSeRepite() = runTest {
        val red = RedFalsa { pagina(carta(1, "Ondra")) }
        val scryfall = scryfall(red)
        assertEquals(scryfall.buscar("Ondra"), scryfall.buscar("ondra, "))
        assertEquals(1, red.pedidas.size)
    }

    @Test fun loEscritoNoSeEntiendeComoSintaxis() {
        assertEquals("Krenko Mob Boss", palabras("-Krenko, Mob Boss"))
        assertEquals("yshtola nights", palabras("y’shtola night's"))
        assertEquals("Minsc Boo t elf", palabras("Minsc & Boo or t:elf"))
        assertEquals("Slimefoot Squee", palabras("Slimefoot AND Squee"))
        assertEquals("Ink-Eyes", palabras(" (Ink-Eyes) "))
        assertEquals("", palabras(" - \" "))
    }

    @Test fun sinPalabrasNoSePideNada() = runTest {
        val red = RedFalsa { pagina(carta(1, "Ondra")) }
        assertEquals(emptyList<Candidato>(), scryfall(red).buscar("---"))
        assertEquals(emptyList<String>(), red.pedidas)
    }
}
