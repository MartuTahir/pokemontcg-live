import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';

import type { Card } from '../../../../shared/models/card.model';
import { MAX_COPIES, type DraftLine } from '../../domain/deck-draft';

/**
 * Lines of the deck draft (#72): one row per card with its copy count and
 * +/- actions. Rows whose name exceeds the RF-04 copy limit arrive flagged in
 * `overLimit` and are highlighted. Pure presentation — the page owns the draft.
 */
@Component({
  selector: 'app-deck-panel',
  imports: [],
  templateUrl: './deck-panel.html',
  styleUrl: './deck-panel.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DeckPanel {
  readonly lines = input.required<readonly DraftLine[]>();
  /** Card names over the RF-04 copy limit, computed by the page. */
  readonly overLimit = input.required<ReadonlySet<string>>();

  readonly increment = output<Card>();
  readonly decrement = output<Card>();

  protected readonly maxCopies = MAX_COPIES;
}
