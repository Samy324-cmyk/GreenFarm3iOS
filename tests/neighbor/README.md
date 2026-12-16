# Misiones de mascotas y apicultura

Las pruebas usan FreeJ2ME-Plus a 480 × 800, sin red. Cada ejecución necesita una carpeta de salida nueva. Los programas guardan las capturas y el archivo `run.log`. Los tres primeros argumentos son el JAR del juego, el JAR del emulador y la carpeta de salida.

| Misión | Recorrido | Prueba |
| --- | --- | --- |
| 9297 | Adopción del cachorro, molino, alimentación y defensa de la granja | [check.py con --adoption](check.py) |
| 9299 | Caseta, bono diario, pelota de regalo, reinicio y juego con el perro | [check.py con --lesson](../pets/check.py) |
| 9301 | Buzón, granja de Harold, zorro y cobro de la recompensa | [check.py](check.py) y [acciones táctiles](encounter.txt) |
| 9302 | Compra de la primera colmena por 1,000 monedas, colocación y cobro de 640 monedas y 90 XP | [bee_journal.py con --route market](bee_journal.py) |
| 9303 | Compra del extractor por 25,000 monedas, colocación y cobro de 680 monedas y 90 XP | [bee_journal.py con --route market](bee_journal.py) |
| 9304 | Recolección de panales, uso del ahumador y extracción de un frasco | [honey.py](honey.py) |
| 9305 | Preparación de caramelo de miel, cobro de la recompensa y venta de una pieza en el puesto | [bee_journal.py con --route candy](bee_journal.py) |

Los escenarios restauran [partidas de control](../emulator/fixtures) y preparan el nivel, el inventario o los requisitos anteriores que corresponden a cada misión. La prueba de 9305 espera los cinco minutos de la receta. El objetivo del diario se acredita al recoger el caramelo. La venta posterior comprueba el precio de 114 monedas.

La ruta `bee_journal.py --route limits` prueba los topes de colmenas para los niveles 15, 16 y 48. Compra, coloca y recupera la versión premium del almacén con toques. Comprueba los precios de 1,000 y 2,500 monedas, ambos avisos de capacidad y la devolución de la unidad cuando falla su colocación. Al final, el logro 3999 permanece pendiente con tres colmenas y 14 árboles frutales. El árbol número 15 lo completa.

## Apertura desde el diario

En 9297 y 9299, el aviso deja la misión pendiente. Las pruebas abren la lista,
comprueban que el tutorial sigue en espera, tocan la tarjeta y cierran su
descripción. Si llega otro aviso durante el diálogo se conserva la tarjeta
que eligió el jugador.

* `check.py juego.jar emulador.jar carpeta --home` comprueba la defensa con un
  perro existente. Durante la pelea intenta abrir una tarjeta, cierra el aviso
  y comprueba que el perro termine de ahuyentar al zorro.
* `../pets/check.py juego.jar emulador.jar carpeta --owned` abre la misión 9299
  con una caseta instalada. Debe reconocerse la caseta sin volver a cobrarla
  y quedar pendiente la actividad con el perro.

## El buzón de los vecinos

Con `visits.py juego.jar emulador.jar carpeta --mailbox`, el emulador pide un huevo a Harold, le entrega mermelada de manzana y regala un pastel de manzana a Edwina. Después recoge la respuesta de Harold y cobra las 350 monedas y los 40 XP de «Un vecindario amistoso» (9047). La partida de prueba prepara los dos regalos y la amistad de Edwina a un punto del primer corazón. Los toques realizan las entregas, consumen ambos artículos y suben la amistad de 299 a 336. La prueba fija la semilla del sorteo de Harold para reproducir una respuesta favorable. [Recorrido del buzón](MailboxProbe.java)

### Depredadores durante una guía de producción

La primera defensa contra el zorro de la misión 9297 es parte del guion y sigue activa.
La guía de extracción de miel (9304) pospone los ataques nuevos. Si el zorro o el
lobo ya está en la granja cuando se acepta la tarjeta, el apicultor pide ayuda.
La cámara enfoca al depredador y el jugador debe tocarlo para que el perro lo
ahuyente. Tras la defensa, el apicultor indica que ya se pueden recoger panales.
La secuencia corresponde a los pasos 1062 a 1065 de `ci.Ar` en Android 4.3.4.
Los encuentros en espera que aún no tienen una posición se aplazan y conservan
la cuota del día.

`honey.py juego.jar emulador.jar carpeta --defend fox` y `--defend wolf` comprueban
los dos recorridos desde el diario hasta obtener un frasco. Verifican que la
flecha permanezca sobre el depredador hasta el toque y que solo se contabilice
un encuentro.

`honey.py juego.jar emulador.jar carpeta --guard-only` recrea un ataque en espera
y una colmena asustada en una partida controlada. Comprueba que la guía lo
retira, libera la colmena, no permite un nuevo ataque aun cuando vence el reloj,
y que el siguiente encuentro se programa tras el fin de la guía. La opción
`--predator` añade el recorrido táctil completo de la lección.
