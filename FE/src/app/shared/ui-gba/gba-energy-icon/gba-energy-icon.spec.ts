import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ELEMENT_TYPES } from '../../models/card.model';
import { ENERGY_TYPE_ICON_PATHS } from './energy-type-icons';
import { ENERGY_TYPE_LABELS } from './energy-type-meta';
import { GbaEnergyIcon } from './gba-energy-icon';

describe('GbaEnergyIcon (#239)', () => {
  let fixture: ComponentFixture<GbaEnergyIcon>;

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [GbaEnergyIcon] });
  });

  function build(inputs: Record<string, unknown>): void {
    fixture = TestBed.createComponent(GbaEnergyIcon);
    for (const [key, value] of Object.entries(inputs)) {
      fixture.componentRef.setInput(key, value);
    }
    fixture.detectChanges();
  }

  function host(): HTMLElement {
    return fixture.nativeElement as HTMLElement;
  }

  it('renderiza el path SVG y el aria-label correctos para cada ElementType', () => {
    for (const type of ELEMENT_TYPES) {
      build({ type });

      const path = host().querySelector('[data-testid="glyph"] path');
      expect(path).withContext(type).not.toBeNull();
      expect(path!.getAttribute('d')).withContext(type).toBe(ENERGY_TYPE_ICON_PATHS[type]);
      expect(host().getAttribute('aria-label')).withContext(type).toBe(ENERGY_TYPE_LABELS[type]);
      expect(host().getAttribute('role')).toBe('img');
    }
  });

  it('aplica la clase de tamaño (default md)', () => {
    build({ type: 'FIRE', size: 'lg' });
    expect(host().classList.contains('energy--lg')).toBeTrue();

    build({ type: 'FIRE' });
    expect(host().classList.contains('energy--md')).toBeTrue();
  });

  it('expone el color del tipo vía la variable CSS --type-color', () => {
    build({ type: 'WATER' });
    expect(host().style.getPropertyValue('--type-color')).toBe('var(--type-water)');
  });
});
