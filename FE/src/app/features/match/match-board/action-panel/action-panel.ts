import { ChangeDetectionStrategy, Component, inject, input, output, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';

import { GbaBox } from '../../../../shared/ui-gba/gba-box/gba-box';
import { GbaButton } from '../../../../shared/ui-gba/gba-button/gba-button';
import { GbaModal } from '../../../../shared/ui-gba/gba-modal/gba-modal';
import { MatchBoardFacadeService } from '../match-board.facade';

@Component({
  selector: 'app-action-panel',
  imports: [GbaBox, GbaButton, GbaModal],
  templateUrl: './action-panel.html',
  styleUrl: './action-panel.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MatchActionPanel {
  private readonly facade = inject(MatchBoardFacadeService);

  protected readonly isMyTurn = toSignal(this.facade.isMyTurn$, { initialValue: false });
  protected readonly surrenderDialogOpen = signal(false);

  readonly pending = input<boolean>(false);
  readonly endTurnRequested = output<void>();
  readonly surrenderConfirmed = output<void>();

  protected openSurrenderDialog(): void {
    this.surrenderDialogOpen.set(true);
  }

  protected closeSurrenderDialog(): void {
    this.surrenderDialogOpen.set(false);
  }

  protected onEndTurnPressed(): void {
    this.endTurnRequested.emit();
  }

  protected onSurrenderConfirmed(): void {
    this.surrenderDialogOpen.set(false);
    this.surrenderConfirmed.emit();
  }
}
