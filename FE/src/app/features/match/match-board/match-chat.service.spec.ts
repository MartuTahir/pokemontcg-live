import { HttpClient } from '@angular/common/http';
import { signal, type WritableSignal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Subject } from 'rxjs';

import { ActionRejected } from '../domain/action-rejected';
import { MatchChatMessage } from '../domain/chat-message';
import { MatchState } from '../domain/match-state';
import { MatchStateService } from '../../../core/services/match-state.service';
import { WebSocketService } from '../../../core/services/web-socket.service';
import { MatchChatService } from './match-chat.service';

class WsStub {
  readonly send = jasmine.createSpy('send');
  readonly subscribe = jasmine.createSpy('subscribe').and.callFake(
    (destination: string, handler: (body: unknown) => void) => {
      this.handlers.set(destination, handler);
    },
  );
  readonly unsubscribe = jasmine.createSpy('unsubscribe').and.callFake((destination: string) => {
    this.handlers.delete(destination);
  });

  private readonly handlers = new Map<string, (body: unknown) => void>();

  emit(destination: string, body: unknown): void {
    this.handlers.get(destination)?.(body);
  }
}

describe('MatchChatService', () => {
  let service: MatchChatService;
  let http: jasmine.SpyObj<HttpClient>;
  let ws: WsStub;
  let history$: Subject<MatchChatMessage[]>;
  let errors$: Subject<ActionRejected>;
  let activeMatchId: WritableSignal<number | null>;
  let state: WritableSignal<MatchState | null>;

  beforeEach(() => {
    history$ = new Subject<MatchChatMessage[]>();
    errors$ = new Subject<ActionRejected>();
    activeMatchId = signal<number | null>(7);
    state = signal<MatchState | null>({
      matchId: 7,
      state: 'ACTIVE',
      youSlot: 1,
      yourUsername: 'Ash',
      opponentUsername: 'Gary',
      currentTurn: { player: 1, phase: 'MAIN', turnNumber: 4 },
      you: {
        active: null,
        bench: [],
        hand: [],
        deckCount: 0,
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
        handCount: 0,
        deckCount: 0,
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
    http = jasmine.createSpyObj<HttpClient>('HttpClient', ['get']);
    http.get.and.returnValue(history$.asObservable());
    ws = new WsStub();

    TestBed.configureTestingModule({
      providers: [
        MatchChatService,
        { provide: HttpClient, useValue: http },
        {
          provide: MatchStateService,
          useValue: {
            activeMatchId,
            state,
            errors$: errors$.asObservable(),
          },
        },
        { provide: WebSocketService, useValue: ws },
      ],
    });

    service = TestBed.inject(MatchChatService);
    TestBed.flushEffects();
  });

  it('muestra el mensaje de forma optimista al enviarlo', () => {
    expect(service.send('  Hola  ')).toBeTrue();

    expect(service.messages().length).toBe(1);
    expect(service.messages()[0]).toEqual(
      jasmine.objectContaining({
        matchId: 7,
        senderUsername: 'Ash',
        text: 'Hola',
        pending: true,
      }),
    );
    expect(ws.send).toHaveBeenCalledWith('/app/match/7/chat', { text: 'Hola' });
  });

  it('reemplaza el placeholder optimista cuando llega el mensaje confirmado del backend', () => {
    service.send('Hola');

    history$.next([
      {
        seq: 12,
        matchId: 7,
        senderId: 42,
        senderUsername: 'Ash',
        text: 'Hola',
        sentAt: '2026-06-25T12:00:00.000Z',
      },
    ]);
    TestBed.flushEffects();

    expect(service.messages().length).toBe(1);
    expect(service.messages()[0]).toEqual(
      jasmine.objectContaining({
        seq: 12,
        matchId: 7,
        senderId: 42,
        senderUsername: 'Ash',
        text: 'Hola',
        sentAt: '2026-06-25T12:00:00.000Z',
      }),
    );
    expect(service.messages()[0].pending).toBeUndefined();
    expect(service.messages()[0].clientKey).toBeUndefined();
  });

  it('limpia los mensajes pendientes cuando el backend rechaza el chat', () => {
    service.send('Hola');

    errors$.next({
      matchId: 7,
      actionType: 'CHAT_MESSAGE',
      errorCode: 'CHAT_EMPTY_MESSAGE',
      reason: 'El mensaje no puede estar vacío.',
    });

    expect(service.messages().length).toBe(0);
    expect(service.error()).toBe('El mensaje no puede estar vacío.');
  });
});
