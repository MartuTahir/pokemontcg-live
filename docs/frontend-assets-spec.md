# RESOURCES.md — Fuente única de verdad de assets (FireRed/LeafGreen → Lobby Phaser)

> Este archivo es el **contrato de uso de assets** para el agente.
> El agente debe construir el frontend del lobby usando EXCLUSIVAMENTE los recursos
> listados aquí, respetando las reglas duras de la sección 1.

---

## 1. Contexto y reglas duras

**Proyecto:** TCG Pokémon. Este módulo es el **lobby overworld**: un personaje principal
camina por un mapa estilo Pokémon FireRed/LeafGreen (GBA), entra a edificios, habla con
NPCs y accede a funciones del TCG (almacenamiento de cartas/mazos, etc.). Se mantiene la
estética GBA original; NO se moderniza el apartado visual.

**Stack:** Backend Java · Frontend Angular · Motor de juego **Phaser 3** (embebido en Angular).

**Reglas duras (no negociables):**

1. Usar **solo** los archivos listados en este documento, ubicados en `public/assets/`.
   No generar, inventar, ni descargar sprites nuevos. No mezclar otras generaciones.
2. **Pixel-perfect:** filtro de textura `NEAREST`. Prohibido el suavizado/antialiasing.
   En Phaser: `pixelArt: true` en la config del juego.
3. **No** redibujar tiles a mano en código. Los escenarios se construyen como **tilemaps**
   (ver sección 6). Los sprites animados (player, NPCs) van **encima** del tilemap.
4. De los sheets de player y NPC se usan **únicamente las animaciones de caminata normal**.
   Ignorar bici, surf, pesca, poses de batalla, etc.
5. Toda decisión de tamaño/escala/coordenadas sale de este documento. Ante un dato faltante,
   el agente **mide el sheet** (no asume) y deja registrado el valor; no improvisa.

---

## 2. Convenciones técnicas

| Parámetro | Valor | Nota |
|---|---|---|
| Tile base | **16 × 16 px** | Unidad del mundo FRLG |
| Sprite overworld (player/NPC) | **16 × 24 px** por frame (medido en `npc_overworld_full`, FD-05) | Caminata estándar FRLG (corrige el supuesto inicial de 16×16) |
| Frames por personaje | **12 en una sola fila horizontal** (3 down · 3 up · 3 left · 3 right) | Excepción: la enfermera tiene **4 frames idle** (uno por dirección) |
| Patrón de animación de caminata | `[quieto, pie A, quieto, pie B]` | Los 3 frames son: parado, paso-izq, paso-der |
| Escala de render | **×3** (fija en todo el proyecto) | Ajustable en un solo lugar, nunca por escena |
| Filtro de textura | `NEAREST` / `pixelArt: true` | Nitidez pixel art |
| Color de fondo de sheets | Naranja / verde (legend "Used"/"Unused") | Recortar/transparentar al importar |

> **Importante sobre el orden de frames:** los sheets de spriters-resource tienen
> espaciado y orden de filas que el agente DEBE verificar visualmente antes de fijar los
> índices. La sección 4 da el layout esperado; si al recortar no coincide, prevalece lo
> que se ve en el sheet y se corrige el índice, dejándolo anotado.

---

## 3. Mapa de carpetas

> **Convención de serving (verificada contra `angular.json`):** el build sirve estáticos
> **solo desde `FE/public/`** (`assets.input: "public"`). Por eso los assets buildeables viven
> en **`FE/public/assets/`** y se sirven en `/assets/...` — que es exactamente la ruta con la
> que Phaser los carga (`this.load.image(..., 'assets/tilesets/overworld_main.png')`). **Sin
> tocar `angular.json`.** Los mapas de referencia van a **`FE/reference/`** (fuera de `public/`,
> para que **no** se buildeen).

```
FE/public/assets/                          # se sirve en /assets/...
  sprites/
    player/  player_sprites_full.png      # sheet completo masc+fem (FireRed/LeafGreen)
    npcs/    npc_overworld_full.png        # sheet vertical de todos los NPCs
  tilesets/
    overworld_main.png                     # tileset principal de exteriores
    overworld_extra.png                    # tileset celda de edificios
    overworld_misc.png                     # tiles sueltos / edificios mini
    buildings.png                          # edificios grandes pre-armados
    animated_tiles.png                     # agua, flores, fuentes (animados)
  maps/                                     # (vacío) tilemaps .json de Tiled van aquí
  ui/
    intro_screens.png                      # login / pantalla de nombre / fuente
    pc_interface.png                        # base visual del storage de cartas/mazos
    menu_frames.png          — marcos 9-slice de diálogos/menús
    trainer_card_kit.png     — perfil/tarjeta del jugador
    bag_screens.png          — inventario de cartas/ítems
    type_status_icons.png    — iconos de tipo de carta
    summary_menu.png         — ficha de detalle (opcional)
    pokemon_menu.png         — patrón de lista (opcional)

FE/reference/
  maps/                      — mapas originales de referencia (NO se buildean)
    pokemon_center_mart.png
    celadon_dept_store.png
    saffron_city.png
    pewter_city.png
    trainer_fan_club.png     — interior del Gym (matchmaking)
```

> **Nota sobre carpetas:** todas las carpetas en **minúscula** (`sprites/`, `player/`, `npcs/`,
> `tilesets/`, `ui/`, `maps/`, `reference/`). Los archivos mantienen su nombre `snake_case`.

---

## 4. Inventario — Sprites animados

> **Fuente única (FD-05):** todos los sub-sheets de personajes (player Y NPCs) se recortan
> desde `npc_overworld_full.png`. El archivo `player_sprites_full.png` queda como
> **referencia histórica** y NO se usa en el pipeline — los personajes principales (Red/Leaf)
> también están dentro del sheet de NPCs, en las dos primeras filas.

### 4.1 `npc_overworld_full` (sheet fuente)
- **Archivo:** `public/assets/sprites/npcs/npc_overworld_full.png` (238 × 2967 px)
- **Layout medido (FD-05):**
  - Cada personaje ocupa **una sola fila horizontal de 12 frames** (no 3×4 como decía
    la versión anterior de esta spec).
  - Frame: **16 × 24 px** con **1 px de separación horizontal** entre frames y
    **1 px de separación vertical** entre filas de personajes.
  - Origen del primer frame de la fila 0: `left=9, top=42`.
  - Orden por fila: `[down·A, down·B, down·C, up·A, up·B, up·C, left·A, left·B, left·C, right·A, right·B, right·C]`.
  - Fondo: mezcla de naranja (`rgb(255,127,39)` = "Used"), verde y blanco según el
    personaje y a veces **dentro de una misma fila** (ej. enfermera: 3 frames sobre
    naranja + 1 sobre verde). Por eso el chroma key se samplea **por frame**, no global
    ni por fila (ver §9.6).

### 4.2 Personajes extraídos (FD-05)
| Sub-sheet | Fila en el sheet | Frames | Salida (px) | Notas |
|---|---|---|---|---|
| `player/player_male.png` | 0 | 12 (walking) | 48 × 96 | Red |
| `player/player_female.png` | 1 | 12 (walking) | 48 × 96 | Leaf |
| `npcs/profesor.png` | 3 | 12 (walking) | 48 × 96 | NPC del overworld (FD-13) |
| `npcs/npc_f2.png` | 5 | 12 (walking) | 48 × 96 | Niña vestido verde |
| `npcs/npc_m2.png` | 7 | 12 (walking) | 48 × 96 | Chico gordito |
| `npcs/npc_m1.png` | 11 | 12 (walking) | 48 × 96 | Sr. explorador/guardaparque |
| `npcs/enfermera.png` | 12 | **4 idle** | 64 × 24 | NPC estático (mostrador del Centro, FD-13). Sub-sheet 4×1: down, up, left, right. |
| `npcs/npc_f1.png` | 23 | 12 (walking) | 48 × 96 | Chica con coleta |

> El stride vertical entre filas es **25 px** (24 alto + 1 gap) consistente desde la fila 0
> hasta la 23. El script de FD-05 calcula `top = 42 + row*25` automáticamente.

### 4.3 Generación (script versionado)
```
cd FE && npm run sprites:slice:inspect          # medir el sheet fuente
cd FE && npm run sprites:slice                  # generar los 8 sub-sheets
cd FE && npm run sprites:slice -- --only player_male
```
El script vive en `FE/scripts/slice-sprites.mjs` y está documentado en
`FE/scripts/README.md`. Más detalles del pipeline en §9.

### 4.4 Carga en Phaser
- Para los sub-sheets walking (48×96 = 3 cols × 4 filas de 16×24):
  ```js
  this.load.spritesheet('player_m', 'assets/sprites/player/player_male.png',
    { frameWidth: 16, frameHeight: 24 });
  ```
  Mapeo de animaciones (sin cambios respecto a la versión anterior):
  | clave | dirección | frames |
  |---|---|---|
  | `walk_down`  | abajo     | 0,1,2 |
  | `walk_up`    | arriba    | 3,4,5 |
  | `walk_left`  | izquierda | 6,7,8 |
  | `walk_right` | derecha   | 9,10,11 |

  `frameRate: 6`, `repeat: -1`. Idle = frame central de cada fila (down=1, up=4, left=7, right=10).

- Para la enfermera (64×24 = 4 cols × 1 fila):
  ```js
  this.load.spritesheet('enfermera', 'assets/sprites/npcs/enfermera.png',
    { frameWidth: 16, frameHeight: 24 });
  // setFrame(0)=down, 1=up, 2=left, 3=right. Sin animación de caminata.
  ```

---

## 5. Inventario — Tilesets (mundo estático)

> Los tilesets son la **paleta** de celdas 16×16 con la que se arman los mapas. NO son el
> mapa. El mapa (qué celda va dónde) se arma en **Tiled** y se exporta a `maps/*.json`.

> **Padding entre celdas (FD-06):** todos los tilesets de spriters-resource vienen con
> 1 px de separación entre celdas y un margen desde la esquina (0,0). Al importar en
> Tiled, configurar `Margin: N` + `Spacing: 1` por tileset (N se calibra visualmente en
> FD-07). El PNG NO se modifica. Colores de padding: transparente (`overworld_main`,
> `buildings`), magenta `#ff00ff` (`overworld_misc`), naranja (`animated_tiles`). El caso
> de `overworld_extra` es especial — ver §5.2. Detalle completo en
> [`FE/public/assets/tilesets/README.md`](../FE/public/assets/tilesets/README.md).

### 5.1 `overworld_main`
- **Archivo:** `public/assets/tilesets/overworld_main.png` (477 × 800, RGBA — medido FD-06)
- **Tipo:** tileset principal de exteriores FRLG (pasto, caminos, agua, árboles, vallas,
  escaleras, bordes, interiores varios).
- **Uso:** base para construir el suelo y la estructura del lobby en Tiled.
- **Carga en Phaser:**
  ```js
  this.load.image('tiles_main', 'assets/tilesets/overworld_main.png');
  // luego: const ts = map.addTilesetImage('overworld_main', 'tiles_main', 16, 16);
  ```

### 5.2 `overworld_extra` (caso especial — NO es un tileset 16×16)
- **Archivo:** `public/assets/tilesets/overworld_extra.png` (754 × 521, RGB — medido FD-06)
- **Contenido:** fachadas de edificios **completas** (vistas de frente, ya armadas como
  bloques) + objetos urbanos sueltos (carteles, buzones, fuentes).
- **Particularidad:** los edificios **no se trocean en una grilla limpia de 16 px** —
  cada uno es una unidad de varias decenas de tiles sin separación regular entre
  edificios. En Tiled se importa como **"Collection of Images"** (cada edificio como una
  imagen suelta) o se trata el bloque entero como un único objeto a colocar. La decisión
  final se toma en FD-07/08/09 según el caso.

### 5.3 `overworld_misc`
- **Archivo:** `public/assets/tilesets/overworld_misc.png` (300 × 450, RGBA — medido FD-06)
- **Uso:** tiles sueltos + edificios mini ya compuestos (Pokémon Center, Mart, Gym pequeños).
  Útil para prototipar rápido un edificio sin componerlo tile a tile.

### 5.4 `buildings` — atlas crudo (NO es tileset 16×16)
- **Archivo:** `public/assets/tilesets/buildings.png` (1096 × 1090, RGBA — medido FD-06)
- **Tipo real (corregido en FD-07):** atlas de edificios pre-ensamblados con **padding
  interno no uniforme**. Verificado: `1096 / 16 = 68.5` y `1090 / 16 = 68.125` — no
  divisible. Los edificios tienen offsets variables (típicamente ~5 px arriba + 1 px a la
  derecha de cada bloque) que impiden calibrar un grid 16×16 en Tiled. Cualquier valor de
  `margin` corre algunos edificios y rompe otros.
- **Conclusión:** `buildings.png` se trata igual que `overworld_extra` — atlas, no tileset
  navegable. **NO se importa directo a Tiled.**
- **Cómo se usa en la práctica:** cada edificio necesario para un mapa se recorta a mano en
  Photoshop a un PNG individual y se guarda en `public/assets/buildings/`. Después se arma
  un único tileset Tiled tipo **"Collection of Images"** (`buildings/buildings.tsx`) que
  referencia esos PNGs. Detalle, convenciones de recorte e inventario en
  [`FE/public/assets/buildings/README.md`](../FE/public/assets/buildings/README.md) (FD-07).
- **Colisión:** misma regla — pintar la huella del edificio en la capa `collision` del
  mapa, dejando libre el tile de la puerta (trigger de entrada).

### 5.5 `interior` — tileset de interiores (16×16 limpio)
- **Archivo:** `public/assets/tilesets/interior.png` (3072 × 1024, RGBA — medido FD-08)
- **Tipo:** tileset 16×16 estándar. `3072/16 = 192` y `1024/16 = 64` — calza **sin padding ni
  margin**. Configuración en Tiled: `margin=0`, `spacing=0`. Es el caso opuesto a
  `buildings.png` (§5.4): grilla limpia, sin offsets variables, sin slicing manual.
- **Uso:** base visual de los interiores entrables del overworld — Centro Pokémon
  (mostrador en U, máquinas de curación detrás, sillones de espera, plantas, alfombras) y
  futuros interiores. Incluye piso y paredes modulares para componer la caja del edificio.
  > **Excepción — Trainer Fan Club / Gym (FD-09, #231):** NO usa `interior`. Se acordó en
  > equipo que `interior` no tenía mobiliario suficiente para ese entorno, así que el Gym usa
  > un tileset dedicado `trainer_fan_club` (`public/assets/tilesets/trainer_fan_club.{tsx,png}`,
  > 176×272, derivado de la referencia FRLG). Ver `public/assets/tilesets/README.md`.
- **Carga en Phaser:**
  ```js
  this.load.image('tiles_interior', 'assets/tilesets/interior.png');
  // luego: const ts = map.addTilesetImage('interior', 'tiles_interior', 16, 16);
  ```
- **Tileset Tiled:** `public/assets/tilesets/interior.tsx` (standalone, lo usa FD-08; FD-09
  usa su tileset propio — ver excepción arriba). 192 columnas, 12 288 celdas.

### 5.6 `animated_tiles`
- **Archivo:** `public/assets/tilesets/animated_tiles.png` (269 × 390, RGB — medido FD-06)
- **Tipo:** tiles **animados** (agua de fuente, flores, etc.).
- **Uso:** animar mediante frames de tile en Phaser/Tiled. Opcional para v1; agrega vida.

> **Detalle por tileset, asignación por mapa y atribución a spriters-resource:** ver
> [`FE/public/assets/tilesets/README.md`](../FE/public/assets/tilesets/README.md) (FD-06).

---

## 6. Inventario — UI / Menús

### 6.1 `intro_screens`
- **Archivo:** `public/assets/ui/intro_screens.png` (500 × 500)
- **Contiene:** marcos de diálogo, la pantalla **"YOUR NAME?"** con teclado on-screen, la
  **fuente bitmap** FRLG (mayúsculas, minúsculas, números, símbolos), y retratos.
- **Uso:** modelar la pantalla de **login / ingreso de nombre** con el look-and-feel y la
  **tipografía** GBA. La grilla de glifos del fondo sirve para recortar una bitmap font.
- **Cómo:** recortar el bloque de caracteres a un atlas de fuente (o usar como referencia
  para una BitmapText de Phaser, `load.bitmapFont`). Marcos de diálogo → 9-slice.

### 6.2 `pc_interface`
- **Archivo:** `public/assets/ui/pc_interface.png` (641 × 1240)
- **Contiene:** interfaz de la **PC/PokéBox** (cajas, slots, marcos "PKMN DATA", botones
  CLOSE/PARTY, fondos de caja, marcos de nombre).
- **Uso:** base visual del **almacenamiento de cartas y mazos** del TCG. Los slots de PKMN
  se reinterpretan como slots de carta/mazo. Recortar paneles y botones como sprites de UI
  (9-slice para los marcos redimensionables).
- **Nota:** es UI estática, no tilemap. Va en una escena/overlay de Phaser o en un componente
  Angular superpuesto, según se decida.

### 6.3 UI extendida — PENDIENTE DE DESCARGA

> Recursos de la sección **Menu Elements** de spriters-resource que conviene incorporar para
> resolver funciones del lobby y la metacapa del TCG **con estética GBA nativa** (en vez de
> improvisar UI). Descargar y colocar en `public/assets/ui/`. Mientras no estén, el agente NO
> debe inventar estos elementos: deja la función como placeholder y avisa que falta el asset.

| Archivo destino (sugerido) | Sheet original (Menu Elements) | Para qué sirve en el proyecto |
|---|---|---|
| `ui/menu_frames.png` | **Menu Frames** | Marcos de ventana/diálogo 9-slice. Base de **todos** los cuadros de diálogo de NPC, carteles y menús. Unifica el look de toda la UI. **Alta prioridad.** |
| `ui/trainer_card_kit.png` | **Trainer Card Kit** | **Perfil del jugador**: nombre, avatar, ID, badges, stats. Encaja perfecto como tarjeta de jugador del TCG. **Alta prioridad.** |
| `ui/bag_screens.png` | **Interface & Bag Screens** | Mochila/bolsa → base visual de un **inventario** de cartas o ítems del jugador. |
| `ui/type_status_icons.png` | **Type / Status Icons** | Iconos de tipo (fuego, agua, etc.) → reutilizables como **iconos de tipo de carta**. |
| `ui/summary_menu.png` | **Pokémon Summary Menu** | Molde de **ficha de detalle**. Si se quiere una pantalla de detalle de carta en estilo GBA en vez de moderno. |
| `ui/pokemon_menu.png` | **Pokémon Menu** | Estructura de menú de lista (party). Útil como patrón para listas seleccionables. Opcional. |

**Convención de uso de marcos:** todos los recuadros redimensionables (diálogos, paneles)
se implementan con **9-slice** a partir de `menu_frames.png`, para que escalen sin deformar
el pixel art. La fuente bitmap sale de `intro_screens.png` (sección 6.1).

---

## 7. Mapas de referencia —  (opcional pero recomendado)

> De la sección **Maps (Towns, Buildings, Etc.)** de spriters-resource. NO son assets que se
> usen directamente: son los mapas **ya ensamblados** del juego original, que sirven de
> **plano de referencia** para que el agente replique fielmente un edificio/interior en Tiled
> en vez de inventar su composición. Colocar en `reference/maps/` (fuera de `assets/`, ya que
> no se cargan en el build). Eliminan ambigüedad al modelar cada edificio entrable.

| Archivo destino (sugerido) | Mapa original | Para qué sirve |
|---|---|---|
| `reference/maps/pokemon_center_mart.png` | **Pokémon Center / Mart** | Plano del **interior** del Centro y Mart. Referencia directa para el primer edificio entrable del lobby. **Prioridad.** |
| `reference/maps/celadon_dept_store.png` | **Celadon Department Store** | Referencia de edificio grande de varios pisos (si se modela una tienda). |
| `reference/maps/pewter_city.png` | **Pewter City** | Referencia de ciudad densa con muchos edificios, para inspirar el layout del lobby. |
| `reference/maps/<otros>.png` | (los que hagan falta) | Bajar bajo demanda según qué edificio se decida modelar. |

**Flujo:** al pedir "modelá el Centro Pokémon", el agente abre el mapa de referencia
correspondiente y lo reconstruye en Tiled con los tilesets de la sección 5, respetando la
disposición original.

---

## 8. Construcción de escenarios (Tiled → Phaser)

> **Decisión del equipo:** usar **Tiled** 

Flujo por escena (lobby, interior de centro, etc.):

1. En **Tiled**, crear un mapa con tamaño de tile 16×16.
2. Importar los tilesets necesarios (`overworld_main`, etc.) como *tilesets* del mapa.
3. Pintar en **capas**, mínimo:
   - `ground` (suelo, caminos, agua)
   - `structures` (edificios, árboles, vallas)
   - `overhead` (copas de árbol / techos altos por donde el player pasa por **detrás**)
   - `collision` (capa/propiedad que marca tiles intransitables)
   - capa de **objetos** para puntos de interés: spawn del player, puertas (triggers de
     entrada), posiciones de NPC, zonas de diálogo.
4. Exportar a `public/assets/maps/<escena>.json` (formato JSON de Tiled).
5. En Phaser:
   ```js
   this.load.tilemapTiledJSON('lobby', 'assets/maps/lobby.json');
   // ...
   const map = this.make.tilemap({ key: 'lobby' });
   const ts  = map.addTilesetImage('overworld_main', 'tiles_main', 16, 16);
   map.createLayer('ground', ts);
   map.createLayer('structures', ts);
   const over = map.createLayer('overhead', ts);
   over.setDepth(10);                  // el player camina por detrás
   const col = map.createLayer('collision', ts);
   col.setCollisionByProperty({ collides: true });
   this.physics.add.collider(player, col);
   ```

**Reglas de profundidad/colisión (errores clásicos a evitar):**
- El player y NPCs tienen `depth` intermedio; `overhead` siempre por encima.
- Edificios: cuerpo con colisión, **puerta** transitable con trigger de cambio de escena.
- NPCs: cuerpo con colisión + zona de interacción al frente para disparar diálogo.

---

## 9. Pipeline de recorte y convención de sprites animados

> **Regla central:** la salida del recorte es **UN sub-sheet PNG por personaje** (grilla de
> frames), **NUNCA un archivo por frame**. Phaser trocea el sub-sheet por índice
> automáticamente; partirlo en PNGs sueltos es incorrecto (más requests, sin ventaja).
> Los nombres "intuitivos" (walk_down, idle, etc.) viven en las **animaciones de código**,
> no en nombres de archivo.

### 9.1 Por qué un solo PNG y no frames sueltos
El sheet fuente `npc_overworld_full.png` tiene muchos personajes con espaciado de 1 px
horizontal y vertical. El script `FE/scripts/slice-sprites.mjs` recorta los 12 frames
de cada personaje (16×24 cada uno) **y los recompone en un sub-sheet limpio y regular sin
gaps** de 3 columnas × 4 filas = 12 frames → imagen final **48×96**. Ese sub-sheet se
carga una sola vez y Phaser lo indexa solo:
```js
this.load.spritesheet('player_male',
  'assets/sprites/player/player_male.png',
  { frameWidth: 16, frameHeight: 24 });   // → frames 0..11 automáticos
```
La enfermera es la única excepción: 4 frames idle recompuestos en 4×1 = **64×24**
(ver §4.4 y §4.2).

### 9.2 Archivos de salida (nombres fijos, todo minúscula)
```
public/assets/sprites/player/player_male.png      # 48×96, 12 frames
public/assets/sprites/player/player_female.png    # 48×96, 12 frames
public/assets/sprites/npcs/profesor.png           # 48×96, 12 frames
public/assets/sprites/npcs/npc_m1.png             # 48×96, civil masculino
public/assets/sprites/npcs/npc_m2.png             # 48×96
public/assets/sprites/npcs/npc_f1.png             # 48×96, civil femenino
public/assets/sprites/npcs/npc_f2.png             # 48×96
public/assets/sprites/npcs/enfermera.png          # 64×24, 4 frames idle
```
`npc_overworld_full.png` queda como **fuente inmutable**; `player_sprites_full.png` queda
como referencia histórica (no se usa en el pipeline — los players salen del sheet de NPCs).

### 9.3 Mapa de frames (idéntico para player y NPCs)
Cada sub-sheet, en orden de filas:
| Fila | Frames | Dirección |
|---|---|---|
| 0 | 0, 1, 2 | abajo (down) |
| 1 | 3, 4, 5 | arriba (up) |
| 2 | 6, 7, 8 | izquierda (left) |
| 3 | 9, 10, 11 | derecha (right) |

Patrón de cada fila: **`[quieto, paso A, quieto, paso B]`** representado en 3 frames como
`[paso A, QUIETO (centro), paso B]`.

### 9.4 Stand / idle: NO es un sprite aparte
**No existe un asset de "parado" separado.** El frame de reposo de cada dirección es el
**frame central** de su fila:
| Dirección | Frame idle |
|---|---|
| down  | 1 |
| up    | 4 |
| left  | 7 |
| right | 10 |

Al detenerse, el actor muestra el frame central de la **última dirección encarada**. El
agente NO debe buscar, generar ni inventar un sprite de stand: usa estos índices.

### 9.5 Convención de nombres de ANIMACIONES (en código)
Formato: **`<actor>_walk_<dir>`**. El idle no es animación, es `setFrame(<idle>)`.
```js
// ejemplo para player_male
this.anims.create({ key: 'player_male_walk_down',  frames: this.anims.generateFrameNumbers('player_male', { frames: [0,1,2] }),  frameRate: 6, repeat: -1 });
this.anims.create({ key: 'player_male_walk_up',    frames: this.anims.generateFrameNumbers('player_male', { frames: [3,4,5] }),  frameRate: 6, repeat: -1 });
this.anims.create({ key: 'player_male_walk_left',  frames: this.anims.generateFrameNumbers('player_male', { frames: [6,7,8] }),  frameRate: 6, repeat: -1 });
this.anims.create({ key: 'player_male_walk_right', frames: this.anims.generateFrameNumbers('player_male', { frames: [9,10,11] }), frameRate: 6, repeat: -1 });
// idle al soltar tecla:
player.anims.stop(); player.setFrame(1); // 1=down idle, 4=up, 7=left, 10=right
```
Para cada NPC se replica con su prefijo: `npc_m1_walk_down`, etc.

### 9.6 Verificación obligatoria y chroma key
Antes de fijar los índices, el agente **abre el sub-sheet recortado y lo verifica
visualmente**. Si el orden de filas no coincide con 9.3 (puede pasar por cómo cae el
recorte), corrige los índices y **lo deja anotado en este MD**. Lo que se ve en el sheet
manda sobre la tabla.

**Chroma key (transparencia del fondo) — implementación FD-05:** el sheet mezcla zonas con
fondo naranja, verde y blanco, e incluso varía **dentro de una misma fila** (la enfermera
tiene 3 frames naranja + 1 verde). Por eso el script samplea el color de fondo **por
frame**, leyendo el píxel (0,0) del frame recortado — siempre es bg porque el sprite va
centrado abajo. Cualquier píxel dentro de la tolerancia ±8 RGB respecto al sample pasa a
`alpha=0`. Si en el futuro se incorpora un personaje cuyo sprite llegue a la esquina
superior-izquierda del frame, ajustar la estrategia (sample en otra esquina libre o
chroma key explícito por personaje).

---

### 10 # Especificación de Estética — Diálogos y Modales estilo Pokémon GBA

> Todos los diálogos y modales de la interfaz siguen esta estética: caja de mensaje clásica de Pokémon (Game Boy Advance, FireRed/LeafGreen) con detalles modernos (radios suaves, sombras y tipografía limpia).

---

## Tipografías (Google Fonts)

| Rol | Fuente | Uso |
|-----|--------|-----|
| Pixel / títulos / diálogos | **Silkscreen** | Títulos, etiquetas, texto de diálogo |
| Mono retro / números | **VT323** | Descripciones largas y cifras grandes |
| Sans moderna / UI secundaria | **Outfit** | Subtítulos y datos secundarios |

Render pixel-perfect en sprites e imágenes pixeladas:
```css
image-rendering: pixelated;
```

---

## Superficie de caja (común a diálogos y modales)

| Propiedad | Valor |
|-----------|-------|
| Fondo | Degradado vertical `#f8fbff` (arriba) → `#e7eefb` (abajo) |
| Color de texto base | `#20283a` (tinta oscura azulada) |
| Borde exterior | `3px solid #2b3550` |
| Border-radius | `12px` (modales grandes: `18px`) |
| Sombra dura (retro) | `0 5px 0 #98a4c4` |
| Sombra difusa (moderna) | `0 16px 36px -12px rgba(0,0,0,.6)` |

### Doble borde interno (pseudo-elemento)

```css
/* Diálogos y modales estándar */
inset: 4px;
border: 1.5px solid #b9c6e0;
border-radius: 8px;
pointer-events: none;

/* Modales grandes */
inset: 5px;
border-radius: 13px;
```

---

## Diálogos (caja de NPC / carteles)

### Layout y posición

```css
position: fixed;
bottom: 14px;
left: 50%;
transform: translateX(-50%);
width: calc(100% - 28px);
max-width: 560px;
```

### Etiqueta de hablante (`who`)

Tab flotante en esquina superior izquierda:

```css
position: absolute;
top: -13px;
left: 14px;
background: #e23b3b;
color: #fff;
border: 2px solid #2b3550;
border-radius: 7px;
padding: 3px 10px;
font-family: Silkscreen;
font-size: 9px;
letter-spacing: .5px;
```

### Texto

- Fuente: **Silkscreen**, `14px`, `line-height: 1.5`
- Efecto **typewriter**: revela el texto carácter por carácter (~`22ms` por letra)
- Sonido de **blip** por carácter

### Indicador de avance

```
ESPACIO ▸
```

```css
position: absolute;
bottom: right;
font-family: Silkscreen;
font-size: 8px;
color: #8a96b4;
animation: blink 1s step-end infinite;
```

### Comportamiento

| Acción | Resultado |
|--------|-----------|
| `ESPACIO` / `Enter` / Clic (texto en curso) | Completa el texto de golpe |
| `ESPACIO` / `Enter` / Clic (texto completo) | Avanza a la siguiente línea |
| Última línea completada | Cierra el diálogo |
| `ESC` | Cierra el diálogo |

---

## Modales (PC/almacenamiento, detalle de carta, ayuda, etc.)

### Overlay de fondo

```css
background: radial-gradient(120% 100% at 50% -10%, rgba(20,30,48,.55), rgba(4,6,10,.8));
animation: fadeIn .18s ease;  /* opacity: 0 → 1 */
```

### Tipografía interna

| Elemento | Fuente | Tamaño | Color |
|----------|--------|--------|-------|
| Encabezados / títulos | Silkscreen | `14–16px` | `#20283a` · `letter-spacing: .5px` |
| Descripciones y cifras | VT323 | — | — |
| Subtítulos y datos secundarios | Outfit | — | `#46546f` (medio) / `#76829e` (tenue) |

---

## Botones

### Botón estándar

```css
background: #fff;
border: 2px solid #2b3550;
border-radius: 11px;
box-shadow: 0 3px 0 #b9c6e0;
font-family: Silkscreen;
font-size: 11px;
```

| Estado | Cambio |
|--------|--------|
| `:hover` | Sube `-1px` · borde → `#e23b3b` |
| `:active` | Baja `2px` |

### Botón primario (acción principal)

```css
background: linear-gradient(#ffd84a, #f6b800);
color: #1c1500;
box-shadow: 0 4px 0 #b88600;
```

### Botón de cerrar (×)

```css
width: 38px;
height: 38px;
background: #fff;
border: 2px solid #2b3550;
border-radius: 10px;
box-shadow: 0 3px 0 #b9c6e0;
/* hover: fondo/borde → #e23b3b */
```

---

## Chips / Pills

```css
background: #fff;
border: 2px solid #2b3550;
border-radius: 999px;
font-family: Silkscreen;
font-size: 9px;
```

Cuando están **activos**: se rellenan con el color de acento correspondiente.

---

## Separadores y barras

| Elemento | Estilo |
|----------|--------|
| Separadores internos | `2px solid #cdd7e8` |
| Barras superior/inferior | `background: #eef3fb` |

---

## Acentos de marca

| Nombre | Color |
|--------|-------|
| Rojo Pokémon | `#e23b3b` |
| Amarillo | `#ffcb05` |
| Dorado | `#f6b800` |
| Azul | `#2a4fb0` |

---

> **Regla de coherencia:** mantener esta misma estética en cualquier ventana, modal o diálogo nuevo que se cree, para que toda la interfaz sea consistente.


## 11. Checklist para el agente (antes de dar por hecha una escena)

- [ ] ¿Todos los assets usados están en `public/assets/` y listados en este MD?
- [ ] ¿`pixelArt: true` / `NEAREST` activo? ¿Escala ×3 consistente?
- [ ] ¿Caminata animada en las 4 direcciones con frames verificados contra el sheet?
- [ ] ¿Tilemap por capas, con `collision` y `overhead` correctos?
- [ ] ¿Puertas con trigger y NPCs con zona de interacción?
- [ ] ¿Solo se usaron caminatas normales (sin bici/surf/batalla)?
- [ ] ¿Cada personaje es UN sub-sheet 48×64 (no frames sueltos) y el idle usa el frame central?
- [ ] ¿Las animaciones siguen el naming `<actor>_walk_<dir>`?
- [ ] ¿La UI (diálogos, perfil, inventario) usa marcos 9-slice de `menu_frames` cuando ya esté disponible?
