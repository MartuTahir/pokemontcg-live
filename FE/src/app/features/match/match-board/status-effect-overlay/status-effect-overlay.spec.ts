import { ComponentFixture, TestBed } from '@angular/core/testing';

import { StatusEffectOverlay } from './status-effect-overlay';

describe('StatusEffectOverlay', () => {
  let fixture: ComponentFixture<StatusEffectOverlay>;

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [StatusEffectOverlay] });
  });

  function create(condition: string | null, playing: boolean): void {
    fixture = TestBed.createComponent(StatusEffectOverlay);
    fixture.componentRef.setInput('condition', condition);
    fixture.componentRef.setInput('playing', playing);
    fixture.detectChanges();
  }

  function overlay(): HTMLElement | null {
    return fixture.nativeElement.querySelector('[data-testid="status-effect-overlay"]');
  }

  it('no renderiza cuando playing=false', () => {
    create('DORMIDO', false);

    expect(overlay()).toBeNull();
  });

  it('no renderiza cuando no hay condiciÃ³n', () => {
    create(null, true);

    expect(overlay()).toBeNull();
  });

  it('aplica una clase por cada condiciÃ³n', () => {
    for (const condition of ['DORMIDO', 'QUEMADO', 'CONFUNDIDO', 'PARALIZADO', 'ENVENENADO']) {
      create(condition, true);

      expect(overlay()?.className).toContain(`status-effect-overlay--${condition.toLowerCase()}`);
    }
  });
});
