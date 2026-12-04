# Mercado: producción en la ficha de información
Referencia fija: APK 4.4.4 (`assets/provenance/original.apk`), catálogo
`assets/800x480/13`, diseño `assets/800x480/10` (panel 2), sprites de interfaz
`assets/800x480/11`. No se deduce el comportamiento a partir de una captura MIDP.

- `cGame.Sw` 0x05c4–0x05cc guarda la ficha seleccionada y actualiza los controles con `Tw`. La rama de información de `Tw` muestra el icono de producción en el control 49, y el secundario en el 55 cuando corresponde. En el diseño original los pares icono/texto son 49/50 y 55/56; sus filas están separadas por 90 píxeles. Eso no corresponde al retrato de la ficha cerrada.
- `Tw` 0x07b2–0x086e y 0x0b58–0x0bec asignan los iconos originales de animal de la hoja GUI 5; `QJ` 0x19d0–0x1a58 imprime las cantidades en los controles 50/56. `Ww` 0x0b60–0x0be8 usa las columnas 18/19 y 21/22 del animal adulto cuando corresponde.
- El port conserva el gesto y el estado nativos del botón `i`, y pinta las dos filas de producción dentro de esa ficha. En árboles y cultivos, la comparación en vivo del manzano y de los tomates del APK 4.2.1 confirma que la ficha muestra solamente monedas, tiempo y XP, no un icono del fruto; se conservan sus tres estadísticos. Las colmenas usan el fotograma 20 de la hoja 5 y X3/X4 panales, con sus tiempos de 07:30/05:00 y 18 XP, como en el APK 4.2.1 ejecutado. En otros cultivos y edificios las estadísticas existentes no se sustituyen por valores de venta inventados. Los espacios y los juguetes no muestran una producción inventada. No se modifica ningún precio ni regla de compra.
- Los números de fila se refieren al panel original: no deben confundirse con los controles del port, cuyo panel tiene una estructura diferente. Las comprobaciones de DEX y las de ejecución en FreeJ2ME+ son evidencias distintas; no equivalen a una comparación visual completa del APK en Android.

## Geometría de las fichas
Comparación directa con la tienda de vacas del APK Android 4.2.1: las cuatro
fichas en reposo empiezan en X=42, 224, 406 y 588; sus marcos son de 172×200
píxeles, con Y=200. En el MIDP anterior eran de 160×236, con un paso de 170.
Los fotogramas 6 (marco, 172×200) y 14 (precio, 153×46) de la hoja de interfaz
20 de los APK 4.2.1 y 4.4.4 dan los mismos bytes al reconstruir las franjas
originales. El port usa los controles equivalentes del panel Android, los
marcos originales y el desplazamiento nativo (ancho real más 10 píxeles).
En el APK 4.2.1, `cg.hf` (0x07da–0x084a) oculta el marco de precio y
el candado durante los detalles. Al mostrar la producción, el port también
oculta los indicadores de compra y mantiene el intervalo de 90 píxeles entre
ambos productos del animal. Se conservan los SKU,
restricciones y precios del port; los
controles adicionales que no son equivalentes no se importan.
