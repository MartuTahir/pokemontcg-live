# Tilesets — paletas de celdas 16×16 para Tiled

Esta carpeta contiene los **tilesets** desde los que se construyen los mapas del overworld
en [Tiled](https://www.mapeditor.org/). Son las "paletas" desde las que se eligen las
celdas que se pintan en cada `.json` de `FE/public/assets/maps/`.

> **NO recortar, NO renombrar, NO recomprimir.** Los tilesets se importan tal cual a
> Tiled. Tiled + Phaser trocean internamente la grilla de 16×16; partirlos en celdas
> individuales sería contraproducente (rompe el atlas de textura GPU y multiplica los HTTP
> requests).

## Inventario (dimensiones + padding medidos)

| Archivo | Dimensión | Modo de uso | Padding entre celdas | Para qué |
|---|---|---|---|---|
| `overworld_main.png` | 477 × 800 | **Tileset 16×16 estándar** | 1 px transparente | Exteriores FRLG: pasto, caminos, agua, árboles, vallas, escaleras, bordes, interiores chicos. Base de Pewter City (FD-07). |
| `overworld_extra.png` | 754 × 521 | **Atlas de fachadas completas** (no se trocea en celdas de 16) | — | Frentes de edificios enteros pre-armados + objetos urbanos sueltos (carteles, buzones, fuentes). En Tiled se importa como **"Collection of Images"** o se coloca el bloque entero, NO se pinta tile a tile. |
| `overworld_misc.png` | 300 × 450 | **Tileset 16×16 estándar** | 1 px magenta (`#ff00ff`) | Tiles sueltos + edificios **mini** pre-compuestos (Centro / Mart / Gym chiquitos). Útil para prototipar un edificio sin componerlo tile a tile. |
| `buildings.png` | 1096 × 1090 | **Atlas crudo, NO es tileset 16×16** (corregido en FD-07: `1096/16=68.5`, padding interno no uniforme — no se importa directo a Tiled) | — | Fuente para slicing manual por edificio. Cada edificio que se necesite se recorta a `FE/public/assets/buildings/<nombre>.png` y se referencia desde `buildings/buildings.tsx` (Collection of Images). Ver [`../buildings/README.md`](../buildings/README.md). |
| `interior.png` | 3072 × 1024 | **Tileset 16×16 estándar** (calza limpio: `3072/16=192`, `1024/16=64`, sin padding) | **0 px** (`margin=0`, `spacing=0`) | **Interiores FRLG**: pisos, paredes, mostradores, máquinas de curación del Centro Pokémon, mobiliario (sillones, plantas, PCs), mesas, sillas, alfombras. Base de **todos** los interiores entrables del overworld. Importado vía `interior.tsx` (FD-08). |
| `animated_tiles.png` | 269 × 390 | **Tileset 16×16 estándar** | 1 px naranja | Tiles animados: agua de fuente, flores, etc. Opcional v1 — agregan vida. |
| `trainer_fan_club.png` | 176 × 272 | **Tileset 16×16 dedicado** (calza limpio: `176/16=11`, `272/16=17`, sin padding) | **0 px** (`margin=0`, `spacing=0`); `trans=#000000` | **Caso especial del Gym (FD-09):** derivado de la imagen de referencia FRLG `reference/maps/trainer_fan_club.png`. `interior` no tenía mobiliario suficiente para el Trainer Fan Club, así que el equipo acordó modelar un tileset dedicado. Importado vía `trainer_fan_club.tsx`. Único mapa que lo usa. |

### Detalles del padding / origen (importante para configurar Tiled)

Todos los tilesets de spriters-resource vienen con **1 px de separación entre cada
celda** y **un margen de N px desde la esquina (0,0)** hasta el inicio de la primera
celda — el origen no es (0,0) puro. Al importar en Tiled, configurar:

```
Edit Tileset > Margin: <medir px desde esquina hasta primer tile>
              > Spacing: 1
```

> Los valores exactos de `margin` por tileset se calibran en **FD-07** (al importar a
> Tiled por primera vez se ve si la grilla calza). Si calza con `margin=0`, mejor; si
> queda corrida, se ajusta hasta que la cuadrícula amarilla de Tiled caiga perfecto sobre
> los bordes de los tiles. **El PNG no se toca** — todo se resuelve con `margin/spacing`.

> Los colores de padding (transparente / magenta / naranja) son por diseño del ripper de
> spriters-resource y NO importan a Phaser: Tiled solo indexa las celdas internas, el
> padding queda fuera del índice.

### `overworld_extra` — caso especial

Este archivo **NO es un tileset 16×16 navegable**. Cada edificio está dibujado como una
unidad de varias decenas de tiles, sin grilla limpia entre ellos. Dos formas de usarlo en
Tiled:

1. **"Collection of Images"** (recomendado): recortar cada edificio como una imagen
   independiente al importarlo. Cada uno entra al mapa como un solo objeto grande.
2. **Tileset con tile grande** (ej. 16×16 igual): aceptar que cada edificio ocupa muchas
   celdas y colocar tile por tile copiando del original — más trabajo, menos limpio.

La decisión final se toma en FD-07/08/09 cuando aparezcan los casos concretos. Hasta
entonces, `overworld_extra` queda disponible pero **sin configuración de tileset
predefinida**.

## Asignación de tilesets por mapa (Tiled `.json` futuros)

| Mapa | Issue | Tilesets que importa |
|---|---|---|
| `pewter_city.json` (exterior) | FD-07 (#226) | `overworld_main` (suelo, caminos, decoración) + `buildings/buildings.tsx` (Collection of Images con edificios sliceados a mano) |
| `centro_pokemon.json` (interior) | FD-08 (#227) | **`interior`** (piso, paredes, mostrador, máquinas de curación, sillones, plantas, alfombra). No requiere slicing manual — todos los tiles del interior viven en `interior.png` como grilla 16×16 limpia. |
| `trainer_fan_club.json` (interior del Gym) | FD-09 (#231) | **`trainer_fan_club`** (tileset dedicado, no `interior`). Vive en `public/assets/tilesets/trainer_fan_club.{tsx,png}`. |

> **Excepción FD-09 (decisión de equipo):** a diferencia del Centro Pokémon (FD-08), el Gym
> **no** usa `interior`. Se evaluó y `interior` no tenía mobiliario suficiente para modelar el
> entorno del Trainer Fan Club, así que se acordó derivar un **tileset propio** de la imagen de
> referencia. El `.tsx` y su `.png` viven en `public/assets/tilesets/` (NO en `reference/`, que
> Angular no sirve) y el mapa los referencia con ruta relativa del repo (`../tilesets/...`).

> Si al armar el mapa hace falta un tile que ningún tileset tiene, **NO** descargar uno
> nuevo: ver si está en `overworld_misc` (versión mini) o componerlo con celdas existentes.
> Si realmente falta, levantar issue para discutir.

## Reglas de uso (recordatorio)

- **Pixel-perfect:** `pixelArt: true` en Phaser, filtro `NEAREST`. Cero antialiasing.
- **Tile base 16 × 16**: nunca pintar a mano un edificio en código.
- **Atlas único por carga:** un tileset = una `this.load.image(key, path)`. Tiled lo
  trocea solo:
  ```js
  this.load.image('tiles_main', 'assets/tilesets/overworld_main.png');
  // ...
  const map = this.make.tilemap({ key: 'pewter' });
  const ts  = map.addTilesetImage('overworld_main', 'tiles_main', 16, 16);
  map.createLayer('ground', ts);
  ```

## Decisión: naming FRLG vs `tileset_<scope>`

El cuerpo de la issue #225 sugería renombrar a `tileset_exterior.png`, `tileset_pokecenter.png`,
`tileset_gym.png`. **Se descartó** porque:

1. Cada mapa usa **varios tilesets juntos** (ej. Pewter = `overworld_main` + `overworld_extra` + `buildings`) — un solo nombre por scope colapsaría información y no se puede dividir limpio sin perder data.
2. Los nombres FRLG mantienen la **trazabilidad 1:1 con spriters-resource** (auditable).
3. `docs/frontend-assets-spec.md §5` y los ejemplos de carga en Phaser ya usan estos nombres.
4. El commit `0f11b14` (mergeado a `develop`) ya consolidó este naming en toda la
   estructura de `FE/public/assets/`.

## Atribución

Todos los tilesets provienen de **[The Spriters Resource](https://www.spriters-resource.com/game_boy_advance/pokemonfireredleafgreen/)**
(rip de **Pokémon FireRed / LeafGreen**, Nintendo / Game Freak, 2004). Uso académico no
comercial dentro del marco del TPI de Programación III (UTN-FRC). Se conservan los nombres
originales del archivo del ripper para facilitar la verificación.

## Cómo regenerar / actualizar

Si algún tileset original cambiara (lo cual sería raro — son rips fijos):

1. Sustituir el PNG en esta carpeta manteniendo nombre.
2. **No recomprimir** (importar tal cual con `cp`, no abrir y guardar desde un editor que
   pueda aplicar antialiasing).
3. Verificar con `sharp` que dimensiones y canales no cambiaron:
   ```bash
   cd FE && node -e "import('sharp').then(async({default:s})=>{const m=await s('public/assets/tilesets/overworld_main.png').metadata(); console.log(m.width,m.height,m.channels,m.hasAlpha)})"
   ```
4. Si cambiaron dimensiones, **revisar todos los `.json` de mapas que lo importan** — los
   índices de celda pueden haberse corrido.
