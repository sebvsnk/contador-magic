# Árbitro sin IA: plan

**Objetivo:** que el micrófono del centro responda dudas de reglas y de cartas en español, sin IA, sin clave y sin gasto, y que diga «no lo sé» cuando no lo sabe.

**Diseño aprobado:** pantallas 19 a 23 de la maqueta. Sustituye a la sección 5 de la [especificación](../specs/2026-12-22-contador-vidas-magic-design.md), que se reescribe en la tarea 7.

**Cómo funciona:** la pregunta se convierte en cartas y conceptos con un léxico español. Con eso se busca, en este orden, una comprobación entre cartas, una respuesta escrita y revisada de antemano, o lo que dice la carta. Si nada encaja con holgura, no se responde: se enseñan las cartas, las preguntas parecidas y las reglas más cercanas.

## Condiciones

- Todo lo de `arbitro` menos `Dictado`, `Lectura` y el `ViewModel` es Kotlin sin Android, para probarlo sin tablet.
- En el repositorio no entran ni el reglamento ni textos de cartas. Las respuestas son texto propio, con el número de cada regla y una huella de su texto. Las pruebas usan cartas inventadas.
- Las pruebas con datos de verdad leen `datos/`, que git ignora, y se saltan si no está.
- Ninguna respuesta «revisada» si la pregunta trae una mecánica que esa respuesta no trata.
- El audio no sale de la tablet sin que la persona lo haya elegido.
- Contar vidas no depende de nada de esto: si algo falla, falla solo el árbitro.

## De dónde salen los datos

| Qué | Fuente | Tamaño | Cuándo |
| --- | --- | --- | --- |
| Reglamento, en inglés | El `.txt` que enlaza `magic.wizards.com/en/rules` | 1 MB | Se mira cada semana |
| Cartas, textos en español, aclaraciones y legalidad | `AtomicCards.json.gz` de [MTGJSON](https://mtgjson.com), con licencia MIT | 53 MB | Al cambiar el reglamento o cada 30 días, y solo con wifi |

Se descartan los archivos de Scryfall porque el que trae el español ocupa 219 MB comprimido.

La primera vez se pide permiso para descargar. Sin descargar nada, las respuestas revisadas ya funcionan.

## Revisar con cuidado

- Una carta con nombre de palabra corriente («Asesinar», «Optar») no debe salir reconocida en cualquier frase.
- Una pregunta parecida a una preparada, pero sobre otra cosa: tiene que salir «no lo sé», no la respuesta parecida.
- Una descarga cortada a la mitad no puede estropear los datos que ya había.
- Dictado que se corta solo, que no entiende nada, sin permiso o sin español.
- En la mesa vertical el teclado sale en horizontal: al escribir, la pantalla se pone derecha.

## Tarea 1: Reglamento y léxico

**Archivos:** `arbitro/Texto.kt`, `arbitro/Reglas.kt`, `arbitro/Lexico.kt`, `resources/arbitro/lexico.txt`.

- [x] `Reglas(texto)`: edición, `texto(numero)`, `buscar(palabras, cuantas)` y `huella(numero)`, que no cambia si solo cambian los números citados dentro.
- [x] `Lexico`: conceptos con sus formas en español, sus errores de dictado, sus palabras en inglés y si son una mecánica.

## Tarea 2: Cartas

**Archivos:** `arbitro/Carta.kt`, `arbitro/Fichero.kt`, `arbitro/Reconocer.kt`.

- [x] Del archivo de MTGJSON a un fichero propio, carta a carta y sin cargarlo entero en memoria.
- [x] Reconocer nombres en español e inglés, enteros, cortos («Vito») o mal dictados («sangre esquisita»), con alternativas para corregirlo.

## Tarea 3: Respuestas y comprobaciones

**Archivos:** `arbitro/Respuestas.kt`, `arbitro/Comprobar.kt`, `arbitro/Arbitro.kt`, `resources/arbitro/respuestas.txt`, `resources/arbitro/huellas.txt`.

- [x] Respuestas revisadas, con sus reglas comprobadas contra el reglamento de verdad.
- [x] Comprobaciones: contrarrestar, hacer objetivo y destruir, cuándo se lanza, atacar recién entrada, si es legal, si puede ser comandante y si cabe en su mazo.
- [x] Medir con preguntas escritas de otra forma: aciertos, «no lo sé» y errores. Un error cuenta más que un «no lo sé».

## Tarea 4: Biblioteca

**Archivos:** `arbitro/Biblioteca.kt`, `cartas/Red.kt`.

- [x] Descargar con progreso, cambiar de golpe al terminar, mirar si hay algo nuevo y avisar si una regla citada ha cambiado.

## Tarea 5: Voz

**Archivos:** `arbitro/Dictado.kt`, `arbitro/Lectura.kt`.

- [x] Dictado en la tablet; si no lo tiene, descargarlo, usar el de internet si la persona lo acepta, o escribir.

## Tarea 6: Pantallas

**Archivos:** `arbitro/ArbitroViewModel.kt`, `mesa/PlacaArbitro.kt`, `mesa/Mesa.kt`, `mesa/Isla.kt`, `MainActivity.kt`.

- [x] Las cinco pantallas de la maqueta, más la de descargar los datos y la de elegir dictado.

## Tarea 7: Repaso final

- [x] Todas las pruebas, con y sin emulador, y una descarga de verdad en el emulador.
- [x] Especificación, README y guía de la tablet al día. APK. No se une a `main` ni se sube sin que la persona lo pida.
