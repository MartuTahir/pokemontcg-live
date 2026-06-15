import { TouchInputStrategy } from './touch-input.strategy';

describe('TouchInputStrategy', () => {
  let strategy: TouchInputStrategy;

  beforeEach(() => {
    strategy = new TouchInputStrategy();
  });

  afterEach(() => {
    strategy.destroy();
  });

  describe('isDown', () => {
    it('refleja press y vuelve a false en release', () => {
      strategy.press('up');
      expect(strategy.isDown('up')).toBeTrue();

      strategy.release('up');
      expect(strategy.isDown('up')).toBeFalse();
    });

    it('soporta varias acciones simultáneas', () => {
      strategy.press('left');
      strategy.press('interact');
      expect(strategy.isDown('left')).toBeTrue();
      expect(strategy.isDown('interact')).toBeTrue();
    });
  });

  describe('justPressed', () => {
    it('es true en el frame del flanco y se resetea tras update()', () => {
      strategy.press('pokedex');
      expect(strategy.justPressed('pokedex')).toBeTrue();

      strategy.update();
      expect(strategy.justPressed('pokedex')).toBeFalse();
      expect(strategy.isDown('pokedex')).toBeTrue();
    });

    it('press doble sin release no duplica ni re-emite el flanco', () => {
      strategy.press('interact');
      strategy.press('interact');
      strategy.update();

      strategy.press('interact');
      expect(strategy.justPressed('interact')).toBeFalse();
    });
  });

  describe('presses$', () => {
    it('emite una vez por cada press', () => {
      const emissions: string[] = [];
      const sub = strategy.presses$.subscribe((a) => emissions.push(a));

      strategy.press('esc');
      strategy.press('esc');

      expect(emissions).toEqual(['esc']);
      sub.unsubscribe();
    });

    it('re-emite si se soltó y se volvió a presionar', () => {
      const emissions: string[] = [];
      const sub = strategy.presses$.subscribe((a) => emissions.push(a));

      strategy.press('pokedex');
      strategy.release('pokedex');
      strategy.press('pokedex');

      expect(emissions).toEqual(['pokedex', 'pokedex']);
      sub.unsubscribe();
    });
  });

  describe('destroy', () => {
    it('limpia los sets internos', () => {
      strategy.press('up');
      strategy.destroy();

      expect(strategy.isDown('up')).toBeFalse();
      expect(strategy.justPressed('up')).toBeFalse();
    });
  });
});
