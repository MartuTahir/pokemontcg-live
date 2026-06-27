import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';

import type { Card } from '../../models/card.model';

/** Etiquetas legibles para los tipos canónicos del backend. */
const TYPE_LABEL: Record<string, string> = {
  POKEMON_BASICO: 'Pokémon Básico',
  POKEMON_FASE_1: 'Pokémon Fase 1',
  POKEMON_FASE_2: 'Pokémon Fase 2',
  POKEMON_EX: 'Pokémon EX',
  MEGA_EX: 'Pokémon MEGA EX',
  ENERGIA_BASICA: 'Energía Básica',
  ENERGIA_ESPECIAL: 'Energía Especial',
  ENTRENADOR_OBJETO: 'Entrenador · Objeto',
  ENTRENADOR_PARTIDARIO: 'Entrenador · Partidario',
  ENTRENADOR_ESTADIO: 'Entrenador · Estadio',
  ENTRENADOR_HERRAMIENTA: 'Entrenador · Herramienta',
};

/** Capitaliza un enum tipo ELEMENT_TYPE para mostrarlo lindo en pantalla. */
function pretty(value: string): string {
  return value
    .toLowerCase()
    .replaceAll('_', ' ')
    .replace(/^./, (c) => c.toUpperCase());
}

/**
 * Vista detallada de una carta con estética GBA (FD-21, FD-20).
 *
 * Pensada para mostrarse como sub-vista dentro de un panel ya GBA-styled
 * (ej. inspector de mazo, modal de detalle del deck builder). Renderiza
 * todos los atributos disponibles: tipo, elemento, HP, debilidad,
 * resistencia, costo de retirada y los ataques completos con texto.
 */
@Component({
  selector: 'app-card-detail',
  imports: [],
  templateUrl: './card-detail.html',
  styleUrl: './card-detail.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CardDetail {
  readonly card = input.required<Card>();

  protected readonly typeLabel = computed(
    () => TYPE_LABEL[this.card().type] ?? pretty(this.card().type),
  );

  protected readonly elementLabel = computed(() => {
    const e = this.card().elementType;
    return e ? pretty(e) : null;
  });

  protected readonly weaknessLabel = computed(() => {
    const w = this.card().weaknessType;
    return w ? pretty(w) : null;
  });

  protected readonly resistanceLabel = computed(() => {
    const r = this.card().resistanceType;
    return r ? pretty(r) : null;
  });

  /** Fallback a imageUrl (pokemontcg.io) si TCGDex no responde. */
  protected onImageError(event: Event, fallback: string): void {
    const img = event.target as HTMLImageElement;
    if (img.src !== fallback) img.src = fallback;
  }
}
