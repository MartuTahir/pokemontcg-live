import { ChangeDetectionStrategy, Component } from '@angular/core';

import { MatchBoard } from '../match-board/match-board';
import { MatchReconnectionBanner } from '../match-reconnection-banner/match-reconnection-banner';

/**
 * MB-12 — MatchPage shell (#317).
 *
 * Pure composition shell that mounts the reconnection banner and the board as
 * siblings. The banner renders as a fixed overlay (via gba-modal) so it sits
 * above the board without altering the board's layout. This component has zero
 * logic of its own — all display state lives in MatchReconnectionBanner.
 *
 * Registered as the routed component for `match/:id` (replaces MatchBoard
 * which becomes a plain child). MatchBoard tests are unaffected because they
 * import MatchBoard directly via TestBed without going through routing.
 */
@Component({
  selector: 'app-match-page',
  standalone: true,
  imports: [MatchReconnectionBanner, MatchBoard],
  templateUrl: './match-page.html',
  styleUrl: './match-page.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MatchPage {}
