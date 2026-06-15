import { ComponentFixture, TestBed } from '@angular/core/testing';

import { GbaAvatar } from './gba-avatar';

describe('GbaAvatar (FD-21)', () => {
  let fixture: ComponentFixture<GbaAvatar>;

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [GbaAvatar] });
  });

  function build(inputs: { username: string; src?: string | null }): void {
    fixture = TestBed.createComponent(GbaAvatar);
    fixture.componentRef.setInput('username', inputs.username);
    if (inputs.src !== undefined) {
      fixture.componentRef.setInput('src', inputs.src);
    }
    fixture.detectChanges();
  }

  function el(testId: string): HTMLElement | null {
    return fixture.nativeElement.querySelector(`[data-testid="${testId}"]`);
  }

  it('renderiza la inicial del username en mayúscula sin src', () => {
    build({ username: 'juan' });

    expect(el('gba-avatar-initial')!.textContent!.trim()).toBe('J');
    expect(el('gba-avatar-img')).toBeNull();
  });

  it('cae al placeholder cuando el username está vacío', () => {
    build({ username: '' });

    expect(el('gba-avatar-initial')!.textContent!.trim()).toBe('?');
  });

  it('renderiza la imagen real cuando llega un src', () => {
    build({ username: 'juan', src: '/avatars/juan.png' });

    expect(el('gba-avatar-img')!.getAttribute('src')).toBe('/avatars/juan.png');
    expect(el('gba-avatar-initial')).toBeNull();
  });

  it('expone el username como aria-label', () => {
    build({ username: 'Ana' });

    expect(el('gba-avatar')!.getAttribute('aria-label')).toBe('Ana');
  });

  it('elige el mismo color para el mismo username (determinístico)', () => {
    build({ username: 'juan' });
    const first = el('gba-avatar')!.getAttribute('style');

    build({ username: 'juan' });
    const second = el('gba-avatar')!.getAttribute('style');

    expect(first).toBe(second);
  });
});
