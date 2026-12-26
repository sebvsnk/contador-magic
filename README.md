# Contador Magic

App Android para llevar las vidas de una partida de Magic: The Gathering de 2 a 6 jugadores con una sola tablet en el centro de la mesa. Funciona sin internet y todo cambio queda apuntado, también los que se deshacen.

En la tablet aparece con el nombre **Mesa Magic**.

![La mesa con seis jugadores: cada uno ve la ilustración de su comandante, sus vidas y sus contadores; en los dos eliminados queda el cristal roto](docs/capturas/mesa.png)

<sub>Ilustraciones de Magali Villeneuve, Lie Setiawan, Ryan Pancoast y Kai Carpenter. © Wizards of the Coast LLC.</sub>

Con dos jugadores, la mesa se pone en vertical, frente a frente, o en horizontal, de izquierda a derecha:

![Las dos mesas de dos jugadores: a la izquierda, en vertical, cada uno en un extremo de la tablet; a la derecha, en horizontal, los dos del mismo lado. Cada uno tiene a la vista los contadores que ha elegido](docs/capturas/dos.png)

<sub>Ilustraciones de Yongjae Choi y Victor Adame Minguez. © Wizards of the Coast LLC.</sub>

## Qué hace

- **Una escena inicial** con vidrieras que giran y se acercan, y el botón «Empezar». Si hay una partida a medias, también «Seguir la partida».
- **Cada jugador ve su panel derecho.** Los de enfrente salen girados hacia su sitio, y varias personas pueden tocar a la vez.
- **O todos mirando hacia abajo:** de tres a seis jugadores, un botón a la vista, junto al micrófono, pone todos los paneles del derecho, para quien juega del mismo lado o con la tablet de pie. Con otro toque quedan **en una sola fila, de izquierda a derecha**.
- **Dos mesas para dos jugadores:** en vertical, frente a frente, o los dos del mismo lado, de izquierda a derecha. Se cambia de una a otra con el mismo botón.
- **Los paneles llegan hasta los bordes**, con el nombre y los contadores en placas de vidrio sobre la ilustración, y los botones de la mesa en el centro, alrededor del micrófono.
- **A la vista, lo justo:** vidas, daño de comandante por rival e impuesto de comandante.
- **El resto, en los tres puntos:** tesoros, maná flotante por colores, veneno, radiación, energía, experiencia, pistas, comida y tormenta. Cada jugador elige los suyos, y solo esos se quedan en su panel. El maná y la tormenta vuelven a 0 de un toque.
- **Monarca e iniciativa:** desde que alguien las toma, cada panel enseña de quién son y se pasan con un toque. Si queda eliminado quien las tenía, quedan libres hasta que alguien las toque.
- **A cada rival:** «cada oponente pierde 3 vidas» se apunta de una vez, con lo que gana quien lo hace, y se deshace de una vez.
- **Día y noche**, con un sol o una luna en el centro desde que hace falta.
- **Pregunta antes de eliminar:** con 0 vidas o menos, 10 de veneno o 21 de un mismo comandante, el panel de esa persona pregunta si sigue en juego o ha perdido.
- **Celebra la victoria:** al quedar una sola persona, su panel se ilumina y saltan cristales de colores por toda la mesa.
- **Sin turnos que pasar:** nadie tiene que avisar a la app de que ha acabado. Solo sortea quién empieza.
- **Radiación:** al abrir su contador, dice cuántas cartas se muelen, pregunta cuántas no eran tierra y hace las dos restas.
- **Moneda, dados y jugador al azar:** dados de 4 a 20 caras en 3D, que ruedan por la mesa, con el resultado legible desde los dos lados de la mesa. Cada tirada queda en el historial y no se puede deshacer.
- **Historial**, con la hora de cada cambio. Lo deshecho se ve tachado, no desaparece.
- **Ilustración del comandante** en el panel de cada jugador, en Commander y Brawl. Se elige al escribir su nombre, y se puede quitar. Sin conexión, el contador funciona igual.
- **Mazos guardados:** la estrella de un comandante guarda su mazo, y después se asigna a cualquiera con un toque, sin escribir. También salen los jugados hace poco.
- **Árbitro por voz, sin IA y sin internet.** Se toca el micrófono, se pregunta en español y contesta con las reglas en las que se basa. Si no lo sabe, lo dice.
- **Guarda la partida tras cada cambio.** Si la app se cierra, se retoma con «Seguir la partida». También conserva la partida anterior.

| Formato | Vidas | Siempre a la vista | Contadores en los tres puntos |
| --- | --- | --- | --- |
| Commander | 40 | Daño de comandante e impuesto | Todos |
| Brawl | 30 (25 si son 2) | Impuesto | Todos menos radiación y experiencia |
| Estándar, Modern y Pauper | 20 | Solo las vidas | Todos menos radiación y experiencia |
| A tu medida | 30 | Daño de comandante e impuesto | Todos |

Las vidas iniciales se pueden cambiar de 5 en 5 en cualquier formato. El monarca, la iniciativa, «A cada rival» y el día y la noche están en los tres puntos de todos.

![El historial: cada cambio con su hora, los deshechos tachados y la tabla de daño de comandante](docs/capturas/historial.png)

## El árbitro

Contesta de tres formas, y siempre dice cuál es:

- **Respuesta revisada:** unas 220 dudas de reglas frecuentes y 16 combinaciones de cartas conocidas, escritas de antemano en español.
- **Según las cartas:** compara el texto oficial de las cartas que se nombran. Por ejemplo, si una puede contrarrestar, destruir o bloquear a otra, o si cabe en un mazo.
- **Sin respuesta segura:** enseña las cartas y las reglas que pueden ayudar, y no se inventa nada. «Preguntar a Claude» le pasa la pregunta y el texto de las cartas a la app oficial de Claude, si está instalada, con la cuenta que tenga la tablet. No hay ninguna clave ni cuenta en esta app.

La primera vez descarga unos 54 MB: el reglamento oficial y el texto de todas las cartas. Los renueva solo, con wifi, y avisa si ha cambiado una regla de la que dependía una respuesta.

Con preguntas que no se habían usado para prepararlo acertó unas 7 de cada 10, falló menos de 1 de cada 20 y en el resto dijo que no lo sabía. **No sustituye a un juez**: las respuestas no las ha revisado nadie más.

El dictado es el de Android, dentro de la tablet. Entiende bien los nombres de cartas en español y mal los que se dicen en inglés, así que esos conviene escribirlos.

## Estado

- El contador está completo y ya se usa en una tablet. **El diseño de vidrio, la mesa de dos jugadores, los tres puntos, los dados, el monarca, «A cada rival», el día y la noche y el árbitro solo se han probado en un emulador.**
- El dictado del árbitro se ha probado con una voz sintética, no con personas ni con ruido.
- Todo está descrito en la [especificación](docs/superpowers/specs/2026-12-22-contador-vidas-magic-design.md).
- Está pensada para una Galaxy Tab S10 FE (10,9", horizontal). En otros tamaños se ve, pero no está ajustada.

## Instalarla

Necesita Android 13 o posterior. No está en Google Play: descarga el APK de la [última versión](https://github.com/sebvsnk/contador-magic/releases/latest) y sigue la [guía de instalación](docs/instalar.md).

Para crearlo tú:

1. Instala [Android Studio](https://developer.android.com/studio) con la plataforma Android 37.
2. Abre la carpeta del proyecto en Android Studio y, en su terminal, ejecuta `./gradlew assembleRelease` (en Windows, `.\gradlew assembleRelease`).
3. Copia `app/build/outputs/apk/release/app-release.apk` a la tablet y sigue la [guía de instalación](docs/instalar.md).

El APK se firma con la clave de depuración del ordenador que lo crea. Uno creado por ti no puede actualizar el de la descarga, ni al revés: habría que desinstalar la app, y se pierde la partida.

## Para desarrollar

Kotlin y Jetpack Compose, en un solo módulo:

| Carpeta | Contenido |
| --- | --- |
| [`juego`](app/src/main/java/com/mesamagic/contador/juego) | Reglas, deshacer e historial. No depende de Android |
| [`guardado`](app/src/main/java/com/mesamagic/contador/guardado) | La partida en curso y la anterior |
| [`cartas`](app/src/main/java/com/mesamagic/contador/cartas) | Buscar comandantes en Scryfall y guardar sus ilustraciones |
| [`arbitro`](app/src/main/java/com/mesamagic/contador/arbitro) | Entender la pregunta, reglamento, cartas, dictado y descargas. Sus respuestas están en [`resources/arbitro`](app/src/main/resources/arbitro) |
| [`mesa`](app/src/main/java/com/mesamagic/contador/mesa) | Escena inicial, mesa, nueva partida, historial y hoja del árbitro |
| [`dibujo`](app/src/main/java/com/mesamagic/contador/dibujo) | Vidrieras, dados, iconos y colores |

- `./gradlew testDebugUnitTest` ejecuta las pruebas que no necesitan tablet. Las que usan el reglamento y las cartas de verdad se saltan si no están en `datos/`, como `reglas.txt` y `cartas.json.gz` (el `AtomicCards.json.gz` de MTGJSON).
- Las de pantalla están en [`app/src/androidTest`](app/src/androidTest/java/com/mesamagic/contador). Lánzalas en un emulador, porque **borran la partida guardada** en el aparato donde se ejecutan.

## Licencias y marcas

- Proyecto de aficionados, sin relación con Wizards of the Coast ni aprobado por ellos. Magic: The Gathering es una marca de Wizards of the Coast LLC.
- Las cartas y sus ilustraciones vienen de [Scryfall](https://scryfall.com) mientras se usa la app, que nombra a cada artista. Son de Wizards of the Coast y de sus autores. En este repositorio solo aparecen las de las capturas de la mesa. Las pruebas usan cartas inventadas.
- El árbitro descarga en la tablet el [reglamento de Wizards of the Coast](https://magic.wizards.com/en/rules) y los datos de cartas de [MTGJSON](https://mtgjson.com), con licencia MIT. Ninguno de los dos está en este repositorio: las respuestas son texto propio que cita los números de las reglas.
- Las vidrieras de la escena inicial son imágenes originales, creadas para esta app con inteligencia artificial (Codex, de OpenAI).
- Tipografías [Grenze Gotisch](docs/licencias/OFL-grenze-gotisch.txt) y [Alegreya Sans](docs/licencias/OFL-alegreya-sans.txt), con licencia SIL Open Font License.
- El código no tiene todavía una licencia que permita reutilizarlo.
