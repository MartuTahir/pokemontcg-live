import { Location } from '@angular/common';
import { Component } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { provideRouter, Router } from '@angular/router';
import { Subject } from 'rxjs';

import { InputAction } from '../../../core/input/input-action';
import { InputStrategy } from '../../../core/input/input-strategy';
import {
  INPUT_STRATEGY,
  IS_TOUCH_PLATFORM,
} from '../../../core/input/input-strategy.token';
import { GameBridge } from '../../../core/services/game-bridge';
import { GameHost } from '../game-host/game-host';
import { OnboardingBanner } from '../onboarding-banner/onboarding-banner';
import { TouchControls } from '../touch-controls/touch-controls';

import { OverworldShell } from './overworld-shell';

/** Stub que no monta el canvas Phaser — el shell solo necesita el selector. */
@Component({ selector: 'app-game-host', template: '<div data-testid="game-host-stub"></div>' })
class GameHostStub {}

@Component({ selector: 'app-touch-controls', template: '<div data-testid="touch-controls-stub"></div>' })
class TouchControlsStub {}

/** Stub del banner: el real inyecta DeckService/HttpClient, que el shell no testea. */
@Component({ selector: 'app-onboarding-banner', template: '' })
class OnboardingBannerStub {}

/** Stub mínimo de strategy — alcanza con presses$ para los tests del shell. */
class StubStrategy implements InputStrategy {
  readonly pressesSubject = new Subject<InputAction>();
  readonly presses$ = this.pressesSubject.asObservable();
  isDown(): boolean { return false; }
  justPressed(): boolean { return false; }
  update(): void { /* noop */ }
  destroy(): void { this.pressesSubject.complete(); }
}

describe('OverworldShell', () => {
  let fixture: ComponentFixture<OverworldShell>;
  let bridge: GameBridge;
  let strategy: StubStrategy;
  let router: Router;
  let location: Location;

  async function boot(isTouch: boolean): Promise<void> {
    strategy = new StubStrategy();
    await TestBed.configureTestingModule({
      imports: [OverworldShell],
      providers: [
        provideRouter([
          { path: 'overworld', component: OverworldShell },
          { path: 'overworld/pokedex', component: OverworldShell },
        ]),
        { provide: INPUT_STRATEGY, useValue: strategy },
        { provide: IS_TOUCH_PLATFORM, useValue: isTouch },
      ],
    })
      .overrideComponent(OverworldShell, {
        remove: { imports: [GameHost, TouchControls, OnboardingBanner] },
        add: { imports: [GameHostStub, TouchControlsStub, OnboardingBannerStub] },
      })
      .compileComponents();

    bridge = TestBed.inject(GameBridge);
    router = TestBed.inject(Router);
    location = TestBed.inject(Location);
    fixture = TestBed.createComponent(OverworldShell);
    fixture.detectChanges();
  }

  afterEach(() => {
    strategy?.destroy();
    localStorage.clear();
  });

  describe('plataforma desktop (no touch)', () => {
    beforeEach(async () => boot(false));

    it('renderiza GameHost siempre', () => {
      expect(
        fixture.debugElement.query(By.css('[data-testid="game-host-stub"]')),
      ).toBeTruthy();
    });

    it('mantiene el shell sin overflow para evitar barras alrededor del canvas', () => {
      const shell = fixture.debugElement.query(By.css('[data-testid="overworld-shell"]'))
        .nativeElement as HTMLElement;
      const styles = getComputedStyle(shell);

      expect(styles.overflow).toBe('hidden');
    });

    it('la ruedita de ajustes conserva target táctil >= 44px', () => {
      const gear = fixture.debugElement.query(By.css('[data-testid="settings-gear"]'))
        .nativeElement as HTMLButtonElement;
      const styles = getComputedStyle(gear);

      expect(parseFloat(styles.minWidth)).toBeGreaterThanOrEqual(44);
      expect(parseFloat(styles.minHeight)).toBeGreaterThanOrEqual(44);
      expect(styles.touchAction).toBe('manipulation');
    });

    it('NO renderiza TouchControls', () => {
      expect(
        fixture.debugElement.query(By.css('[data-testid="touch-controls-stub"]')),
      ).toBeNull();
    });
  });

  describe('plataforma touch', () => {
    beforeEach(async () => boot(true));

    it('renderiza TouchControls', () => {
      expect(
        fixture.debugElement.query(By.css('[data-testid="touch-controls-stub"]')),
      ).toBeTruthy();
    });

    it('oculta TouchControls cuando un overlay bloquea el input', () => {
      bridge.openPokedex();
      fixture.detectChanges();

      const shell = fixture.debugElement.query(By.css('[data-testid="overworld-shell"]'))
        .nativeElement as HTMLElement;
      expect(shell.classList).toContain('has-overlay');
    });
  });

  describe('overlays por signal del bridge', () => {
    beforeEach(async () => boot(false));

    it('renderiza la Pokédex overlay cuando bridge.pokedexOpen() es true', () => {
      bridge.openPokedex();
      fixture.detectChanges();

      expect(fixture.debugElement.query(By.css('app-pokedex-overlay'))).toBeTruthy();
    });

    it('renderiza deck-builder overlay cuando bridge.deckBuilderOpen() es true', () => {
      bridge.openDeckBuilder();
      fixture.detectChanges();

      expect(fixture.debugElement.query(By.css('app-deck-builder-overlay'))).toBeTruthy();
    });

    it('renderiza matchmaking overlay cuando bridge.matchmaking() no es null', () => {
      bridge.openMatchmaking('browse');
      fixture.detectChanges();

      expect(fixture.debugElement.query(By.css('app-matchmaking-overlay'))).toBeTruthy();
    });

    it('renderiza el diálogo GBA cuando bridge.dialog() no es null (gate del Gym, FD-14)', () => {
      bridge.openDialog({ speaker: 'Cartel', lines: ['Necesitás un mazo.'] });
      fixture.detectChanges();

      expect(fixture.debugElement.query(By.css('[data-testid="dialog"]'))).toBeTruthy();
    });

    it('aplica .has-overlay cuando hay un overlay abierto', () => {
      bridge.openPokedex();
      fixture.detectChanges();

      const shell = fixture.debugElement.query(By.css('[data-testid="overworld-shell"]'))
        .nativeElement as HTMLElement;
      expect(shell.classList.contains('has-overlay')).toBeTrue();
    });
  });

  describe('ESC via presses$', () => {
    beforeEach(async () => boot(false));

    it('cierra el overlay activo cuando se emite "esc"', () => {
      bridge.openPokedex();
      strategy.pressesSubject.next('esc');

      expect(bridge.pokedexOpen()).toBeFalse();
    });

    it('NO navega si no había overlay abierto y la URL es /overworld', async () => {
      await router.navigate(['/overworld']);
      const navigateSpy = spyOn(router, 'navigate').and.callThrough();

      strategy.pressesSubject.next('esc');

      expect(navigateSpy).not.toHaveBeenCalled();
    });

    it('si no había overlay pero la URL es un deep-link, navega con replaceUrl', async () => {
      await router.navigate(['/overworld/pokedex']);
      // El resolver no corre en este harness simplificado; cerramos manualmente
      // para simular "deep-link sin overlay residual".
      bridge.closePokedex();

      const navigateSpy = spyOn(router, 'navigate').and.callThrough();
      strategy.pressesSubject.next('esc');

      expect(navigateSpy).toHaveBeenCalledWith(['/overworld'], { replaceUrl: true });
    });

    it('no reacciona a "interact" (lo consume el Player en FD-12)', () => {
      strategy.pressesSubject.next('interact');
      expect(bridge.pokedexOpen()).toBeFalse();
      expect(bridge.deckBuilderOpen()).toBeFalse();
    });

    it('no reacciona a movimiento (WASD) en el shell', () => {
      strategy.pressesSubject.next('up');
      strategy.pressesSubject.next('left');
      expect(bridge.pokedexOpen()).toBeFalse();
    });

    it('location y router están disponibles', () => {
      expect(location).toBeTruthy();
      expect(router).toBeTruthy();
    });
  });

  describe('Pokédex via "pokedex" (tecla P / botón táctil P)', () => {
    beforeEach(async () => boot(false));

    it('abre la Pokédex cuando se emite "pokedex" y no estaba abierta', () => {
      strategy.pressesSubject.next('pokedex');
      expect(bridge.pokedexOpen()).toBeTrue();
    });

    it('toggle: segunda pulsación de "pokedex" la cierra', () => {
      strategy.pressesSubject.next('pokedex');
      strategy.pressesSubject.next('pokedex');
      expect(bridge.pokedexOpen()).toBeFalse();
    });
  });

  describe('menú de ajustes (la ruedita)', () => {
    beforeEach(async () => boot(false));

    it('el gear abre el menú de ajustes', () => {
      const gear = fixture.debugElement.query(By.css('[data-testid="settings-gear"]'))
        .nativeElement as HTMLButtonElement;
      gear.click();
      fixture.detectChanges();

      expect(bridge.settingsOpen()).toBeTrue();
      expect(fixture.debugElement.query(By.css('app-settings-overlay'))).toBeTruthy();
    });

    it('ESC en pantalla limpia abre el menú de ajustes', async () => {
      await router.navigate(['/overworld']);
      strategy.pressesSubject.next('esc');
      expect(bridge.settingsOpen()).toBeTrue();
    });

    it('ESC cierra el menú de ajustes si está abierto', () => {
      bridge.openSettings();
      strategy.pressesSubject.next('esc');
      expect(bridge.settingsOpen()).toBeFalse();
    });
  });
});
