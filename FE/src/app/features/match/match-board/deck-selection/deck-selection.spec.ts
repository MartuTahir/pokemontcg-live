import { ComponentFixture, TestBed } from '@angular/core/testing';
import { DeckSelection } from './deck-selection';
import type { CardView } from '../board.models';

function makeCard(id: string, name: string): CardView {
  return {
    id, name,
    kind: 'POKEMON_BASICO',
    elementType: 'fire',
    hp: 60,
    weaknessType: null,
    resistanceType: null,
    retreatCost: null,
    evolvesFrom: null,
    imageUrl: `https://images.pokemontcg.io/xy1/${id}.png`,
    attacks: [],
  };
}

describe('DeckSelection', () => {
  let fixture: ComponentFixture<DeckSelection>;

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [DeckSelection] });
    fixture = TestBed.createComponent(DeckSelection);
    document.body.appendChild(fixture.nativeElement);
  });

  afterEach(() => document.body.removeChild(fixture.nativeElement));

  function emptyMsg(): Element | null {
    return document.querySelector('[data-testid="deck-selection-empty"]');
  }
  function cells(): HTMLElement[] {
    return Array.from(document.querySelectorAll('[data-testid="deck-selection-cell"]'));
  }
  it('muestra mensaje de vacío cuando cards=[]', () => {
    fixture.componentRef.setInput('open', true);
    fixture.componentRef.setInput('cards', []);
    fixture.detectChanges();
    expect(emptyMsg()).not.toBeNull();
    expect(cells().length).toBe(0);
  });

  it('renderiza una celda por carta', () => {
    fixture.componentRef.setInput('open', true);
    fixture.componentRef.setInput('cards', [makeCard('a', 'Pikachu'), makeCard('b', 'Charmander')]);
    fixture.detectChanges();
    expect(cells().length).toBe(2);
  });

  it('Great Ball (maxSelect=1): tocar una carta emite confirmed con ese id', () => {
    fixture.componentRef.setInput('open', true);
    fixture.componentRef.setInput('cards', [makeCard('xy1-58', 'Pikachu')]);
    fixture.componentRef.setInput('maxSelect', 1);
    fixture.detectChanges();

    let emitted: readonly string[] | undefined;
    fixture.componentInstance.confirmed.subscribe((ids) => (emitted = ids));

    cells()[0].click();
    expect(emitted).toEqual(['xy1-58']);
  });

  it('Professor Letter (maxSelect=2): confirmar sin selección no emite', () => {
    fixture.componentRef.setInput('open', true);
    fixture.componentRef.setInput('cards', [makeCard('e1', 'Fire Energy'), makeCard('e2', 'Water Energy')]);
    fixture.componentRef.setInput('maxSelect', 2);
    fixture.detectChanges();

    const emitted: (readonly string[])[] = [];
    fixture.componentInstance.confirmed.subscribe((ids) => emitted.push(ids));

    fixture.componentInstance['onConfirm']();
    expect(emitted.length).toBe(0);
  });

  it('Professor Letter (maxSelect=2): confirmar con solo 1 energía seleccionada no emite', () => {
    fixture.componentRef.setInput('open', true);
    fixture.componentRef.setInput('cards', [makeCard('e1', 'Fire Energy'), makeCard('e2', 'Water Energy')]);
    fixture.componentRef.setInput('maxSelect', 2);
    fixture.detectChanges();

    const emitted: (readonly string[])[] = [];
    fixture.componentInstance.confirmed.subscribe((ids) => emitted.push(ids));

    cells()[0].click();
    fixture.detectChanges();
    fixture.componentInstance['onConfirm']();
    expect(emitted.length).toBe(0);
  });

  it('Professor Letter (maxSelect=2): tocar la 2da carta NO auto-confirma — requiere click en Confirmar', () => {
    fixture.componentRef.setInput('open', true);
    fixture.componentRef.setInput('cards', [makeCard('e1', 'Fire Energy'), makeCard('e2', 'Water Energy')]);
    fixture.componentRef.setInput('maxSelect', 2);
    fixture.detectChanges();

    let emitted: readonly string[] | undefined;
    fixture.componentInstance.confirmed.subscribe((ids) => (emitted = ids));

    cells()[0].click();
    fixture.detectChanges();
    cells()[1].click();
    fixture.detectChanges();

    expect(emitted).toBeUndefined();
  });

  it('Professor Letter (maxSelect=2): botón confirmar emite confirmed al tener 2 cartas seleccionadas', () => {
    fixture.componentRef.setInput('open', true);
    fixture.componentRef.setInput('cards', [makeCard('e1', 'Fire Energy'), makeCard('e2', 'Water Energy')]);
    fixture.componentRef.setInput('maxSelect', 2);
    fixture.detectChanges();

    let emitted: readonly string[] | undefined;
    fixture.componentInstance.confirmed.subscribe((ids) => (emitted = ids));

    cells()[0].click();
    fixture.detectChanges();
    cells()[1].click();
    fixture.detectChanges();
    fixture.componentInstance['onConfirm']();
    expect(emitted).toEqual(['e1', 'e2']);
  });

  it('tocar una carta ya seleccionada la deselecciona', () => {
    fixture.componentRef.setInput('open', true);
    fixture.componentRef.setInput('cards', [makeCard('e1', 'Fire Energy'), makeCard('e2', 'Water Energy')]);
    fixture.componentRef.setInput('maxSelect', 2);
    fixture.detectChanges();

    cells()[0].click();
    fixture.detectChanges();
    expect(cells()[0].classList.contains('hand-card--selected')).toBeTrue();

    cells()[0].click();
    fixture.detectChanges();
    expect(cells()[0].classList.contains('hand-card--selected')).toBeFalse();
  });

  it('Bug 4: la selección se reinicia cuando open pasa a false externamente', () => {
    fixture.componentRef.setInput('open', true);
    fixture.componentRef.setInput('cards', [makeCard('e1', 'Fire Energy'), makeCard('e2', 'Water Energy')]);
    fixture.componentRef.setInput('maxSelect', 2);
    fixture.detectChanges();

    cells()[0].click();
    fixture.detectChanges();
    expect(fixture.componentInstance['selectedIds']()).toContain('e1');

    fixture.componentRef.setInput('open', false);
    fixture.detectChanges();
    expect(fixture.componentInstance['selectedIds']()).toEqual([]);
  });

  it('emite closed al cerrar el modal', () => {
    fixture.componentRef.setInput('open', true);
    fixture.componentRef.setInput('cards', [makeCard('a', 'Pikachu')]);
    fixture.detectChanges();

    let closedEmitted = false;
    fixture.componentInstance.closed.subscribe(() => (closedEmitted = true));

    fixture.componentInstance['onClose']();
    expect(closedEmitted).toBeTrue();
  });
});
