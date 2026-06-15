import { EnvironmentInjector, runInInjectionContext } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import {
  ActivatedRouteSnapshot,
  RouterStateSnapshot,
} from '@angular/router';

import { GameBridge } from '../../../core/services/game-bridge';

import { overlayResolver } from './overlay.resolver';

describe('overlayResolver', () => {
  let bridge: GameBridge;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({});
    bridge = TestBed.inject(GameBridge);
  });

  function activate(name: 'pokedex' | 'deck-builder' | 'matchmaking'): boolean {
    const guard = overlayResolver(name);
    const injector = TestBed.inject(EnvironmentInjector);
    return runInInjectionContext(injector, () => {
      const result = guard(
        {} as ActivatedRouteSnapshot,
        {} as RouterStateSnapshot,
      );
      return result as boolean;
    });
  }

  it('pokedex abre el overlay correspondiente y retorna true', () => {
    expect(activate('pokedex')).toBeTrue();
    expect(bridge.pokedexOpen()).toBeTrue();
  });

  it('deck-builder abre el overlay correspondiente', () => {
    expect(activate('deck-builder')).toBeTrue();
    expect(bridge.deckBuilderOpen()).toBeTrue();
  });

  it('matchmaking abre el overlay en modo browse', () => {
    expect(activate('matchmaking')).toBeTrue();
    expect(bridge.matchmaking()).toBe('browse');
  });
});
