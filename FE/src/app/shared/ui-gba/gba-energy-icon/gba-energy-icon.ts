import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';

import { ElementType } from '../../models/card.model';
import { ENERGY_TYPE_ICON_PATHS } from './energy-type-icons';
import { ENERGY_TYPE_LABELS } from './energy-type-meta';

export type EnergyIconSize = 'sm' | 'md' | 'lg';

/**
 * Energy/element type icon (issue #239, FD-22). Renders a colored disc with a
 * short white glyph per {@link ElementType} — a coherent DOM/CSS set for all 11
 * types (FAIRY included), since the only raster asset is an incomplete Gen-3
 * label sheet. H6: recognize over recall. See docs/design-system.md.
 *
 * Decorative by design: the glyph is `aria-hidden` and the host exposes the type
 * name via `role="img"` + `aria-label`.
 */
@Component({
  selector: 'gba-energy-icon',
  imports: [],
  templateUrl: './gba-energy-icon.html',
  styleUrl: './gba-energy-icon.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    role: 'img',
    '[attr.aria-label]': 'label()',
    '[class]': '"energy energy--" + size()',
    '[style.--type-color]': 'typeColor()',
  },
})
export class GbaEnergyIcon {
  readonly type = input.required<ElementType>();
  readonly size = input<EnergyIconSize>('md');

  protected readonly label = computed(() => ENERGY_TYPE_LABELS[this.type()]);
  protected readonly iconPath = computed(() => ENERGY_TYPE_ICON_PATHS[this.type()]);
  protected readonly typeColor = computed(
    () => `var(--type-${this.type().toLowerCase()})`,
  );
}
