import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  inject,
  input,
  output,
} from '@angular/core';

/** Descriptor de cada pestaña que renderiza `<gba-tabs>`. */
export interface GbaTabItem {
  /** Id estable; identifica la pestaña activa y se emite en `(change)`. */
  id: string;
  /** Label visible. Mantener corto (1-3 palabras, tono GBA). */
  label: string;
  /** Opcional: id del panel que controla esta pestaña, para `aria-controls`. */
  controls?: string;
}

/**
 * Pestañas tipo lengüeta de fichero — alternan vistas dentro de un mismo
 * modal/box (ej. FD-19 Pokédex, FD-20 Deck Builder, FD-21 Matchmaking).
 *
 * Navegación: Tab recorre las pestañas en orden, flechas ←/→ saltan
 * cíclicamente, Home/End van a los extremos, Enter/Espacio activa.
 * Desviación intencional del WAI-ARIA "roving tabindex" para que Tab
 * dentro de un modal lleve a la siguiente pestaña y no salte fuera del
 * grupo. Estado controlado por el padre vía `activeId` y `activeIdChange`
 * (compatible con `[(activeId)]`). Ver docs/design-system.md.
 */
@Component({
  selector: 'gba-tabs',
  imports: [],
  templateUrl: './gba-tabs.html',
  styleUrl: './gba-tabs.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class GbaTabs {
  private readonly host: ElementRef<HTMLElement> = inject(ElementRef);

  readonly items = input.required<readonly GbaTabItem[]>();
  readonly activeId = input.required<string>();
  /** Etiqueta para lectores de pantalla; default `"Pestañas"`. */
  readonly ariaLabel = input<string>();
  readonly activeIdChange = output<string>();

  protected select(id: string): void {
    if (id !== this.activeId()) {
      this.activeIdChange.emit(id);
    }
  }

  protected onKeydown(event: KeyboardEvent, index: number): void {
    const items = this.items();
    if (items.length < 2) return;
    let next = index;
    switch (event.key) {
      case 'ArrowRight':
        next = (index + 1) % items.length;
        break;
      case 'ArrowLeft':
        next = (index - 1 + items.length) % items.length;
        break;
      case 'Home':
        next = 0;
        break;
      case 'End':
        next = items.length - 1;
        break;
      default:
        return;
    }
    event.preventDefault();
    this.select(items[next].id);
    queueMicrotask(() => {
      const buttons = this.host.nativeElement.querySelectorAll<HTMLButtonElement>(
        '[role="tab"]',
      );
      buttons[next]?.focus();
    });
  }
}
