# Audio de Green Farm 3

El archivo `assets/800x480/8` del APK 4.4.4 contiene 82 grabaciones a 32 kHz. Hay 62 archivos Vorbis mono y 20 archivos AAC estéreo. El compilador conserva la frecuencia y los canales de cada grabación y entrega WAV PCM de 16 bits al reproductor MMAPI. Algunos efectos ocupan dos entradas idénticas porque el juego alterna entre dos reproductores cuando se repite un sonido. La sección `media.apkAudio` de `build.json` indica la grabación de origen, la entrada del JAR, la duración en muestras y las sumas SHA-256.

En la granja, el canal MIDP 1 reproduce la música y el canal 2 repite el ambiente de campo del APK (grabación 24). Los efectos de controles, cosecha, ganado y pedidos se alternan entre cinco canales, del 3 al 7, como en `cGame.oz` de Android. El canal 0 queda disponible para las llamadas directas del motor táctil. La música incluye el tema principal y nueve piezas que el juego intercala durante la partida.

| Evento | Índice de audio en el APK |
| --- | --- |
| Sonidos de los animales de corral | 14–20 |
| Aviso de la primera misión del perro | 41 |
| Seleccionar una misión del diario | 60 |
| Aparición de un depredador o visita de ayuda | 62 |
| Primera tarjeta del diario para adopción o miel, o encuentro con Harold si el canal está libre | 63 |
| Confirmar una visita a otra granja | 52 |
| Ladridos, encuentros con depredadores y pelea | 64, 65, 68–71 |
| Subir de nivel en la granja | 33 |
| Abrir un diálogo simple / con retrato | 57 / 59 |
| Cobrar una misión del diario | 56 |
| Subir de nivel al perro | 11 |
| Comer, jugar y descansar | 64, 67, 72, 75, 78 |
| Tecla del collar | 73 |
| Colmena y acciones del extractor | 79–81 |

`verify_bank.py` comprueba el banco final contra los 82 archivos del APK. Usa FFmpeg para obtener una segunda lectura del audio y compara los canales, la duración, los valores PCM compartidos y las copias de reproducción. En Vorbis, la duración del JAR procede de la última posición de muestra del archivo original.

Los 20 MP4 HE-AAC guardan la ventana de reproducción en `iTunSMPB` con un reloj de 16 kHz. Su salida estéreo es de 32 kHz. El compilador decodifica todos los paquetes, verifica la duración total contra `mdhd` y recorta el retraso inicial y el relleno final según la escala del contenedor. Antes de este ajuste, FFmpeg 6.1.1 dejaba 66 ms de retraso inicial en los WAV. El ladrido 64 duraba 446 ms. Su duración de reproducción es 369.69 ms. El oráculo parte de los mismos paquetes exportados a ADTS y verifica el primer y el último fotograma de los WAV, además de las muestras intermedias.

`check_audio.py --pets` ejecuta el MIDlet en FreeJ2ME-Plus y captura la salida de Java Sound en memoria. Reconoce por sus muestras las grabaciones que arrancan al jugar el comienzo de la campaña. Luego llama al reproductor del juego para probar la mezcla simultánea, los efectos del perro, el collar, la pelea, el extractor y las repeticiones. La presencia de los 82 audios en el banco se comprueba por separado de que cada escena los dispare durante una partida completa.

`tests/manic/audio.py` inicia una partida en el núcleo J2meJS de Manic EMU 2.0.2. Toca la carta y los cultivos, identifica las grabaciones por SHA-256 y mide la señal que llega a la salida Web Audio. También comprueba dos cosechas separadas por menos de un segundo y una segunda vuelta del ambiente. Si el proveedor mantiene un WAV corto en estado `STARTED` después de terminar, el MIDlet lo detiene según la duración del PCM y vuelve a iniciar el ambiente al finalizar cada vuelta. La prueba usa un navegador con Web Audio y no requiere salida por los altavoces.


Para verificar los eventos del diario y los diálogos en el JAR, ejecuta
`python tests/audio/check_story.py juego.jar freej2me_plus-lr.jar salida`.
La prueba captura el PCM que realmente inicia al tocar la carta de apertura
y al cobrar la misión 9297, y pasa por la misma función de subida de nivel
que usa el juego al superar el umbral de XP. Compara las muestras, no solo
que el archivo de sonido exista.

Con `--tutorials`, la prueba captura los sonidos de la adopción, la casita,
la miel y la visita guiada a Harold. En Android 4.3.4, `ci.uH` anuncia la
adopción con el efecto 41. Al tocar una tarjeta, `ci.nQ` a `ci.nT` reproducen
el efecto 60. Solo la primera tarjeta (`ci.nQ`, `ci.HN`) solicita el tema 63
para las filas 297 y 302, que corresponden a 9297 y 9304. La casita (9299)
no inicia esa música. La prueba también activa los efectos con una canción
en curso y comprueba por separado el ajuste de música silenciada.

En la visita, `ci.tT` y `ci.tZ` reproducen el efecto 52. Al llegar, `ci.je`
escoge la pista 13 para una visita normal y la 62 para una solicitud de ayuda.
Durante la misión 9301, `ci.Ar` en la fase 1056 solo inicia 63 si el canal
musical ya está libre. Así se conserva la 62 al aparecer el zorro de Harold.

Los 82 audios empaquetados son idénticos byte por byte en los APK 4.2.1,
4.3.4 y 4.4.4. En 4.2.1, `cg.CG` reproduce 57 para el diálogo simple y 59 para los
tipos de diálogo con retrato; `cg.io` usa 33 al abrir la subida de nivel;
`cg.oJ` usa 56 al cobrar una misión. `cGame.ic`, `cGame.OJ` y `cGame.fn` conservan
las mismas decisiones de diálogo, nivel y recompensa en 4.4.4.

`check_wildlife.py juego.jar freej2me_plus-lr.jar salida` activa el salto del pez
desde el actor del estanque y adelanta la aparición de cada depredador en una
copia de una partida. Mantiene las cinco voces normales de ganado ocupadas y
reconoce las muestras que llegan a Java Sound: salto del pez (fuente 29), zorro (69)
y lobo (71). Los efectos del estanque y las llamadas del depredador tienen canales separados.
El control con efectos desactivados comprueba que no comienza otro sonido.

En Android 4.2.1, los actores de granja de tipo 17 llaman a la fuente 29
solo al iniciar la animación del pez cerca de la cámara. Los efectos 25–28
pertenecen al espectáculo de fuegos artificiales. Los avisos 69 y 71 se disparan al
aparecer el zorro o el lobo, respectivamente, en `cf.kF`, mientras que la
música de aparición usa la fuente 62. La grabación de la bandada que cruza el cielo es la 21, distinta de ambos.
En Android 4.2.1, `cf.kW` dispara ese sonido una vez por cruce, cuando el
centro de la bandada (tipo 34, fila 2, sprite 157) entra en pantalla.
`tests/manic/wildlife.py` observa un cruce natural y comprueba su señal Web Audio.
La grabación 24 solo aporta el ambiente continuo de campo. La grabación
de Android que se compartió muestra otro patrón de voz, con el contorno grave
de la fuente 71 alrededor de 1.45 s, 15.40 s y 30.22 s, sin aviso de ataque.
Ese patrón no está en la grabación 24. El JAR reproduce el aullido lejano
en el canal 13 de la granja a un ritmo de 14.4 segundos, aproximado de esa
captura, con un 12% de la amplitud de la fuente y sin crear un depredador ni
activar el sonido de ataque. Sale de ese ambiente al dejar la granja o
desactivar los efectos; la llamada de primer plano conserva el original
a volumen normal.

En la misma grabación se distingue una llamada más corta y aguda: coincide
con la curva de tono de la fuente 69 cerca de 7.15, 17.38 y 34.32 segundos,
sin depredadores visibles en la granja. La segunda capa del JAR reproduce
una copia al 14% de amplitud en el canal 14, con un ritmo aproximado de
7.2 segundos y desfasada de la voz grave. Los recursos completos de los
encuentros conservan su nivel y duración. `tests/manic/ambient_howl.py`
guarda la mezcla real y verifica ambas cadencias, las aves y la ausencia de
sonidos de encuentro en una partida tranquila.

Para reproducir la pérdida al pescar, añade `--pond` a `check_wildlife.py`.
La prueba abre el estanque desde una partida temporal, toca las cinco ondas,
obtiene tres premios reales y verifica sus muestras junto a las cinco voces
ocupadas. Solo los premios y la presentación final usan el canal de tesoros.
Los lances vacíos siguen usando su ruta anterior. En Android 4.2.1 se oyen las
fuentes 45 (`cg.jY`) y 37 (`cg.jW`), conservadas en las entradas 46 y 38.

`check_harvest.py juego.jar freej2me_plus-lr.jar salida` toca el trigo en
el tutorial y comprueba que el premio físico aparece y aterriza con el audio
de Android (fuente 37, entrada 38), sin interrumpir las cinco voces de ganado
ya activas. No es la prueba del estanque ni observa solo el corte del trigo
(fuente 39). El efecto del premio parte de `cf.kX` en Android 4.2.1
y `f.x()` en J2ME: se dispara al terminar el rebote y el actor procede
al cobro automático. Solo los objetos/coleccionables (59/60) usan la reserva;
los símbolos de XP y monedas conservan el rango normal.

El ajuste de mezcla solo modifica las copias ambientales 163 y 164.
Las fuentes originales, incluido el aullido de un ataque, conservan su PCM,
y también permanece la relación de duración y cadencia de las capas.
La prueba de Manic comprueba las nuevas amplitudes de salida por separado.

`check_watermill_audio.py juego.jar freej2me_plus-lr.jar salida` conduce la
misión de nivel 18 con toques en FreeJ2ME. La prueba identifica las muestras
que llegan al mezclador y comprueba los dos temas y los nueve efectos propios.
También verifica la pausa del molino al salir, el silencio de efectos, la
reanudación, los tres hallazgos de cada tipo y el aviso único de harina lista.

La partitura está en `tools/expansion/mill_music.py` y los efectos en
`tools/expansion/mill_effects.py`. El banco reserva las posiciones 165 a 175.
El informe de compilación distingue estas once grabaciones en
`media.watermillAudio` de las 82 fuentes originales en `media.apkAudio`.
La prueba `verify_bank.py` valida el formato, la integridad y la procedencia
de ambos grupos por separado.
