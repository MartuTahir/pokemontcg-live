import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';

import { ControlsPanel } from './controls-panel';

describe('ControlsPanel', () => {
  let fixture: ComponentFixture<ControlsPanel>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({ imports: [ControlsPanel] }).compileComponents();
    fixture = TestBed.createComponent(ControlsPanel);
    fixture.detectChanges();
  });

  function rows() {
    return fixture.debugElement.queryAll(By.css('.controls-panel__row'));
  }
  function keycaps(): string[] {
    return fixture.debugElement
      .queryAll(By.css('.controls-panel__key'))
      .map((k) => (k.nativeElement.textContent as string).trim());
  }
  function labels(): string[] {
    return fixture.debugElement
      .queryAll(By.css('.controls-panel__label'))
      .map((l) => (l.nativeElement.textContent as string).trim());
  }

  it('renders one row per control binding', () => {
    expect(rows().length).toBe(5);
  });

  it('shows the four movement keys', () => {
    const caps = keycaps();
    expect(caps).toContain('W');
    expect(caps).toContain('A');
    expect(caps).toContain('S');
    expect(caps).toContain('D');
  });

  it('documents interact, Pokédex, dialog and back keys', () => {
    const caps = keycaps();
    expect(caps).toContain('E');
    expect(caps).toContain('P');
    expect(caps).toContain('ESPACIO');
    expect(caps).toContain('ESC');
  });

  it('labels each binding in the game voice', () => {
    const text = labels();
    expect(text).toContain('Moverte');
    expect(text).toContain('Abrir la Pokédex');
  });

  it('exposes a labelled landmark for screen readers', () => {
    const box = fixture.debugElement.query(By.css('[aria-label="Controles del juego"]'));
    expect(box).toBeTruthy();
  });
});
