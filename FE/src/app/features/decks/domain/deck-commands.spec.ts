import { signal } from '@angular/core';

import type { Card } from '../../../shared/models/card.model';
import { AddCardCommand, RemoveCardCommand, UndoRedoStack } from './deck-commands';
import type { DraftLine } from './deck-draft';

const STUB_CARD: Card = {
  id: 'xy1-1',
  name: 'Bulbasaur',
  type: 'POKEMON_BASICO',
  elementType: 'GRASS',
  hp: 60,
  cardNumber: '1',
  imageUrl: '',
  setCode: 'xy1',
  attacks: [],
};

describe('AddCardCommand', () => {
  it('execute agrega una copia al draft', () => {
    const draft = signal<ReadonlyMap<string, DraftLine>>(new Map());
    new AddCardCommand(draft, STUB_CARD).execute();
    expect(draft().get('xy1-1')?.quantity).toBe(1);
  });

  it('undo elimina la copia agregada', () => {
    const draft = signal<ReadonlyMap<string, DraftLine>>(new Map());
    const cmd = new AddCardCommand(draft, STUB_CARD);
    cmd.execute();
    cmd.undo();
    expect(draft().has('xy1-1')).toBeFalse();
  });

  it('execute sobre carta existente incrementa la cantidad', () => {
    const draft = signal<ReadonlyMap<string, DraftLine>>(
      new Map([['xy1-1', { card: STUB_CARD, quantity: 2 }]]),
    );
    new AddCardCommand(draft, STUB_CARD).execute();
    expect(draft().get('xy1-1')?.quantity).toBe(3);
  });
});

describe('RemoveCardCommand', () => {
  it('execute quita una copia del draft', () => {
    const draft = signal<ReadonlyMap<string, DraftLine>>(
      new Map([['xy1-1', { card: STUB_CARD, quantity: 2 }]]),
    );
    new RemoveCardCommand(draft, STUB_CARD).execute();
    expect(draft().get('xy1-1')?.quantity).toBe(1);
  });

  it('execute elimina la entrada cuando la cantidad llega a 0', () => {
    const draft = signal<ReadonlyMap<string, DraftLine>>(
      new Map([['xy1-1', { card: STUB_CARD, quantity: 1 }]]),
    );
    new RemoveCardCommand(draft, STUB_CARD).execute();
    expect(draft().has('xy1-1')).toBeFalse();
  });

  it('undo restituye la copia quitada', () => {
    const draft = signal<ReadonlyMap<string, DraftLine>>(
      new Map([['xy1-1', { card: STUB_CARD, quantity: 1 }]]),
    );
    const cmd = new RemoveCardCommand(draft, STUB_CARD);
    cmd.execute();
    cmd.undo();
    expect(draft().get('xy1-1')?.quantity).toBe(1);
  });
});

describe('UndoRedoStack', () => {
  it('canUndo es false cuando la pila está vacía', () => {
    expect(new UndoRedoStack().canUndo).toBeFalse();
  });

  it('canRedo es false cuando no se hizo undo', () => {
    expect(new UndoRedoStack().canRedo).toBeFalse();
  });

  it('undo después de 5 adds deja 4 cartas en el draft', () => {
    const draft = signal<ReadonlyMap<string, DraftLine>>(new Map());
    const stack = new UndoRedoStack();
    for (let i = 0; i < 5; i++) {
      stack.execute(new AddCardCommand(draft, STUB_CARD));
    }
    stack.undo();
    expect(draft().get('xy1-1')?.quantity).toBe(4);
  });

  it('redo re-aplica el comando deshecho', () => {
    const draft = signal<ReadonlyMap<string, DraftLine>>(new Map());
    const stack = new UndoRedoStack();
    stack.execute(new AddCardCommand(draft, STUB_CARD));
    stack.undo();
    stack.redo();
    expect(draft().get('xy1-1')?.quantity).toBe(1);
  });

  it('execute después de undo limpia el future stack', () => {
    const draft = signal<ReadonlyMap<string, DraftLine>>(new Map());
    const stack = new UndoRedoStack();
    stack.execute(new AddCardCommand(draft, STUB_CARD));
    stack.undo();
    stack.execute(new AddCardCommand(draft, STUB_CARD));
    expect(stack.canRedo).toBeFalse();
  });

  it('reset limpia past y future', () => {
    const draft = signal<ReadonlyMap<string, DraftLine>>(new Map());
    const stack = new UndoRedoStack();
    stack.execute(new AddCardCommand(draft, STUB_CARD));
    stack.reset();
    expect(stack.canUndo).toBeFalse();
  });
});
