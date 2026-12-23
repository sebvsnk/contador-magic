# Contador de vidas de Magic con árbitro: especificación

Fecha: 22 de diciembre de 2026
Estado: **aprobada** el 22 de diciembre de 2026.
Diseño visual aprobado: [maqueta interactiva](https://claude.ai/artifact/HDJkR1zvgxXiZULuoxLW5a), con copia en `docs/maqueta/`.

## 1. Qué es y para qué

Una app Android para la tablet que está en el centro de la mesa. Lleva las vidas y los contadores de 2 a 6 jugadores, y tiene un micrófono para preguntar a una IA qué pasa según las cartas en juego.

El motivo es que **no haya trampas**: ni en las cuentas ni en cómo se aplican los efectos. De ahí salen tres reglas que mandan sobre todo lo demás:

1. **Todo cambio deja rastro**, también los que se deshacen.
2. **El árbitro enseña sus pruebas**: el texto oficial de las cartas y las reglas que ha usado.
3. **El árbitro nunca toca las vidas.** Informa, y la mesa decide.

### Objetivos

- Llevar una partida completa sin papel ni dados, legible desde los seis sitios.
- Que el contador funcione siempre, sin internet.
- Que una duda de reglas se resuelva con una respuesta corta, citada y comprobable.

### Fuera de esta versión

- Publicarla en Google Play, cuentas de usuario o servidor propio.
- Móviles y tablets de otros tamaños. Se verá, pero no se ajusta ni se prueba.
- Dos comandantes a la vez (*partner*), Gigante de Dos Cabezas, cartas por cámara, importar mazos y estadísticas. Ver el apartado 11.

### Lo que la haría un fracaso aunque funcione

- Que el árbitro suene seguro cuando se está inventando algo.
- Que contar vidas sea más lento que con un dado.
- Que un toque accidental estropee la partida sin poder repararla.

## 2. Condiciones

| Tema | Condición |
| --- | --- |
| Aparato | Samsung Galaxy Tab S10 FE: 10,9", 2304 × 1440, 90 Hz, 16:10 |
| Posición | Siempre en horizontal, plana en la mesa, pantalla encendida durante la partida |
| Android | Mínimo 13 (nivel 33), que es donde se puede orientar el dictado hacia nombres concretos. Se compila con el nivel 37, ya instalado en el PC, y se declara para el 35: desde el 36, las tablets ignoran el bloqueo en horizontal |
| Idioma | Todo en español. Las reglas oficiales solo existen en inglés |
| Instalación | Archivo APK copiado a la tablet, sin tienda |
| Internet | Para el árbitro y para las ilustraciones de los comandantes. Contar vidas nunca la necesita ni la espera |

## 3. Enfoques

### Cómo se hace la app

| Opción | A favor | En contra |
| --- | --- | --- |
| **Nativa: Kotlin y Jetpack Compose (elegida)** | Mejor dictado, animaciones y control de la pantalla. Android Studio ya está en tu PC | Solo sirve para Android |
| Página web instalable | Aprovecharía parte de la maqueta | Dictado menos fiable y peor control de la pantalla y de la clave de la IA |
| Flutter | Serviría también para iPhone | Hay que instalar y mantener otra herramienta para algo que no necesitáis |

### Cómo se conecta el árbitro

| Opción | A favor | En contra |
| --- | --- | --- |
| **La tablet habla directamente con Claude (elegida)** | Nada que mantener. Encaja con un uso privado | La clave de pago vive en la tablet |
| Servidor propio en medio | La clave no sale de casa | Hay que montarlo, pagarlo y vigilarlo |
| IA dentro de la tablet | Gratis y sin internet | No es fiable con reglas de Magic |

Si algún día la app sale de vuestro grupo, la segunda opción pasa a ser obligatoria.

## 4. La mesa

### Formatos

| Formato | Vidas | Daño de comandante | Veneno | Radiación | Impuesto |
| --- | --- | --- | --- | --- | --- |
| Commander | 40 | Sí | Sí | Sí | Sí |
| Brawl | 30 (25 si son 2) | No | Sí | No | Sí |
| Estándar, Modern, Pauper | 20 | No | Sí | No | No |
| A tu medida | 30, ajustable | Sí | Sí | Sí | Sí |

Las vidas iniciales se pueden cambiar de 5 en 5 en cualquier formato, con un mínimo de 5. En todos los formatos hay, además, contadores de recursos: ver «Tres puntos».

### Nueva partida

- Cada panel tiene su campo de nombre, opcional, de hasta 16 letras. Sin nombre es «Jugador 1», «Jugador 2»…
- En Commander y Brawl hay un segundo campo, también opcional, para el comandante. Va debajo del nombre, dentro del mismo panel.
- Al escribir el comandante, la columna izquierda enseña los candidatos de Scryfall con su miniatura. Se toca el propio y su nombre pasa al campo. No se elige ninguno por su cuenta, tampoco si solo hay uno.
- Sin elegir carta vale lo escrito, sin ilustración. Si después se cambia el nombre, la ilustración se quita.
- Bajo «Vidas iniciales», **«Ilustraciones: Sí / No»** las quita o las devuelve. Cambia la mesa al momento, también con una partida en curso, y se recuerda.
- Aquí está también el botón **«Ajustes»**, junto a «Volver».

### Ilustración del comandante

Solo en Commander y Brawl, que son los formatos con campo de comandante.

- Llena el panel entero, sin deformar. El nombre y los contadores van encima, en placas de vidrio del color del jugador.
- El encuadre es igual para todas: centrado y con la cara supuesta al 20 % desde arriba. La app no sabe dónde está la cara, así que en algunas queda algo baja.
- El número va en crema con borde de plomo. El aviso «+1» lleva los mismos colores.
- Quien no tiene el turno la ve atenuada con negro al 26 %, no con el color del jugador, que la teñiría.
- El nombre del artista sale en pequeño arriba, en el lado que queda lejos del micrófono.
- Al quedar eliminado vuelve el cristal roto, sin ilustración. Al deshacer, regresa.
- Sin comandante, sin descargar o con las ilustraciones quitadas, se ve el cristal de siempre. Si llega tarde, aparece cuando llega.
- Cada una se descarga una vez y se guarda dentro de la app.
- Reglas de Scryfall: no deformar, no desenfocar, no cambiar el color y nombrar al artista. Lo desenfocado es el vidrio de las placas, solo donde tapan; el resto de la ilustración se ve tal cual.

### Sitios y turnos

- Con tres jugadores o más, los paneles se reparten en dos filas. Los de arriba están girados 180°, y el jugador 1 está abajo a la derecha.
- **Con dos jugadores hay dos mesas**, y las vidas van en el centro de la ilustración:
  - **Vertical**, la de siempre: cada uno ocupa un extremo corto de la tablet, frente a frente, y ve su ilustración casi entera.
  - **De izquierda a derecha**, con la tablet en horizontal: los dos del mismo lado, el jugador 1 a la izquierda y la isla arriba.
  - «Girar la mesa», en los tres puntos de la isla, pasa de una a otra, y la app recuerda la última. En las dos, el jugador 1 está a la izquierda de la tablet.
  - «Nueva partida» y el historial siguen siempre en horizontal.
- El orden de los turnos sigue el sentido del reloj.
- Al crear la partida se toca un panel, fuera de sus campos, para marcar quién empieza. Si no se marca ninguno, **la app lo sortea**.
- La ronda sube cuando el turno vuelve a pasar por el sitio de quien empezó, aunque ese jugador ya esté eliminado.
- Pasar turno se salta a los eliminados.

### La isla

En lugar de una barra de lado a lado, los botones de la mesa van en una placa de vidrio en el centro, alrededor del micrófono, y los paneles llegan hasta los bordes.

- A la izquierda, la ronda, «Deshacer», «Historial» y, si hace falta, el sol o la luna. A la derecha, los dados, «Pasar turno» y tres puntos con «Nueva partida» y, con dos jugadores, «Girar la mesa».
- El turno no se escribe ahí: lo dicen el borde ancho y el nombre en crema de quien lo tiene, con «Su turno» debajo.
- Los avisos de que alguien gana, de que nadie queda en pie y de que no se puede guardar salen en el sitio de la ronda.
- Los toques que caen entre sus botones no llegan a los paneles.

### Contar

- **Tocar** la mitad derecha del panel suma 1 y la izquierda resta 1, siempre vistas desde el sitio del jugador.
- **Mantener pulsado** 0,55 segundos suma o resta 10. Al soltar no se añade otro punto.
- Los toques del mismo jugador en el mismo contador, separados por menos de 2,5 segundos, se guardan como un solo cambio. Que otro jugador toque a la vez no los separa.
- Varias personas pueden tocar a la vez.
- Las vidas pueden bajar de 0. Los demás contadores, no.

### Contadores e iconos

Cada contador tiene su icono, dibujado para la app con el trazo negro de la vidriera. No se usan las imágenes de referencia, porque una es de un banco de imágenes con licencia.

| Contador | Icono | Qué hace |
| --- | --- | --- |
| Veneno | Frasco con calavera | Con 10 se pierde |
| Radiación | Trébol amarillo | Avisa al empezar el turno |
| Impuesto | Corona | Cada toque es un lanzamiento más: +2 de maná |
| Daño de comandante | Espadas cruzadas | Una casilla por rival. **Resta también las vidas**, y al corregirlo las devuelve. Con 21 del mismo se pierde |
| Vidas | Corazón, roto al quedar eliminado | Solo en el historial y en el aviso de eliminado |

- Un contador a 0 se ve atenuado, para que destaquen los que importan.
- Al tocar un contador, el muelle de abajo se cambia por una tira con −, +, su icono, su nombre y «Listo».
- La pantalla de nueva partida enseña la leyenda de los iconos.

### Tres puntos

En la mesa solo están siempre el daño de comandante y el impuesto. Lo demás sale al pulsar los tres puntos del panel de cada jugador.

- El menú tiene tesoros, maná flotante, veneno, radiación, energía, experiencia, pistas, comida y tormenta. Radiación y experiencia solo salen en Commander y «A tu medida».
- Al elegir uno se queda en el panel de ese jugador, empieza en 1 y se abre su tira. El maná empieza en 0.
- Si baja a 0 sigue en pantalla, y el botón «−» pasa a ser «Quitar».
- **Maná flotante:** se apunta por colores (blanco, azul, negro, rojo, verde e incoloro). La ficha enseña el total y un círculo con los colores que hay. «Vaciar» lo deja a 0 de una vez.
- **Al pasar turno, el maná y la tormenta de todos vuelven a 0.** Deshacer el paso de turno los recupera. No se vacían al cambiar de fase, porque la app no sabe en qué fase se está.
- **Todos los elegidos se ven siempre.** Los que no caben en el muelle van en burbujas junto al nombre y, si hace falta, en una cinta encima.
- El menú cabe entero en una sola hoja, también con seis jugadores.
- Poner, quitar y vaciar son cambios como los demás: salen en el historial y se deshacen.
- Las partidas guardadas antes de esto enseñan el veneno y la radiación que ya se habían tocado.

### Moneda y dados

- Un botón con un dado, a la izquierda de «Pasar turno», cambia la isla por: «Cerrar», «Moneda», «Rival al azar» y los dados de 4, 6, 8, 10, 12 y 20 caras. Ningún panel se tapa.
- El resultado sale en grande donde está el micrófono. Con la mesa frente a frente se escribe dos veces, una hacia cada lado.
- Gira algo más de medio segundo. Mientras gira no se puede volver a tirar, para que un doble toque no cuente dos veces. Con las animaciones quitadas sale directamente.
- Tocar el resultado repite la misma tirada. «Cerrar» devuelve la isla y el micrófono.
- **Rival al azar** elige entre quienes siguen en juego sin contar a quien tiene el turno. Se ilumina su panel y los demás se oscurecen. Solo sale si hay dos rivales o más.
- **Cada tirada queda en el historial y no se puede deshacer**, tampoco las repetidas: así nadie tira a escondidas hasta que le salga bien. «Deshacer» se la salta y anula el último cambio de verdad.
- Tirar no empieza la partida: si solo hay tiradas, «Nueva partida» no pide confirmación ni guarda esa como la anterior.

### Monarca, iniciativa, a cada rival y día y noche

Las cuatro cosas salen de los tres puntos y no aparecen en la mesa hasta que alguien las usa.

- **Monarca e iniciativa.** Al elegirla en el menú, la toma ese jugador. Desde entonces, junto al nombre de cada uno hay una corona o una antorcha: encendida la de quien la tiene, y apagada, la de los demás. Tocar una apagada se la pasa a ese jugador.
- Una vez que alguien la tiene, siempre la tiene alguien (reglas 726.3 y 727.3), así que no hay forma de quitarla salvo deshacer.
- Si queda eliminado quien la tenía, pasa sola a quien tiene el turno o, si es quien ha caído, al siguiente que siga en juego (reglas 726.4 y 727.4). Si vuelve a contar, por una corrección o con «Sigue en juego», la recupera: es como si nunca hubiera salido.
- La app no roba la carta, ni entra en la mazmorra, ni sabe si hubo daño de combate: pasar la corona se hace a mano.
- **A cada rival.** Sirve para «cada oponente pierde 3 vidas». Se elige cuánto pierde cada uno, de 1 a 99, y cuánto gana quien lo hace: nada, lo que pierde uno o la suma de todos. Mantener pulsado suma o resta 10. Se abre con lo último que aplicó ese jugador.
- No toca a los eliminados, cuenta como **un solo cambio** al deshacer y enseña el «−3» en cada panel, como los toques.
- **Día y noche.** La primera vez se hace de día. Un sol o una luna en la isla lo cambia con un toque. No cambia solo, porque depende de los hechizos lanzados en cada turno (regla 732.2) y la app no los cuenta. Tampoco se puede quitar: la partida ya siempre tiene uno de los dos.

### Radiación

La regla 729.1 dice que, al empezar su fase principal, quien tenga radiación muele esa cantidad de cartas. Por cada una que no sea tierra pierde 1 vida y quita 1 de radiación.

- Al llegar el turno de alguien con radiación, su casilla y su nombre se encienden en amarillo, y debajo del nombre dice «Muele 3 por radiación».
- Al tocar el nombre, la app pregunta «¿Cuántas no eran tierra?», de 0 a la cantidad de radiación. Aplica las dos restas como **un solo cambio**.
- Es un recordatorio: no bloquea la partida.

### Perder y ganar

- Se elimina a quien tenga 0 vidas o menos, 10 de veneno, o 21 de daño de un mismo comandante si el formato lo cuenta.
- El cristal se rompe, el panel queda gris y debajo del nombre dice «Eliminado» y por qué.
- Al tocar el nombre se puede elegir **«Sigue en juego»**, para cartas como Ángel de platino. Se anula eligiendo «Vuelve a contar».
- Al mantener pulsado el nombre se puede elegir **«Sale de la partida»**, para quien se rinde o pierde por otra causa, como quedarse sin cartas.
- Cuando solo queda uno, la isla dice «Gana» y su nombre, y «Nueva partida» ocupa el sitio de «Pasar turno».
- El cristal se agrieta con el 30 % de las vidas iniciales o menos, y más con el 15 %.

### Historial y deshacer

- Cada cambio guarda jugador, contador, valor anterior, valor nuevo, ronda, turno y hora.
- La lista va por turnos, con lo más nuevo arriba.
- **Deshacer** anula el último cambio de la mesa, sea de quien sea, también un paso de turno. Las tiradas no se deshacen. Se puede repetir hasta el principio de la partida.
- **Deshacer no borra**: el cambio queda tachado en el historial. Así nadie puede deshacer algo a escondidas.
- Los veredictos del árbitro también quedan en el historial y se pueden volver a abrir.
- La partida se guarda tras cada cambio. Si la app se cierra o la tablet se queda sin batería, se retoma donde estaba.
- «Nueva partida» pide confirmación si hay una en curso. La anterior se guarda; en esta versión solo se conserva la última.

## 5. El árbitro

### Paso a paso

1. **Escuchar.** Se toca el micrófono y se habla. Las palabras aparecen mientras se dictan, hasta pulsar «He terminado» o llegar a 60 segundos.
2. **Confirmar.** Se ve la pregunta escrita, que se puede corregir con el teclado, y las cartas reconocidas con su texto oficial. Cada carta se puede cambiar, quitar o añadir.
3. **Veredicto.** Titular, pasos numerados, cómo responder o cortarlo, y reglas citadas.
4. **Después.** «Otra pregunta», «Leer en voz alta», «Girar al otro lado» o «Volver a la mesa».

Mientras el árbitro trabaja, los cristales del rosetón se encienden uno a uno y se lee lo que está haciendo de verdad: «Buscando las cartas», «Leyendo la regla 603.3». Siempre hay un botón para cancelar.

En la primera pantalla hay también **«Escribir»**, por si hay ruido o falla el dictado.

### Reconocer las cartas

Comprobado con la base de cartas Scryfall:

- «Sangre exquisita», «Anillo solar» y «Estudio ristico» se encuentran.
- «Sangre esquisita», con una letra mal, **no** se encuentra.
- «Vito» a secas tampoco, porque hay varias cartas.

El dictado producirá justo esos fallos, así que no basta con buscar lo que se oyó. Se hace así:

1. Claude lee la frase y propone, para cada carta mencionada, hasta tres nombres oficiales en inglés.
2. La app busca esos nombres en Scryfall. Los nombres en inglés probados se encontraron.
3. Se muestra la carta en español si existe esa versión. Si no, en inglés.
4. Si hay duda entre varias, la mesa elige. Si no aparece ninguna, se dice «No la encuentro» y se ofrece buscarla a mano por parte del nombre, en español o en inglés. Es también la salida para cartas tan nuevas que Claude no las conozca.

**Ninguna carta llega al veredicto sin su texto oficial.** Al dictado se le pasan además los nombres de los comandantes y de las cartas ya usadas en la partida, para que acierte más.

### De dónde saca las reglas

La app lleva dentro el reglamento oficial completo (edición del 6 de noviembre de 2026, unas 3.180 reglas numeradas) con un buscador. Enviarlo entero en cada pregunta sería lento y caro, así que Claude dispone de tres herramientas:

| Herramienta | Qué hace |
| --- | --- |
| `buscar_reglas` | Busca por palabras y devuelve números y extractos |
| `leer_regla` | Devuelve el texto exacto de una regla y sus apartados |
| `buscar_carta` | Trae el texto oficial y las aclaraciones de una carta |

Recibe también el formato, la ronda, de quién es el turno y los contadores de todos. Los nombres se envían como «Jugador 1», «Jugador 2».

### Cómo se evita que se invente cosas

La seguridad del veredicto la decide **la app**, no la IA:

| Nivel | Cuándo | Cómo se ve |
| --- | --- | --- |
| **Seguro** | Todas las cartas están verificadas, se cita al menos una regla, todas las citadas existen y se han leído en esta consulta, y Claude no declara dudas | Fondo dorado |
| **Dudoso** | Falla algo de lo anterior | Fondo claro: «Decididlo entre todos» y el motivo |
| **Falta información** | Depende de algo que no se ha dicho | Una pregunta concreta y el micrófono. La respuesta sigue la misma consulta |

- Una regla citada que no exista en el reglamento se elimina y el veredicto baja a «Dudoso».
- Al tocar una regla se ve su **texto oficial en inglés**, sacado del reglamento guardado, junto a la explicación en español.
- El árbitro no propone jugadas ni dice quién va ganando. Solo reglas.

### Conexión con Claude

- Modelo: **Claude Opus 5.6** (`claude-opus-5-6`), tanto para reconocer cartas (esfuerzo bajo) como para el veredicto (esfuerzo medio).
- Respuesta con formato fijo y herramientas estrictas, para que la app la pueda leer siempre. Las herramientas y el formato fijo se pueden usar a la vez.
- La conversación solo crece: no se modifica lo ya enviado, porque este modelo lo rechaza.
- Si el modelo se niega a responder por seguridad, se activa el modelo de reserva que ofrece Anthropic. Si tampoco responde, se dice.
- Como mucho 8 rondas de herramientas y 90 segundos por pregunta. Se puede cancelar en cualquier momento.

### Coste

| Concepto | Valor |
| --- | --- |
| Precio del modelo | 4 $ por millón de tokens de entrada, 20 $ por millón de salida |
| **Estimación** por pregunta | Entre 5 y 20 centavos de dólar, **sin medir** |

- La app muestra lo gastado en la partida y en total, calculado con el consumo real.
- El límite de gasto mensual se pone en la consola de Anthropic. Es la protección que de verdad cuenta.
- Hace falta una cuenta en esa consola, distinta de la de claude.ai, con saldo.

### Clave y privacidad

- La clave la creas y la escribes **tú** en Ajustes. Se guarda cifrada con el almacén seguro de Android y fuera de las copias de seguridad. Nunca va dentro del APK.
- **A Anthropic** llegan la pregunta escrita, las cartas y los contadores. Con este modelo se conservan 30 días. No llegan el audio ni los nombres.
- **A Scryfall** llegan nombres de cartas y lo que se escribe como comandante. Nunca los nombres de los jugadores.
- **El audio** se procesa en la tablet si admite dictado en español sin conexión. Si no, lo procesa el servicio de voz de Android, y la app lo avisa la primera vez.

## 6. Cuando algo falla

| Situación | Qué hace la app |
| --- | --- |
| Sin internet | El contador sigue igual. El micrófono explica que el árbitro necesita conexión |
| Sin internet al escribir el comandante | Lo dice donde irían los candidatos. Se puede empezar igualmente |
| La ilustración no se descarga | Se ve el cristal de siempre y se reintenta cada 30 segundos mientras la mesa está abierta |
| Sin clave, o clave rechazada | Lleva a Ajustes con una frase clara |
| Sin saldo o límite alcanzado | Lo dice tal cual, sin reintentar |
| No se concede el micrófono | Abre directamente «Escribir» |
| No se entiende nada | «No te he oído bien», con repetir y escribir |
| Scryfall no responde | Un reintento. Después usa las cartas ya guardadas; si faltan, el veredicto no puede ser «Seguro» |
| La respuesta llega cortada o con mal formato | Un reintento automático. Después, mensaje y botón de repetir |
| Más de 90 segundos | Se cancela, conservando la pregunta |

Scryfall admite 2 búsquedas por segundo. La app las espacia y guarda cada carta para no volver a pedirla.

## 7. Aspecto y movimiento

La referencia exacta es `docs/maqueta/Main.dc.html`: colores, formas de cada vidriera, iconos, grietas, geometría y tiempos. La de las ilustraciones es la versión 2 de [su maqueta](https://claude.ai/artifact/8uuC4iv7v9zvy77EQ1ztHS); no se copia aquí porque contiene ilustraciones con derechos. La de la mesa de ahora, con el vidrio líquido, son los tableros 13 y 15 a 18 de [esta otra](https://claude.ai/artifact/VdzH24aVM3JqJzYdpXbYsx).

- **Vidrio líquido.** El muelle, el nombre, las burbujas, los signos y la isla son placas que desenfocan lo que tienen detrás, lo doblan en el canto y lo tiñen con el color del jugador. Los contadores van encima en oscuro, para que se lean sobre cualquier ilustración.
- No se desenfoca la pantalla en cada fotograma: cada panel guarda una copia pequeña de su fondo, que solo se rehace cuando cambia, y las placas la leen al dibujarse.

- La maqueta mide 1280 × 800, y 800 × 1280 con dos jugadores. En la app, una unidad es el ancho de la pantalla dividido entre 1280. Las casillas más estrechas miden 40 unidades, unos 7 mm en esta tablet.
- Tipografías: Grenze Gotisch para números y títulos, Alegreya Sans para el resto. Van dentro de la app.

| Momento | Movimiento | Duración |
| --- | --- | --- |
| Cambia un número | Se desplaza y se asienta | 0,34 s |
| Ganar vida | Un destello cruza el cristal | 0,62 s |
| Entrar en peligro | La grieta se dibuja | 0,42 s |
| Quedar eliminado | El cristal estalla y cae | 0,62 s |
| Abrir el árbitro | Se abre desde el micrófono | 0,52 s |
| Cerrar el árbitro | Vuelve al micrófono | 0,28 s |
| Veredicto | Aparece paso a paso | 0,22 s por paso |
| Nueva partida | Los cristales se encienden uno a uno | 0,48 s por panel |
| Llega una ilustración | Aparece sobre el cristal | 0,5 s |

Ninguna animación bloquea los toques. Si la tablet tiene las animaciones desactivadas, no se reproducen.

## 8. Cómo se construye por dentro

| Pieza | Responsabilidad | Depende de |
| --- | --- | --- |
| `juego` | Formatos, cambios y cálculo del estado. Sin pantalla ni Android | Nada |
| `guardado` | Partida, cartas y consultas en la tablet | `juego` |
| `mesa` | Pantallas de mesa, nueva partida e historial | `juego`, `guardado`, `cartas` |
| `voz` | Dictado y lectura en voz alta | Android |
| `cartas` | Buscar en Scryfall, y descargar y recordar ilustraciones | `juego` |
| `reglas` | Reglamento y buscador | Nada |
| `arbitro` | Pasos de la consulta, herramientas y nivel de seguridad | `voz`, `cartas`, `reglas`, `juego` |
| `ajustes` | Clave, gasto y edición del reglamento | `guardado` |

- **El estado se calcula siempre a partir de la lista de cambios.** Deshacer es un cambio más, que anula otro anterior. Así el historial y los números no pueden contradecirse.
- `juego`, `reglas` y la decisión del nivel de seguridad se prueban sin tablet ni internet.
- Claude se usa con la librería oficial de Anthropic para Java (3.27.0). Pide Java 8 o superior y trae la configuración para reducir el tamaño de la app, pero su documentación **no promete Android**. Es lo primero que se comprobará del árbitro. Si no funciona, se harán las mismas llamadas por internet sin la librería.

## 9. Orden de trabajo

1. **Contador completo.** Ya se puede jugar con él, sin internet. Incluye crear un repositorio git local en `APP ANDROID` y un emulador de tablet, porque en el PC solo hay uno de móvil.
2. **Prueba corta del árbitro**: librería en Android, dictado en vuestra tablet, coste y espera reales. Si algo no convence, se decide antes de seguir.
3. **Árbitro completo.**
4. **Ajuste en una partida real** con vuestro grupo.

## 10. Cómo sabremos que está bien

**Contador**

- Una partida de Commander de 6 jugadores se lleva entera sin papel.
- Un cambio de vida se ve al instante, y 6 personas pueden tocar a la vez sin perder toques.
- Cerrar la app a la fuerza no pierde ningún cambio.
- Las reglas de los apartados anteriores tienen pruebas automáticas: eliminaciones, turnos, rondas, deshacer, agrupación de toques y radiación.

**Árbitro**

- Se prepara una lista de **20 preguntas con respuesta conocida**, incluidas situaciones reales vuestras. La primera es el bucle de Sangre exquisita y Vito.
- Se acepta con al menos 18 correctas y **ninguna incorrecta marcada como «Seguro»**.
- La lista cuesta dinero cada vez que se pasa. Se pedirá permiso antes, con el coste estimado.
- Se dicta en la mesa, con ruido, y se anota cuántas cartas reconoce.

## 11. Mejoras propuestas para después

Por orden de utilidad para vuestro grupo:

1. **Dos comandantes por jugador**, con su daño por separado.
2. **Mazos guardados** por jugador: el árbitro reconocería mejor las cartas. Ya tienes el de Y'shtola en texto.
3. **Foto de la carta** en lugar de decir su nombre.
4. **Estadísticas**: quién gana, con qué mazo y cuánto duran las partidas.
5. **Reloj por turno**, opcional.

## 12. Decisiones que he tomado yo

No están en la maqueta o no las hemos hablado. Dime si cambiarías alguna:

1. Deshacer deja el cambio tachado en vez de borrarlo.
2. La app sortea quién empieza, o se elige tocando un panel.
3. «Sigue en juego» y «Sale de la partida» para casos especiales.
4. El aviso de radiación también hace las restas.
5. Los veredictos quedan en el historial.
6. La pregunta se puede corregir o escribir a mano.
7. El árbitro nunca cambia las vidas.
8. El nombre del comandante es opcional y se escribe al crear la partida, en Commander y Brawl.
9. *Partner* queda fuera de esta versión.
10. El botón de Ajustes va en «Nueva partida».
11. El árbitro se da por bueno con 18 aciertos de 20 y ningún error marcado como «Seguro».

Sobre las ilustraciones, aprobado el 22 de diciembre de 2026: cómo se elige la carta, el encuadre igual para todas, el permiso de internet y el ajuste para quitarlas. No se puede elegir entre las distintas versiones de una carta.

Sobre la mesa vertical y los tres puntos, aprobado el 22 de diciembre de 2026: la lista de contadores, que cada jugador elija los suyos, que el maná y la tormenta se vacíen al pasar turno y que «Nueva partida» siga en horizontal. Ese mismo día la persona pidió las vidas en el centro y, con la tablet en horizontal, los dos jugadores de izquierda a derecha en vez de frente a frente. Sin haberlo hablado: que se cambie de una mesa a otra con un botón, que radiación y experiencia no salgan en los formatos donde esas cartas no se juegan y que, sin ilustración, el cristal sea el de siempre más grande.

Sobre el vidrio líquido, aprobado el 23 de diciembre de 2026 con la maqueta y con color. Cambia respecto a ella: al quedar eliminado se mantiene el cristal roto, y no la ilustración en gris, y vuelve el nombre del artista. Las dos cosas las piden las reglas de Scryfall.

Sobre el monarca, la iniciativa, «A cada rival» y el día y la noche, aprobado el 23 de diciembre de 2026 con la maqueta. Sin haberlo hablado: que quien vuelve a contar recupere la corona, que mantener pulsado sume 10 en «A cada rival», su límite de 99 y que todo esto salga en todos los formatos.

## 13. Lo que no está comprobado

- Dictado en español sin conexión en vuestra tablet.
- Librería de Anthropic dentro de Android.
- Coste, espera y acierto reales del árbitro.
- Fluidez de las animaciones y del vidrio en la tablet, también con seis ilustraciones. En el emulador, pasar turno cuesta lo mismo que antes del vidrio.
- Que los números se lean sobre las ilustraciones, y los contadores sobre el vidrio, desde los seis sitios.
- Versión de Android que tiene instalada.

## Fuentes

- Reglamento oficial de Magic, 6 de noviembre de 2026: reglas 104, 704.5, 729.1 y 903.
- [Ficha de la tablet, Samsung](https://www.samsung.com/us/support/answer/ANS10005059/)
- [Límites de uso de Scryfall](https://scryfall.com/docs/api/rate-limits)
- [Dictado en Android](https://developer.android.com/reference/android/speech/SpeechRecognizer) y [cambios del nivel 33](https://developer.android.com/sdk/api_diff/33/changes/android.speech.RecognizerIntent)
- [Claude Opus 5.6](https://platform.claude.com/docs/en/models/opus-5-6/overview) y [librería para Java](https://platform.claude.com/docs/en/cli-sdks-libraries/sdks/java)
