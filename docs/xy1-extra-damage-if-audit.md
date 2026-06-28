# XY1 — Auditoría de la familia EXTRA_DAMAGE_IF (#466)

Fuente: tabla `cards` (caché local de pokemontcg.io v2), set `xy1`, parseando
`attacks_json` y filtrando `text ILIKE '%more damage%' OR '%for each%'`.

El classifier de #458 etiquetó esta familia como "~30 ataques", pero ese filtro
mezcla varias familias distintas. Esta auditoría separa lo que **es** un
modificador condicional del daño impreso (alcance real de #466) de lo que
pertenece a otras issues.

## En alcance de #466 — registrados

Modelados con `DamageCondition` + `ExtraDamageIfEffect` (suma a `extraBaseDamage`,
que `CalculateDamageHandler` pliega sobre la base antes de la x2 de Debilidad).

### Per-unit ("for each …")

| Carta | Ataque | Base | Condición | Bono |
|-------|--------|------|-----------|------|
| xy1-26 Delphox | Blaze Ball | 50+ | `PerEnergyAttached(ATTACKER, FIRE)` | +20/u |
| xy1-35 Lapras | Hydro Pump | 10+ | `PerEnergyAttached(ATTACKER, WATER)` | +20/u |
| xy1-99 Dodrio | Rage | 20+ | `PerDamageCounter(ATTACKER)` | +10/u |
| xy1-101 Dunsparce | Second Bite | 10+ | `PerDamageCounter(DEFENDER)` | +10/u |
| xy1-17 Vivillon | Colorful Wind | 30+ | `PerDistinctBasicEnergyType(ATTACKER)` | +30/tipo |

### Coin-flip puro ("Flip a coin. If heads, +X")

Sin condición de estado: `onHeads(ExtraDamageIfEffect(Always, X))`.

| Carta | Ataque | Base | Bono |
|-------|--------|------|------|
| xy1-66 Gurdurr / xy1-65 Timburr | Pummel | 20+ | +20 |
| xy1-109 Herdier | Jump On | 50+ | +20 |
| xy1-37 Panpour | Water Splash | 10+ | +20 |
| xy1-102 Taillow | Aerial Ace | 10+ | +30 |

### Condición de estado del juego (bono fijo)

| Carta | Ataque | Base | Condición | Bono |
|-------|--------|------|-----------|------|
| xy1-34 Starmie | Core Splash | 60+ | `IfHasAnyEnergyType(ATTACKER, PSYCHIC)` | +30 |
| xy1-80/145 Skarmory-EX | Tailspin Piledriver | 80+ | `IfDefenderHasAnyDamageCounter` | +40 |
| xy1-110 Stoutland | Bite Off | 60+ | `IfDefenderIsEX` | +60 |
| xy1-3 Weedle | Leaf Munch | 10+ | `IfDefenderHasType(GRASS)` | +20 |
| xy1-64 Solrock | Cosmic Spin | 10+ | `IfBenchHas("Lunatone")` | +30 |

## Fuera de alcance de #466

### Colisión de nombre en el registry (no registrable por nombre)

- **Quick Attack** — Illumise (xy1-9, +20) y Pikachu (xy1-42, +10) comparten
  nombre con bono distinto. El `AttackEffectRegistry` mapea por nombre exacto, así
  que no se puede distinguir. Mismo problema documentado para "Flamethrower";
  pendiente de keying por `card-id + nombre` (#464).

### Otras familias

| Familia | Issue | Ataques |
|---------|-------|---------|
| DMG_TIMES_X / "damage for each heads" | #469 | Bibarel Double Headbutt, Corsola Spiny Rush, Dodrio Endeavor, Mr. Mime Slap Down, Scolipede Random Peck, Tauros Seething Anger, Rhyperior Rock Black, Yveltal-EX Evil Ball |
| "You may do +X" (opcional / con costo, interactivo) | #464 | Bibarel Hypno Headbutt, Emolga-EX Electron Crush, Gogoat Charge Dash, Magcargo Magma Mantle |
| Turn-spanning ("during your next turn …") | #470 | Bisharp Metal Wallop |

### Composites con efecto adicional (daño condicional + otro efecto)

Quedan fuera de este PR porque mezclan el bono de daño con un efecto de status
que excede el modelo de #466:

- **Conkeldurr Wake-Up Slap** — `IfDefenderHasAnyStatus` +60 **y** remueve todas
  las condiciones del defensor (falta un leaf "remove conditions").
- **Conkeldurr Dynamic Punch** — `onHeads`: +40 **y** confunde. Hoy está
  registrado solo con el Confuse (sin el +40); cerrarlo requiere combinar
  `ExtraDamageIfEffect` con el `ApplyConditionEffect` existente vía
  `CompositeEffect`.
