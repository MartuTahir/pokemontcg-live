import { ComponentFixture, TestBed } from '@angular/core/testing';

import { GbaToast } from './gba-toast';
import { GbaToastService } from './gba-toast.service';

describe('GbaToast (MB-07)', () => {
  let fixture: ComponentFixture<GbaToast>;
  let service: GbaToastService;

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [GbaToast] });
    fixture = TestBed.createComponent(GbaToast);
    service = TestBed.inject(GbaToastService);
    fixture.detectChanges();
  });

  function toastEls(): HTMLElement[] {
    return Array.from(fixture.nativeElement.querySelectorAll('[data-testid="gba-toast"]'));
  }

  it('no renderiza nada con la cola vacía', () => {
    expect(toastEls().length).toBe(0);
  });

  it('renderiza un toast por item, con su tipo en data-type y el mensaje', () => {
    service.show('mensaje info', 'info', 0);
    service.show('mensaje error', 'error', 0);
    fixture.detectChanges();

    const els = toastEls();
    expect(els.length).toBe(2);
    expect(els[0].getAttribute('data-type')).toBe('info');
    expect(els[1].getAttribute('data-type')).toBe('error');
    expect(els[1].textContent).toContain('mensaje error');
  });

  it('el botón cerrar descarta el toast', () => {
    service.show('cerrame', 'warning', 0);
    fixture.detectChanges();

    const close = fixture.nativeElement.querySelector(
      '[data-testid="gba-toast-close"]',
    ) as HTMLButtonElement;
    close.click();
    fixture.detectChanges();

    expect(toastEls().length).toBe(0);
  });
});
