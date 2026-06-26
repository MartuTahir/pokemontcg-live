import { ChangeDetectionStrategy, Component, computed, input, signal } from '@angular/core';

import {
  ELEMENT_TYPES,
  type ElementType,
} from '../../../../../shared/models/card.model';
import { GbaEnergyIcon } from '../../../../../shared/ui-gba/gba-energy-icon/gba-energy-icon';
import type { CardView } from '../../board.models';

/**
 * MB-03 — Carta individual de la mano del jugador.
 *
 * Render: si `card().imageUrl` está disponible y carga bien, muestra el arte
 * real XY1. Si la URL viene vacía o la imagen falla en cargar, cae al
 * placeholder GBA (ícono de energía + nombre + chip del kind) para no romper
 * el layout.
 */
@Component({
  selector: 'app-hand-card',
  imports: [GbaEnergyIcon],
  templateUrl: './hand-card.html',
  styleUrl: './hand-card.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    class: 'hand-card',
    '[class.hand-card--selected]': 'selected()',
    '[attr.data-card-id]': 'card().id',
    '[attr.data-card-kind]': 'card().kind',
  },
})
export class HandCard {
  readonly card = input.required<CardView>();
  readonly selected = input(false);

  protected readonly elementType = computed<ElementType>(() =>
    normalizeElementType(this.card().elementType),
  );

  protected readonly kindLabel = computed<string>(() => kindToLabel(this.card().kind));

  /** Se levanta cuando la `<img>` dispara `error` para caer al placeholder. */
  private readonly imageFailed = signal(false);

  protected readonly showImage = computed<boolean>(
    () => !!(this.card().imageUrlEs ?? this.card().imageUrl) && !this.imageFailed(),
  );

  protected onImageError(event: Event): void {
    const img = event.target as HTMLImageElement;
    const fallback = this.card().imageUrl;
    if (img.src !== fallback) {
      img.src = fallback;
    } else {
      this.imageFailed.set(true);
    }
  }
}

const VALID_ELEMENT_TYPES = new Set<string>(ELEMENT_TYPES);

/** Acepta `MatchCard.elementType: string` (case insensible) y cae a `COLORLESS`. */
export function normalizeElementType(raw: string): ElementType {
  const upper = raw.toUpperCase();
  return (VALID_ELEMENT_TYPES.has(upper) ? upper : 'COLORLESS') as ElementType;
}

/**
 * Mapea `CardView.kind` (mirror del `CardType` del engine) a una etiqueta corta
 * legible. Se mantiene laxo: cualquier `kind` desconocido cae al original.
 */
export function kindToLabel(kind: string): string {
  switch (kind.toUpperCase()) {
    case 'POKEMON_BASICO':
      return 'Básico';
    case 'POKEMON_FASE_1':
      return 'Fase 1';
    case 'POKEMON_FASE_2':
      return 'Fase 2';
    case 'POKEMON_EX':
      return 'EX';
    case 'ENERGIA_BASICA':
    case 'ENERGY':
      return 'Energía';
    case 'ENERGIA_ESPECIAL':
      return 'Energía especial';
    case 'ENTRENADOR':
    case 'TRAINER':
    case 'ENTRENADOR_OBJETO':
      return 'Objeto';
    case 'ENTRENADOR_PARTIDARIO':
      return 'Partidario';
    case 'ENTRENADOR_ESTADIO':
    case 'STADIUM':
      return 'Estadio';
    case 'ENTRENADOR_HERRAMIENTA':
      return 'Herramienta';
    case 'POKEMON':
      return 'Pokémon';
    default:
      return kind;
  }
}
