import { CdkDragDrop, CdkDropList } from '@angular/cdk/drag-drop';
import { ElementRef, signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';

import type { CardView } from '../board.models';
import { PlayerHand, type HandDropEvent } from './player-hand';
import { PointerCoarseDetector } from './pointer-coarse-detector';

function makeCard(id: string, overrides: Partial<CardView> = {}): CardView {
  return {
    id,
    name: `Carta ${id}`,
    kind: 'POKEMON_BASICO',
    elementType: 'fire',
    hp: 70,
    weaknessType: null,
    resistanceType: null,
    retreatCost: null,
    evolvesFrom: null,
    imageUrl: '',
    attacks: [],
    ...overrides,
  };
}

class FakeCoarseDetector {
  readonly _isCoarse = signal(false);
  readonly isCoarse = this._isCoarse.asReadonly();
}

describe('PlayerHand (MB-03)', () => {
  let fixture: ComponentFixture<PlayerHand>;
  let coarse: FakeCoarseDetector;

  beforeEach(() => {
    coarse = new FakeCoarseDetector();
    TestBed.configureTestingModule({
      imports: [PlayerHand],
      providers: [{ provide: PointerCoarseDetector, useValue: coarse }],
    });
    fixture = TestBed.createComponent(PlayerHand);
  });

  function setHand(cards: readonly CardView[]): void {
    fixture.componentRef.setInput('hand', cards);
    fixture.detectChanges();
  }

  function cardEls(): HTMLElement[] {
    return Array.from(
      (fixture.nativeElement as HTMLElement).querySelectorAll('[data-slot="player-hand-card"]'),
    );
  }

  it('renderiza una carta por entrada en hand', () => {
    setHand([makeCard('a'), makeCard('b'), makeCard('c')]);
    expect(cardEls().length).toBe(3);
  });

  it('emite cardSelected al clickear una carta', () => {
    const selected: CardView[] = [];
    fixture.componentInstance.cardSelected.subscribe((c) => selected.push(c));
    const cards = [makeCard('a'), makeCard('b')];
    setHand(cards);

    cardEls()[1].click();
    fixture.detectChanges();

    expect(selected).toEqual([cards[1]]);
  });

  it('no marca selectedCardId en modo fine (desktop)', () => {
    setHand([makeCard('a')]);
    cardEls()[0].click();
    fixture.detectChanges();
    expect(fixture.componentInstance.selectedCardId()).toBeNull();
  });

  it('marca selectedCardId en el primer tap en modo coarse', () => {
    coarse._isCoarse.set(true);
    setHand([makeCard('a'), makeCard('b')]);
    cardEls()[0].click();
    fixture.detectChanges();
    expect(fixture.componentInstance.selectedCardId()).toBe('a');
  });

  it('slotTapped emite cardTappedOnSlot con la carta seleccionada', () => {
    coarse._isCoarse.set(true);
    const tapped: HandDropEvent[] = [];
    fixture.componentInstance.cardTappedOnSlot.subscribe((e) => tapped.push(e));
    const cards = [makeCard('a'), makeCard('b')];
    setHand(cards);

    cardEls()[1].click(); // 1er tap selecciona 'b'
    fixture.componentInstance.slotTapped('player-bench-0');

    expect(tapped.length).toBe(1);
    expect(tapped[0].card.id).toBe('b');
    expect(tapped[0].slot).toBe('player-bench-0');
    expect(fixture.componentInstance.selectedCardId()).toBeNull();
  });

  it('slotTapped no emite si no hay selección', () => {
    let count = 0;
    fixture.componentInstance.cardTappedOnSlot.subscribe(() => count++);
    setHand([makeCard('a')]);
    fixture.componentInstance.slotTapped('player-active');
    expect(count).toBe(0);
  });

  it('clearSelection limpia la selección activa', () => {
    coarse._isCoarse.set(true);
    setHand([makeCard('a')]);
    cardEls()[0].click();
    expect(fixture.componentInstance.selectedCardId()).toBe('a');
    fixture.componentInstance.clearSelection();
    expect(fixture.componentInstance.selectedCardId()).toBeNull();
  });

  it('emite cardSelected pero NO setea selección cuando disabled=true (preview permitido, jugar no)', () => {
    coarse._isCoarse.set(true);
    let selectedCount = 0;
    fixture.componentInstance.cardSelected.subscribe(() => selectedCount++);
    fixture.componentRef.setInput('disabled', true);
    setHand([makeCard('a')]);

    cardEls()[0].click();
    fixture.detectChanges();

    expect(selectedCount).toBe(1); // preview sí se abre
    expect(fixture.componentInstance.selectedCardId()).toBeNull(); // selección para jugar no se activa
  });

  it('onDrop traduce el evento del CDK a cardDroppedOnSlot con el slot del container', () => {
    const drops: HandDropEvent[] = [];
    fixture.componentInstance.cardDroppedOnSlot.subscribe((e) => drops.push(e));
    const card = makeCard('a');
    setHand([card]);

    const sourceList = {} as CdkDropList;
    const slotEl = document.createElement('div');
    slotEl.dataset['slot'] = 'player-bench-2';
    const targetList = {
      element: new ElementRef(slotEl),
    } as unknown as CdkDropList;

    const event = {
      previousContainer: sourceList,
      container: targetList,
      item: { data: card },
    } as unknown as CdkDragDrop<unknown>;

    fixture.componentInstance['onDrop'](event);

    expect(drops).toEqual([{ card, slot: 'player-bench-2' }]);
  });

  it('onDrop ignora drops sobre containers sin data-slot válido', () => {
    let count = 0;
    fixture.componentInstance.cardDroppedOnSlot.subscribe(() => count++);
    const card = makeCard('a');
    setHand([card]);

    const slotEl = document.createElement('div');
    slotEl.dataset['slot'] = 'not-a-slot';
    const targetList = {
      element: new ElementRef(slotEl),
    } as unknown as CdkDropList;

    fixture.componentInstance['onDrop']({
      previousContainer: {} as CdkDropList,
      container: targetList,
      item: { data: card },
    } as unknown as CdkDragDrop<unknown>);

    expect(count).toBe(0);
  });

  it('onDrop ignora drops sobre la misma fila (mismo container)', () => {
    let count = 0;
    fixture.componentInstance.cardDroppedOnSlot.subscribe(() => count++);
    const card = makeCard('a');
    setHand([card]);

    const same = {} as CdkDropList;
    fixture.componentInstance['onDrop']({
      previousContainer: same,
      container: same,
      item: { data: card },
    } as unknown as CdkDragDrop<unknown>);

    expect(count).toBe(0);
  });
});
