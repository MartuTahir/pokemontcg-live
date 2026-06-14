# Buildings — edificios atómicos para Tiled "Collection of Images"

Esta carpeta contiene cada edificio del overworld como **un PNG individual**, listo para
importar en Tiled vía un tileset tipo "Collection of Images" (ver `buildings.tsx` en esta
misma carpeta).

## Por qué no se usa `buildings.png` directo

`FE/public/assets/tilesets/buildings.png` (1096 × 1090) parecía un tileset 16×16 con
piezas grandes, pero al intentar calibrarlo en Tiled durante **FD-07** se descubrió:

- `1096 / 16 = 68.5` y `1090 / 16 = 68.125` — **no divisible por 16**, no puede ser un
  tileset 16×16 limpio.
- El padding interno entre edificios es **no uniforme** (típicamente ~5 px arriba + 1 px a
  la derecha de cada bloque, pero varía). Cualquier valor de `Margin` en Tiled corre
  algunos edificios y rompe otros.
- Es el mismo caso que `overworld_extra.png`: un atlas de fachadas pre-armadas, no una
  paleta de celdas.

Solución pragmática: **recortar cada edificio que se necesite como PNG individual** y
referenciarlo desde un único tileset "Collection of Images". Esto desacopla la calibración
de grid del problema (Collection of Images no tiene grid global).

## Convenciones del recorte (Photoshop manual)

Para cada edificio:

1. **Bounding box ajustado a la silueta visible** del edificio (sin padding extra a los
   lados ni abajo). Si el alto natural no es múltiplo de 16, agregar píxeles transparentes
   **arriba** hasta llegar — la base del edificio debe tocar el borde inferior del PNG.
2. **No centrar verticalmente.** El ancla de "Collection of Images" en Tiled es la esquina
   inferior-izquierda; si el edificio quedara centrado dentro del PNG, al estampar la base
   no caería sobre la celda clickeada.
3. **Fondo transparente.** Si la fuente tenía padding rosa/naranja/blanco, removerlo con
   `Select → Color Range`. Aplicar `Layer → Matting → Defringe (1 px)` si quedan halos.
4. **Formato:** PNG-24 + alpha (RGBA), 8 bits/canal, sRGB. **NO** PNG-8 paletizado.
5. **Dimensiones:** ancho y alto múltiplos de 16 (facilita encaje a grilla, no es estricto).

## Inventario (FD-07 — Pewter City)

| Archivo | Dimensión | Tiles | Fuente original | Usado en |
|---|---|---|---|---|
| `centro.png` | 80 × 80 | 5×5 | `buildings.png` | Centro Pokémon (Pewter) |
| `mart.png` | 64 × 64 | 4×4 | `buildings.png` | Mart (Pewter) |
| `gym.png` | 112 × 80 | 7×5 | `overworld_misc.png` (recorte exacto del Gym de Pewter, magenta removido) | Gym = Trainer Fan Club (Pewter) |
| `gym_alt.png` | 112 × 80 | 7×5 | `buildings.png` | **No usado** — alternativa de gym recortada de `buildings.png` antes de descubrir el Gym exacto en `overworld_misc`. Se conserva por si se necesita un segundo gym genérico en mapas futuros. |
| `museo.png` | 256 × 128 | 16×8 | `buildings.png` | Museo (Pewter) |
| `casa.png` | 80 × 64 | 5×4 | `buildings.png` | Casa genérica reutilizada para todas las casas de Pewter |

## Tileset Tiled — `buildings.tsx`

`buildings.tsx` es un tileset tipo **Collection of Images** que referencia los PNGs de
arriba. Cada edificio aparece como un "tile gigante" en el panel de Tiled. Se importa al
mapa con `Mapa → Añadir conjunto externo…`.

Los mapas hacen referencia al `.tsx` con path relativa
(`../buildings/buildings.tsx` desde `assets/maps/`).

## Limitaciones conocidas (tech-debt)

- **Edificios monolíticos:** cada PNG contiene techo + paredes en un solo blob. Phaser
  los dibuja a un único `depth`, por lo que el player se renderiza siempre por delante
  del edificio entero. En FRLG el techo iría en la capa `overhead` para que el player
  pueda caminar por detrás de la parte superior, pero eso requeriría sliceado adicional
  por edificio (pared/techo separados). Resolverlo es un follow-up; por ahora se
  compensa marcando como `collision` toda la huella del edificio (incluyendo el alero del
  techo).

## Cómo agregar un edificio nuevo

1. Recortarlo en Photoshop respetando las convenciones de arriba.
2. Guardarlo en esta carpeta como `<nombre>.png`.
3. Abrir `buildings.tsx` en Tiled → click en "+" → seleccionar el nuevo PNG.
4. Guardar el `.tsx`.
5. Listo: el edificio aparece en el panel del tileset en todos los mapas que lo importen.

## Atribución

Recortes derivados de **[The Spriters Resource](https://www.spriters-resource.com/game_boy_advance/pokemonfireredleafgreen/)**
(rip de **Pokémon FireRed / LeafGreen**, Nintendo / Game Freak, 2004). Uso académico no
comercial dentro del marco del TPI de Programación III (UTN-FRC).
