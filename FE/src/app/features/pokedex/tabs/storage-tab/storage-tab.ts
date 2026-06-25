import { ChangeDetectionStrategy, Component } from '@angular/core';

import { CardCatalog } from '../../../../shared/components/card-catalog/card-catalog';

@Component({
  selector: 'app-pokedex-storage-tab',
  imports: [CardCatalog],
  template: '<app-card-catalog />',
  styleUrl: './storage-tab.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PokedexStorageTab {}
