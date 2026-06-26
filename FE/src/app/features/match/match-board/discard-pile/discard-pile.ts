import {
  ChangeDetectionStrategy,
  Component,
  computed,
  input,
  output,
} from '@angular/core';

import { GbaSlotEmpty } from '../../../../shared/ui-gba/gba-slot-empty/gba-slot-empty';
import type { CardView } from '../board.models';
import { HandCard } from '../player-hand/hand-card/hand-card';

/**
 * Slot de descarte tappable: muestra la carta superior boca arriba más un
 * contador con la cantidad total. Si el descarte está vacío muestra el
 * `<gba-slot-empty>` y no es interactivo.
 *
 * El componente no decide qué hacer al tocarlo — emite `pressed` y el padre
 * resuelve (abrir preview, disparar selección de target, etc.).
 *
 * Hook para #402: `targetState` permite resaltar la pila cuando hay una
 * carta Entrenador con `TargetMode = 'discard'` activa.
 */
@Component({
  selector: 'app-discard-pile',
  imports: [GbaSlotEmpty, HandCard],
  templateUrl: './discard-pile.html',
  styleUrl: './discard-pile.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    class: 'discard-pile',
    '[attr.role]': 'isInteractive() ? "button" : "presentation"',
    '[attr.tabindex]': 'isInteractive() ? 0 : null',
    '[attr.aria-label]': 'hostLabel()',
    '[attr.data-target-state]': 'targetState()',
    '[class.discard-pile--valid]': 'targetState() === "valid"',
    '[class.discard-pile--invalid]': 'targetState() === "invalid"',
    '[class.discard-pile--empty]': '!isInteractive()',
    '(click)': 'onActivate($event)',
    '(keydown.enter)': 'onActivate($event)',
    '(keydown.space)': 'onActivate($event)',
  },
})
export class DiscardPile {
  readonly topCard = input<CardView | null>(null);
  readonly count = input<number>(0);
  readonly ariaLabel = input<string>('Descarte');
  readonly targetState = input<'valid' | 'invalid' | null>(null);

  readonly pressed = output<void>();

  protected readonly isInteractive = computed(() => this.count() > 0);

  protected readonly hostLabel = computed(() =>
    this.isInteractive()
      ? `${this.ariaLabel()} — ${this.count()} cartas`
      : `${this.ariaLabel()} (vacío)`,
  );

  protected onActivate(event: Event): void {
    if (!this.isInteractive()) return;
    event.preventDefault();
    this.pressed.emit();
  }
}
