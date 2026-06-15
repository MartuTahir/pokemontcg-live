import { ComponentFixture, TestBed } from '@angular/core/testing';

import { GbaTabs, type GbaTabItem } from './gba-tabs';

describe('GbaTabs (FD-21)', () => {
  let fixture: ComponentFixture<GbaTabs>;

  const items: readonly GbaTabItem[] = [
    { id: 'browse', label: 'Mesas abiertas' },
    { id: 'create', label: 'Crear mesa' },
  ];

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [GbaTabs] });
  });

  function build(activeId: string): void {
    fixture = TestBed.createComponent(GbaTabs);
    fixture.componentRef.setInput('items', items);
    fixture.componentRef.setInput('activeId', activeId);
    fixture.detectChanges();
  }

  function tabs(): HTMLButtonElement[] {
    return Array.from(fixture.nativeElement.querySelectorAll('[role="tab"]'));
  }

  function tab(id: string): HTMLButtonElement {
    return fixture.nativeElement.querySelector(`[data-testid="gba-tab-${id}"]`);
  }

  it('renderiza una pestaña por item', () => {
    build('browse');

    expect(tabs().length).toBe(2);
    expect(tab('browse').textContent?.trim()).toBe('Mesas abiertas');
    expect(tab('create').textContent?.trim()).toBe('Crear mesa');
  });

  it('marca aria-selected y la clase activa en la pestaña actual', () => {
    build('browse');

    expect(tab('browse').getAttribute('aria-selected')).toBe('true');
    expect(tab('browse').classList.contains('gba-tabs__tab--active')).toBeTrue();
    expect(tab('create').getAttribute('aria-selected')).toBe('false');
    expect(tab('create').classList.contains('gba-tabs__tab--active')).toBeFalse();
  });

  it('todas las pestañas son alcanzables con Tab (tabindex=0)', () => {
    build('browse');

    expect(tab('browse').getAttribute('tabindex')).toBe('0');
    expect(tab('create').getAttribute('tabindex')).toBe('0');
  });

  it('emite change con el id nuevo al click en una pestaña inactiva', () => {
    build('browse');
    const spy = jasmine.createSpy('change');
    fixture.componentInstance.activeIdChange.subscribe(spy);

    tab('create').click();

    expect(spy).toHaveBeenCalledOnceWith('create');
  });

  it('no emite change al click en la pestaña ya activa', () => {
    build('browse');
    const spy = jasmine.createSpy('change');
    fixture.componentInstance.activeIdChange.subscribe(spy);

    tab('browse').click();

    expect(spy).not.toHaveBeenCalled();
  });

  it('ArrowRight mueve la activa a la siguiente, cíclico', () => {
    build('browse');
    const spy = jasmine.createSpy('change');
    fixture.componentInstance.activeIdChange.subscribe(spy);

    tab('browse').dispatchEvent(
      new KeyboardEvent('keydown', { key: 'ArrowRight' }),
    );

    expect(spy).toHaveBeenCalledOnceWith('create');
  });

  it('ArrowLeft mueve la activa a la anterior, cíclico', () => {
    build('create');
    const spy = jasmine.createSpy('change');
    fixture.componentInstance.activeIdChange.subscribe(spy);

    tab('create').dispatchEvent(
      new KeyboardEvent('keydown', { key: 'ArrowLeft' }),
    );

    expect(spy).toHaveBeenCalledOnceWith('browse');
  });

  it('Home salta al primero, End al último', () => {
    build('create');
    const spyHome = jasmine.createSpy('home');
    fixture.componentInstance.activeIdChange.subscribe(spyHome);

    tab('create').dispatchEvent(new KeyboardEvent('keydown', { key: 'Home' }));

    expect(spyHome).toHaveBeenCalledOnceWith('browse');

    build('browse');
    const spyEnd = jasmine.createSpy('end');
    fixture.componentInstance.activeIdChange.subscribe(spyEnd);

    tab('browse').dispatchEvent(new KeyboardEvent('keydown', { key: 'End' }));

    expect(spyEnd).toHaveBeenCalledOnceWith('create');
  });

  it('expone el aria-label custom al tablist', () => {
    fixture = TestBed.createComponent(GbaTabs);
    fixture.componentRef.setInput('items', items);
    fixture.componentRef.setInput('activeId', 'browse');
    fixture.componentRef.setInput('ariaLabel', 'Modos de matchmaking');
    fixture.detectChanges();

    const list = fixture.nativeElement.querySelector('[role="tablist"]');
    expect(list.getAttribute('aria-label')).toBe('Modos de matchmaking');
  });
});
