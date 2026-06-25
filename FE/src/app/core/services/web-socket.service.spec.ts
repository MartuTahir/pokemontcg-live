import { Injectable } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Client, StompConfig } from '@stomp/stompjs';
import { AuthService } from './auth.service';
import { WebSocketService } from './web-socket.service';

describe('WebSocketService', () => {
  let service: WebSocketService;
  let authToken: string | null;
  let configs: StompConfig[];
  let clients: jasmine.SpyObj<Client>[];
  let stompSubs: jasmine.SpyObj<{ unsubscribe(): void }>[];

  const latestConfig = (): StompConfig => configs[configs.length - 1];
  const latestClient = (): jasmine.SpyObj<Client> => clients[clients.length - 1];
  const latestStompSub = () => stompSubs[stompSubs.length - 1];

  // Captures the StompConfig and returns a spy client so tests can drive the
  // lifecycle (onConnect / onWebSocketClose) without a real STOMP/SockJS stack.
  @Injectable()
  class TestWebSocketService extends WebSocketService {
    protected override createClient(config: StompConfig): Client {
      configs.push(config);
      const spy = jasmine.createSpyObj<Client>('Client', ['activate', 'deactivate', 'publish', 'subscribe']);
      spy.subscribe.and.callFake(() => {
        const sub = jasmine.createSpyObj<{ unsubscribe(): void }>('StompSubscription', ['unsubscribe']);
        stompSubs.push(sub);
        return sub as never;
      });
      clients.push(spy);
      return spy;
    }
  }

  beforeEach(() => {
    authToken = 'jwt-123';
    configs = [];
    clients = [];
    stompSubs = [];
    TestBed.configureTestingModule({
      providers: [
        TestWebSocketService,
        { provide: AuthService, useValue: { token: () => authToken } },
      ],
    });
    service = TestBed.inject(TestWebSocketService);
  });

  afterEach(() => {
    // Guard against a test failing before jasmine.clock().uninstall() runs,
    // which would leak the fake clock and break subsequent tests.
    jasmine.clock().uninstall();
  });

  it('connect(): pasa a CONNECTING, manda el Bearer y activa el cliente', () => {
    service.connect();

    expect(service.status()).toBe('CONNECTING');
    expect(latestConfig().connectHeaders).toEqual({ Authorization: 'Bearer jwt-123' });
    expect(latestClient().activate).toHaveBeenCalledTimes(1);
  });

  it('sin token: no manda header Authorization', () => {
    authToken = null;

    service.connect();

    expect(latestConfig().connectHeaders).toEqual({});
  });

  it('onConnect: pasa a CONNECTED y (re)aplica las suscripciones', () => {
    const handler = jasmine.createSpy('handler');
    service.subscribe('/topic/match/1/events', handler);
    service.connect();

    latestConfig().onConnect!({} as never);

    expect(service.status()).toBe('CONNECTED');
    expect(latestClient().subscribe).toHaveBeenCalledWith('/topic/match/1/events', jasmine.any(Function));
  });

  it('al recibir un mensaje, parsea el JSON y se lo pasa al handler', () => {
    const handler = jasmine.createSpy('handler');
    service.subscribe('/topic/match/1/events', handler);
    service.connect();
    latestConfig().onConnect!({} as never);

    const stompCallback = latestClient().subscribe.calls.mostRecent().args[1] as (m: { body: string }) => void;
    stompCallback({ body: JSON.stringify({ type: 'PRIZE_TAKEN' }) });

    expect(handler).toHaveBeenCalledWith({ type: 'PRIZE_TAKEN' });
  });

  it('cierre inesperado: pasa a RECONNECTING y reintenta con backoff de 1s', () => {
    jasmine.clock().install();
    service.connect();
    const created = clients.length;

    latestConfig().onWebSocketClose!({} as never);
    expect(service.status()).toBe('RECONNECTING');

    jasmine.clock().tick(999);
    expect(clients.length).toBe(created); // todavía no reintentó
    jasmine.clock().tick(1); // 1000 ms
    expect(clients.length).toBe(created + 1); // reconstruyó el cliente
    expect(latestClient().activate).toHaveBeenCalledTimes(1);

    jasmine.clock().uninstall();
  });

  it('backoff exponencial: el 2º reintento espera 2s', () => {
    jasmine.clock().install();
    service.connect();

    latestConfig().onWebSocketClose!({} as never); // 1er cierre → reintento a 1s
    jasmine.clock().tick(1000);
    latestConfig().onWebSocketClose!({} as never); // 2º cierre → reintento a 2s
    const created = clients.length;

    jasmine.clock().tick(1999);
    expect(clients.length).toBe(created);
    jasmine.clock().tick(1); // 2000 ms
    expect(clients.length).toBe(created + 1);

    jasmine.clock().uninstall();
  });

  it('onConnect resetea el backoff (un cierre posterior vuelve a 1s)', () => {
    jasmine.clock().install();
    service.connect();

    latestConfig().onWebSocketClose!({} as never);
    jasmine.clock().tick(1000); // reintento (rebuild)
    latestConfig().onConnect!({} as never); // conecta OK → resetea attempt
    latestConfig().onWebSocketClose!({} as never); // nuevo cierre → debe volver a 1s
    const created = clients.length;

    jasmine.clock().tick(1000);
    expect(clients.length).toBe(created + 1);

    jasmine.clock().uninstall();
  });

  it('disconnect(): pasa a DISCONNECTED, desactiva y no reconecta', () => {
    jasmine.clock().install();
    service.connect();
    service.disconnect();

    expect(service.status()).toBe('DISCONNECTED');
    expect(latestClient().deactivate).toHaveBeenCalled();

    const created = clients.length;
    latestConfig().onWebSocketClose!({} as never); // un cierre posterior no debe reconectar
    jasmine.clock().tick(60_000);
    expect(clients.length).toBe(created);
    expect(service.status()).toBe('DISCONNECTED');

    jasmine.clock().uninstall();
  });

  it('subscribeToUserQueue antepone /user al destino', () => {
    const handler = jasmine.createSpy('handler');
    service.connect();
    (latestClient() as unknown as { connected: boolean }).connected = true;

    service.subscribeToUserQueue('/queue/match/1/state', handler);

    expect(latestClient().subscribe).toHaveBeenCalledWith('/user/queue/match/1/state', jasmine.any(Function));
  });

  it('unsubscribe(): cierra la STOMP subscription y no la re-aplica al reconectar', () => {
    const handler = jasmine.createSpy('handler');
    service.subscribe('/topic/match/1/events', handler);
    service.connect();
    latestConfig().onConnect!({} as never);
    const subBefore = latestStompSub();

    service.unsubscribe('/topic/match/1/events');
    expect(subBefore.unsubscribe).toHaveBeenCalled();

    // Tras un reconnect, no debería re-suscribirse.
    latestClient().subscribe.calls.reset();
    latestConfig().onConnect!({} as never);
    expect(latestClient().subscribe).not.toHaveBeenCalled();
  });

  it('unsubscribe(): no-op si el destino no estaba suscripto', () => {
    expect(() => service.unsubscribe('/topic/inexistente')).not.toThrow();
  });

  it('unsubscribeFromUserQueue(): cierra el destino con prefijo /user', () => {
    const handler = jasmine.createSpy('handler');
    service.subscribeToUserQueue('/queue/match/1/state', handler);
    service.connect();
    latestConfig().onConnect!({} as never);
    const sub = latestStompSub();

    service.unsubscribeFromUserQueue('/queue/match/1/state');

    expect(sub.unsubscribe).toHaveBeenCalled();
  });

  it('send(): publica el body serializado en el destino', () => {
    service.connect();

    service.send('/app/match/1/action', { type: 'END_TURN' });

    expect(latestClient().publish).toHaveBeenCalledWith({
      destination: '/app/match/1/action',
      body: JSON.stringify({ type: 'END_TURN' }),
    });
  });

  // --- T1: attempt signal + terminal guard (MB-12 / #317) ---
  // Cast to `any` so TypeScript compiles during RED phase (attempt not yet added).
  // eslint-disable-next-line @typescript-eslint/no-explicit-any
  const svc = (): any => service;

  it('attempt() starts at 0 on construction', () => {
    expect(svc().attempt()).toBe(0);
  });

  it('attempt() increments after each handleClose that triggers scheduleReconnect', () => {
    jasmine.clock().install();
    service.connect();

    latestConfig().onWebSocketClose!({} as never); // attempt → 1
    jasmine.clock().tick(1000);
    expect(svc().attempt()).toBe(1);

    latestConfig().onWebSocketClose!({} as never); // attempt → 2
    jasmine.clock().tick(2000);
    expect(svc().attempt()).toBe(2);

    latestConfig().onWebSocketClose!({} as never); // attempt → 3
    jasmine.clock().tick(4000);
    expect(svc().attempt()).toBe(3);

    jasmine.clock().uninstall();
  });

  it('attempt() resets to 0 in handleConnect', () => {
    jasmine.clock().install();
    service.connect();

    latestConfig().onWebSocketClose!({} as never);
    jasmine.clock().tick(1000);
    expect(svc().attempt()).toBe(1);

    latestConfig().onConnect!({} as never); // successful reconnect → reset
    expect(svc().attempt()).toBe(0);

    jasmine.clock().uninstall();
  });

  it('attempt() resets to 0 in disconnect()', () => {
    jasmine.clock().install();
    service.connect();

    latestConfig().onWebSocketClose!({} as never);
    jasmine.clock().tick(1000);
    expect(svc().attempt()).toBe(1);

    service.disconnect();
    expect(svc().attempt()).toBe(0);

    jasmine.clock().uninstall();
  });

  it('after MAX_RECONNECT_ATTEMPTS failures, status should be DISCONNECTED (not RECONNECTING) and no more reconnects should be scheduled', () => {
    jasmine.clock().install();
    service.connect();

    // Drive 5 close/tick cycles to exhaust the attempts (delays: 1s, 2s, 4s, 8s, 16s)
    const delays = [1000, 2000, 4000, 8000, 16000];
    for (const delay of delays) {
      latestConfig().onWebSocketClose!({} as never);
      jasmine.clock().tick(delay);
    }

    // After 5 attempts the guard fires: status MUST become DISCONNECTED
    expect(svc().attempt()).toBe(5);
    latestConfig().onWebSocketClose!({} as never); // 6th close — guard must block scheduling
    expect(service.status()).toBe('DISCONNECTED');

    // No new client should be scheduled — ticking well past max delay has no effect
    const clientCountBefore = clients.length;
    jasmine.clock().tick(31_000); // past BACKOFF_MAX_MS (30s)
    expect(clients.length).toBe(clientCountBefore);

    jasmine.clock().uninstall();
  });

  it('disconnect() cancels any pending reconnect timeout (no ghost reconnect)', () => {
    jasmine.clock().install();
    service.connect();

    latestConfig().onWebSocketClose!({} as never); // schedule a reconnect at 1s
    const clientCountBeforeDisconnect = clients.length;

    service.disconnect(); // must cancel the pending timeout

    jasmine.clock().tick(5000); // well past the 1s timeout
    expect(clients.length).toBe(clientCountBeforeDisconnect); // no ghost reconnect

    jasmine.clock().uninstall();
  });
});
