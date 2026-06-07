import { ChangeDetectionStrategy, Component, input } from '@angular/core';

import type { DeckViolation } from '../../../../shared/models/deck.model';

/**
 * Actionable list of RF-04 violations (#72, RNF-06): each entry tells the user
 * what is wrong and how to fix it. Renders a success state when the draft is
 * clean. Pure presentation — violations come computed from the page (local
 * mirror plus any server-reported ones).
 */
@Component({
  selector: 'app-validation-panel',
  imports: [],
  templateUrl: './validation-panel.html',
  styleUrl: './validation-panel.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ValidationPanel {
  readonly violations = input.required<readonly DeckViolation[]>();
}
