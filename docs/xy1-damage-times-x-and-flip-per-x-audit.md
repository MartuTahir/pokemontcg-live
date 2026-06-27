# XY1 — Auditoría de las familias DMG_TIMES_X y FLIP_PER_X (#468)

Fuente: pokemontcg.io v2, `set.id=xy1` (146 cartas, 202 ataques), parseo del
campo `attacks[].text` por regex con clasificación manual posterior.

El comment de #458 estimaba `~12 DMG_TIMES_X` y `~10 FLIP_PER_X`. La auditoría
confirma la primera (11 reales) pero baja la segunda fuerte (2 reales). La
diferencia salía de mezclar FLIP_PER_X con la sub-familia EXTRA_DAMAGE_IF
"flip N coins, +X more damage for each heads" que es alcance de #466 — está
listado al final, fuera de scope.

## DMG_TIMES_X — el daño base **es** el multiplicador (suffix `×`)

Modeladas con `DynamicDamageEffect(damagePerUnit, countSource)`. La leaf
implementa `applyDamageModifier(ctx)` y acumula sobre `extraBaseDamage`
(reusando el hook que dejó instalado #466). El catálogo del ataque queda con
`baseDamage = null`; toda la base sale del producto `damagePerUnit × count`,
que `CalculateDamageHandler` pliega antes de la x2 de Debilidad.

`CountSource` es una Strategy enchufable:

| `CountSource` | Devuelve `count(ctx)` |
|---|---|
| `FixedHeads(int flips)` | `coin.flipN(flips).heads()` |
| `HeadsUntilTails()` | flip hasta sacar tails, devuelve la racha de heads |
| `HeadsFromStateFlips(StateCounter source)` | `coin.flipN(source.count(ctx)).heads()` |
| `StateCount(StateCounter source)` | `source.count(ctx)` (sin flips) |

`StateCounter` cuenta una propiedad concreta del state:
`BenchedPokemonCount`, `EnergyAttachedCount(side, type?)`,
`DamageCountersOn(side)`.

### En alcance (11 ataques)

#### Per heads, flip N fijo (6)

| Carta | Ataque | Base | `flips` | `damagePerHead` |
|---|---|---:|---:|---:|
| xy1-5 Beedrill | Flash Needle | 40× | 3 | 40 |
| xy1-12 Chespin | Pin Missile | 10× | 4 | 10 |
| xy1-32 Cloyster | Spike Cannon | 30× | 5 | 30 |
| xy1-84 Doublade | Dual Blades | 30× | 2 | 30 |
| xy1-98 Doduo | Double Hit | 30× | 2 | 30 |
| xy1-107 Bibarel | Double Headbutt | 30× | 2 | 30 |

`CountSource = FixedHeads(N)`. Bibarel usa redacción variante
("damage for each heads") pero la mecánica es idéntica.

#### Per heads, flip hasta tails (1)

| Carta | Ataque | Base | `damagePerHead` |
|---|---|---:|---:|
| xy1-52 Whirlipede | Continuous Tumble | 30× | 30 |

`CountSource = HeadsUntilTails()`.

#### Per heads, flips dependen del state (2)

| Carta | Ataque | Base | Flips source | `damagePerHead` |
|---|---|---:|---|---:|
| xy1-62 Rhyperior | Rock Black | 50× | Fighting Energy attached to self | 50 |
| xy1-100 Tauros | Seething Anger | 30× | damage counters on self | 30 |

`CountSource = HeadsFromStateFlips(EnergyAttachedCount(ATTACKER, FIGHTING))`
y `HeadsFromStateFlips(DamageCountersOn(ATTACKER))`.

#### State directo, sin flips (2)

| Carta | Ataque | Base | State source | `damagePerUnit` |
|---|---|---:|---|---:|
| xy1-43 Raichu | Circle Circuit | 20× | benched Pokémon | 20 |
| xy1-90 Wigglytuff | Balloon Barrage | 20× | Energy attached to self (all types) | 20 |

`CountSource = StateCount(BenchedPokemonCount)` y
`StateCount(EnergyAttachedCount(ATTACKER, null))`.

### Efecto compuesto fuera del alcance puro

- **Beedrill Flash Needle (xy1-5)** — además de DMG_TIMES_X tiene un tertiary:
  *"If all of them are heads, prevent all effects of attacks, including damage,
  done to this Pokémon during your opponent's next turn."* Es turn-spanning y
  cae en el modelo de #470 (ya mergeado, `PreventDamageModifier`). Se registra
  como `CompositeEffect(DynamicDamageEffect(...), IfAllHeadsPreventNextTurn)`.
  La leaf turn-spanning ya existe; queda confirmar el wiring sin agregar
  primitivos.

## FLIP_PER_X — flipea N, aplica efecto interno por cada heads/tails

Decorator multi-aplicador: `FlipNPerEffectEffect(flips, perResult, side)` con
`side ∈ {HEADS, TAILS}`. Hookea `applyPostDamage` y llama
`perResult.applyPostDamage(ctx)` tantas veces como `count` salga del lado
indicado.

### En alcance (2 ataques)

| Carta | Ataque | Base | Flips | Side | Inner effect |
|---|---|---:|---:|---|---|
| xy1-35 Lapras | Seafaring | — | 3 | HEADS | `AttachEnergyFromDiscard(WATER, BENCH)` (#467) |
| xy1-76 Malamar | Mental Trash | — | 4 | TAILS | `OpponentDiscardRandomFromHand(1)` (existente) |

Notas de wiring:

- **Seafaring** depende del leaf `AttachEnergyFromDiscard` que dejó #467 con
  `EnergySource.DISCARD, AttachDestination.SELECTED`. El issue padre lo
  marcaba como "depende de #467/#468" para esperar esta combinación.
- **Mental Trash** es la única variante TAILS del set y la única donde
  **el oponente** flipea. El leaf interno (`OpponentDiscardRandomFromHand`)
  cae en la familia random-discard de #464 ya mergeada — verificar nombre
  exacto de la clase en el catálogo al codear.

## Fuera de alcance — pertenecen a otras familias

### EXTRA_DAMAGE_IF (#466) — variantes coin-flip aditivas

"Flip N coins. This attack does X **more** damage for each heads": base
plana **más** un bono aditivo. El suffix es `+`, no `×`. Es alcance de
**#466** modelado con `IfHeadsEffect` envolviendo
`ExtraDamageIfEffect(Always, X)` repetido N veces, o un equivalente per-heads
del condition (a definir por #466). Detectados pero **no registrados** hoy:

| Carta | Ataque | Base | Texto |
|---|---|---:|---|
| xy1-36 Corsola | Spiny Rush | 20+ | Flip a coin until you get tails. 20 more damage for each heads. |
| xy1-53 Scolipede | Random Peck | 20+ | Flip 2 coins. 20 more damage for each heads. |
| xy1-91 Mr. Mime | Slap Down | 40+ | Flip 2 coins. 20 more damage for each heads. |
| xy1-99 Dodrio | Endeavor | 50+ | Flip 2 coins. 20 more damage for each heads. |

**Follow-up**: abrir un comment de fix sobre #466 para que Mateo Conte los
registre (o pasarlo como issue nueva si #466 ya está cerrado y archivado).

### Yveltal-EX Evil Ball — hybrid additivo per-energy

| Carta | Ataque | Base | Texto |
|---|---|---:|---|
| xy1-79/144 Yveltal-EX | Evil Ball | 20+ | This attack does 20 more damage times the amount of Energy attached to **both** Active Pokémon. |

Base 20 plana **más** `20 × energías totales en ambos activos`. Es
EXTRA_DAMAGE_IF (#466) con un `DamageCondition` nuevo
`PerEnergyOnBothActives` que Mateo no había contemplado en
[`xy1-extra-damage-if-audit.md`](./xy1-extra-damage-if-audit.md). Mismo
follow-up.

## Primitivo compartido necesario en `engine.status`

- Agregar `default FlipNResult flipN(int times)` al interface `CoinFlipper`.
- Nuevo record `FlipNResult(int heads, int tails)` en el mismo paquete.

Ningún otro primitivo nuevo: `extraBaseDamage` y el hook
`applyDamageModifier` ya existen desde #466; `CalculateDamageHandler` no
se toca.

## Tests previstos

- Unit del `flipN()` con `CoinFlipper` scripteado (secuencias forzadas).
- Unit por `CountSource` (`FixedHeads`, `HeadsUntilTails`,
  `HeadsFromStateFlips`, `StateCount`).
- Unit de `DynamicDamageEffect` con `CountSource` mockeado: verifica que
  acumula `extraBaseDamage = damagePerUnit × count`.
- Unit de `FlipNPerEffectEffect`: el inner se invoca exactamente `count`
  veces, respetando `HEADS` vs `TAILS`.
- Integración por ataque (los 13) que exercise el pipeline real con
  `ScriptedCoinFlipper` y verifique la base resultante.
