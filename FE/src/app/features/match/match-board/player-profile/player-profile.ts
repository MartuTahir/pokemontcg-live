import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';

import { GbaAvatar } from '../../../../shared/ui-gba/gba-avatar/gba-avatar';

/**
 * Bloque de perfil del jugador o del rival en el tablero (north-star
 * §Perfil del jugador). Avatar + nombre + 6 pips de premios.
 *
 * NO es una carta — es un bloque de identidad por eso no se compone
 * sobre `<gba-slot-empty>`. Usa el `<gba-avatar>` existente con override
 * de tamaño y `--profile-accent-*` del DS para colorear el borde según
 * la variante.
 *
 * El input `variant` selecciona la paleta: `'player'` → borde dorado
 * (`--profile-accent-player`), `'opponent'` → borde rojo
 * (`--profile-accent-opponent`).
 */
@Component({
  selector: 'app-player-profile',
  imports: [GbaAvatar],
  templateUrl: './player-profile.html',
  styleUrl: './player-profile.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    class: 'player-profile',
    '[class.player-profile--player]': "variant() === 'player'",
    '[class.player-profile--opponent]': "variant() === 'opponent'",
  },
})
export class MatchPlayerProfile {
  readonly username = input.required<string>();
  readonly variant = input.required<'player' | 'opponent'>();
  /** Sprite real del personaje cuando esté disponible; null mientras tanto. */
  readonly avatarSrc = input<string | null>(null);
  /** Total de premios ganados (de 0 a 6). MB-02 alimenta esto vía MatchState. */
  readonly prizesTaken = input<number>(0);
  /** Cantidad de cartas en mano del rival. `null` para el perfil del jugador propio. */
  readonly handCount = input<number | null>(null);

  /** Array de 6 pips para `@for`: cada posición se rellena si `i < prizesTaken`. */
  protected readonly prizePips = computed(() =>
    Array.from({ length: 6 }, (_, i) => i < this.prizesTaken()),
  );
}
