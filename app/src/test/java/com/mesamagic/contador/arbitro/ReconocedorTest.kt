package com.mesamagic.contador.arbitro

import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ReconocedorTest {
    @get:Rule val carpeta = TemporaryFolder()
    private lateinit var fichero: Fichero
    private lateinit var reconocedor: Reconocedor

    @Before
    fun preparar() {
        crearFichero(CARTAS_INVENTADAS.reader(), carpeta.root, 1)
        fichero = Fichero(carpeta.root)
        reconocedor = Reconocedor(fichero, Lexico(recurso("lexico.txt")))
    }

    private fun ver(frase: String, cerca: Set<String> = emptySet()) =
        reconocedor.buscar(trocear(frase), cerca).map { v -> fichero.carta(v.cartas.first()).cara.nombre }

    @Test
    fun porSuNombreEnEspanolOEnIngles() {
        assertEquals(listOf("Blue Rain", "Cardboard Dragon"), ver("¿Lluvia Azul puede contrarrestar un Dragón de Cartón?"))
        assertEquals(listOf("Cardboard Dragon"), ver("ataco con cardboard dragon"))
        assertEquals(listOf("Day Door"), ver("giro la puerta de noche"))
    }

    @Test
    fun aunqueElDictadoLoEscribaMal() {
        assertEquals(listOf("Cardboard Dragon"), ver("mi dragon de karton vuela"))
        assertEquals(listOf("Blue Rain"), ver("respondo con yubia azul"))
        assertEquals(listOf("Paragliding"), ver("tengo para pentismo en la mesa"))
    }

    @Test
    fun aUnaLegendariaLaLlamanPorSuNombreDePila() {
        assertEquals(listOf("Vera, Table Keeper"), ver("ataco con Vera"))
        assertEquals(listOf("Vera, the Forgotten"), ver("ataco con Vera", cerca = setOf("Vera, la olvidada")))
    }

    @Test
    fun unaPalabraCorrienteSoloEsCartaSiSeAnuncia() {
        assertEquals(emptyList<String>(), ver("mi criatura puede crecer mucho"))
        assertEquals(listOf("Grow"), ver("lanzo Crecer"))
        assertEquals(listOf("Grow"), ver("la carta crecer"))
        assertEquals(emptyList<String>(), ver("¿puedo atacar con una criatura girada?"))
    }
}
