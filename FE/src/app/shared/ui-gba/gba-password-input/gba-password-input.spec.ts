import { Component } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { GbaPasswordInput } from './gba-password-input';

@Component({
  template: `<gba-password-input [formControl]="ctrl" testId="test-input" inputId="test-id" />`,
  imports: [GbaPasswordInput, ReactiveFormsModule],
})
class HostComponent {
  ctrl = new FormControl('');
}

describe('GbaPasswordInput (#376)', () => {
  let fixture: ComponentFixture<HostComponent>;
  let host: HostComponent;

  function input(): HTMLInputElement {
    return fixture.nativeElement.querySelector('[data-testid="test-input"]');
  }

  function eyeBtn(): HTMLButtonElement {
    return fixture.nativeElement.querySelector('[data-testid="toggle-test-input"]');
  }

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [HostComponent] });
    fixture = TestBed.createComponent(HostComponent);
    host = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('muestra el campo como type="password" por defecto', () => {
    expect(input().type).toBe('password');
  });

  it('clicking el ojo cambia a type="text"', () => {
    eyeBtn().click();
    fixture.detectChanges();
    expect(input().type).toBe('text');
  });

  it('clicking el ojo dos veces vuelve a type="password"', () => {
    eyeBtn().click();
    eyeBtn().click();
    fixture.detectChanges();
    expect(input().type).toBe('password');
  });

  it('el aria-label del botón refleja el estado de visibilidad', () => {
    expect(eyeBtn().getAttribute('aria-label')).toBe('Mostrar contraseña');
    eyeBtn().click();
    fixture.detectChanges();
    expect(eyeBtn().getAttribute('aria-label')).toBe('Ocultar contraseña');
  });

  it('writeValue actualiza el valor visible del input', () => {
    host.ctrl.setValue('secreto123');
    fixture.detectChanges();
    expect(input().value).toBe('secreto123');
  });

  it('escribir en el input actualiza el FormControl', () => {
    input().value = 'nueva';
    input().dispatchEvent(new Event('input'));
    fixture.detectChanges();
    expect(host.ctrl.value).toBe('nueva');
  });

  it('blur marca el control como touched', () => {
    expect(host.ctrl.touched).toBeFalse();
    input().dispatchEvent(new Event('blur'));
    fixture.detectChanges();
    expect(host.ctrl.touched).toBeTrue();
  });

  it('el botón ojo tiene touch target de al menos 44px', () => {
    const btn = eyeBtn();
    expect(parseFloat(getComputedStyle(btn).width)).toBeGreaterThanOrEqual(44);
    expect(parseFloat(getComputedStyle(btn).height)).toBeGreaterThanOrEqual(44);
  });
});
