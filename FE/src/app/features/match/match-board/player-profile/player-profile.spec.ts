import { ComponentFixture, TestBed } from '@angular/core/testing';

import { MatchPlayerProfile } from './player-profile';

describe('MatchPlayerProfile (MB-01)', () => {
  let fixture: ComponentFixture<MatchPlayerProfile>;

  function mountWith(
    username: string,
    variant: 'player' | 'opponent',
    prizesTaken = 0,
  ): void {
    TestBed.configureTestingModule({ imports: [MatchPlayerProfile] });
    fixture = TestBed.createComponent(MatchPlayerProfile);
    fixture.componentRef.setInput('username', username);
    fixture.componentRef.setInput('variant', variant);
    fixture.componentRef.setInput('prizesTaken', prizesTaken);
    fixture.detectChanges();
  }

  function el(testId: string): HTMLElement | null {
    return fixture.nativeElement.querySelector(`[data-testid="${testId}"]`);
  }

  it('renderiza el username en el bloque de nombre', () => {
    mountWith('Ash', 'player');
    expect(el('player-profile-name')?.textContent?.trim()).toBe('Ash');
  });

  it('marca al host con la clase `--player` en la variante player', () => {
    mountWith('Ash', 'player');
    expect(fixture.nativeElement.classList.contains('player-profile--player')).toBe(true);
    expect(fixture.nativeElement.classList.contains('player-profile--opponent')).toBe(false);
  });

  it('marca al host con la clase `--opponent` en la variante opponent', () => {
    mountWith('Misty', 'opponent');
    expect(fixture.nativeElement.classList.contains('player-profile--opponent')).toBe(true);
    expect(fixture.nativeElement.classList.contains('player-profile--player')).toBe(false);
  });

  it('dibuja siempre 6 pips de premios', () => {
    mountWith('Ash', 'player', 0);
    expect(el('player-profile-prizes')?.querySelectorAll('.player-profile__pip').length).toBe(6);
  });

  it('rellena los pips según `prizesTaken`', () => {
    mountWith('Ash', 'player', 2);
    const pips = Array.from<HTMLElement>(
      el('player-profile-prizes')!.querySelectorAll('.player-profile__pip'),
    );
    const taken = pips.filter((node) =>
      node.classList.contains('player-profile__pip--taken'),
    );
    expect(taken.length).toBe(2);
    // Los rellenos van en las primeras posiciones (orden visual estable).
    expect(pips[0].classList.contains('player-profile__pip--taken')).toBe(true);
    expect(pips[1].classList.contains('player-profile__pip--taken')).toBe(true);
    expect(pips[2].classList.contains('player-profile__pip--taken')).toBe(false);
  });

  it('expone aria-label con el contador de premios para SR', () => {
    mountWith('Ash', 'player', 3);
    expect(el('player-profile-prizes')?.getAttribute('aria-label')).toBe(
      'Premios ganados: 3 de 6',
    );
  });

  it('no muestra el contador de mano cuando handCount es null (jugador propio)', () => {
    mountWith('Ash', 'player');
    expect(el('player-profile-hand-count')).toBeNull();
  });

  it('muestra el contador de mano del rival cuando handCount no es null', () => {
    TestBed.configureTestingModule({ imports: [MatchPlayerProfile] });
    fixture = TestBed.createComponent(MatchPlayerProfile);
    fixture.componentRef.setInput('username', 'Misty');
    fixture.componentRef.setInput('variant', 'opponent');
    fixture.componentRef.setInput('handCount', 4);
    fixture.detectChanges();

    const badge = el('player-profile-hand-count');
    expect(badge).not.toBeNull();
    expect(badge?.textContent?.trim()).toBe('MANO: 4');
    expect(badge?.getAttribute('aria-label')).toBe('Cartas en mano del rival: 4');
  });

  it('actualiza el contador de mano reactivamente', () => {
    TestBed.configureTestingModule({ imports: [MatchPlayerProfile] });
    fixture = TestBed.createComponent(MatchPlayerProfile);
    fixture.componentRef.setInput('username', 'Misty');
    fixture.componentRef.setInput('variant', 'opponent');
    fixture.componentRef.setInput('handCount', 4);
    fixture.detectChanges();

    fixture.componentRef.setInput('handCount', 2);
    fixture.detectChanges();

    expect(el('player-profile-hand-count')?.textContent?.trim()).toBe('MANO: 2');
  });
});
