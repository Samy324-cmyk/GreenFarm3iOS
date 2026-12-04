# Molino de agua: primera beta

Ampliación nueva, no una misión extraída del APK. Conserva el identificador
1017 y la posición de la ruina. El aviso original sigue visible antes de
que Hal pueda restaurarlo. El JAR de la rama de pruebas no sustituye por sí
solo una instalación anterior.

## Recorrido

- Desde el nivel 18, tras la primera carta (9001) y la misión de los panales
  (9304), el buzón de la propia granja ofrece **La carta del tío Hal**.
- **Que vuelva a correr el agua:** dos interacciones con la ruina, para retirar
  ramas y piedras. Harold proporciona los repuestos; no se crea inventario
  de materiales ni se gasta moneda premium en esta beta.
- **La primera vuelta:** la última interacción activa el molino existente y
  muestra el segundo boceto como sprite de la granja, con aspas animadas.
- Una tanda de **4 trigos → 3 harinas** tarda 12 minutos en tiempo real y
  continúa con el juego cerrado. Solo hay una tanda en cola. Sin espacio,
  las harinas permanecen en el molino. Cocina y molino de pienso se conservan.
- **Pan para el vecino:** hacer un pan tras recoger la primera harina y
  entregar uno en el buzón. La siguiente tanda ya es libre.
- Pendiente para la versión final: entradas propias en el diario, obstáculos
  visibles distintos en el cauce, y el letrero decorativo como recompensa.

La información del molino y el inventario de cada tanda se guardan en
el mismo registro de progreso. Los datos nuevos tienen firma y versión en
un tramo reservado, sin añadir tablas ni cambiar la identidad del MIDlet.
No se aplica esta secuencia en granjas vecinas.

## Pruebas

```sh
javac -d /tmp/gf3-wm-state src/expansion/GF3WatermillState.java tests/watermill/WatermillStateTest.java
java -cp /tmp/gf3-wm-state WatermillStateTest
python tests/watermill/check_gameplay.py build/GreenFarm3-MX.jar freej2me_plus-lr.jar prueba-molino
```

La segunda prueba abre una copia de una granja de nivel 3, prepara nivel 18
y la miel, y usa toques en el buzón, el molino y las flechas de los diálogos.
El reloj de la primera tanda puede adelantarse **solo en esa copia de prueba**
y el pan de la prueba de entrega se prepara en el inventario. No son
opciones del juego publicado. El script guarda fotogramas del render real y
comprueba que la secuencia sigue completada al volver a abrir la partida.
