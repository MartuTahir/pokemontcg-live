import { ComponentFixture, TestBed } from '@angular/core/testing';

import { GbaButton } from './gba-button';

describe('GbaButton (#235)', () => {
  let fixture: ComponentFixture<GbaButton>;

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [GbaButton] });
  });

  function build(inputs: Record<string, unknown> = {}): void {
    fixture = TestBed.createComponent(GbaButton);
    for (const [key, value] of Object.entries(inputs)) {
      fixture.componentRef.setInput(key, value);
    }
    fixture.detectChanges();
  }

  function button(): HTMLButtonElement {
    return fixture.nativeElement.querySelector('[data-testid="button"]');
  }

  it('emite pressed al click', () => {
    build();
    const spy = jasmine.createSpy('pressed');
    fixture.componentInstance.pressed.subscribe(spy);

    button().click();

    expect(spy).toHaveBeenCalled();
  });

  it('no emite pressed y queda disabled cuando disabled=true', () => {
    build({ disabled: true });
    const spy = jasmine.createSpy('pressed');
    fixture.componentInstance.pressed.subscribe(spy);

    button().click();

    expect(spy).not.toHaveBeenCalled();
    expect(button().disabled).toBeTrue();
  });

  it('muestra el spinner y aria-busy cuando loading=true', () => {
    build({ loading: true });

    expect(fixture.nativeElement.querySelector('[data-testid="spinner"]')).not.toBeNull();
    expect(button().getAttribute('aria-busy')).toBe('true');
  });

  it('refleja la variante primary', () => {
    build({ variant: 'primary' });

    expect(button().classList.contains('gba-button--primary')).toBeTrue();
  });

  it('por defecto es type="button" y puede pasar a "submit"', () => {
    build();
    expect(button().getAttribute('type')).toBe('button');

    build({ type: 'submit' });
    expect(button().getAttribute('type')).toBe('submit');
  });
});
