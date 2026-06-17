import { ComponentFixture, TestBed } from '@angular/core/testing';

import { GbaSlotEmpty } from './gba-slot-empty';

describe('GbaSlotEmpty', () => {
  let fixture: ComponentFixture<GbaSlotEmpty>;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [GbaSlotEmpty],
    });
    fixture = TestBed.createComponent(GbaSlotEmpty);
  });

  function labelEl(): HTMLElement | null {
    return fixture.nativeElement.querySelector(
      '[data-testid="gba-slot-empty-label"]',
    );
  }

  it('se monta sin label por defecto (caja punteada muda)', () => {
    fixture.detectChanges();
    expect(labelEl()).toBeNull();
  });

  it('renderiza el label cuando se lo pasan', () => {
    fixture.componentRef.setInput('label', 'Banca');
    fixture.detectChanges();
    expect(labelEl()?.textContent?.trim()).toBe('Banca');
  });

  it('aplica el aria-label por defecto al host', () => {
    fixture.detectChanges();
    expect(fixture.nativeElement.getAttribute('aria-label')).toBe('Slot vacío');
  });

  it('permite override del aria-label vía input', () => {
    fixture.componentRef.setInput('ariaLabel', 'Estadio sin carta');
    fixture.detectChanges();
    expect(fixture.nativeElement.getAttribute('aria-label')).toBe(
      'Estadio sin carta',
    );
  });
});
