import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';

import { GbaButton } from '../../../../shared/ui-gba/gba-button/gba-button';
import { GbaModal } from '../../../../shared/ui-gba/gba-modal/gba-modal';
import { MatchBoardFacadeService } from '../match-board.facade';

@Component({
  selector: 'app-action-panel',
  imports: [GbaButton, GbaModal],
  templateUrl: './action-panel.html',
  styleUrl: './action-panel.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MatchActionPanel {
  private readonly facade = inject(MatchBoardFacadeService);

  protected readonly isMyTurn = toSignal(this.facade.isMyTurn$, { initialValue: false });
  protected readonly surrenderDialogOpen = signal(false);

  protected openSurrenderDialog(): void {
    this.surrenderDialogOpen.set(true);
  }

  protected closeSurrenderDialog(): void {
    this.surrenderDialogOpen.set(false);
  }
}
