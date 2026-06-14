# FE/scripts/

Scripts de mantenimiento del frontend que no son código de la app. Versionados para que
cualquier dev pueda regenerar artefactos derivados sin pasos manuales.

## Scripts disponibles

| Script | Comando | Para qué |
|---|---|---|
| `slice-sprites.mjs` | `npm run sprites:slice` | Recortar sub-sheets de player y NPCs desde `npc_overworld_full.png` (FD-05). |

---

## `slice-sprites.mjs` — Pipeline de sub-sheets de personajes

### Qué hace

Lee `FE/public/assets/sprites/npcs/npc_overworld_full.png` y, para cada personaje
definido en la tabla `TARGETS` del script, recorta sus 12 frames de caminata (o 4 de idle
para la enfermera) y los recompone en un sub-sheet limpio, **sin gaps**, listo para que
Phaser lo cargue con `frameWidth: 16, frameHeight: 24`.

Salida (todas las rutas relativas a `FE/public/assets/sprites/`):

| Sub-sheet | Tamaño | Frames |
|---|---|---|
| `player/player_male.png` | 48 × 96 | 12 (walking, 3×4) |
| `player/player_female.png` | 48 × 96 | 12 |
| `npcs/profesor.png` | 48 × 96 | 12 |
| `npcs/npc_m1.png` · `npc_m2.png` | 48 × 96 | 12 c/u |
| `npcs/npc_f1.png` · `npc_f2.png` | 48 × 96 | 12 c/u |
| `npcs/enfermera.png` | 64 × 24 | 4 (idle por dirección) |

Ver `docs/frontend-assets-spec.md §4` para el mapeo completo personaje ↔ fila del sheet y
`§9` para la convención de naming, animaciones y chroma key.

### Cuándo correrlo

- Cuando se agrega un personaje nuevo a la tabla `TARGETS` (editar el script + correr).
- Cuando cambia el sheet fuente (`npc_overworld_full.png`).
- Cuando se ajusta el layout medido (cambio de origen, stride o frame size).
- **Nunca a mano**: si necesitás un sprite, agregalo a `TARGETS` y regenerá. Los sub-sheets
  en `FE/public/assets/sprites/{player,npcs}/` no se editan en Photoshop.

### Cómo correrlo

Desde `FE/`:

```bash
# Inspeccionar el sheet fuente (dimensiones, stride, orígenes calculados)
npm run sprites:slice:inspect

# Generar TODOS los sub-sheets
npm run sprites:slice

# Generar uno solo
npm run sprites:slice -- --only player_male
```

El script es **idempotente**: correrlo N veces con el mismo input produce los mismos
PNGs byte-a-byte (modulo timestamps internos de zlib).

### Verificación visual (obligatoria — spec §9.6)

Después de generar, **abrí cada sub-sheet en Photoshop / GIMP / browser** y verificá:

1. **Tamaño exacto** según la tabla de arriba.
2. **Orden de filas** (para los 12-frame): row 0 = walking down, row 1 = up, row 2 = left,
   row 3 = right. El frame central de cada fila es el idle (parado).
3. **Fondo transparente** — no debe quedar halo naranja / verde / blanco del sheet fuente.
4. **Ningún píxel del sprite cortado** — el cuerpo del personaje queda entero dentro del
   frame de 16 × 24.
5. **Sin sangrado** de un frame al siguiente (los gaps de 1 px del fuente quedan eliminados).

Si algo está corrido, ajustar `ORIGIN_LEFT` / `ORIGIN_TOP` o las coords de la fila del
personaje y regenerar. **Lo que se ve en el sheet manda sobre la tabla.**

### Cómo funciona el chroma key

El sheet fuente mezcla zonas con fondo naranja (`rgb(255,127,39)` = "Used"), verde
("Unused") y blanco — e incluso varía **dentro de una misma fila** (ej. enfermera: 3
frames naranja + 1 verde). Por eso el script samplea el color de fondo **por frame**,
leyendo el píxel (0,0) del frame extraído — siempre cae en bg porque el sprite va
centrado abajo. Cualquier píxel dentro de tolerancia ±8 RGB respecto al sample pasa a
`alpha=0`.

Si en el futuro se incorpora un personaje cuyo sprite llegue a la esquina superior-izquierda
del frame, el (0,0) deja de ser bg → habrá que ajustar la estrategia (otro sample point o
chroma key explícito declarado en `TARGETS`).
