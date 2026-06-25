import { signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';

import { ConnectionStatus } from '../../../shared/models/connection-status';
import { WebSocketService } from '../../../core/services/web-socket.service';
import { MatchReconnectionBanner } from './match-reconnection-banner';

interface WsStub {
  _statusSig: ReturnType<typeof signal<ConnectionStatus>>;
  _attemptSig: ReturnType<typeof signal<number>>;
  status: () => ConnectionStatus;
  attempt: () => number;
  maxAttempts: number;
  disconnect: jasmine.Spy;
}

function makeWsStub(initialStatus: ConnectionStatus = 'CONNECTING', initialAttempt = 0): WsStub {
  const _statusSig = signal<ConnectionStatus>(initialStatus);
  const _attemptSig = signal<number>(initialAttempt);
  return {
    _statusSig,
    _attemptSig,
    status: () => _statusSig(),
    attempt: () => _attemptSig(),
    maxAttempts: 5,
    disconnect: jasmine.createSpy('disconnect'),
  };
}

describe('MatchReconnectionBanner (MB-12, #317)', () => {
  let router: jasmine.SpyObj<Router>;

  function setup(
    ws: WsStub,
  ): ComponentFixture<MatchReconnectionBanner> {
    router = jasmine.createSpyObj<Router>('Router', ['navigate']);
    router.navigate.and.resolveTo(true);

    TestBed.configureTestingModule({
      imports: [MatchReconnectionBanner],
      providers: [
        { provide: WebSocketService, useValue: ws },
        { provide: Router, useValue: router },
      ],
    });

    const fixture = TestBed.createComponent(MatchReconnectionBanner);
    fixture.detectChanges();
    return fixture;
  }

  it('should hide banner when status is CONNECTED', () => {
    const ws = makeWsStub('CONNECTED');
    const fixture = setup(ws);
    // When CONNECTED, gba-modal [open]=false — the overlay div is not rendered
    const overlay = fixture.nativeElement.querySelector('[data-testid="overlay"]');
    expect(overlay).toBeNull();
  });

  it('should show banner with "Conectando al combate..." when status is CONNECTING', () => {
    const ws = makeWsStub('CONNECTING');
    const fixture = setup(ws);
    const content = fixture.nativeElement as HTMLElement;
    expect(content.textContent).toContain('Conectando al combate...');
  });

  it('should show banner with "La señal se cortó por un momento." header when status is RECONNECTING', () => {
    const ws = makeWsStub('RECONNECTING', 1);
    const fixture = setup(ws);
    const content = fixture.nativeElement as HTMLElement;
    expect(content.textContent).toContain('La señal se cortó por un momento.');
  });

  it('should show attemptLabel "(intento N de M)" with correct N and M in RECONNECTING state', () => {
    const ws = makeWsStub('RECONNECTING', 2);
    const fixture = setup(ws);
    const content = fixture.nativeElement as HTMLElement;
    expect(content.textContent).toContain('(intento 2 de 5)');
  });

  it('should show terminal copy "No pudimos recuperar la conexión." when DISCONNECTED and attempt >= maxAttempts', () => {
    const ws = makeWsStub('DISCONNECTED', 5);
    const fixture = setup(ws);
    const content = fixture.nativeElement as HTMLElement;
    expect(content.textContent).toContain('No pudimos recuperar la conexión.');
  });

  it('should NOT show the CTA "VOLVER AL OVERWORLD" unless in terminal state', () => {
    const wsConnecting = makeWsStub('CONNECTING');
    const fixtureConnecting = setup(wsConnecting);
    expect((fixtureConnecting.nativeElement as HTMLElement).textContent).not.toContain('VOLVER AL OVERWORLD');
    TestBed.resetTestingModule();

    const wsReconnecting = makeWsStub('RECONNECTING', 1);
    const fixtureReconnecting = setup(wsReconnecting);
    expect((fixtureReconnecting.nativeElement as HTMLElement).textContent).not.toContain('VOLVER AL OVERWORLD');
  });

  it('should show CTA "VOLVER AL OVERWORLD" in terminal DISCONNECTED state', () => {
    const ws = makeWsStub('DISCONNECTED', 5);
    const fixture = setup(ws);
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('VOLVER AL OVERWORLD');
  });

  it('should call ws.disconnect() then router.navigate(["/overworld"], { replaceUrl: true }) when CTA is clicked', () => {
    const ws = makeWsStub('DISCONNECTED', 5);
    const fixture = setup(ws);
    fixture.detectChanges();

    const btn = (fixture.nativeElement as HTMLElement).querySelector('gba-button button') as HTMLButtonElement;
    expect(btn).toBeTruthy();
    btn.click();

    expect(ws.disconnect).toHaveBeenCalledTimes(1);
    expect(router.navigate).toHaveBeenCalledWith(['/overworld'], { replaceUrl: true });
    // Verify order: disconnect before navigate
    expect(ws.disconnect).toHaveBeenCalledBefore(router.navigate as jasmine.Spy);
  });

  it('should have role="status" on the banner container for screen readers in CONNECTING state', () => {
    const ws = makeWsStub('CONNECTING');
    const fixture = setup(ws);
    const container = (fixture.nativeElement as HTMLElement).querySelector('[role="status"]');
    expect(container).toBeTruthy();
  });

  it('should have role="alert" on the banner container in terminal DISCONNECTED state', () => {
    const ws = makeWsStub('DISCONNECTED', 5);
    const fixture = setup(ws);
    const container = (fixture.nativeElement as HTMLElement).querySelector('[role="alert"]');
    expect(container).toBeTruthy();
  });

  it('should bind attemptLabel reactively to ws.attempt() changes in RECONNECTING state', () => {
    const ws = makeWsStub('RECONNECTING', 1);
    const fixture = setup(ws);
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement).textContent).toContain('(intento 1 de 5)');

    ws._attemptSig.set(3);
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement).textContent).toContain('(intento 3 de 5)');
  });

  it('should show spinner in CONNECTING and RECONNECTING but not in terminal DISCONNECTED', () => {
    const wsConnecting = makeWsStub('CONNECTING');
    const fixtureConnecting = setup(wsConnecting);
    fixtureConnecting.detectChanges();
    expect((fixtureConnecting.nativeElement as HTMLElement).querySelector('.banner__spinner')).toBeTruthy();
    TestBed.resetTestingModule();

    const wsTerminal = makeWsStub('DISCONNECTED', 5);
    const fixtureTerminal = setup(wsTerminal);
    fixtureTerminal.detectChanges();
    expect((fixtureTerminal.nativeElement as HTMLElement).querySelector('.banner__spinner')).toBeNull();
  });
});
