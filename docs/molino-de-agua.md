# El molino del tío Hal

Esta ampliación añade una aventura nueva al JAR. El molino ocupa
la posición de la ruina original (actor 1017), que conserva su aviso antes
de que se desbloquee la aventura.

## Restauración

- Desde el nivel 18, después del inicio (9001), conocer a Hal en «Susto de muerte»
  (9049) y completar la misión de los panales (9304), el buzón de la propia
  granja ofrece **La carta del tío Hal**. Cindy lee los recados de Harold
  con su retrato original.
- Harold esconde tres repuestos en seis cajas junto al buzón, la mansión
  y el molino. Tres contienen tiliches. El aviso de Cindy dice
  qué encontraste y los señuelos no cuentan ni ocupan el granero. Las cajas
  abiertas no reaparecen al guardar y las restantes se retiran cuando
  completas las piezas. El diario lleva la cuenta de los repuestos.
- La cámara se centra en cada zona al cerrar el aviso de Cindy. La flecha
  azul señala la siguiente caja sin revelar el contenido. Si encuentras
  el repuesto a la primera, la guía pasa a la siguiente zona. Puedes
  deslizar para mover la cámara y revisar otras cajas por tu cuenta.
- Toca el molino para empezar **La obra del molino**. Se muestra el molino
  a medio reparar. Toca la obra para ver el tiempo y, si lo deseas, adelantarla
  por **5 billetes del juego** con una segunda confirmación. Esperar los
  **30 minutos** es gratis y el tiempo transcurre con el juego cerrado.
  La flecha señala la X para volver a la granja mientras sigue la obra.
- Al terminar, la obra da paso al molino restaurado con la
  rueda en movimiento y un indicador para tocarlo por primera vez.
- El molino abre un interior propio, con la rueda visible desde el río,
  la maquinaria y los sacos. Conserva los controles y las tarjetas de la
  tolva original. Hal explica la primera molienda en un diálogo. El menú
  te guía para elegir la receta, moler **4 unidades de trigo**,
  esperar **12 minutos** y recoger **3 sacos de harina**. Los tiempos no se reducen
  en esta versión. Si el granero está lleno, la harina permanece.
- En la granja, toca la barra de la obra o la molienda para volver a
  abrir el panel. El tiempo restante se conserva al salir y volver.
- En **Pan para el vecino**, Cindy te envía a la mansión. Abre la cocina,
  usa 2 de harina y 2 de leche para hornear pan y entrega uno en el buzón.
  Para entregarlo debes tener al menos un pan más que cuando recogiste
  la harina. Después podrás seguir moliendo.

## El telar

Al recoger la primera harina se habilitan las otras tres recetas. Puedes
empezar a tejer aunque todavía no hayas terminado los encargos de Harold.

| Receta | Material | Producción | Espera | Venta por unidad |
| --- | --- | --- | --- | --- |
| Tela refinada | 3 de lana | 2 piezas | 12 min | 194 monedas |
| Suéter | 2 piezas de tela | 1 suéter | 20 min | 480 monedas |
| Calcetines | 1 pieza de tela | 1 par | 8 min | 230 monedas |

El molino trabaja una tanda a la vez. Cuando la recoges, el producto pasa
al granero. Si falta espacio, la tanda queda lista para recoger después.
Las prendas se venden en el mostrador. Los clientes pueden pedir las tres
mercancías a partir del nivel 18 una vez que ya puedas tejer.

## Controles y temporizadores

El JAR dibuja las tarjetas, la X y los botones de acción con los mismos
controles que usa en la tolva. Los cuadros 54 y 55 del banco 20 indican si puedes pulsar el
botón. La flecha se anima con el banco 3 y el reloj usa el formato de
tiempo del propio juego. La barra se dibuja con los cuadros 288, 160
y 161 del banco 20 del APK. Su relleno indica el tiempo transcurrido.

Un toque sobre una caja o una barra se procesa antes de seleccionar el
objeto que queda debajo. Arrastrar cancela la acción. Si empieza en una
caja o barra, el arrastre permite desplazar la vista. Los controles de
la granja y los tutoriales de la campaña original tienen prioridad.

## Lo que pasó después

La restauración continúa con seis encargos. El diario muestra uno a la vez.
Cada encargo tiene un progreso independiente de la campaña original.

- Tras **Miel S.L.** (9305), **Un frasco para Harold** continúa su historia:
  el pan le recordó las meriendas con Hal. Guarda un frasco de miel y
  entrégaselo en el buzón.
- Tras **El restaurante de Humphrey** (9121), **El cuaderno de Hal** te lleva
  al molino. Habla con Hal y recoge una tanda para continuar.
- Tras **Un nombre ridículo** (9148), **Harina para la mansión** te permite
  enviar dos sacos a Humphrey por el buzón. Si ya completaste los tres hitos
  originales, los encargos nuevos se abren igualmente en su propio orden.
- En **El telar de Hal**, recoge una tanda de tela refinada.
- En **Un suéter para Walt**, entrega un suéter en el buzón.
- En **Pies calientitos**, deja un par de calcetines para Harold en el buzón.

## Recursos originales

- Las cajas son las de búsqueda nativas (actor tipo 22), atlas de mapa 144,
  animación 0. El compilador verifica imágenes iguales en Android y J2ME.
- La guía es el control original de flecha azul animada de la granja. Solo
  actúa cuando no hay otra guía del juego usando ese mismo control.
- Se reutilizan el marco de diálogo, los botones, la X, el reloj, los billetes
  y los sprites de trigo y harina del APK. El temporizador se abre sobre la obra.
  La pantalla de recetas
  reutiliza controles de la tolva, sin tocar su cola de pienso. La tipografía
  es la del motor original. El estado de construcción es un sprite nuevo
  inspirado en la silueta del molino restaurado.
- El APK no tiene molino restaurado ni misiones para activarlo. Se conserva
  el molino nuevo de la actualización como ampliación. Las doce misiones del molino
  son nuevas. Los tres dibujos textiles se generan al compilar y se incorporan
  al atlas del diario con la paleta original del juego.
- El interior es una ilustración nueva de esta ampliación: no existe una
  sala original del molino de agua. El polvo que se ve al moler o recoger
  reutiliza cuatro fotogramas de la granja (atlas de mapa 13).
- Las paletas del molino restaurado entran en el agua. Frente a la rueda
  se ven ondas y salpicaduras en movimiento.

## Música y sonidos del molino

**La rueda del río** es un tema original en sol mayor. La guitarra, el
contrabajo y las campanitas acompañan el inicio de la búsqueda. En la
segunda parte, la flauta retoma la melodía. Suena al abrir la primera
tarjeta del diario o al leer la carta, y vuelve en la primera lección de
Hal. Cambiar de panel o abrir una caja no reinicia la pieza. Una variación
breve acompaña la receta del pan y su entrega cuando el canal queda libre.

El molino tiene nueve efectos propios. El papel anuncia la carta, las
cajas tienen sonidos distintos según su contenido y los martillazos
marcan el inicio de la obra. Al terminar se oye el agua y una fanfarria.
Dentro del molino se escuchan la rueda y el agua mientras mueles. Al
salir, la rueda deja de sonar. La campana de harina lista, el saco y la
entrega tienen sus propios avisos.

Puedes apagar la música y conservar los efectos, o al revés. Las opciones
del juego también se aplican a las grabaciones nuevas. Cada una se genera
al compilar, a 32 kHz en mono con 16 bits, sin archivos de sonido externos.

## Partidas

Se conservan el nombre GreenFarm3-MX.jar, la identidad MIDlet y el registro
de guardado. Cambiar desde la primera beta conserva el avance: si ya se
reparó la rueda no es necesario reunir los materiales nuevamente. Si se
habían retirado las ramas, la primera caja se da por recogida. **Respalda
tu partida antes de actualizar.** Al guardar, el inventario se amplía de
141 a 144 productos. Para volver al JAR anterior usa el respaldo previo a
esa ampliación. La campaña no se activa en las
granjas vecinas.

## Reproducción de pruebas

```sh
javac -d /tmp/gf3-wm-state src/expansion/GF3WatermillState.java tests/watermill/WatermillStateTest.java
java -cp /tmp/gf3-wm-state WatermillStateTest
python tests/watermill/check_gameplay.py build/GreenFarm3-MX.jar freej2me_plus-lr.jar prueba-molino
python tests/watermill/check_river.py build/GreenFarm3-MX.jar freej2me_plus-lr.jar prueba-rueda
python tests/watermill/check_story.py build/GreenFarm3-MX.jar freej2me_plus-lr.jar prueba-historia
python tests/watermill/check_recipes.py build/GreenFarm3-MX.jar freej2me_plus-lr.jar prueba-textiles
python tests/audio/check_watermill_audio.py build/GreenFarm3-MX.jar freej2me_plus-lr.jar prueba-sonido
```

La prueba de emulador usa una copia de una granja con nivel 18, la cocina
restaurada, el capítulo de miel, trigo y leche. Abre las cajas por toque
y reabre los dos paneles desde sus barras. Comprueba que los deslizamientos
cancelan la pulsación y que cerrar la confirmación conserva el saldo.
En la ruta rápida se gastan 5 billetes de la partida de prueba en la obra.
Se acorta la espera de la molienda solo en el emulador. El recorrido usa
la harina recogida en la cocina original, adelanta el pan por 6 billetes
y lo entrega en el buzón. La opción `--audio` registra los sonidos
reproducidos en FreeJ2ME.
