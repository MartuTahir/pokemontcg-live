import { ComponentFixture, TestBed } from '@angular/core/testing';

import { MatchHpBar } from './hp-bar';

describe('MatchHpBar (MB-01)', () => {
  let fixture: ComponentFixture<MatchHpBar>;

  function mountWith(current: number, max: number): void {
    TestBed.configureTestingModule({ imports: [MatchHpBar] });
    fixture = TestBed.createComponent(MatchHpBar);
    fixture.componentRef.setInput('current', current);
    fixture.componentRef.setInput('max', max);
    fixture.detectChanges();
  }

  function fillWidth(): string {
    return (
      fixture.nativeElement.querySelector(
        '[data-testid="hp-bar-fill"]',
      ) as HTMLElement
    ).style.width;
  }

  it('muestra los números actual/max', () => {
    mountWith(70, 100);
    expect(
      fixture.nativeElement
        .querySelector('[data-testid="hp-bar-numbers"]')
        ?.textContent?.trim(),
    ).toBe('70/100');
  });

  it('marca variante `high` cuando el porcentaje supera 55%', () => {
    mountWith(70, 100);
    expect(fixture.nativeElement.classList.contains('hp-bar--high')).toBe(true);
  });

  it('marca variante `mid` entre 28% y 55%', () => {
    mountWith(40, 100);
    expect(fixture.nativeElement.classList.contains('hp-bar--mid')).toBe(true);
  });

  it('marca variante `low` debajo de 28%', () => {
    mountWith(20, 100);
    expect(fixture.nativeElement.classList.contains('hp-bar--low')).toBe(true);
  });

  it('clampea el fill a 0% cuando current es negativo', () => {
    mountWith(-10, 100);
    expect(fillWidth()).toBe('0%');
  });

  it('clampea el fill a 100% cuando current supera el max', () => {
    mountWith(200, 100);
    expect(fillWidth()).toBe('100%');
  });

  it('expone aria-label legible en la barra', () => {
    mountWith(70, 100);
    const track = fixture.nativeElement.querySelector('[role="progressbar"]');
    expect(track?.getAttribute('aria-label')).toBe('PS 70 de 100');
    expect(track?.getAttribute('aria-valuenow')).toBe('70');
    expect(track?.getAttribute('aria-valuemax')).toBe('100');
  });
});
