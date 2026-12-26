# Contador de vidas de Magic con árbitro: especificación

Fecha: 22 de diciembre de 2026
Estado: **aprobada** el 22 de diciembre de 2026.
Diseño visual aprobado: [maqueta interactiva](https://claude.ai/artifact/HDJkR1zvgxXiZULuoxLW5a), con copia en `docs/maqueta/`.

## 1. Qué es y para qué

Una app Android para la tablet que está en el centro de la mesa. Lleva las vidas y los contadores de 2 a 6 jugadores, y tiene un micrófono para preguntar qué pasa según las reglas y las cartas en juego.

El motivo es que **no haya trampas**: ni en las cuentas ni en cómo se aplican los efectos. De ahí salen tres reglas que mandan sobre todo lo demás:

1. **Todo cambio deja rastro**, también los que se deshacen.
2. **El árbitro enseña sus pruebas**: el texto oficial de las cartas y las reglas que ha usado.
3. **El árbitro nunca toca las vidas.** Informa, y la mesa decide.

### Objetivos

- Llevar una partida completa sin papel ni dados, legible desde los seis sitios.
- Que el contador funcione siempre, sin internet. El árbitro también, después de descargar una vez el reglamento y las cartas.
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
| Internet | Para descargar y actualizar el reglamento y las cartas del árbitro, y para las ilustraciones de los comandantes. Contar vidas nunca la necesita ni la espera |

## 3. Enfoques

### Cómo se hace la app

| Opción | A favor | En contra |
| --- | --- | --- |
| **Nativa: Kotlin y Jetpack Compose (elegida)** | Mejor dictado, animaciones y control de la pantalla. Android Studio ya está en tu PC | Solo sirve para Android |
| Página web instalable | Aprovecharía parte de la maqueta | Dictado menos fiable y peor control de la pantalla |
| Flutter | Serviría también para iPhone | Hay que instalar y mantener otra herramienta para algo que no necesitáis |

### Cómo contesta el árbitro

| Opción | A favor | En contra |
| --- | --- | --- |
| **Motor propio en la tablet, sin IA (elegida)** | Gratis, sin clave y sin internet. Lo que dice está escrito y revisado de antemano, o sale del texto de las cartas | No razona: lo que no está previsto se queda sin respuesta |
| La tablet habla con una IA de pago | Entiende casi cualquier pregunta | Clave de pago en la tablet, gasto por pregunta, internet y riesgo de que se invente algo |
| IA dentro de la tablet | Gratis y sin internet | No es fiable con reglas de Magic |

La primera versión de esta especificación elegía la segunda. Se cambió el 23 de diciembre de 2026, antes de construirla.

## 4. La mesa

### Formatos

| Formato | Vidas | Daño de comandante | Veneno | Radiación | Impuesto |
| --- | --- | --- | --- | --- | --- |
| Commander | 40 | Sí | Sí | Sí | Sí |
| Brawl | 30 (25 si son 2) | No | Sí | No | Sí |
| Estándar, Modern, Pauper | 20 | No | Sí | No | No |
| A tu medida | 30, ajustable | Sí | Sí | Sí | Sí |

Las vidas iniciales se pueden cambiar de 5 en 5 en cualquier formato, con un mínimo de 5. En todos los formatos hay, además, contadores de recursos: ver «Tres puntos».

### Escena inicial

- Sale cada vez que se abre la app: un rosetón de vidriera que llena la pantalla y, en su centro, el botón **«Empezar»**, que lleva a «Nueva partida».
- Con una partida a medias sale también **«Seguir la partida»**, que va directo a la mesa. «Empezar» no la pierde: en «Nueva partida» está «Volver».
- Si Android cierra la app por falta de memoria a media partida, al volver sale la mesa, no esta escena.
- Son cinco rosetones: dragones, serpientes de mar, bosque, grifos y cuervos. Giran sin parar mientras se acercan, y cada 9 segundos uno da paso al siguiente. No tienen arriba ni abajo, así que se ven bien desde cualquier lado de la mesa.
- Al tocar un botón se pasa a través del rosetón. La mesa se prepara después, a oscuras, para que la escena no se quede congelada al tocar. Con las animaciones de Android quitadas, sale solo el primero, quieto.
- Las imágenes se han creado para esta app con la inteligencia artificial de Codex, y van dentro del APK: se ven sin internet.

### Nueva partida

- Cada panel tiene su campo de nombre, opcional, de hasta 16 letras. Sin nombre es «Jugador 1», «Jugador 2»…
- En Commander y Brawl hay un segundo campo, también opcional, para el comandante. Va debajo del nombre, dentro del mismo panel.
- Al escribir el comandante, la columna izquierda enseña los candidatos de Scryfall con su miniatura. Se toca el propio y su nombre pasa al campo. No se elige ninguno por su cuenta, tampoco si solo hay uno.
- Una **X** en el campo del comandante borra el nombre y su ilustración. Solo sale si hay algo escrito.
- **Mazos guardados.** Cada comandante de la lista tiene una estrella, también los que salen al escribir. Al tocarla, su mazo queda guardado, y al tocar cualquier campo de comandante sale el primero, por orden alfabético. Otro toque en la estrella lo quita. Mientras la lista está abierta nada cambia de sitio, y así se puede corregir un toque sin querer. Se guardan aparte: ni cambian al empezar partidas ni hay límite.
- Al tocar el campo, antes de escribir, salen los mazos guardados y, debajo, los 12 últimos comandantes jugados, dos por fila y con su ilustración. Uno se pone con un toque, también si ya había otro. Se apuntan al empezar cada partida, y la primera vez salen de las dos partidas guardadas.
- Sin elegir carta vale lo escrito, sin ilustración. Si después se cambia el nombre, la ilustración se quita.
- Bajo «Vidas iniciales», **«Ilustraciones: Sí / No»** las quita o las devuelve. Cambia la mesa al momento, también con una partida en curso, y se recuerda.
- Aquí está también el botón **«Ajustes»**, junto a «Volver».

### Ilustración del comandante

Solo en Commander y Brawl, que son los formatos con campo de comandante.

- Llena el panel entero, sin deformar. El nombre y los contadores van encima, en placas de vidrio del color del jugador.
- El encuadre es igual para todas: centrado y con la cara supuesta al 20 % desde arriba. La app no sabe dónde está la cara, así que en algunas queda algo baja.
- El número va en crema con borde de plomo. El aviso «+1» lleva los mismos colores.
- Todas se ven a plena luz. Solo se atenúan, con negro, la de quien ha caído y las de quienes no han salido en un sorteo.
- El nombre del artista sale en pequeño arriba, en el lado que queda lejos del micrófono.
- Al quedar eliminado vuelve el cristal roto, sin ilustración. Al deshacer, regresa.
- Sin comandante, sin descargar o con las ilustraciones quitadas, se ve el cristal de siempre. Si llega tarde, aparece cuando llega.
- Cada una se descarga una vez y se guarda dentro de la app.
- Reglas de Scryfall: no deformar, no desenfocar, no cambiar el color y nombrar al artista. Lo desenfocado es el vidrio de las placas, solo donde tapan; el resto de la ilustración se ve tal cual.

### Sitios

- **Con tres jugadores o más**, los paneles se reparten en dos filas, con el jugador 1 abajo a la derecha. También hay tres mesas:
  - **Enfrentados**, la de siempre: los de arriba están girados 180°.
  - **Todos hacia abajo:** nadie está girado y cada uno sigue en su mismo lugar. La isla va arriba del todo, porque en el centro taparía los contadores de la fila de arriba. Esa fila es más alta en lo que ocupa la isla, y las vidas se ven igual de grandes en las dos, algo más pequeñas que con los paneles enfrentados.
  - **De izquierda a derecha:** todos en una sola fila, del derecho y por orden, el jugador 1 a la izquierda. Los paneles son altos y estrechos. Las vidas acaban todas a la misma altura, los signos van debajo y el muelle crece hacia arriba, con todos los contadores en filas. Desde cuatro jugadores, las hojas que en los demás paneles son una tira van en varias filas. «Nueva partida» pone también los sitios en fila, para que cada uno rellene lo suyo en el lugar en el que va a estar.
  - Con tres o seis jugadores en dos filas hacia abajo, el dado se para encima del panel de arriba en el centro. Mientras los dados están abiertos, sus vidas bajan y se hacen más pequeñas, y si tiene contadores entre − y +, esperan a que se cierren.
- **Con dos jugadores hay dos mesas**, y las vidas van en el centro de la ilustración:
  - **Vertical**, la de siempre: cada uno ocupa un extremo corto de la tablet, frente a frente, y ve su ilustración casi entera.
  - **De izquierda a derecha**, con la tablet en horizontal: los dos del mismo lado, el jugador 1 a la izquierda y la isla arriba.
  - En las dos, el jugador 1 está a la izquierda de la tablet.
  - «Nueva partida» y el historial siguen siempre en horizontal.
- **«Girar la mesa»**, un botón de la isla junto al micrófono, pasa de una mesa a la siguiente: con tres o más, enfrentados, todos hacia abajo y de izquierda a derecha. Dibuja cómo quedará. La app recuerda la última de dos jugadores y, aparte, la última de tres o más. Estuvo en los tres puntos, pero allí no se encontraba. Girar la tablet no cambia la mesa: tumbada, el sensor se confunde.
- Al crear la partida se toca un panel, fuera de sus campos, para marcar quién empieza. Si no se marca ninguno, **la app lo sortea**. En la mesa sale con el nombre en crema y «Empieza» debajo, hasta el primer cambio.
- **La app no lleva los turnos ni las rondas.** Al principio los llevaba, con un botón «Pasar turno». Se quitó porque en una mesa de verdad nadie lo pulsa, y en cuanto alguien se olvida todo lo que depende de él está mal.
- Las partidas guardadas con turnos se abren igual y con los mismos números. Los turnos no salen en el historial, y «Deshacer» se los salta.

### La isla

En lugar de una barra de lado a lado, los botones de la mesa van en una placa de vidrio en el centro, alrededor del micrófono, y los paneles llegan hasta los bordes. Cuando todos miran hacia el mismo lado, va arriba.

- A la izquierda, «Deshacer», «Historial» y «Girar la mesa». A la derecha, el sol o la luna si hace falta, los dados y tres puntos con «Nueva partida».
- Es corta, para tapar poco. Se alarga con los tres puntos y cuando hay algo que decir: que alguien gana, que nadie queda en pie o que no se puede guardar.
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
| Radiación | Trébol amarillo | Al abrirlo, ofrece moler y hace las restas |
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
- **La tormenta vuelve a 0 de un toque:** con su tira abierta, la placa del nombre ofrece «Poner a 0». Ni ella ni el maná se vacían solos, porque la app no sabe cuándo acaba un turno.
- **Todos los elegidos se ven siempre.** Los que no caben en el muelle van en burbujas junto al nombre y, si hace falta, en una cinta encima.
- El nombre va centrado en su placa y los contadores, en el muelle, según cuántos haya. Los tres puntos siguen a la derecha: si no caben en el centro, los contadores se quedan pegados a ellos.
- El menú cabe entero en una sola hoja, también con seis jugadores.
- Poner, quitar y vaciar son cambios como los demás: salen en el historial y se deshacen.
- Las partidas guardadas antes de esto enseñan el veneno y la radiación que ya se habían tocado.

### Moneda y dados

- Un botón con un dado, a la derecha del micrófono, cambia la isla por: «Cerrar», «Moneda», «Jugador al azar» y los dados de 4, 6, 8, 10, 12 y 20 caras. Ningún panel se tapa.
- **Los dados son cuerpos de vidrio en 3D**, de color amatista, que no es el de ningún jugador: la app no sabe quién tira. Entran por el borde de abajo, ruedan por encima de los paneles botando y se paran donde está el micrófono. La moneda salta en el centro y da vueltas en el aire. Los dibuja la app, sin vídeos ni descargas.
- El número se sortea y se apunta al tocar; el dado solo acaba en él. Las caras opuestas suman siempre lo mismo, como en un dado de verdad. El de 4 se lee en la punta de arriba, y el 6 y el 9 llevan una raya debajo.
- Al pararse, el resultado sale además en una placa. Con la mesa frente a frente son dos, una hacia cada lado, y ninguna tapa las vidas. Si todos miran hacia el mismo lado, el resultado y quien sale se escriben una sola vez.
- Rueda algo más de un segundo, y la moneda, uno. Mientras tanto se puede seguir contando, pero no volver a tirar, para que un doble toque no cuente dos veces. Con las animaciones quitadas sale directamente.
- Tocar el resultado repite la misma tirada. «Cerrar» devuelve la isla y el micrófono.
- **Jugador al azar** elige entre todos los que siguen en juego. Si una carta pide un rival y sale quien la jugó, se toca el resultado para repetir. Se ilumina su panel y los demás se oscurecen. El sorteo dura algo más de medio segundo. Solo está con tres jugadores o más: entre dos basta la moneda.
- **Cada tirada queda en el historial y no se puede deshacer**, tampoco las repetidas: así nadie tira a escondidas hasta que le salga bien. «Deshacer» se la salta y anula el último cambio de verdad.
- Tirar no empieza la partida: si solo hay tiradas, «Nueva partida» no pide confirmación ni guarda esa como la anterior.

### Monarca, iniciativa, a cada rival y día y noche

Las cuatro cosas salen de los tres puntos y no aparecen en la mesa hasta que alguien las usa.

- **Monarca e iniciativa.** Al elegirla en el menú, la toma ese jugador. Desde entonces, junto al nombre de cada uno hay una corona o una antorcha: encendida la de quien la tiene, y apagada, la de los demás. Tocar una apagada se la pasa a ese jugador.
- Una vez que alguien la tiene, siempre la tiene alguien (reglas 726.3 y 727.3), así que no hay forma de quitarla salvo deshacer.
- Si queda eliminado quien la tenía, las reglas 726.4 y 727.4 se la dan a quien tenga el turno. La app no sabe de quién es, así que queda apagada en todos los paneles hasta que esa persona toque la suya. Si quien cayó vuelve a contar, por una corrección o con «Sigue en juego», la recupera: es como si nunca hubiera salido.
- La app no roba la carta, ni entra en la mazmorra, ni sabe si hubo daño de combate: pasar la corona se hace a mano.
- **A cada rival.** Sirve para «cada oponente pierde 3 vidas». Se elige cuánto pierde cada uno, de 1 a 99, y cuánto gana quien lo hace: nada, lo que pierde uno o la suma de todos. Mantener pulsado suma o resta 10. Se abre con lo último que aplicó ese jugador.
- No toca a los eliminados, cuenta como **un solo cambio** al deshacer y enseña el «−3» en cada panel, como los toques.
- **Día y noche.** La primera vez se hace de día. Un sol o una luna en la isla lo cambia con un toque. No cambia solo, porque depende de los hechizos lanzados en cada turno (regla 732.2) y la app no los cuenta. Tampoco se puede quitar: la partida ya siempre tiene uno de los dos.

### Radiación

La regla 729.1 dice que, al empezar su fase principal, quien tenga radiación muele esa cantidad de cartas. Por cada una que no sea tierra pierde 1 vida y quita 1 de radiación.

- La app no avisa sola, porque no sabe cuándo empieza el turno de nadie. Al abrir su contador de radiación, la placa del nombre se enciende en amarillo y dice «Muele 3 por radiación».
- Al tocarla, la app pregunta «¿Cuántas no eran tierra?», de 0 a la cantidad de radiación. Aplica las dos restas como **un solo cambio**.
- Si todas eran tierras, no cambia nada y no se apunta.

### Perder y ganar

- Con 0 vidas o menos, 10 de veneno, o 21 de daño de un mismo comandante si el formato lo cuenta, **la app pregunta antes de eliminar**. La placa del nombre dice «¿Sigue en juego?» y donde estaban los contadores salen «Sigue en juego», para cartas como Ángel de platino, y «Ha perdido».
- Hasta que se contesta, esa persona sigue contando como en juego. Si tiene algo abierto, la pregunta espera a que lo cierre, y se pueden corregir las vidas sin contestar.
- Lo contestado se olvida si se recupera, y si vuelve a caer se pregunta otra vez. Se puede deshacer y queda en el historial.
- Al contestar «Ha perdido», el cristal se rompe, el panel queda gris y debajo del nombre dice «Eliminado» y por qué.
- Al tocar después el nombre se puede cambiar la respuesta.
- Al mantener pulsado el nombre se puede elegir **«Sale de la partida»**, para quien se rinde o pierde por otra causa, como quedarse sin cartas.
- **Victoria.** Al quedar uno solo, de detrás de sus vidas sale una luz dorada, encima se lee «Victoria» y saltan cristales de los colores de todos por la mesa, que caen hacia esa persona. Después vuelven sus vidas y le queda el marco dorado. Al abrir una partida ya ganada no se repite. Si caen los dos últimos a la vez, no gana nadie hasta que contesten los dos.
- Cuando solo queda uno, la isla dice «Gana» y su nombre, y «Nueva partida» sale en dorado junto a los dados.
- El cristal se agrieta con el 30 % de las vidas iniciales o menos, y más con el 15 %.

### Historial y deshacer

- Cada cambio guarda jugador, contador, valor anterior, valor nuevo y hora.
- La lista va con lo más nuevo arriba.
- **Deshacer** anula el último cambio de la mesa, sea de quien sea. Las tiradas no se deshacen. Se puede repetir hasta el principio de la partida.
- **Deshacer no borra**: el cambio queda tachado en el historial. Así nadie puede deshacer algo a escondidas.
- La partida se guarda tras cada cambio. Si la app se cierra o la tablet se queda sin batería, se retoma donde estaba.
- «Nueva partida» pide confirmación si hay una en curso. La anterior se guarda; en esta versión solo se conserva la última.

## 5. El árbitro

### Paso a paso

1. **Preparar.** La primera vez pide permiso para descargar unos 54 MB: el reglamento y el texto de todas las cartas. Se puede dejar para después: las respuestas revisadas funcionan sin descargar nada.
2. **Escuchar.** Se toca el micrófono y se habla. Las palabras aparecen mientras se dictan y, debajo, lo que se va entendiendo. Acaba al pulsar «He terminado» o tras unos segundos de silencio. También se puede escribir.
3. **Respuesta.** Titular, pasos numerados, las cartas con su texto y las reglas en las que se basa. Al tocar una regla sale su texto oficial, en inglés.
4. **Corregir.** Al tocar una carta mal entendida salen las otras posibles y «No es una carta». Si algo sonaba a carta, se proponen las que más se parecen.
5. **Después.** «Otra pregunta», «Leer en voz alta», «Girar al otro lado» o «Volver a la mesa».

### Tres clases de respuesta

| Etiqueta | Qué es | Cómo se ve |
| --- | --- | --- |
| **Respuesta revisada** | Escrita de antemano en español, leyendo las reglas que cita. Hay unas 220, más 16 combinaciones de cartas conocidas | Etiqueta dorada, hoja clara |
| **Según las cartas** | La app compara el texto oficial de las cartas: si una puede contrarrestar, hacer objetivo, destruir, matar o bloquear a la otra, cuándo se lanza, si es legal o si cabe en un mazo. Con una carta sola, enseña lo que dice | Etiqueta azul, hoja clara |
| **Sin respuesta segura** | Nada de lo anterior encaja con holgura | Hoja oscura, «No me lo invento», con las cartas, reglas que pueden ayudar y preguntas parecidas |

- Siempre se enseña **a qué pregunta se está contestando**, para que se note si se ha entendido otra cosa.
- Si la pregunta trae una mecánica que la respuesta no trata, no se da esa respuesta.
- Con dos cartas en la pregunta, una regla general no se da como respuesta: solo se ofrece.
- El árbitro no propone jugadas ni dice quién va ganando. Solo reglas.

### Cómo entiende la pregunta

1. **Cartas.** Busca nombres en español y en inglés, enteros o cortos («Vito»), por cómo suenan: «sangre esquisita» y «elfos de Llano bar» se entienden. Los comandantes de la mesa ganan a los demás. Un nombre que también es una palabra corriente solo cuenta si se anuncia: «lanzo un Relámpago».
2. **Ideas.** Un léxico propio pasa las formas de decirlo en español a conceptos del reglamento.
3. **Respuesta.** Prueba, en este orden, las combinaciones conocidas, las comprobaciones entre cartas, las respuestas revisadas y el texto de la carta.

### De dónde salen los datos

| Qué | Fuente | Se renueva |
| --- | --- | --- |
| Reglamento, en inglés | El archivo que enlaza la página oficial de reglas | Se mira cada semana, con wifi |
| Cartas: textos en español e inglés, aclaraciones y legalidad | [MTGJSON](https://mtgjson.com), licencia MIT | Al cambiar el reglamento o cada 30 días, con wifi |

- También hay un botón «Actualizar». Una descarga a medias no toca lo que ya había.
- Cada respuesta revisada guarda una huella del texto de sus reglas. Si una regla cambia, la respuesta sale como **«Por revisar»** y dice cuál ha cambiado. Si solo ha cambiado de número, se enseña el nuevo.
- Las respuestas nuevas llegan con versiones nuevas de la app.

### Dictado y privacidad

- Se usa el dictado de Android **dentro de la tablet**. Si falta el español, se ofrece descargarlo.
- El audio solo sale de la tablet si la persona elige «Dictar con internet», que lo explica antes. Se puede cambiar después.
- Las preguntas no se guardan ni se envían a ningún sitio.
- El dictado en español no entiende bien los nombres en inglés. Se proponen cartas por cómo suena lo oído y, si no, se escribe o se dice en español.

## 6. Cuando algo falla

| Situación | Qué hace la app |
| --- | --- |
| Sin internet | El contador y el árbitro siguen igual. Solo no se puede descargar ni actualizar |
| Sin internet al escribir el comandante | Lo dice donde irían los candidatos. Se puede empezar igualmente |
| La ilustración no se descarga | Se ve el cristal de siempre y se reintenta cada 30 segundos mientras la mesa está abierta |
| La descarga del árbitro se corta | Lo dice, ofrece repetir y se queda con lo que había. Las respuestas revisadas funcionan igual |
| No se concede el micrófono | Abre directamente «Escribir» |
| La tablet no tiene dictado en español | Ofrece descargarlo, dictar con internet o escribir |
| No se entiende nada | «No te he oído bien», con repetir y escribir |
| El dictado se corta al empezar | Un reintento. Después, mensaje y botón de repetir |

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
| Ganar la partida | Luz, letrero y cristales por toda la mesa | 4,6 s |
| Escena inicial | El rosetón da una vuelta en 100 s y se acerca un 40 %; al cambiar, el nuevo aparece encima | 9 s cada uno, 1,8 s de relevo |
| Salir de la escena inicial | Se cruza el rosetón, que crece hasta quedar a oscuras, y aparece lo que hay detrás | 0,5 s y 0,25 s |
| Abrir el árbitro | Se abre desde el micrófono | 0,52 s |
| Cerrar el árbitro | Vuelve al micrófono | 0,28 s |
| Veredicto | Aparece paso a paso | 0,22 s por paso |
| Nueva partida | Los cristales se encienden uno a uno | 0,48 s por panel |
| Llega una ilustración | Aparece sobre el cristal | 0,5 s |
| Lanzar un dado | Rueda desde el borde hasta el centro, con tres botes | 1,3 s |
| Lanzar la moneda | Salta y da cuatro vueltas | 1 s |
| Para el dado o la moneda | Aparecen las placas del resultado | 0,22 s |

Ninguna animación bloquea los toques. Si la tablet tiene las animaciones desactivadas, no se reproducen.

## 8. Cómo se construye por dentro

| Pieza | Responsabilidad | Depende de |
| --- | --- | --- |
| `juego` | Formatos, cambios y cálculo del estado. Sin pantalla ni Android | Nada |
| `guardado` | Partida, cartas y consultas en la tablet | `juego` |
| `mesa` | Pantallas de mesa, nueva partida e historial | `juego`, `guardado`, `cartas` |
| `cartas` | Buscar en Scryfall, y descargar y recordar ilustraciones | `juego` |
| `arbitro` | Entender la pregunta, reglamento, fichero de cartas, respuestas, descargas, dictado y lectura en voz alta | `cartas`, solo para descargar |

- **El estado se calcula siempre a partir de la lista de cambios.** Deshacer es un cambio más, que anula otro anterior. Así el historial y los números no pueden contradecirse.
- `juego` y todo lo que decide una respuesta del árbitro se prueban sin tablet ni internet.
- En el repositorio no hay textos del reglamento ni de las cartas: se descargan en la tablet. Las respuestas revisadas son texto propio, con el número de cada regla y una huella de su texto.

## 9. Orden de trabajo

1. **Contador completo.** Ya se puede jugar con él, sin internet. Incluye crear un repositorio git local en `APP ANDROID` y un emulador de tablet, porque en el PC solo hay uno de móvil.
2. **Árbitro sin IA.** Hecho.
3. **Ajuste en una partida real** con vuestro grupo.

## 10. Cómo sabremos que está bien

**Contador**

- Una partida de Commander de 6 jugadores se lleva entera sin papel.
- Un cambio de vida se ve al instante, y 6 personas pueden tocar a la vez sin perder toques.
- Cerrar la app a la fuerza no pierde ningún cambio.
- Las reglas de los apartados anteriores tienen pruebas automáticas: eliminaciones, turnos, rondas, deshacer, agrupación de toques y radiación.

**Árbitro**

- Contesta bien unas 7 de cada 10 preguntas corrientes que no se hayan usado para ajustarlo, y se equivoca en menos de 1 de cada 20. En el resto dice que no lo sabe. Medido con dos listas de preguntas nuevas, la primera vez que se pasaron:

| Lista | Bien | Mal | «No lo sé» |
| --- | --- | --- | --- |
| Cuarta, 72 preguntas | 50 | 3 | 19 |
| Quinta, 76 preguntas | 56 | 2 | 18 |

- Después de medirlas, esas preguntas también se usaron para mejorarlo, así que ya no sirven para medir. Para volver a hacerlo hacen falta preguntas nuevas.
- Las comprobaciones entre cartas se pasan con 1.500 cartas de verdad elegidas al azar.
- Se dicta en la mesa, con ruido, y se anota cuántas cartas reconoce.

## 11. Mejoras propuestas para después

Por orden de utilidad para vuestro grupo:

1. **Dos comandantes por jugador**, con su daño por separado.
2. **Lista de cartas de cada mazo guardado**: el árbitro sabría qué cartas puede haber en la mesa y las reconocería mejor. Ya tienes el de Y'shtola en texto.
3. **Foto de la carta** en lugar de decir su nombre.
4. **Estadísticas**: quién gana, con qué mazo y cuánto duran las partidas.

## 12. Decisiones que he tomado yo

No están en la maqueta o no las hemos hablado. Dime si cambiarías alguna:

1. Deshacer deja el cambio tachado en vez de borrarlo.
2. La app sortea quién empieza, o se elige tocando un panel.
3. «Sigue en juego» y «Sale de la partida» para casos especiales.
4. La radiación también hace las restas.
5. Las preguntas al árbitro no quedan en el historial, que es solo de la partida.
6. La pregunta se puede corregir o escribir a mano.
7. El árbitro nunca cambia las vidas.
8. El nombre del comandante es opcional y se escribe al crear la partida, en Commander y Brawl.
9. *Partner* queda fuera de esta versión.
10. No hay pantalla de ajustes: lo del árbitro se cambia en su propia hoja.

Sobre las ilustraciones, aprobado el 22 de diciembre de 2026: cómo se elige la carta, el encuadre igual para todas, el permiso de internet y el ajuste para quitarlas. No se puede elegir entre las distintas versiones de una carta.

Sobre la mesa vertical y los tres puntos, aprobado el 22 de diciembre de 2026: la lista de contadores, que cada jugador elija los suyos, que el maná y la tormenta se vaciaran al pasar turno, que ya no existe, y que «Nueva partida» siga en horizontal. Ese mismo día la persona pidió las vidas en el centro y, con la tablet en horizontal, los dos jugadores de izquierda a derecha en vez de frente a frente. Sin haberlo hablado: que se cambie de una mesa a otra con un botón, que radiación y experiencia no salgan en los formatos donde esas cartas no se juegan y que, sin ilustración, el cristal sea el de siempre más grande.

Sobre los turnos, pedido el 23 de diciembre de 2026 después de probar la app: fuera «Pasar turno», porque en la realidad no funciona así. Sin haberlo hablado, qué se hizo con lo que dependía de él: la isla corta, «Empieza» hasta el primer cambio, moler y poner la tormenta a 0 desde su contador, el sorteo entre todos, el dado amatista y que la corona quede libre si cae quien la tiene. Ese mismo día pidió el nombre centrado en su placa y los contadores centrados según cuántos haya.

Sobre el vidrio líquido, aprobado el 23 de diciembre de 2026 con la maqueta y con color. Cambia respecto a ella: al quedar eliminado se mantiene el cristal roto, y no la ilustración en gris, y vuelve el nombre del artista. Las dos cosas las piden las reglas de Scryfall.

Sobre el monarca, la iniciativa, «A cada rival» y el día y la noche, aprobado el 23 de diciembre de 2026 con la maqueta. Sin haberlo hablado: que quien vuelve a contar recupere la corona, que mantener pulsado sume 10 en «A cada rival», su límite de 99 y que todo esto salga en todos los formatos.

Sobre el árbitro sin IA, aprobado el 23 de diciembre de 2026 con la maqueta (pantallas 19 a 23). La persona eligió no depender de una IA: es gratis, no hay clave y funciona sin conexión, a cambio de que muchas combinaciones raras se queden sin respuesta. Sin haberlo hablado: que las cartas se renueven solas cada 30 días con wifi, que se propongan cartas por cómo suena lo que no se entiende y que en la mesa vertical la hoja se ponga en horizontal para escribir.

Sobre «Preguntar a Claude» y los comandantes recientes, pedidos el 23 de diciembre de 2026 después de probar la app. Anthropic no permite que otra app use la sesión o la suscripción de una persona, así que el botón le pasa la pregunta a la app oficial y la respuesta se lee allí. Sale solo cuando el árbitro no tiene respuesta segura. No hay una forma documentada de abrir un chat con la pregunta puesta: se comparte como texto y además se copia, por si hay que pegarla.

Sobre los dados en 3D, aprobado el 23 de diciembre de 2026 con [su maqueta](https://claude.ai/artifact/4M88oZ2vH8wAxRHJ1jLrYE): de las dos caídas, la persona eligió «Rueda por la mesa».

Sobre la victoria, la pregunta al quedarse sin vidas, la vista de izquierda a derecha, la X y los mazos, pedidos el 26 de diciembre de 2026 después de probar la app. Sin haberlo hablado: que se pregunte también con 10 de veneno y 21 de un comandante; que la respuesta se olvide al recuperarse; que se llegue a la vista de izquierda a derecha con el mismo botón de girar; que los mazos sean los del grupo, guardados con una estrella y reconocidos por su comandante, y no una lista de mazos conocidos que traiga la app; y cómo es la animación.

Sobre la escena inicial, pedida el 26 de diciembre de 2026, con el botón en el centro, la imagen que se acerca y rota, y las imágenes hechas por Codex. Sin haberlo hablado: que sea un rosetón, que rotar sea a la vez girar y turnarse, los cinco motivos, que salga cada vez que se abre la app y «Seguir la partida».

## 13. Lo que no está comprobado

- Dictado en español sin conexión en vuestra tablet, con voces de verdad y ruido de mesa. En el emulador se ha probado solo con una voz sintética.
- Que las respuestas revisadas las dé por buenas alguien con título de juez. Cada una se escribió leyendo sus reglas, pero no las ha revisado nadie más.
- Fluidez de las animaciones, los dados y el vidrio en la tablet, también con seis ilustraciones.
- Que los números se lean sobre las ilustraciones, y los contadores sobre el vidrio, desde los seis sitios.
- Versión de Android que tiene instalada.

## Fuentes

- Reglamento oficial de Magic, 6 de noviembre de 2026: reglas 104, 704.5, 729.1 y 903.
- [Ficha de la tablet, Samsung](https://www.samsung.com/us/support/answer/ANS10005059/)
- [Límites de uso de Scryfall](https://scryfall.com/docs/api/rate-limits)
- [Dictado en Android](https://developer.android.com/reference/android/speech/SpeechRecognizer) y [cambios del nivel 33](https://developer.android.com/sdk/api_diff/33/changes/android.speech.RecognizerIntent)
- [Reglamento de Magic](https://magic.wizards.com/en/rules) y [datos de cartas de MTGJSON](https://mtgjson.com), con licencia MIT
