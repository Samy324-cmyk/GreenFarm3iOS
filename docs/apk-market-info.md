# Mercado: producción en la ficha de información
Referencia fija: APK 4.4.4 (`assets/provenance/original.apk`), catálogo
`assets/800x480/13`, diseño `assets/800x480/10` (panel 2), sprites de interfaz
`assets/800x480/11`. No se deduce el comportamiento a partir de una captura MIDP.

- `cGame.Sw` 0x05c4–0x05cc guarda la ficha seleccionada y actualiza los controles con `Tw`. La rama de información de `Tw` muestra el icono de producción en el control 49, y el secundario en el 55 cuando corresponde. En el diseño original los pares icono/texto son 49/50 y 55/56; sus filas están separadas por 90 píxeles. Eso no corresponde al retrato de la ficha cerrada.
- `Tw` 0x07b2–0x086e y 0x0b58–0x0bec asignan los iconos originales de animal de la hoja GUI 5; `QJ` 0x19d0–0x1a58 imprime las cantidades en los controles 50/56. `Ww` 0x0b60–0x0be8 usa las columnas 18/19 y 21/22 del animal adulto cuando corresponde.
- El port conserva el gesto y el estado nativos del botón `i`, y pinta las dos filas de producción dentro de esa ficha. En cultivos, árboles y edificios conserva las estadísticas existentes y sitúa el sprite del recurso de su catálogo dentro de la ficha abierta, sin sustituir valores monetarios. Los espacios y los juguetes no muestran una producción inventada. No se modifica ningún precio ni regla de compra.
- Los números de fila se refieren al panel original: no deben confundirse con los controles del port, cuyo panel tiene una estructura diferente. Las comprobaciones de DEX y las de ejecución en FreeJ2ME+ son evidencias distintas; no equivalen a una comparación visual completa del APK en Android.
