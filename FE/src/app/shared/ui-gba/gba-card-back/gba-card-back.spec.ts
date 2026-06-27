import { ComponentFixture, TestBed } from '@angular/core/testing';

import { GbaCardBack } from './gba-card-back';

describe('GbaCardBack', () => {
  let fixture: ComponentFixture<GbaCardBack>;

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [GbaCardBack] });
    fixture = TestBed.createComponent(GbaCardBack);
    fixture.detectChanges();
  });

  function img(): HTMLImageElement {
    return fixture.nativeElement.querySelector('img.gba-card-back__img');
  }

  it('renderiza el PNG del dorso XY como <img>', () => {
    expect(img()).toBeTruthy();
    expect(img().getAttribute('src')).toBe('assets/cards/card-back.jpeg');
  });

  it('la imagen es decorativa (alt vacío, host aria-hidden)', () => {
    expect(img().getAttribute('alt')).toBe('');
    expect(fixture.nativeElement.getAttribute('aria-hidden')).toBe('true');
    expect(fixture.nativeElement.getAttribute('role')).toBe('presentation');
  });

  it('marca el host con la clase `gba-card-back`', () => {
    expect(fixture.nativeElement.classList.contains('gba-card-back')).toBe(true);
  });
});
