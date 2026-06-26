import { ComponentFixture, TestBed, fakeAsync, tick } from '@angular/core/testing';

import { GameBridge } from '../../../core/services/game-bridge';
import { GbaDialog } from './gba-dialog';

const DELAY = 22; // must match GbaDialog's default charDelayMs.

describe('GbaDialog (#242)', () => {
  let fixture: ComponentFixture<GbaDialog>;
  let bridge: GameBridge;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({ imports: [GbaDialog] });
    bridge = TestBed.inject(GameBridge);
    fixture = TestBed.createComponent(GbaDialog);
  });

  function el(testid: string): HTMLElement | null {
    return fixture.nativeElement.querySelector(`[data-testid="${testid}"]`);
  }

  it('no renderiza nada sin diálogo abierto', () => {
    fixture.detectChanges();
    expect(el('dialog')).toBeNull();
  });

  it('typewriter imprime todos los chars dentro del timeout esperado', fakeAsync(() => {
    bridge.openDialog({ speaker: 'Profesor', lines: ['Pokemon'] });
    fixture.detectChanges();

    expect(fixture.componentInstance.visibleText()).toBe('');

    tick(DELAY);
    expect(fixture.componentInstance.visibleText()).toBe('P');

    tick(DELAY * 'Pokemon'.length);
    expect(fixture.componentInstance.visibleText()).toBe('Pokemon');
    expect(fixture.componentInstance.blockDone()).toBeTrue();

    fixture.detectChanges();
    expect(el('hint')).not.toBeNull(); // ESPACIO ▸ aparece al terminar.
  }));

  it('ESC salta al final del bloque actual sin cerrar', fakeAsync(() => {
    bridge.openDialog({ speaker: 'NPC', lines: ['Primero', 'Segundo'] });
    fixture.detectChanges();

    tick(DELAY); // sólo un par de chars impresos.
    fixture.componentInstance.onEscape();

    expect(fixture.componentInstance.visibleText()).toBe('Primero');
    expect(fixture.componentInstance.blockDone()).toBeTrue();
    expect(bridge.dialog()).not.toBeNull(); // saltar ≠ cerrar.
  }));

  it('avanza al siguiente bloque y muestra el segundo', fakeAsync(() => {
    bridge.openDialog({ speaker: 'NPC', lines: ['Uno', 'Dos'] });
    fixture.detectChanges();

    fixture.componentInstance.onEscape(); // completa "Uno".
    fixture.componentInstance.advance(); // bloque hecho → siguiente.
    tick(DELAY * 'Dos'.length);

    expect(fixture.componentInstance.visibleText()).toBe('Dos');
    expect(bridge.dialog()).not.toBeNull();
  }));

  it('cerrar dispara closeDialog + el callback opcional', fakeAsync(() => {
    const onClose = jasmine.createSpy('onClose');
    const closeSpy = spyOn(bridge, 'closeDialog').and.callThrough();
    bridge.openDialog({ speaker: 'Profesor', lines: ['Hola'], onClose });
    fixture.detectChanges();

    tick(DELAY * 'Hola'.length); // termina de imprimir.

    // Bloque hecho + último → la tecla de avance cierra.
    fixture.componentInstance.onAdvanceKey(
      new KeyboardEvent('keydown', { key: ' ', cancelable: true }),
    );

    expect(closeSpy).toHaveBeenCalled();
    expect(onClose).toHaveBeenCalled();
    expect(bridge.dialog()).toBeNull();
  }));

  it('ignora las teclas de avance cuando no hay diálogo', () => {
    fixture.detectChanges();
    const event = new KeyboardEvent('keydown', { key: ' ', cancelable: true });

    fixture.componentInstance.onAdvanceKey(event);

    expect(event.defaultPrevented).toBeFalse();
  });

  it('muestra accion del bloque y la usa para avanzar', fakeAsync(() => {
    bridge.openDialog({
      speaker: 'Cartel',
      lines: ['Primero', 'El comando secreto para revivir es...', 'Ups! te has quedado sin tokens'],
      actions: [{ blockIndex: 1, label: 'REVIVIR' }],
    });
    fixture.detectChanges();

    fixture.componentInstance.onEscape();
    fixture.componentInstance.advance();
    fixture.componentInstance.onEscape();
    fixture.detectChanges();

    expect(el('dialog-action')?.textContent?.trim()).toBe('REVIVIR');
    expect(el('hint')).toBeNull();

    fixture.componentInstance.onDialogClick();
    expect(fixture.componentInstance.visibleText()).toBe('El comando secreto para revivir es...');

    fixture.componentInstance.activateAction();
    tick(DELAY * 'Ups! te has quedado sin tokens'.length);

    expect(fixture.componentInstance.visibleText()).toBe('Ups! te has quedado sin tokens');
  }));
});
