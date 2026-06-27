import { ComponentFixture, TestBed } from '@angular/core/testing';

import type { CardView } from '../board.models';
import { CardPreview } from './card-preview';
import type { CardPreviewAction } from './card-preview';

function makeCard(overrides: Partial<CardView> = {}): CardView {
  return {
    id: 'c1',
    name: 'Charmander',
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

describe('CardPreview', () => {
  let fixture: ComponentFixture<CardPreview>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [CardPreview],
    }).compileComponents();

    fixture = TestBed.createComponent(CardPreview);
    fixture.detectChanges();
  });

  function el(testId: string): HTMLElement | null {
    return fixture.nativeElement.querySelector(`[data-testid="${testId}"]`);
  }

  function open(card: CardView | null = null): void {
    fixture.componentRef.setInput('open', true);
    if (card !== null) {
      fixture.componentRef.setInput('card', card);
    }
    fixture.detectChanges();
  }

  it('se monta sin abrir el overlay (open por default en false)', () => {
    expect(fixture.componentInstance.open()).toBeFalse();
    expect(el('card-preview-frame')).toBeNull();
  });

  it('muestra el marco vacío cuando open=true sin carta', () => {
    open();
    expect(el('card-preview-frame')).not.toBeNull();
    expect(el('card-preview-image')).toBeNull();
    expect(el('card-preview-name')).toBeNull();
  });

  it('emite `closed` cuando el overlay pide cerrarse', () => {
    open();
    let closedEmitted = false;
    fixture.componentInstance.closed.subscribe(() => (closedEmitted = true));
    fixture.componentInstance.onClose();
    expect(closedEmitted).toBeTrue();
  });

  // --- Imagen real -------------------------------------------------------

  it('renderiza la imagen real cuando la carta tiene imageUrl', () => {
    open(makeCard({
      name: 'Charizard',
      imageUrl: 'https://images.pokemontcg.io/xy1/11_hires.png',
    }));

    const img = el('card-preview-image') as HTMLImageElement | null;
    expect(img).not.toBeNull();
    expect(img?.getAttribute('src')).toBe('https://images.pokemontcg.io/xy1/11_hires.png');
    expect(img?.getAttribute('alt')).toBe('Charizard');
    expect(el('card-preview-name')).toBeNull();
  });

  it('cae al placeholder con nombre/PS/kind cuando imageUrl está vacío', () => {
    open(makeCard({ name: 'Bulbasaur', hp: 70 }));
    expect(el('card-preview-image')).toBeNull();
    expect(el('card-preview-name')?.textContent?.trim()).toBe('Bulbasaur');
    expect(el('card-preview-hp')?.textContent?.trim()).toBe('PS 70');
    expect(el('card-preview-kind')?.textContent?.trim()).toBe('Básico');
  });

  it('cae al placeholder cuando la imagen falla en cargar', () => {
    open(makeCard({ name: 'Charizard', imageUrl: 'https://broken/url.png' }));

    const img = el('card-preview-image') as HTMLImageElement;
    expect(img).not.toBeNull();
    img.dispatchEvent(new Event('error'));
    fixture.detectChanges();

    expect(el('card-preview-image')).toBeNull();
    expect(el('card-preview-name')?.textContent?.trim()).toBe('Charizard');
  });

  // --- primaryAction -------------------------------------------------------

  it('no renderiza el botón de acción cuando primaryAction es null', () => {
    open(makeCard());
    expect(el('card-preview-primary-action')).toBeNull();
  });

  it('renderiza el botón con el label de la acción cuando se provee primaryAction', () => {
    const action: CardPreviewAction = { label: 'Seleccionar', handler: jasmine.createSpy('handler') };
    fixture.componentRef.setInput('primaryAction', action);
    open(makeCard());
    const btn = el('card-preview-primary-action');
    expect(btn).not.toBeNull();
    expect(btn?.textContent?.trim()).toBe('Seleccionar');
  });

  it('ejecuta el handler al hacer click en el botón de acción', () => {
    let called = false;
    const action: CardPreviewAction = { label: 'Seleccionar', handler: () => { called = true; } };
    fixture.componentRef.setInput('primaryAction', action);
    open(makeCard());

    const nativeBtn = el('card-preview-primary-action')?.querySelector('button') as HTMLElement;
    nativeBtn.click();
    fixture.detectChanges();

    expect(called).toBeTrue();
  });
});
