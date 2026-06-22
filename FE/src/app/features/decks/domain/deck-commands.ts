import type { WritableSignal } from '@angular/core';

import type { Card } from '../../../shared/models/card.model';
import type { DraftLine } from './deck-draft';

export interface DeckCommand {
  execute(): void;
  undo(): void;
}

function applyDelta(
  draft: WritableSignal<ReadonlyMap<string, DraftLine>>,
  card: Card,
  delta: number,
): void {
  const next = new Map(draft());
  const current = next.get(card.id)?.quantity ?? 0;
  const quantity = current + delta;
  if (quantity <= 0) {
    next.delete(card.id);
  } else {
    next.set(card.id, { card, quantity });
  }
  draft.set(next);
}

export class AddCardCommand implements DeckCommand {
  constructor(
    private readonly draft: WritableSignal<ReadonlyMap<string, DraftLine>>,
    private readonly card: Card,
  ) {}

  execute(): void {
    applyDelta(this.draft, this.card, +1);
  }

  undo(): void {
    applyDelta(this.draft, this.card, -1);
  }
}

export class RemoveCardCommand implements DeckCommand {
  constructor(
    private readonly draft: WritableSignal<ReadonlyMap<string, DraftLine>>,
    private readonly card: Card,
  ) {}

  execute(): void {
    applyDelta(this.draft, this.card, -1);
  }

  undo(): void {
    applyDelta(this.draft, this.card, +1);
  }
}

export class UndoRedoStack {
  private readonly past: DeckCommand[] = [];
  private readonly future: DeckCommand[] = [];

  execute(command: DeckCommand): void {
    command.execute();
    this.past.push(command);
    this.future.length = 0;
  }

  undo(): void {
    const cmd = this.past.pop();
    if (!cmd) return;
    cmd.undo();
    this.future.push(cmd);
  }

  redo(): void {
    const cmd = this.future.pop();
    if (!cmd) return;
    cmd.execute();
    this.past.push(cmd);
  }

  get canUndo(): boolean {
    return this.past.length > 0;
  }

  get canRedo(): boolean {
    return this.future.length > 0;
  }

  reset(): void {
    this.past.length = 0;
    this.future.length = 0;
  }
}
