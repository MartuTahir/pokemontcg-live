import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';

/**
 * GBA chip/pill — selectable. When selected it fills with `accent`. Exposes
 * `aria-pressed` for assistive tech. Hooks into card-type icons (FD-22).
 * See docs/design-system.md.
 */
@Component({
  selector: 'gba-chip',
  imports: [],
  templateUrl: './gba-chip.html',
  styleUrl: './gba-chip.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class GbaChip {
  readonly selected = input(false);
  readonly disabled = input(false);
  /** CSS color used as the fill when the chip is selected. */
  readonly accent = input<string>('var(--accent-red)');
  /** Emits the next selected state on toggle. */
  readonly toggled = output<boolean>();

  onClick(): void {
    if (this.disabled()) {
      return;
    }
    this.toggled.emit(!this.selected());
  }
}
