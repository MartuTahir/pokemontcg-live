import { ComponentFixture, TestBed } from '@angular/core/testing';

import type { TargetRef } from '../../domain/player-action';
import type { TargetOption } from '../board.models';
import { MatchTargetSelectionModal } from './target-selection-modal';

const REF_A: TargetRef = { ownerSlot: 1, position: { slot: 'ACTIVE', benchIndex: 0 } };
const REF_B: TargetRef = { ownerSlot: 2, position: { slot: 'ACTIVE', benchIndex: 0 } };
const REF_C: TargetRef = { ownerSlot: 1, position: { slot: 'BENCH', benchIndex: 0 } };

const VALID_A: TargetOption = { ref: REF_A, label: 'Bulbasaur · Planta', valid: true };
const VALID_C: TargetOption = { ref: REF_C, label: 'Charizard · Fuego', valid: true };
const INVALID_B: TargetOption = {
  ref: REF_B,
  label: 'Squirtle · Agua',
  valid: false,
  invalidReason: 'Sin energía',
};

function setup(opts: {
  open?: boolean;
  cardName?: string;
  targets?: TargetOption[];
} = {}): ComponentFixture<MatchTargetSelectionModal> {
  TestBed.configureTestingModule({ imports: [MatchTargetSelectionModal] });
  const fixture = TestBed.createComponent(MatchTargetSelectionModal);
  fixture.componentRef.setInput('open', opts.open ?? false);
  fixture.componentRef.setInput('cardName', opts.cardName ?? 'Poción');
  fixture.componentRef.setInput('targets', opts.targets ?? []);
  fixture.detectChanges();
  return fixture;
}

const q = (f: ComponentFixture<MatchTargetSelectionModal>, testid: string): HTMLElement | null =>
  f.nativeElement.querySelector(`[data-testid="${testid}"]`);

const nativeBtn = (
  f: ComponentFixture<MatchTargetSelectionModal>,
  testid: string,
): HTMLButtonElement | null =>
  f.nativeElement.querySelector(
    `[data-testid="${testid}"] button, button[data-testid="${testid}"]`,
  );

describe('MatchTargetSelectionModal (MB-10, #312)', () => {
  it('no renderiza nada cuando open = false', () => {
    const f = setup({ open: false });
    expect(q(f, 'tsm-title')).toBeNull();
  });

  it('muestra el nombre de la carta en el subtítulo cuando open = true', () => {
    const f = setup({ open: true, cardName: 'Poción', targets: [VALID_A] });
    expect(q(f, 'tsm-card-name')?.textContent).toContain('Poción');
  });

  it('los targets con valid:true están habilitados', () => {
    const f = setup({ open: true, targets: [VALID_A] });
    const btn = f.nativeElement.querySelector('[data-testid="tsm-target-0"]') as HTMLButtonElement;
    expect(btn?.disabled).toBeFalse();
  });

  it('los targets con valid:false están deshabilitados', () => {
    const f = setup({ open: true, targets: [INVALID_B] });
    const btn = f.nativeElement.querySelector('[data-testid="tsm-target-0"]') as HTMLButtonElement;
    expect(btn?.disabled).toBeTrue();
  });

  it('el target inválido muestra invalidReason como tooltip (title)', () => {
    const f = setup({ open: true, targets: [INVALID_B] });
    const btn = f.nativeElement.querySelector('[data-testid="tsm-target-0"]') as HTMLButtonElement;
    expect(btn?.title).toBe('Sin energía');
  });

  it('"Confirmar" está deshabilitado sin target seleccionado', () => {
    const f = setup({ open: true, targets: [VALID_A] });
    expect(nativeBtn(f, 'tsm-confirm')?.disabled).toBeTrue();
  });

  it('clickear un target válido lo selecciona', () => {
    const f = setup({ open: true, targets: [VALID_A] });
    (f.nativeElement.querySelector('[data-testid="tsm-target-0"]') as HTMLButtonElement).click();
    f.detectChanges();
    const btn = f.nativeElement.querySelector('[data-testid="tsm-target-0"]') as HTMLButtonElement;
    expect(btn.classList).toContain('tsm__target--selected');
  });

  it('"Confirmar" se habilita al seleccionar un target válido', () => {
    const f = setup({ open: true, targets: [VALID_A] });
    (f.nativeElement.querySelector('[data-testid="tsm-target-0"]') as HTMLButtonElement).click();
    f.detectChanges();
    expect(nativeBtn(f, 'tsm-confirm')?.disabled).toBeFalse();
  });

  it('solo un target puede estar seleccionado a la vez', () => {
    const f = setup({ open: true, targets: [VALID_A, VALID_C] });
    (f.nativeElement.querySelector('[data-testid="tsm-target-0"]') as HTMLButtonElement).click();
    f.detectChanges();
    (f.nativeElement.querySelector('[data-testid="tsm-target-1"]') as HTMLButtonElement).click();
    f.detectChanges();
    const selected = f.nativeElement.querySelectorAll('.tsm__target--selected');
    expect(selected.length).toBe(1);
  });

  it('"Confirmar" emite targetSelected con el TargetRef correcto', () => {
    const f = setup({ open: true, targets: [VALID_A] });
    let emitted: TargetRef | undefined;
    f.componentInstance.targetSelected.subscribe((ref: TargetRef) => (emitted = ref));
    (f.nativeElement.querySelector('[data-testid="tsm-target-0"]') as HTMLButtonElement).click();
    f.detectChanges();
    nativeBtn(f, 'tsm-confirm')!.click();
    f.detectChanges();
    expect(emitted).toEqual(REF_A);
  });

  it('"Cancelar" emite cancelled', () => {
    const f = setup({ open: true, targets: [VALID_A] });
    let emitted = false;
    f.componentInstance.cancelled.subscribe(() => (emitted = true));
    nativeBtn(f, 'tsm-cancel')!.click();
    expect(emitted).toBeTrue();
  });

  it('muestra mensaje de advertencia cuando todos los targets son inválidos', () => {
    const f = setup({ open: true, targets: [INVALID_B] });
    expect(q(f, 'tsm-warning')).not.toBeNull();
  });

  it('no muestra advertencia cuando hay al menos un target válido', () => {
    const f = setup({ open: true, targets: [VALID_A, INVALID_B] });
    expect(q(f, 'tsm-warning')).toBeNull();
  });
});
