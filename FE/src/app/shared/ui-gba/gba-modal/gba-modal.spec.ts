import { ComponentFixture, TestBed } from '@angular/core/testing';

import { GbaModal } from './gba-modal';

describe('GbaModal (#235)', () => {
  let fixture: ComponentFixture<GbaModal>;

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [GbaModal] });
  });

  function build(open = false): void {
    fixture = TestBed.createComponent(GbaModal);
    fixture.componentRef.setInput('open', open);
    fixture.detectChanges();
  }

  function query(testId: string): HTMLElement | null {
    return fixture.nativeElement.querySelector(`[data-testid="${testId}"]`);
  }

  it('no renderiza el overlay cuando open=false', () => {
    build(false);
    expect(query('overlay')).toBeNull();
  });

  it('renderiza overlay y contenido cuando open=true', () => {
    build(true);
    expect(query('overlay')).not.toBeNull();
    expect(query('content')).not.toBeNull();
  });

  it('cierra con el botón ×', () => {
    build(true);
    const spy = jasmine.createSpy('closed');
    fixture.componentInstance.closed.subscribe(spy);

    query('close')!.querySelector('button')!.click();

    expect(spy).toHaveBeenCalled();
  });

  it('cierra al click en el overlay', () => {
    build(true);
    const spy = jasmine.createSpy('closed');
    fixture.componentInstance.closed.subscribe(spy);

    query('overlay')!.click();

    expect(spy).toHaveBeenCalled();
  });

  it('cierra con la tecla ESC sobre el overlay', () => {
    // El binding `(keydown.escape)` vive en el overlay (no es @HostListener
    // global): se removió para no chocar con el atajo global de settings
    // (#281). El test dispatchea sobre el overlay, no sobre document.
    build(true);
    const spy = jasmine.createSpy('closed');
    fixture.componentInstance.closed.subscribe(spy);

    query('overlay')!.dispatchEvent(
      new KeyboardEvent('keydown', { key: 'Escape', bubbles: true }),
    );
    fixture.detectChanges();

    expect(spy).toHaveBeenCalled();
  });
});
