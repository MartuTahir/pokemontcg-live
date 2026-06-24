import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Subject } from 'rxjs';

import { MatchStateService } from '../../../core/services/match-state.service';
import { WebSocketService } from '../../../core/services/web-socket.service';
import { ActionRejected } from '../domain/action-rejected';
import { MatchState } from '../domain/match-state';
import { AttackCommand } from './commands/attack.command';
import { EndTurnCommand } from './commands/end-turn.command';
import { PLAYER_ACTION_TIMEOUT_MS, PlayerActionService } from './player-action.service';

describe('PlayerActionService', () => {
  let service: PlayerActionService;
  let ws: jasmine.SpyObj<Pick<WebSocketService, 'send'>>;
  let stateSignal: ReturnType<typeof signal<MatchState | null>>;
  let activeMatchIdSignal: ReturnType<typeof signal<number | null>>;
  let errors$: Subject<ActionRejected>;

  function setup(initialMatchId: number | null = 42): void {
    ws = jasmine.createSpyObj<Pick<WebSocketService, 'send'>>('WebSocketService', ['send']);
    stateSignal = signal<MatchState | null>(null);
    activeMatchIdSignal = signal<number | null>(initialMatchId);
    errors$ = new Subject<ActionRejected>();

    const matchStateMock = {
      state: stateSignal.asReadonly(),
      activeMatchId: activeMatchIdSignal.asReadonly(),
      errors$: errors$.asObservable(),
    } as unknown as MatchStateService;

    TestBed.configureTestingModule({
      providers: [
        PlayerActionService,
        { provide: WebSocketService, useValue: ws },
        { provide: MatchStateService, useValue: matchStateMock },
      ],
    });
    service = TestBed.inject(PlayerActionService);
    TestBed.flushEffects();
  }

  beforeEach(() => jasmine.clock().install());
  afterEach(() => jasmine.clock().uninstall());

  it('dispatch envía por WS al destination del match activo con el payload del command', () => {
    setup(42);
    const cmd = new EndTurnCommand();

    service.dispatch(cmd);

    expect(ws.send).toHaveBeenCalledOnceWith('/app/match/42/action', cmd.action);
    expect(service.pending()).toBeTrue();
  });

  it('un segundo dispatch mientras hay uno pendiente es no-op (doble-click guard)', () => {
    setup(42);
    service.dispatch(new EndTurnCommand());
    expect(ws.send).toHaveBeenCalledTimes(1);

    service.dispatch(new AttackCommand('tackle', []));

    expect(ws.send).toHaveBeenCalledTimes(1);
    expect(service.pending()).toBeTrue();
  });

  it('dispatch sin match activo es no-op', () => {
    setup(null);
    service.dispatch(new EndTurnCommand());

    expect(ws.send).not.toHaveBeenCalled();
    expect(service.pending()).toBeFalse();
  });

  it('pending se apaga cuando llega un MatchState distinto al de dispatch', () => {
    setup(42);
    service.dispatch(new EndTurnCommand());
    expect(service.pending()).toBeTrue();

    stateSignal.set({ matchId: 42 } as unknown as MatchState);
    TestBed.flushEffects();

    expect(service.pending()).toBeFalse();
  });

  it('pending se apaga cuando llega un ActionRejected', () => {
    setup(42);
    service.dispatch(new EndTurnCommand());
    expect(service.pending()).toBeTrue();

    errors$.next({
      matchId: 42,
      actionType: 'END_TURN',
      errorCode: 'RULE_VIOLATION',
      reason: 'No es tu turno.',
    });

    expect(service.pending()).toBeFalse();
  });

  it(`pending se apaga por timeout tras ${PLAYER_ACTION_TIMEOUT_MS}ms si el BE no responde`, () => {
    setup(42);
    service.dispatch(new EndTurnCommand());
    expect(service.pending()).toBeTrue();

    jasmine.clock().tick(PLAYER_ACTION_TIMEOUT_MS - 1);
    expect(service.pending()).toBeTrue();

    jasmine.clock().tick(1);
    expect(service.pending()).toBeFalse();
  });

  it('después de resolver, un nuevo dispatch funciona y arma un nuevo timeout', () => {
    setup(42);
    service.dispatch(new EndTurnCommand());
    errors$.next({
      matchId: 42,
      actionType: 'END_TURN',
      errorCode: 'RULE_VIOLATION',
      reason: 'No es tu turno.',
    });
    expect(service.pending()).toBeFalse();

    service.dispatch(new AttackCommand('fire-spin', []));

    expect(ws.send).toHaveBeenCalledTimes(2);
    expect(service.pending()).toBeTrue();
  });

  it('resolver limpia el timeout para que no apague una acción posterior', () => {
    setup(42);
    service.dispatch(new EndTurnCommand());

    // Resuelve por error mucho antes del timeout.
    errors$.next({
      matchId: 42,
      actionType: 'END_TURN',
      errorCode: 'RULE_VIOLATION',
      reason: 'No es tu turno.',
    });
    expect(service.pending()).toBeFalse();

    // Segundo dispatch: si el primer timeout no se limpió, lo apagaría antes de tiempo.
    service.dispatch(new AttackCommand('tackle', []));
    expect(service.pending()).toBeTrue();

    jasmine.clock().tick(PLAYER_ACTION_TIMEOUT_MS - 1);
    expect(service.pending()).toBeTrue();
  });
});
