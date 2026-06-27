import { TestBed } from '@angular/core/testing';

import { ActionRejected } from '../../features/match/domain/action-rejected';
import { MatchState } from '../../features/match/domain/match-state';
import { MatchStateService } from './match-state.service';
import { WebSocketService, WsMessageHandler } from './web-socket.service';

describe('MatchStateService', () => {
  let service: MatchStateService;
  let wsSpy: jasmine.SpyObj<WebSocketService>;
  // Map de destino → handler registrado, para inyectar payloads desde los tests.
  let handlers: Map<string, WsMessageHandler>;

  const userQueue = (dest: string): string => `/user${dest}`;

  beforeEach(() => {
    handlers = new Map();

    const spy = jasmine.createSpyObj<WebSocketService>('WebSocketService', [
      'connect',
      'disconnect',
      'subscribe',
      'subscribeToUserQueue',
      'unsubscribe',
      'unsubscribeFromUserQueue',
      'send',
    ]);
    spy.subscribe.and.callFake((destination: string, handler: WsMessageHandler) => {
      handlers.set(destination, handler);
    });
    spy.subscribeToUserQueue.and.callFake((destination: string, handler: WsMessageHandler) => {
      handlers.set(userQueue(destination), handler);
    });
    spy.unsubscribe.and.callFake((destination: string) => {
      handlers.delete(destination);
    });
    spy.unsubscribeFromUserQueue.and.callFake((destination: string) => {
      handlers.delete(userQueue(destination));
    });

    TestBed.configureTestingModule({
      providers: [MatchStateService, { provide: WebSocketService, useValue: spy }],
    });
    service = TestBed.inject(MatchStateService);
    wsSpy = TestBed.inject(WebSocketService) as jasmine.SpyObj<WebSocketService>;
  });

  const emit = (destination: string, body: unknown): void => {
    const handler = handlers.get(destination);
    if (!handler) {
      throw new Error(`Sin handler para ${destination}`);
    }
    handler(body);
  };

  const stateDest = (id: number): string => `/user/queue/match/${id}/state`;
  const eventsDest = (id: number): string => `/topic/match/${id}/events`;
  const errorsDest = '/user/queue/errors';

  const sampleState = (matchId: number): MatchState => ({
    matchId,
    state: 'ACTIVE',
    youSlot: 1,
    yourUsername: 'Ash',
    opponentUsername: 'Gary',
    currentTurn: { player: 1, phase: 'MAIN', turnNumber: 1 },
    you: {
      active: null,
      bench: [],
      hand: [],
      deckCount: 40,
      discardPile: [],
      prizes: { taken: 0, remaining: 6 },
      needsActiveReplacement: false,
      needsPrizeSelection: false,
      needsForcedSwitch: false,
      retreatedThisTurn: false,
    },
    opponent: {
      active: null,
      bench: [],
      handCount: 7,
      deckCount: 40,
      discardPile: [],
      prizes: { taken: 0, remaining: 6 },
      needsActiveReplacement: false,
      needsPrizeSelection: false,
      needsForcedSwitch: false,
    },
    sharedStadium: null,
    pendingDeckSearch: null,
    log: [],
    winner: null,
    endReason: null,
    setupPhase: null,
    coinFlipChooserSlot: null,
    coinFlipWinnerSlot: null,
    mulliganBonusAvailable: null,
    yourSetupConfirmed: false,
  });

  it('connect(): abre el transport y se suscribe a los 3 destinos', () => {
    service.connect(42);

    expect(wsSpy.connect).toHaveBeenCalledTimes(1);
    expect(handlers.has(stateDest(42))).toBeTrue();
    expect(handlers.has(eventsDest(42))).toBeTrue();
    expect(handlers.has(errorsDest)).toBeTrue();
    expect(service.isConnected()).toBeTrue();
  });

  it('connect() es idempotente para el mismo matchId', () => {
    service.connect(42);
    service.connect(42);

    expect(wsSpy.connect).toHaveBeenCalledTimes(1);
    expect(wsSpy.subscribe).toHaveBeenCalledTimes(1); // solo el de /topic
  });

  it('connect() con otro matchId desconecta el anterior y abre el nuevo', () => {
    service.connect(42);
    service.connect(99);

    // El destino del match anterior quedó sin handler tras el unsubscribe.
    expect(handlers.has(stateDest(42))).toBeFalse();
    expect(handlers.has(eventsDest(42))).toBeFalse();
    expect(handlers.has(stateDest(99))).toBeTrue();
    expect(handlers.has(eventsDest(99))).toBeTrue();
  });

  it('un MatchStateDto válido por /state actualiza el signal', () => {
    service.connect(42);
    const dto = sampleState(42);

    emit(stateDest(42), dto);

    expect(service.state()).toEqual(dto);
  });

  it('un /state con matchId ajeno se descarta (defensa contra queue zombie)', () => {
    service.connect(42);

    emit(stateDest(42), sampleState(99));

    expect(service.state()).toBeNull();
  });

  it('un /state con log:null preserva el log anterior (#387)', () => {
    service.connect(42);
    const first = { ...sampleState(42), log: [
      { seq: 1, turnNumber: 0, eventType: 'COIN_FLIP_QUESTION', payload: '{}', createdAt: '' },
      { seq: 2, turnNumber: 0, eventType: 'COIN_FLIP_RESOLVED', payload: '{}', createdAt: '' },
    ]};
    emit(stateDest(42), first);
    expect(service.state()?.log.length).toBe(2);

    // El BE viejo (pre-#387) mandaba log:null en el resend de reconexión.
    // No debemos pisar lo que ya teníamos.
    const resendWithoutLog = { ...sampleState(42), log: null as unknown as [] };
    emit(stateDest(42), resendWithoutLog);

    expect(service.state()?.log.length).toBe(2);
    expect(service.state()?.log[0].eventType).toBe('COIN_FLIP_QUESTION');
  });

  it('un /state con log nuevo sobreescribe al anterior', () => {
    service.connect(42);
    emit(stateDest(42), { ...sampleState(42), log: [
      { seq: 1, turnNumber: 0, eventType: 'COIN_FLIP_QUESTION', payload: '{}', createdAt: '' },
    ]});
    emit(stateDest(42), { ...sampleState(42), log: [
      { seq: 1, turnNumber: 0, eventType: 'COIN_FLIP_QUESTION', payload: '{}', createdAt: '' },
      { seq: 2, turnNumber: 1, eventType: 'TURN_STARTED', payload: '{}', createdAt: '' },
    ]});

    expect(service.state()?.log.length).toBe(2);
  });

  it('un /state con shape inválido se descarta', () => {
    service.connect(42);

    emit(stateDest(42), null);
    emit(stateDest(42), { state: 'ACTIVE' }); // sin matchId numérico
    emit(stateDest(42), 'foo');

    expect(service.state()).toBeNull();
  });

  it('un evento válido se agrega al log en orden de llegada', () => {
    service.connect(42);

    emit(eventsDest(42), { type: 'TURN_STARTED' });
    emit(eventsDest(42), {
      type: 'ATTACK_RESOLVED',
      player: 'ONE',
      defenderDamage: 30,
      attackerSelfDamage: 0,
    });

    const log = service.events();
    expect(log.length).toBe(2);
    expect(log[0].type).toBe('TURN_STARTED');
    expect(log[1].type).toBe('ATTACK_RESOLVED');
  });

  it('un evento con type desconocido se descarta', () => {
    service.connect(42);

    emit(eventsDest(42), { type: 'NUCLEAR_MELTDOWN', player: 'ONE' });
    emit(eventsDest(42), 'pelado-mandó-string');

    expect(service.events()).toEqual([]);
  });

  it('un ACTION_REJECTED del match activo emite por errors$', () => {
    service.connect(42);
    const received: ActionRejected[] = [];
    service.errors$.subscribe((e) => received.push(e));

    emit(errorsDest, {
      matchId: 42,
      actionType: 'PLAY_TRAINER',
      errorCode: 'RULE_VIOLATION',
      reason: 'No podés adjuntar dos Tools al mismo Pokémon.',
    });

    expect(received.length).toBe(1);
    expect(received[0].reason).toBe('No podés adjuntar dos Tools al mismo Pokémon.');
    expect(received[0].errorCode).toBe('RULE_VIOLATION');
  });

  it('un ACTION_REJECTED de OTRO match NO emite (filtro matchId)', () => {
    service.connect(42);
    const received: ActionRejected[] = [];
    service.errors$.subscribe((e) => received.push(e));

    emit(errorsDest, {
      matchId: 99,
      actionType: 'END_TURN',
      errorCode: 'NOT_PARTICIPANT',
      reason: 'No sos parte de esta partida.',
    });

    expect(received).toEqual([]);
  });

  it('un ACTION_REJECTED con errorCode fuera del enum se descarta', () => {
    service.connect(42);
    const received: ActionRejected[] = [];
    service.errors$.subscribe((e) => received.push(e));

    emit(errorsDest, { matchId: 42, errorCode: 'DESCONOCIDO', reason: 'X' });
    emit(errorsDest, { matchId: 42, errorCode: 'RULE_VIOLATION' }); // sin reason

    expect(received).toEqual([]);
  });

  it('disconnect(): cierra las 3 suscripciones, resetea signals y deja la conexión arriba', () => {
    service.connect(42);
    emit(stateDest(42), sampleState(42));
    emit(eventsDest(42), { type: 'TURN_STARTED' });

    service.disconnect();

    expect(handlers.size).toBe(0);
    expect(service.state()).toBeNull();
    expect(service.events()).toEqual([]);
    expect(service.isConnected()).toBeFalse();
    expect(wsSpy.disconnect).not.toHaveBeenCalled();
  });

  it('disconnect() sin connect previo es no-op', () => {
    expect(() => service.disconnect()).not.toThrow();
    expect(wsSpy.unsubscribe).not.toHaveBeenCalled();
    expect(wsSpy.unsubscribeFromUserQueue).not.toHaveBeenCalled();
  });

  it('después de disconnect, un connect nuevo arranca con signals limpios', () => {
    service.connect(42);
    emit(stateDest(42), sampleState(42));
    emit(eventsDest(42), { type: 'TURN_STARTED' });
    service.disconnect();

    service.connect(99);

    expect(service.state()).toBeNull();
    expect(service.events()).toEqual([]);
    expect(service.isConnected()).toBeTrue();
  });
});
