import { ComponentFixture, TestBed } from '@angular/core/testing';

import { GbaChip } from './gba-chip';

describe('GbaChip (#235)', () => {
  let fixture: ComponentFixture<GbaChip>;

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [GbaChip] });
  });

  function build(inputs: Record<string, unknown> = {}): void {
    fixture = TestBed.createComponent(GbaChip);
    for (const [key, value] of Object.entries(inputs)) {
      fixture.componentRef.setInput(key, value);
    }
    fixture.detectChanges();
  }

  function chip(): HTMLButtonElement {
    return fixture.nativeElement.querySelector('[data-testid="chip"]');
  }

  it('emite toggled con el estado contrario al click', () => {
    build({ selected: false });
    const spy = jasmine.createSpy('toggled');
    fixture.componentInstance.toggled.subscribe(spy);

    chip().click();

    expect(spy).toHaveBeenCalledWith(true);
  });

  it('refleja aria-pressed y la clase selected', () => {
    build({ selected: true });

    expect(chip().getAttribute('aria-pressed')).toBe('true');
    expect(chip().classList.contains('gba-chip--selected')).toBeTrue();
  });

  it('no emite toggled cuando disabled=true', () => {
    build({ disabled: true });
    const spy = jasmine.createSpy('toggled');
    fixture.componentInstance.toggled.subscribe(spy);

    chip().click();

    expect(spy).not.toHaveBeenCalled();
  });
});
