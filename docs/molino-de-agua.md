# El molino del tío Hal: segunda beta

Esta ampliación nueva no proviene de una misión del APK. El molino ocupa
la posición de la ruina original (actor 1017), que conserva su aviso antes
de que se desbloquee la aventura.

## Restauración

- Desde el nivel 18, después de la primera carta (9001) y la misión de los
  panales (9304), el buzón de la propia granja ofrece **La carta del tío Hal**.
- Harold señala tres cajas. Busca los repuestos junto al buzón, la mansión
  y el molino. Las cajas de misión no ocupan espacio del granero; cada una
  desaparece al recogerla. El diario lleva la cuenta y cambia de objetivo.
- Toca el molino para empezar **La obra del molino**. La ruina da paso a
  los andamios. Toca la obra para ver el tiempo y, si lo deseas, adelantarla
  por **5 billetes del juego** con una segunda confirmación. Esperar los
  **30 minutos** es gratis y el tiempo transcurre con el juego cerrado.
- Al terminar desaparecen los andamios: queda el molino restaurado con la
  rueda en movimiento y un indicador para tocarlo por primera vez.
- La ventana del molino enseña a moler con tres pasos: poner **4 trigos**,
  esperar **12 minutos** y recoger **3 harinas**. Los tiempos no se reducen
  en la beta distribuida. Si el granero está lleno, la harina permanece.
- **Pan para el vecino:** hornea pan en la cocina y entrega uno en el buzón
  de Harold. Después podrás seguir usando el molino libremente.

## Partidas

Se conservan el nombre GreenFarm3-MX.jar, la identidad MIDlet y el registro
de guardado. Cambiar desde la primera beta conserva el avance: si ya se
reparó la rueda no es necesario reunir los materiales nuevamente. Si se
habían retirado las ramas, la primera caja se da por recogida. Esta beta
es una compilación separada de la estable; para probarla, usa un respaldo
de tu granja. No se ejecuta la campaña en granjas vecinas.

## Reproducción de pruebas

```sh
javac -d /tmp/gf3-wm-state src/expansion/GF3WatermillState.java tests/watermill/WatermillStateTest.java
java -cp /tmp/gf3-wm-state WatermillStateTest
python tests/watermill/check_gameplay.py build/GreenFarm3-MX.jar freej2me_plus-lr.jar prueba-molino
```

La prueba de emulador usa una copia de una granja y prepara nivel 18 y miel.
Con toques reales consigue las cajas, abre la obra, cancela una confirmación,
luego la termina con cinco billetes y completa el HUD de molienda. Para la
prueba de extremo a extremo se adelanta la espera de la tanda y se provee
un pan al inventario. Estas ayudas de prueba no están en el juego.
