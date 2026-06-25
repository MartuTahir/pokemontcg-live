import { ComponentFixture, TestBed } from '@angular/core/testing';

import { GbaStatusBadge } from './gba-status-badge';

describe('GbaStatusBadge', () => {
  let fixture: ComponentFixture<GbaStatusBadge>;

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [GbaStatusBadge] });
  });

  function mount(condition: string): HTMLElement {
    fixture = TestBed.createComponent(GbaStatusBadge);
    fixture.componentRef.setInput('condition', condition);
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  it('renderiza Veneno para ENVENENADO con clase semántica', () => {
    const host = mount('ENVENENADO');

    expect(host.classList).toContain('gba-status-badge--envenenado');
    expect(host.textContent).toContain('V');
    expect(host.textContent).toContain('Veneno');
    expect(host.getAttribute('aria-label')).toBe('Condición especial: Envenenado');
  });

  it('renderiza múltiples condiciones canónicas del BE', () => {
    expect(mount('QUEMADO').classList).toContain('gba-status-badge--quemado');
    expect(mount('CONFUNDIDO').classList).toContain('gba-status-badge--confundido');
    expect(mount('PARALIZADO').classList).toContain('gba-status-badge--paralizado');
    expect(mount('DORMIDO').classList).toContain('gba-status-badge--dormido');
  });

  it('acepta alias legacy en inglés sin cambiar el contrato visual', () => {
    const host = mount('POISONED');

    expect(host.classList).toContain('gba-status-badge--envenenado');
    expect(host.textContent).toContain('Veneno');
  });

  it('usa fallback accesible para una condición desconocida', () => {
    const host = mount('MYSTERY_STATUS');

    expect(host.classList).toContain('gba-status-badge--unknown');
    expect(host.textContent).toContain('Estado');
    expect(host.getAttribute('aria-label')).toBe('Condición especial activa');
  });
});
