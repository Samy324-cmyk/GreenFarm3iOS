# El molino del tío Hal: versión final

Esta ampliación nueva no proviene de una misión del APK. El molino ocupa
la posición de la ruina original (actor 1017), que conserva su aviso antes
de que se desbloquee la aventura.

## Restauración

- Desde el nivel 18, después del inicio (9001), conocer a Hal en «Susto de muerte»
  (9049) y completar la misión de los panales (9304), el buzón de la propia
  granja ofrece **La carta del tío Hal**. Cindy lee los recados de Harold
  con su retrato original.
- Harold esconde tres repuestos en seis cajas junto al buzón, la mansión
  y el molino. Tres contienen tiliches: el aviso original de Cindy dice
  qué encontraste y los señuelos no cuentan ni ocupan el granero. Las cajas
  abiertas no reaparecen al guardar y las restantes se retiran cuando
  completas las piezas. El diario lleva la cuenta de los repuestos.
- Toca el molino para empezar **La obra del molino**. Se muestra el molino
  a medio reparar. Toca la obra para ver el tiempo y, si lo deseas, adelantarla
  por **5 billetes del juego** con una segunda confirmación. Esperar los
  **30 minutos** es gratis y el tiempo transcurre con el juego cerrado.
- Al terminar, la obra da paso al molino restaurado con la
  rueda en movimiento y un indicador para tocarlo por primera vez.
- El molino abre un interior propio, con la rueda visible desde el río,
  la maquinaria y los sacos. Conserva los controles y las tarjetas de la
  tolva original. Hal explica la primera molienda en un diálogo. El menú
  solo muestra la receta, sus ingredientes, el tiempo y la acción: poner **4 trigos**,
  esperar **12 minutos** y recoger **3 harinas**. Los tiempos no se reducen
  en esta versión. Si el granero está lleno, la harina permanece.
- **Pan para el vecino:** hornea pan en la cocina y entrega uno en el buzón
  de Harold. Después podrás seguir usando el molino libremente.

## Lo que pasó después

La restauración tiene una continuación de tres encargos. Solo aparece uno
a la vez en el Diario. Completar un encargo del molino no marca ninguna
misión original como superada:

- Tras **Miel S.L.** (9305), **Un frasco para Harold** continúa su historia:
  el pan le recordó las meriendas con Hal. Guarda un frasco de miel y
  entrégaselo en el buzón.
- Tras **El restaurante de Humphrey** (9121), **El cuaderno de Hal** te lleva
  al molino. Habla con Hal y recoge una tanda para continuar.
- Tras **Un nombre ridículo** (9148), **Harina para la mansión** te permite
  enviar dos sacos a Humphrey por el buzón. Si ya completaste los tres hitos
  originales, los encargos nuevos se abren igualmente en su propio orden.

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
  el molino nuevo de la actualización como ampliación. Las nueve misiones del molino y
  sus iconos son nuevos; los iconos reutilizan motivos ilustrados del juego.
- El interior es una ilustración nueva de esta ampliación: no existe una
  sala original del molino de agua. El polvo que se ve al moler o recoger
  reutiliza cuatro fotogramas de la granja (atlas de mapa 13).
- Las paletas del molino restaurado entran en el agua. Frente a la rueda
  se ven ondas y salpicaduras en movimiento.
- El sonido del extractor de miel del APK (80) se reutiliza mientras la
  molienda está en marcha y la sala está abierta. El aviso de tanda lista
  reutiliza el de la tolva (36) y recoger harina reutiliza el del extractor
  (81). No se atribuyen al molino de agua del APK. Las voces del molino no
  reemplazan música, ambiente ni sonidos de los animales y respetan silencio,
  pausa y salida de la sala.

## Partidas

Se conservan el nombre GreenFarm3-MX.jar, la identidad MIDlet y el registro
de guardado. Cambiar desde la primera beta conserva el avance: si ya se
reparó la rueda no es necesario reunir los materiales nuevamente. Si se
habían retirado las ramas, la primera caja se da por recogida. Esta versión final de la ampliación se distribuye por separado. Para actualizar,
guarda primero un respaldo de tu granja. La campaña no se activa en las
granjas vecinas.

## Reproducción de pruebas

```sh
javac -d /tmp/gf3-wm-state src/expansion/GF3WatermillState.java tests/watermill/WatermillStateTest.java
java -cp /tmp/gf3-wm-state WatermillStateTest
python tests/watermill/check_gameplay.py build/GreenFarm3-MX.jar freej2me_plus-lr.jar prueba-molino
python tests/watermill/check_river.py build/GreenFarm3-MX.jar freej2me_plus-lr.jar prueba-rueda
python tests/watermill/check_story.py build/GreenFarm3-MX.jar freej2me_plus-lr.jar prueba-historia
python tests/audio/check_watermill_audio.py build/GreenFarm3-MX.jar freej2me_plus-lr.jar prueba-sonido
```

La prueba de emulador usa una copia de una granja y prepara nivel 18 y miel.
Con toques reales consigue las cajas, abre la obra, cancela una confirmación,
luego la termina con cinco billetes y completa el HUD de molienda. Para la
prueba de extremo a extremo se adelanta la espera de la tanda y se provee
un pan al inventario. Estas ayudas de prueba no están en el juego. Para el montaje se puede usar
`--audio` para registrar las voces reales de FreeJ2ME sin música del juego.
