import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { of } from 'rxjs';

import { DeckService } from '../../../core/services/deck.service';
import type { Card } from '../../../shared/models/card.model';
import type { DeckDetail } from '../../../shared/models/deck.model';

import { DeckInspector } from './deck-inspector';

describe('DeckInspector (FD-21)', () => {
  let fixture: ComponentFixture<DeckInspector>;

  const sampleCard = (id: string, name: string): Card =>
    ({
      id,
      name,
      type: 'POKEMON_BASICO',
      imageUrl: `https://images.pokemontcg.io/${id}.png`,
      setCode: 'xy1',
    } as Card);

  const sample: DeckDetail = {
    id: 7,
    name: 'Charizard Burn',
    lines: [
      { card: sampleCard('xy1-10', 'Pansage'), quantity: 4 },
      { card: sampleCard('xy1-132', 'Grass Energy'), quantity: 56 },
    ],
  };

  function mount(detail: DeckDetail): void {
    const spy = jasmine.createSpyObj<DeckService>('DeckService', ['get']);
    spy.get.and.returnValue(of(detail));

    TestBed.configureTestingModule({
      imports: [DeckInspector],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: DeckService, useValue: spy },
      ],
    });
    fixture = TestBed.createComponent(DeckInspector);
    fixture.componentRef.setInput('deckId', detail.id);
    fixture.detectChanges();
  }

  function el(testId: string): HTMLElement | null {
    return fixture.nativeElement.querySelector(`[data-testid="${testId}"]`);
  }

  it('muestra el nombre del mazo y total de cartas (suma de cantidades)', () => {
    mount(sample);

    expect(el('deck-inspector-title')!.textContent!.trim()).toBe('Charizard Burn');
    expect(fixture.nativeElement.textContent).toContain('60 cartas');
  });

  it('renderiza una celda por línea del mazo en la grilla', () => {
    mount(sample);

    expect(el('deck-inspector-grid')).not.toBeNull();
    const cells = fixture.nativeElement.querySelectorAll('app-card-cell');
    expect(cells.length).toBe(2);
  });

  it('entra al detalle al apretar una celda y vuelve con REGRESAR', () => {
    mount(sample);

    const cellButton = fixture.nativeElement.querySelector(
      '[data-testid="card-cell"]',
    ) as HTMLButtonElement;
    cellButton.click();
    fixture.detectChanges();

    expect(el('deck-inspector-card-title')!.textContent).toContain('Pansage');
    expect(el('deck-inspector-grid')).toBeNull();

    el('deck-inspector-detail-back')!.querySelector('button')!.click();
    fixture.detectChanges();

    expect(el('deck-inspector-grid')).not.toBeNull();
    expect(el('deck-inspector-card-title')).toBeNull();
  });

  it('emite back al apretar REGRESAR de la grilla', () => {
    mount(sample);
    const spy = jasmine.createSpy('back');
    fixture.componentInstance.back.subscribe(spy);

    el('deck-inspector-back')!.querySelector('button')!.click();

    expect(spy).toHaveBeenCalledTimes(1);
  });

  it('emite editDeck al apretar EDITAR', () => {
    mount(sample);
    const spy = jasmine.createSpy('editDeck');
    fixture.componentInstance.editDeck.subscribe(spy);

    el('deck-inspector-edit')!.querySelector('button')!.click();

    expect(spy).toHaveBeenCalledTimes(1);
  });

  it('emite selectDeck con el id al apretar SELECCIONAR', () => {
    mount(sample);
    const spy = jasmine.createSpy('selectDeck');
    fixture.componentInstance.selectDeck.subscribe(spy);

    el('deck-inspector-select')!.querySelector('button')!.click();

    expect(spy).toHaveBeenCalledOnceWith(7);
  });
});
