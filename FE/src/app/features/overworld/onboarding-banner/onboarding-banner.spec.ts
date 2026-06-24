import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { of } from 'rxjs';

import { DeckService } from '../../../core/services/deck.service';
import { GameBridge } from '../../../core/services/game-bridge';

import { OnboardingBanner } from './onboarding-banner';

describe('OnboardingBanner', () => {
  let bridge: GameBridge;

  async function setup(decks: unknown[] = []): Promise<ComponentFixture<OnboardingBanner>> {
    await TestBed.configureTestingModule({
      imports: [OnboardingBanner],
      providers: [{ provide: DeckService, useValue: { list: () => of(decks) } }],
    }).compileComponents();
    bridge = TestBed.inject(GameBridge);
    return TestBed.createComponent(OnboardingBanner);
  }

  function text(fixture: ComponentFixture<OnboardingBanner>): string | null {
    const el = fixture.debugElement.query(By.css('.onboarding-banner__text'));
    return el ? (el.nativeElement.textContent as string).trim() : null;
  }

  afterEach(() => localStorage.clear());

  it('points to the professor while the Pokédex is locked', async () => {
    const fixture = await setup([]);
    fixture.detectChanges();
    expect(text(fixture)).toContain('Profesor');
  });

  it('points to the deck builder once unlocked with no deck', async () => {
    const fixture = await setup([]);
    bridge.unlockPokedex();
    fixture.detectChanges();
    expect(text(fixture)).toContain('mazo');
  });

  it('points to the Gym once a deck exists', async () => {
    const fixture = await setup([{ id: 1 }]);
    bridge.unlockPokedex();
    fixture.detectChanges();
    expect(text(fixture)).toContain('Gym');
  });

  it('hides for good once the Gym has been reached', async () => {
    const fixture = await setup([{ id: 1 }]);
    bridge.unlockPokedex();
    bridge.markGymVisited();
    fixture.detectChanges();
    expect(fixture.debugElement.query(By.css('.onboarding-banner'))).toBeNull();
  });
});
