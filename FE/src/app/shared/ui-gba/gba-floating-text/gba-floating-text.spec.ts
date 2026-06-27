import { ComponentFixture, TestBed } from '@angular/core/testing';

import { GbaFloatingText, type FloatingTextTone } from './gba-floating-text';

describe('GbaFloatingText', () => {
  let fixture: ComponentFixture<GbaFloatingText>;

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [GbaFloatingText] });
  });

  function create(value: string | number | null, tone: FloatingTextTone, playing: boolean): void {
    fixture = TestBed.createComponent(GbaFloatingText);
    fixture.componentRef.setInput('value', value);
    fixture.componentRef.setInput('tone', tone);
    fixture.componentRef.setInput('playing', playing);
    fixture.detectChanges();
  }

  function el(): HTMLElement | null {
    return fixture.nativeElement.querySelector('[data-testid="gba-floating-text"]');
  }

  it('no renderiza cuando playing=false', () => {
    create('−20', 'damage', false);

    expect(el()).toBeNull();
  });

  it('no renderiza cuando no hay valor', () => {
    create(null, 'damage', true);

    expect(el()).toBeNull();
  });

  it('renderiza el valor cuando playing=true', () => {
    create('−20', 'damage', true);

    expect(el()?.textContent?.trim()).toBe('−20');
  });

  it('aplica la clase por cada tono', () => {
    for (const tone of ['damage', 'heal', 'neutral'] as const) {
      create('+10', tone, true);

      expect(el()?.className).toContain(`gba-floating-text--${tone}`);
    }
  });
});
