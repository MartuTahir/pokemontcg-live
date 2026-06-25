import { ComponentFixture, TestBed } from '@angular/core/testing';
import { BehaviorSubject, of } from 'rxjs';

import type { TurnPhaseName } from '../domain/match-state';
import { BOARD_EMPTY_FIXTURE } from './board.empty.fixture';
import { BOARD_MIDGAME_FIXTURE } from './board.midgame.fixture';
import type { PokemonSlotView } from './board.models';
import { MatchBoard } from './match-board';
import { MatchBoardFacadeService } from './match-board.facade';
import type { SlotId } from './target-slot';

const NULL_FACADE: Partial<MatchBoardFacadeService> = {
  myActivePokemon$: of(null),
  opponentActivePokemon$: of(null),
  myPrizesTaken$: of(0),
  opponentPrizesTaken$: of(0),
  opponentHandCount$: of(0),
  currentTurn$: of(null),
  isMyTurn$: of(false),
  matchStatus$: of('WAITING'),
  isMatchFinished$: of(false),
  matchOutcome$: of(null),
  matchEndReason$: of(null),
  actionLog$: of([]),
  myHand$: of([]),
  myBench$: of([]),
  myPrizeCount$: of(0),
  leaveMatch: jasmine.createSpy('leaveMatch'),
};

describe('MatchBoard (MB-01)', () => {
  let fixture: ComponentFixture<MatchBoard>;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [MatchBoard],
      providers: [{ provide: MatchBoardFacadeService, useValue: NULL_FACADE }],
    });
    fixture = TestBed.createComponent(MatchBoard);
    fixture.detectChanges();
  });

  function el(testId: string): HTMLElement | null {
    return fixture.nativeElement.querySelector(`[data-testid="${testId}"]`);
  }

  it('se monta y expone el contenedor raíz del tablero', () => {
    expect(el('match-board')).not.toBeNull();
  });

  it('arranca con `state()` en null (sin frame del WS todavía)', () => {
    expect(fixture.componentInstance.state()).toBeNull();
  });

  it('expone las tres regiones del root grid (board, side, hand)', () => {
    expect(el('match-board-board')).not.toBeNull();
    expect(el('match-board-side')).not.toBeNull();
    expect(el('match-board-hand')).not.toBeNull();
  });

  it('dibuja las 9 celdas del board grid 3×3 mirror', () => {
    const cells = Array.from<HTMLElement>(
      fixture.nativeElement.querySelectorAll('[data-board-cell]'),
    ).map((node) => node.dataset['boardCell']);

    const expected = [
      '1-1', '1-2', '1-3',
      '2-1', '2-2', '2-3',
      '3-1', '3-2', '3-3',
    ];

    for (const cell of expected) {
      expect(cells).toContain(cell);
    }
    expect(cells.length).toBe(9);
  });

  it('marca las celdas de la fila 2 como eje central del espejo', () => {
    const seamCells = fixture.nativeElement.querySelectorAll(
      '.match-board__cell--seam',
    );
    expect(seamCells.length).toBe(3);
  });

  it('renderiza la pokébola watermark detrás del board', () => {
    const pokeball = el('match-board-pokeball');
    expect(pokeball).not.toBeNull();
    expect(pokeball?.getAttribute('aria-hidden')).toBe('true');
  });

  it('renderiza el slot del estadio compartido anclado a la costura', () => {
    const stadium = el('match-board-stadium');
    expect(stadium).not.toBeNull();
    expect(stadium?.dataset['zone']).toBe('shared-stadium');
  });

  it('compone el estadio con `<gba-slot-empty>` sin label visible', () => {
    const stadium = el('match-board-stadium');
    const slot = stadium?.querySelector('gba-slot-empty');
    expect(slot).not.toBeNull();
    expect(slot?.getAttribute('aria-label')).toBe(
      'Estadio compartido (sin carta)',
    );
    // El slot no debe llevar label visible (regla "no compiten entre sí").
    expect(slot?.querySelector('[data-testid="gba-slot-empty-label"]')).toBeNull();
  });

  it('bloquea el scroll del board (la pantalla ocupa exacto el viewport)', () => {
    const root = el('match-board') as HTMLElement | null;
    expect(root).not.toBeNull();
    const styles = root && getComputedStyle(root);
    expect(styles?.overflow).toBe('hidden');
  });

  it('pone 5 slots en la banca de cada jugador (RF-01)', () => {
    const playerBench = el('match-board-player-bench');
    const opponentBench = el('match-board-opponent-bench');
    expect(playerBench?.querySelectorAll('gba-slot-empty').length).toBe(5);
    expect(opponentBench?.querySelectorAll('gba-slot-empty').length).toBe(5);
  });

  it('asigna ids visuales Ãºnicos a los slots targeteables del tablero', () => {
    const targetSlots = Array.from<HTMLElement>(
      fixture.nativeElement.querySelectorAll('.match-board__target-slot'),
    );
    const ids = targetSlots.map((node) => node.dataset['slot']);

    expect(ids).toEqual([
      'opponent-bench-0',
      'opponent-bench-1',
      'opponent-bench-2',
      'opponent-bench-3',
      'opponent-bench-4',
      'opponent-active',
      'player-active',
      'player-bench-0',
      'player-bench-1',
      'player-bench-2',
      'player-bench-3',
      'player-bench-4',
      'shared-stadium',
    ]);
    expect(new Set(ids).size).toBe(ids.length);
  });

  function slotById(slotId: SlotId): HTMLElement {
    return fixture.nativeElement.querySelector(`[data-slot="${slotId}"]`);
  }

  function setValidTargets(validTargets: readonly SlotId[]): void {
    fixture.componentRef.setInput('validTargets', validTargets);
    fixture.detectChanges();
  }

  it('mantiene los highlights apagados cuando no hay selecciÃ³n activa', () => {
    const playerActive = slotById('player-active');
    const opponentActive = slotById('opponent-active');

    expect(playerActive.dataset['targetState']).toBe('idle');
    expect(opponentActive.dataset['targetState']).toBe('idle');
    expect(playerActive.classList).not.toContain('match-board__target-slot--valid');
    expect(playerActive.classList).not.toContain('match-board__target-slot--invalid');
  });

  it('ilumina targets vÃ¡lidos y atenÃºa slots invÃ¡lidos', () => {
    setValidTargets(['player-active', 'opponent-bench-2']);

    const validActive = slotById('player-active');
    const validBench = slotById('opponent-bench-2');
    const invalidBench = slotById('player-bench-0');

    expect(validActive.dataset['targetState']).toBe('valid');
    expect(validActive.classList).toContain('match-board__target-slot--valid');
    expect(validActive.classList).not.toContain('match-board__target-slot--invalid');

    expect(validBench.dataset['targetState']).toBe('valid');
    expect(validBench.classList).toContain('match-board__target-slot--valid');

    expect(invalidBench.dataset['targetState']).toBe('invalid');
    expect(invalidBench.classList).toContain('match-board__target-slot--invalid');
  });

  it('deduplica los targets recibidos antes de calcular highlights', () => {
    setValidTargets(['player-active', 'player-active']);

    expect(slotById('player-active').dataset['targetState']).toBe('valid');
    expect(slotById('opponent-active').dataset['targetState']).toBe('invalid');
  });

  it('no emite cancelaciÃ³n al clickear slots cuando hay selecciÃ³n activa', () => {
    let cancelled = 0;
    fixture.componentInstance.targetSelectionCancelled.subscribe(() => {
      cancelled += 1;
    });
    setValidTargets(['player-active']);

    slotById('player-active').click();
    fixture.detectChanges();

    expect(cancelled).toBe(0);
  });

  it('emite cancelaciÃ³n al clickear fuera de los slots con selecciÃ³n activa', () => {
    let cancelled = 0;
    fixture.componentInstance.targetSelectionCancelled.subscribe(() => {
      cancelled += 1;
    });
    setValidTargets(['player-active']);

    document.dispatchEvent(new MouseEvent('click', { bubbles: true }));
    fixture.detectChanges();

    expect(cancelled).toBe(1);
  });

  it('no emite cancelaciÃ³n por click cuando los highlights estÃ¡n apagados', () => {
    let cancelled = 0;
    fixture.componentInstance.targetSelectionCancelled.subscribe(() => {
      cancelled += 1;
    });

    document.dispatchEvent(new MouseEvent('click', { bubbles: true }));
    fixture.detectChanges();

    expect(cancelled).toBe(0);
  });

  it('emite cancelaciÃ³n con ESC cuando hay selecciÃ³n activa', () => {
    let cancelled = 0;
    fixture.componentInstance.targetSelectionCancelled.subscribe(() => {
      cancelled += 1;
    });
    setValidTargets(['player-active']);

    const event = new KeyboardEvent('keydown', {
      key: 'Escape',
      bubbles: true,
      cancelable: true,
    });
    document.dispatchEvent(event);
    fixture.detectChanges();

    expect(cancelled).toBe(1);
    expect(event.defaultPrevented).toBeTrue();
  });

  it('no emite cancelaciÃ³n con ESC cuando no hay selecciÃ³n activa', () => {
    let cancelled = 0;
    fixture.componentInstance.targetSelectionCancelled.subscribe(() => {
      cancelled += 1;
    });

    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true }));
    fixture.detectChanges();

    expect(cancelled).toBe(0);
  });

  it('compone los perfiles con `<app-player-profile>` (no son cartas)', () => {
    const playerProfile = fixture.nativeElement.querySelector(
      'app-player-profile[data-slot="player-profile"]',
    );
    const opponentProfile = fixture.nativeElement.querySelector(
      'app-player-profile[data-slot="opponent-profile"]',
    );
    expect(playerProfile).not.toBeNull();
    expect(opponentProfile).not.toBeNull();
    expect(playerProfile?.getAttribute('variant')).toBe('player');
    expect(opponentProfile?.getAttribute('variant')).toBe('opponent');
  });

  function slotsIn(zone: string): string[] {
    const cell = fixture.nativeElement.querySelector(
      `[data-zone="${zone}"]`,
    ) as HTMLElement;
    return Array.from<HTMLElement>(
      cell.querySelectorAll('[data-slot]'),
    ).map((node) => node.dataset['slot'] ?? '');
  }

  it('respeta la inversión mazo↔descarte del espejo 180°', () => {
    // Rival flanco izquierdo: descarte primero, mazo después.
    expect(slotsIn('opponent-flank-left')).toEqual([
      'opponent-discard',
      'opponent-deck',
    ]);
    // Jugador flanco derecho: mazo primero, descarte después (espejo).
    expect(slotsIn('player-flank-right')).toEqual([
      'player-deck',
      'player-discard',
    ]);
  });

  it('respeta la inversión perfil↔premios del espejo 180°', () => {
    // Rival flanco derecho: perfil primero, premios después.
    expect(slotsIn('opponent-flank-right')).toEqual([
      'opponent-profile',
      'opponent-prizes',
    ]);
    // Jugador flanco izquierdo: premios primero, perfil después (espejo).
    expect(slotsIn('player-flank-left')).toEqual([
      'player-prizes',
      'player-profile',
    ]);
  });

  it('no expone labels visibles en los slots del board', () => {
    const labels = fixture.nativeElement.querySelectorAll(
      '.match-board__board [data-testid="gba-slot-empty-label"]',
    );
    expect(labels.length).toBe(0);
  });

  it('coloca un slot de herramienta junto al activo de cada jugador', () => {
    const playerTool = fixture.nativeElement.querySelector('[data-slot="player-tool"]');
    const opponentTool = fixture.nativeElement.querySelector('[data-slot="opponent-tool"]');
    expect(playerTool).not.toBeNull();
    expect(opponentTool).not.toBeNull();
    expect(playerTool?.querySelector('gba-slot-empty')).not.toBeNull();
    expect(opponentTool?.querySelector('gba-slot-empty')).not.toBeNull();
  });

  it('integra una placa PS junto al activo de cada jugador', () => {
    const playerHp = el('match-board-player-hp');
    const opponentHp = el('match-board-opponent-hp');
    expect(playerHp).not.toBeNull();
    expect(opponentHp).not.toBeNull();
    // Tag del componente HP bar.
    expect(playerHp?.tagName.toLowerCase()).toBe('app-hp-bar');
    expect(opponentHp?.tagName.toLowerCase()).toBe('app-hp-bar');
  });

  // -------------------------------------------------------------------------
  // Side panel (C6')
  // -------------------------------------------------------------------------

  it('muestra "—" en el chip de turno antes del primer frame del WS', () => {
    const chip = el('match-board-turn-chip');
    expect(chip?.textContent?.trim()).toBe('—');
  });

  it('arranca con la tab "registro" activa por default', () => {
    // El panel del registro está montado y el de chat no.
    expect(el('match-board-side-body')?.querySelector('#side-panel-registro')).not.toBeNull();
    expect(el('match-board-side-body')?.querySelector('#side-panel-chat')).toBeNull();
  });

  it('alterna a la tab "chat" cuando emite `activeIdChange`', () => {
    fixture.componentInstance['onTabChange']('chat');
    fixture.detectChanges();
    expect(el('match-board-side-body')?.querySelector('#side-panel-chat')).not.toBeNull();
    expect(el('match-board-side-body')?.querySelector('#side-panel-registro')).toBeNull();
  });

  it('ignora cambios de tab a ids desconocidos (saneamiento)', () => {
    fixture.componentInstance['onTabChange']('disabled-id');
    fixture.detectChanges();
    // sigue en registro
    expect(el('match-board-side-body')?.querySelector('#side-panel-registro')).not.toBeNull();
  });

  // -------------------------------------------------------------------------
  // Mano (C6')
  // -------------------------------------------------------------------------

  it('pone 7 cartas placeholder en la mano del jugador', () => {
    const cards = el('match-board-hand')?.querySelectorAll('[data-slot="player-hand-card"]');
    expect(cards?.length).toBe(7);
  });

  // -------------------------------------------------------------------------
  // Fixtures (DoD de la issue: render con fixture vacío y con fixture completo).
  // -------------------------------------------------------------------------

  it('renderiza el esqueleto con el fixture vacío como input', () => {
    fixture.componentRef.setInput('state', BOARD_EMPTY_FIXTURE);
    fixture.detectChanges();
    expect(fixture.componentInstance.state()).toBe(BOARD_EMPTY_FIXTURE);
    // Todas las zonas siguen presentes — el esqueleto no depende de datos.
    expect(el('match-board-board')).not.toBeNull();
    expect(el('match-board-stadium')).not.toBeNull();
    expect(el('match-board-side')).not.toBeNull();
    expect(el('match-board-hand')).not.toBeNull();
  });

  it('renderiza el esqueleto con el fixture mid-game como input', () => {
    fixture.componentRef.setInput('state', BOARD_MIDGAME_FIXTURE);
    fixture.detectChanges();
    expect(fixture.componentInstance.state()).toBe(BOARD_MIDGAME_FIXTURE);
    // 13 zonas presentes incluyendo el estadio (9 board cells + stadium +
    // side panel + hand wrapper).
    expect(
      fixture.nativeElement.querySelectorAll('[data-board-cell]').length,
    ).toBe(9);
    expect(el('match-board-stadium')).not.toBeNull();
  });

  // -------------------------------------------------------------------------
  // Preview de carta (MB-01 esqueleto: abrir/cerrar el overlay, sin datos).
  // -------------------------------------------------------------------------

  const handCards = (): NodeListOf<HTMLElement> =>
    fixture.nativeElement.querySelectorAll('[data-slot="player-hand-card"]');
  const previewFrame = (): HTMLElement | null =>
    fixture.nativeElement.querySelector('[data-testid="card-preview-frame"]');

  it('arranca con el preview de carta cerrado', () => {
    expect(fixture.componentInstance.previewOpen()).toBeFalse();
    expect(previewFrame()).toBeNull();
  });

  it('NO abre el preview al pasar el puntero por encima (solo lift visual)', () => {
    handCards()[0].dispatchEvent(new MouseEvent('mouseenter'));
    fixture.detectChanges();
    expect(fixture.componentInstance.previewOpen()).toBeFalse();
    expect(previewFrame()).toBeNull();
  });

  it('abre el preview al hacer click en una carta de la mano', () => {
    handCards()[0].click();
    fixture.detectChanges();
    expect(fixture.componentInstance.previewOpen()).toBeTrue();
    expect(previewFrame()).not.toBeNull();
  });

  it('arranca con el side panel colapsado (mobile/tablet)', () => {
    expect(fixture.componentInstance.sidePanelOpen()).toBeFalse();
  });

  it('alterna el side panel con toggleSidePanel()', () => {
    fixture.componentInstance.toggleSidePanel();
    expect(fixture.componentInstance.sidePanelOpen()).toBeTrue();
    fixture.componentInstance.toggleSidePanel();
    expect(fixture.componentInstance.sidePanelOpen()).toBeFalse();
  });

  it('cierra el preview cuando el overlay lo pide', () => {
    fixture.componentInstance.openPreview();
    fixture.detectChanges();
    fixture.componentInstance.closePreview();
    fixture.detectChanges();
    expect(fixture.componentInstance.previewOpen()).toBeFalse();
    expect(previewFrame()).toBeNull();
  });
});

// ---------------------------------------------------------------------------
// MB-02 — Stream WS en vivo (mock de MatchBoardFacadeService)
// ---------------------------------------------------------------------------

describe('MatchBoard (MB-02) — stream WS reactivo', () => {
  let fixture: ComponentFixture<MatchBoard>;

  function el(testId: string): HTMLElement | null {
    return fixture.nativeElement.querySelector(`[data-testid="${testId}"]`);
  }

  function setup(overrides: Partial<MatchBoardFacadeService> = {}): void {
    TestBed.configureTestingModule({
      imports: [MatchBoard],
      providers: [
        { provide: MatchBoardFacadeService, useValue: { ...NULL_FACADE, ...overrides } },
      ],
    });
    fixture = TestBed.createComponent(MatchBoard);
    fixture.detectChanges();
  }

  function activeView(conditions: string[] = []): PokemonSlotView {
    return {
      card: {
        id: 'xy1-1',
        name: 'Venusaur',
        kind: 'pokemon',
        elementType: 'grass',
        hp: 70,
        weaknessType: null,
        resistanceType: null,
        retreatCost: null,
        evolvesFrom: null,
      },
      currentHp: 70,
      maxHp: 70,
      damage: 0,
      attachedEnergies: [],
      energyCount: 0,
      attachedTool: null,
      conditions,
      enteredPlayThisTurn: false,
    };
  }

  it('muestra "—" en el chip de turno antes del primer frame del WS', () => {
    setup();
    expect(el('match-board-turn-chip')?.textContent?.trim()).toBe('—');
  });

  it('muestra turno y fase cuando llega el primer frame del WS', () => {
    setup({ currentTurn$: of({ turnNumber: 5, phase: 'MAIN' as TurnPhaseName }) });
    expect(el('match-board-turn-chip')?.textContent?.trim()).toBe('Turno 5 · MAIN');
  });

  it('refleja cambios de turno en tiempo real sin full-refresh (AC #2)', () => {
    const turn$ = new BehaviorSubject<{ turnNumber: number; phase: TurnPhaseName } | null>(
      { turnNumber: 1, phase: 'DRAW' },
    );
    setup({ currentTurn$: turn$.asObservable() });
    expect(el('match-board-turn-chip')?.textContent?.trim()).toBe('Turno 1 · DRAW');

    turn$.next({ turnNumber: 2, phase: 'MAIN' });
    fixture.detectChanges();
    expect(el('match-board-turn-chip')?.textContent?.trim()).toBe('Turno 2 · MAIN');
  });

  it('alimenta los premios del jugador desde myPrizesTaken$', () => {
    setup({ myPrizesTaken$: of(3) });
    const prizes = fixture.nativeElement.querySelector(
      'app-player-profile[data-slot="player-profile"] [data-testid="player-profile-prizes"]',
    ) as HTMLElement;
    expect(prizes.querySelectorAll('.player-profile__pip--taken').length).toBe(3);
  });

  it('alimenta los premios del rival desde opponentPrizesTaken$', () => {
    setup({ opponentPrizesTaken$: of(1) });
    const prizes = fixture.nativeElement.querySelector(
      'app-player-profile[data-slot="opponent-profile"] [data-testid="player-profile-prizes"]',
    ) as HTMLElement;
    expect(prizes.querySelectorAll('.player-profile__pip--taken').length).toBe(1);
  });

  it('muestra el conteo de mano del rival desde opponentHandCount$ (AC #3)', () => {
    setup({ opponentHandCount$: of(4) });
    const badge = fixture.nativeElement.querySelector(
      'app-player-profile[data-slot="opponent-profile"] [data-testid="player-profile-hand-count"]',
    );
    expect(badge?.textContent?.trim()).toBe('MANO: 4');
  });

  it('actualiza el conteo de mano del rival reactivamente', () => {
    const handCount$ = new BehaviorSubject<number>(4);
    setup({ opponentHandCount$: handCount$.asObservable() });

    handCount$.next(2);
    fixture.detectChanges();

    const badge = fixture.nativeElement.querySelector(
      'app-player-profile[data-slot="opponent-profile"] [data-testid="player-profile-hand-count"]',
    );
    expect(badge?.textContent?.trim()).toBe('MANO: 2');
  });

  it('isMyTurn es false antes del primer frame', () => {
    setup();
    expect(fixture.componentInstance['isMyTurn']()).toBeFalse();
  });

  it('isMyTurn es true cuando el facade lo indica', () => {
    setup({ isMyTurn$: of(true) });
    expect(fixture.componentInstance['isMyTurn']()).toBeTrue();
  });

  it('alimenta la HP del jugador activo desde myActivePokemon$', () => {
    setup({
      myActivePokemon$: of({
        ...activeView(),
        currentHp: 50,
        damage: 20,
      }),
    });
    expect(fixture.componentInstance['playerHpCurrent']()).toBe(50);
    expect(fixture.componentInstance['playerHpMax']()).toBe(70);
  });

  it('alimenta la HP del rival activo desde opponentActivePokemon$', () => {
    setup({
      opponentActivePokemon$: of(activeView()),
    });
    expect(fixture.componentInstance['opponentHpCurrent']()).toBe(70);
    expect(fixture.componentInstance['opponentHpMax']()).toBe(70);
  });

  it('HP vuelve a 0 cuando no hay Pokémon activo (null)', () => {
    setup({ myActivePokemon$: of(null), opponentActivePokemon$: of(null) });
    expect(fixture.componentInstance['playerHpCurrent']()).toBe(0);
    expect(fixture.componentInstance['opponentHpCurrent']()).toBe(0);
  });

  it('muestra badges para múltiples condiciones del Pokémon activo propio', () => {
    setup({ myActivePokemon$: of(activeView(['ENVENENADO', 'QUEMADO'])) });

    const statuses = el('match-board-player-statuses') as HTMLElement;
    const badges = statuses.querySelectorAll('gba-status-badge');

    expect(badges.length).toBe(2);
    expect(statuses.textContent).toContain('Veneno');
    expect(statuses.textContent).toContain('Quemado');
  });

  it('muestra badges para las condiciones del Pokémon activo rival', () => {
    setup({ opponentActivePokemon$: of(activeView(['CONFUNDIDO'])) });

    const statuses = el('match-board-opponent-statuses') as HTMLElement;

    expect(statuses.querySelectorAll('gba-status-badge').length).toBe(1);
    expect(statuses.textContent).toContain('Confusión');
  });

  it('quita el badge cuando el stream informa que la condición fue curada', () => {
    const active$ = new BehaviorSubject<PokemonSlotView | null>(
      activeView(['ENVENENADO']),
    );
    setup({ myActivePokemon$: active$.asObservable() });
    expect(el('match-board-player-statuses')?.querySelectorAll('gba-status-badge').length)
      .toBe(1);

    active$.next(activeView([]));
    fixture.detectChanges();

    expect(el('match-board-player-statuses')?.querySelectorAll('gba-status-badge').length)
      .toBe(0);
  });
});
