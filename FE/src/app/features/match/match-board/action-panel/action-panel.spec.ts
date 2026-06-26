import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of } from 'rxjs';

import { MatchBoardFacadeService } from '../match-board.facade';
import { MatchActionPanel } from './action-panel';

function setup(isMyTurn: boolean): ComponentFixture<MatchActionPanel> {
  const facade: Partial<MatchBoardFacadeService> = {
    isMyTurn$: of(isMyTurn),
  };

  TestBed.configureTestingModule({
    imports: [MatchActionPanel],
    providers: [{ provide: MatchBoardFacadeService, useValue: facade }],
  });

  const fixture = TestBed.createComponent(MatchActionPanel);
  fixture.detectChanges();
  return fixture;
}

const q = (fixture: ComponentFixture<MatchActionPanel>, testid: string): HTMLElement | null =>
  fixture.nativeElement.querySelector(`[data-testid="${testid}"]`);

const btn = (
  fixture: ComponentFixture<MatchActionPanel>,
  testid: string,
): HTMLButtonElement | null =>
  fixture.nativeElement.querySelector(`[data-testid="${testid}"] button`);

describe('MatchActionPanel (MB-05, #311)', () => {
  it('muestra el botón "Terminar turno" deshabilitado cuando no es mi turno', () => {
    const fixture = setup(false);
    expect(btn(fixture, 'action-panel-end-turn')?.disabled).toBeTrue();
  });

  it('muestra el botón "Terminar turno" habilitado cuando es mi turno', () => {
    const fixture = setup(true);
    expect(btn(fixture, 'action-panel-end-turn')?.disabled).toBeFalse();
  });

  it('el botón "Rendirse" siempre está habilitado cuando no es mi turno', () => {
    const fixture = setup(false);
    expect(btn(fixture, 'action-panel-surrender')?.disabled).toBeFalse();
  });

  it('el botón "Rendirse" también está habilitado cuando es mi turno', () => {
    const fixture = setup(true);
    expect(btn(fixture, 'action-panel-surrender')?.disabled).toBeFalse();
  });

  it('el modal de rendición está cerrado al inicio', () => {
    const fixture = setup(false);
    expect(q(fixture, 'action-panel-surrender-modal')).toBeNull();
  });

  it('clickear "Rendirse" abre el modal de confirmación', () => {
    const fixture = setup(false);
    btn(fixture, 'action-panel-surrender')!.click();
    fixture.detectChanges();
    expect(q(fixture, 'action-panel-surrender-modal')).not.toBeNull();
  });

  it('clickear "Cancelar" dentro del modal lo cierra', () => {
    const fixture = setup(false);
    btn(fixture, 'action-panel-surrender')!.click();
    fixture.detectChanges();
    btn(fixture, 'action-panel-surrender-cancel')!.click();
    fixture.detectChanges();
    expect(q(fixture, 'action-panel-surrender-modal')).toBeNull();
  });
});
