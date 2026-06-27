import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ELEMENT_TYPES } from '../../../../shared/models/card.model';
import { AttackEffectOverlay } from './attack-effect-overlay';

describe('AttackEffectOverlay', () => {
  let fixture: ComponentFixture<AttackEffectOverlay>;

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [AttackEffectOverlay] });
  });

  function create(elementType: string | null, playing: boolean): void {
    fixture = TestBed.createComponent(AttackEffectOverlay);
    fixture.componentRef.setInput('elementType', elementType);
    fixture.componentRef.setInput('playing', playing);
    fixture.detectChanges();
  }

  function overlay(): HTMLElement | null {
    return fixture.nativeElement.querySelector('[data-testid="attack-effect-overlay"]');
  }

  it('no renderiza cuando playing=false', () => {
    create('FIRE', false);

    expect(overlay()).toBeNull();
  });

  it('no renderiza cuando no hay tipo de elemento', () => {
    create(null, true);

    expect(overlay()).toBeNull();
  });

  it('aplica una clase por cada tipo de elemento', () => {
    for (const elementType of ELEMENT_TYPES) {
      create(elementType, true);

      expect(overlay()?.className).toContain(
        `attack-effect-overlay--${elementType.toLowerCase()}`,
      );
    }
  });
});
