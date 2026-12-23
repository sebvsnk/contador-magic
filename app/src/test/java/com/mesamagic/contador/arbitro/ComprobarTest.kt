package com.mesamagic.contador.arbitro

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Con cartas inventadas: «A» hace algo y «B» lo recibe. */
class ComprobarTest {
    private val lexico = Lexico(recurso("lexico.txt"))

    private fun carta(nombre: String, tipo: String, texto: String = "", colores: String = "", valor: Double = 3.0, r: String? = null, identidad: String = colores, manda: Boolean = false, legal: Boolean = true) =
        Carta(listOf(Cara(nombre, tipo = tipo, texto = texto, colores = colores, valorMana = valor, fuerza = r, resistencia = r)), identidad, if (legal) listOf("commander") else emptyList(), puedeMandar = manda)

    private fun hechizo(texto: String, colores: String = "R") = carta("A", "Instant", texto, colores)

    private fun criatura(texto: String = "", colores: String = "G", r: String = "3") = carta("B", "Creature — Thing", texto, colores, r = r)

    /** «¿A [verbo] a B?» */
    private fun con(verbo: String, a: Carta, b: Carta) =
        comprobar(lexico.leer(trocear(verbo)), listOf(Nombrada(a, emptyList()), Nombrada(b, trocear(verbo) + "a")))?.titular

    private fun de(pregunta: String, b: Carta) = comprobar(lexico.leer(trocear(pregunta)), listOf(Nombrada(b, trocear(pregunta))))?.titular

    @Test
    fun contrarrestar() {
        val todo = hechizo("Counter target spell.")
        assertEquals("Sí. A contrarresta B.", con("contrarresta", todo, criatura()))
        assertEquals("No. B no se puede contrarrestar.", con("contrarresta", todo, criatura("This spell can't be countered.")))
        assertEquals("No. B es una tierra y no se puede contrarrestar.", con("contrarresta", todo, carta("B", "Basic Land — Forest")))
        assertEquals("No. A no puede contrarrestar B.", con("contrarresta", hechizo("Counter target noncreature spell."), criatura()))
        assertEquals("No. A no puede contrarrestar B.", con("contrarresta", hechizo("Counter target spell with mana value 2 or less."), criatura()))
        assertEquals("Sí, si quien lanzó B no paga {3}.", con("contrarresta", hechizo("Counter target spell unless its controller pays {3}."), criatura()))
        assertNull("no entiende la condición", con("contrarresta", hechizo("Counter target spell that targets a creature."), criatura()))
        assertEquals("No. A solo contrarresta hechizos.", de("¿contrarresta una habilidad?", todo))
        assertEquals("Sí. A puede contrarrestar habilidades.", de("¿contrarresta una habilidad?", hechizo("Counter target activated or triggered ability.")))
    }

    @Test
    fun destruirYLoQueLoImpide() {
        val mata = hechizo("Destroy target creature.", "B")
        assertEquals("Sí. A destruye a B.", con("destruye", mata, criatura()))
        assertEquals("No. B es indestructible.", con("destruye", mata, criatura("Trample, indestructible")))
        assertEquals("No. B tiene velo.", con("destruye", mata, criatura("Shroud")))
        assertEquals("No, si B es de un rival: tiene antimaleficio.", con("destruye", mata, criatura("Hexproof")))
        assertEquals("No. B tiene protección contra A.", con("destruye", mata, criatura("Protection from black and from red")))
        assertEquals("Sí. A destruye a B.", con("destruye", mata, criatura("Protection from white")))
        assertNull("la protección depende de lo elegido", con("destruye", mata, criatura("Protection from the chosen color")))
        assertEquals("No. A no puede hacer objetivo a B.", con("destruye", hechizo("Destroy target nongreen creature."), criatura()))
        assertEquals("Sí, A destruye a B si está atacando.", con("destruye", hechizo("Destroy target attacking creature."), criatura()))
        assertNull("no entiende el filtro", con("destruye", hechizo("Destroy target creature that was dealt damage this turn."), criatura()))
        assertEquals("Sí. A destruye a B.", con("destruye", hechizo("Destroy all creatures."), criatura("Hexproof")))
    }

    @Test
    fun darAOtrasNoEsTener() {
        val mata = hechizo("Destroy target creature.")
        assertEquals("Sí. A destruye a B.", con("destruye", mata, criatura("Other creatures you control have hexproof.")))
        assertEquals("No. B no tiene prisa.", de("¿puede atacar recién lanzada?", criatura("Flying")))
        assertNull("puede que la gane", de("¿puede atacar recién lanzada?", criatura("{R}: This creature gains haste until end of turn.")))
    }

    @Test
    fun elDanoSeComparaConLaResistencia() {
        val rayo = hechizo("A deals 3 damage to any target.")
        assertEquals("Sí. A mata a B.", con("mata", rayo, criatura(r = "3")))
        assertEquals("No. A hace 3 de daño y B tiene resistencia 4.", con("mata", rayo, criatura(r = "4")))
        assertNull(con("mata", rayo, criatura(r = "*")))
    }

    @Test
    fun bloquear() {
        val suelo = carta("A", "Creature — Thing", r = "2")
        assertEquals("Sí. A puede bloquear a B.", con("puede bloquear", suelo, criatura()))
        assertEquals("No. A no puede bloquear a B.", con("puede bloquear", suelo, criatura("Flying")))
        assertEquals("Sí. A puede bloquear a B.", con("puede bloquear", carta("A", "Creature — Thing", "Reach", r = "2"), criatura("Flying")))
        assertEquals("Sola no: B tiene amenaza.", con("puede bloquear", suelo, criatura("Menace")))
        assertEquals("No. A no puede bloquear a B.", con("puede bloquear", suelo, criatura("This creature can't be blocked.")))
        assertNull(con("puede bloquear", suelo, criatura("This creature can't be blocked by creatures with power 2 or less.")))
    }

    @Test
    fun elMazoYElMomento() {
        val jefa = carta("A", "Legendary Creature — Boss", identidad = "BG", manda = true)
        assertEquals("Sí. B cabe en un mazo de A.", con("en el mazo", jefa, criatura()))
        assertEquals("No. B no cabe en un mazo de A.", con("en el mazo", jefa, criatura(colores = "R")))
        assertEquals("No. B no puede ser comandante.", de("¿puede ser comandante?", criatura()))
        assertEquals("No. B no es legal en Commander.", de("¿es legal?", carta("B", "Artifact", legal = false)))
        assertEquals("Sí. B tiene destello.", de("¿puedo lanzar en el turno de otro?", criatura("Flash\nFlying")))
        assertEquals("No. B no es un instantáneo ni tiene destello.", de("¿puedo lanzar en el turno de otro?", criatura()))
    }
}
