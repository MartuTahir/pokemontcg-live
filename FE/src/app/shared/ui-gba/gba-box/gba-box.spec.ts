import { Component } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';

import { GbaBox, GbaBoxVariant } from './gba-box';

@Component({
  imports: [GbaBox],
  template: `<gba-box [variant]="variant"><span data-testid="content">hola</span></gba-box>`,
})
class HostComponent {
  variant: GbaBoxVariant = 'box';
}

describe('GbaBox (#235)', () => {
  let fixture: ComponentFixture<HostComponent>;

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [HostComponent] });
  });

  function build(variant: GbaBoxVariant = 'box'): HTMLElement {
    fixture = TestBed.createComponent(HostComponent);
    fixture.componentInstance.variant = variant;
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  it('proyecta el contenido', () => {
    const el = build();
    expect(el.querySelector('[data-testid="content"]')?.textContent).toContain('hola');
  });

  it('por defecto no aplica la clase modal', () => {
    const el = build('box');
    expect(el.querySelector('gba-box')?.classList.contains('gba-box--modal')).toBeFalse();
  });

  it('aplica la clase modal con variant="modal"', () => {
    const el = build('modal');
    expect(el.querySelector('gba-box')?.classList.contains('gba-box--modal')).toBeTrue();
  });
});
