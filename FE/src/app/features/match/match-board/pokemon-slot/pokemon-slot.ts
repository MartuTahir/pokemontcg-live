import {
  ChangeDetectionStrategy,
  Component,
  computed,
  DestroyRef,
  effect,
  inject,
  input,
  output,
  signal,
} from '@angular/core';

import type { ElementType } from '../../../../shared/models/card.model';
import { GbaEnergyIcon } from '../../../../shared/ui-gba/gba-energy-icon/gba-energy-icon';
import { GbaModifierBadge } from '../../../../shared/ui-gba/gba-modifier-badge/gba-modifier-badge';
import { GbaSlotEmpty } from '../../../../shared/ui-gba/gba-slot-empty/gba-slot-empty';
import type { CardView, PokemonSlotView } from '../board.models';
import { normalizeElementType } from '../player-hand/hand-card/hand-card';

/** Sprite de impacto que se superpone a la carta cuando recibe daño. */
const DAMAGE_FX_SRC = 'assets/ui/kuzu420-anime-16926_512.gif';
/** Duración de una pasada del GIF (6 frames · 0.1s). Lo ocultamos al terminar para que no loopee. */
const DAMAGE_FX_DURATION_MS = 600;
/** Duración del número de daño flotante (fade-in + ascenso). Debe igualar la animación del SCSS. */
const DAMAGE_NUMBER_DURATION_MS = 1100;

/**
 * MB-04b (#335) — Slot del tablero con Pokémon o placeholder.
 *
 * Envuelve el dualismo "slot vacío / slot ocupado": si `slot()` es null
 * delega al `<gba-slot-empty>` reutilizable; si tiene valor renderiza el
 * arte de la carta (con fallback al ícono de tipo + nombre si la imagen
 * falla o está vacía) y los íconos de energías adheridas.
 *
 * El componente NO gestiona HP, condiciones ni highlights de target — esos
 * los manejan la HP bar y el status stack del tablero padre.
 */
@Component({
  selector: 'app-pokemon-slot',
  imports: [GbaSlotEmpty, GbaEnergyIcon, GbaModifierBadge],
  templateUrl: './pokemon-slot.html',
  styleUrl: './pokemon-slot.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PokemonSlot {
  private readonly destroyRef = inject(DestroyRef);

  readonly slot = input<PokemonSlotView | null>(null);
  readonly ariaLabel = input.required<string>();

  readonly previewRequested = output<CardView>();

  private readonly imageFailed = signal(false);

  /** Último valor de `damage` observado, para detectar incrementos entre updates. */
  private previousDamage: number | null = null;
  /** Timers activos del efecto de daño (se limpian al re-disparar o al destruir). */
  private readonly damageFxTimers: ReturnType<typeof setTimeout>[] = [];

  /** Ruta del sprite con cache-buster: cambiarla reinicia el GIF desde el frame 0. */
  protected readonly damageFxSrc = signal<string | null>(null);
  /** Daño del último golpe, para el número flotante. `null` cuando no hay animación. */
  protected readonly damageAmount = signal<number | null>(null);

  protected readonly showImage = computed<boolean>(
    () => !!this.slot()?.card.imageUrl && !this.imageFailed(),
  );

  constructor() {
    // Dispara el efecto de impacto cuando el daño del slot aumenta. En el primer
    // valor observado (montaje o reconexión a mitad de partida) solo cebamos el
    // valor previo: no animamos algo que ya venía dañado.
    effect(() => {
      const damage = this.slot()?.damage ?? 0;
      const previous = this.previousDamage;
      this.previousDamage = damage;
      if (previous !== null && damage > previous) {
        this.playDamageFx(damage - previous);
      }
    });

    this.destroyRef.onDestroy(() => this.clearDamageFxTimers());
  }

  private playDamageFx(amount: number): void {
    if (this.prefersReducedMotion()) return;

    this.clearDamageFxTimers();
    // El query param fuerza al navegador a reiniciar la animación del GIF.
    this.damageFxSrc.set(`${DAMAGE_FX_SRC}?t=${Date.now()}`);
    this.damageAmount.set(amount);
    this.damageFxTimers.push(
      setTimeout(() => this.damageFxSrc.set(null), DAMAGE_FX_DURATION_MS),
      setTimeout(() => this.damageAmount.set(null), DAMAGE_NUMBER_DURATION_MS),
    );
  }

  private clearDamageFxTimers(): void {
    for (const timer of this.damageFxTimers) {
      clearTimeout(timer);
    }
    this.damageFxTimers.length = 0;
  }

  private prefersReducedMotion(): boolean {
    return (
      typeof matchMedia === 'function' &&
      matchMedia('(prefers-reduced-motion: reduce)').matches
    );
  }

  protected readonly elementType = computed<ElementType | null>(() => {
    const s = this.slot();
    return s ? normalizeElementType(s.card.elementType) : null;
  });

  protected normalizeEnergyType(raw: string): ElementType {
    return normalizeElementType(raw);
  }

  protected onImageError(): void {
    this.imageFailed.set(true);
  }

  protected onCardClick(event: Event): void {
    const s = this.slot();
    if (!s) return;
    event.stopPropagation();
    this.previewRequested.emit(s.card);
  }
}
