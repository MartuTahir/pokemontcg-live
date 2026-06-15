import { KeyboardInputStrategy } from './keyboard-input.strategy';

/**
 * Dispatcha un KeyboardEvent sobre `target` (default `window`). El handler del
 * strategy lee `event.code` para mapear la tecla → acción, por eso siempre
 * pasamos `code` (no `key`).
 */
function dispatch(
  type: 'keydown' | 'keyup',
  code: string,
  target: EventTarget = window,
): void {
  const event = new KeyboardEvent(type, { code, bubbles: true });
  target.dispatchEvent(event);
}

describe('KeyboardInputStrategy', () => {
  let strategy: KeyboardInputStrategy;

  beforeEach(() => {
    strategy = new KeyboardInputStrategy();
  });

  afterEach(() => {
    strategy.destroy();
  });

  describe('isDown', () => {
    it('refleja el estado sostenido al recibir keydown', () => {
      dispatch('keydown', 'KeyW');
      expect(strategy.isDown('up')).toBeTrue();
    });

    it('vuelve a false al recibir keyup', () => {
      dispatch('keydown', 'KeyW');
      dispatch('keyup', 'KeyW');
      expect(strategy.isDown('up')).toBeFalse();
    });

    it('mapea WASD a up/left/down/right', () => {
      dispatch('keydown', 'KeyA');
      dispatch('keydown', 'KeyS');
      dispatch('keydown', 'KeyD');
      expect(strategy.isDown('left')).toBeTrue();
      expect(strategy.isDown('down')).toBeTrue();
      expect(strategy.isDown('right')).toBeTrue();
    });

    it('mapea KeyE a interact, KeyP a pokedex, Escape a esc', () => {
      dispatch('keydown', 'KeyE');
      dispatch('keydown', 'KeyP');
      dispatch('keydown', 'Escape');
      expect(strategy.isDown('interact')).toBeTrue();
      expect(strategy.isDown('pokedex')).toBeTrue();
      expect(strategy.isDown('esc')).toBeTrue();
    });

    it('ignora teclas no mapeadas sin romper', () => {
      expect(() => dispatch('keydown', 'KeyZ')).not.toThrow();
      expect(strategy.isDown('interact')).toBeFalse();
    });
  });

  describe('justPressed', () => {
    it('es true en el frame del flanco', () => {
      dispatch('keydown', 'KeyW');
      expect(strategy.justPressed('up')).toBeTrue();
    });

    it('se resetea tras update()', () => {
      dispatch('keydown', 'KeyW');
      strategy.update();
      expect(strategy.justPressed('up')).toBeFalse();
      expect(strategy.isDown('up')).toBeTrue();
    });

    it('NO re-emite si la tecla sigue sostenida (anti auto-repeat OS)', () => {
      dispatch('keydown', 'KeyE');
      strategy.update();
      dispatch('keydown', 'KeyE');
      expect(strategy.justPressed('interact')).toBeFalse();
    });
  });

  describe('presses$', () => {
    it('emite una vez por flanco no-presionado → presionado', () => {
      const emissions: string[] = [];
      const sub = strategy.presses$.subscribe((a) => emissions.push(a));

      dispatch('keydown', 'KeyE');
      dispatch('keydown', 'KeyE');

      expect(emissions).toEqual(['interact']);
      sub.unsubscribe();
    });

    it('re-emite si se soltó y se volvió a presionar', () => {
      const emissions: string[] = [];
      const sub = strategy.presses$.subscribe((a) => emissions.push(a));

      dispatch('keydown', 'KeyP');
      dispatch('keyup', 'KeyP');
      dispatch('keydown', 'KeyP');

      expect(emissions).toEqual(['pokedex', 'pokedex']);
      sub.unsubscribe();
    });

    it('no emite al recibir teclas no mapeadas', () => {
      const emissions: string[] = [];
      const sub = strategy.presses$.subscribe((a) => emissions.push(a));

      dispatch('keydown', 'KeyZ');

      expect(emissions).toEqual([]);
      sub.unsubscribe();
    });
  });

  describe('filtro de target editable', () => {
    function withEditableTarget(
      build: () => HTMLElement,
      run: (target: HTMLElement) => void,
    ): void {
      const target = build();
      document.body.appendChild(target);
      try {
        run(target);
      } finally {
        target.remove();
      }
    }

    it('ignora keydown sobre <input>', () => {
      withEditableTarget(
        () => document.createElement('input'),
        (target) => {
          dispatch('keydown', 'KeyW', target);
          expect(strategy.isDown('up')).toBeFalse();
        },
      );
    });

    it('ignora keydown sobre <textarea>', () => {
      withEditableTarget(
        () => document.createElement('textarea'),
        (target) => {
          dispatch('keydown', 'KeyW', target);
          expect(strategy.isDown('up')).toBeFalse();
        },
      );
    });

    it('ignora keydown sobre contenteditable', () => {
      withEditableTarget(
        () => {
          const div = document.createElement('div');
          div.contentEditable = 'true';
          return div;
        },
        (target) => {
          dispatch('keydown', 'KeyW', target);
          expect(strategy.isDown('up')).toBeFalse();
        },
      );
    });

    it('keyup limpia siempre, aunque venga de un <input> (evita teclas pegadas)', () => {
      // Simulamos: el jugador apretó W con foco en el canvas (registrado),
      // después clickeó un <input> y soltó W ahí. El strategy debe limpiar.
      dispatch('keydown', 'KeyW');
      expect(strategy.isDown('up')).toBeTrue();

      withEditableTarget(
        () => document.createElement('input'),
        (target) => {
          dispatch('keyup', 'KeyW', target);
          expect(strategy.isDown('up')).toBeFalse();
        },
      );
    });
  });

  describe('destroy', () => {
    it('remueve listeners y deja de actualizar estado', () => {
      strategy.destroy();
      dispatch('keydown', 'KeyW');
      expect(strategy.isDown('up')).toBeFalse();
    });

    it('limpia estado interno', () => {
      dispatch('keydown', 'KeyW');
      strategy.destroy();
      expect(strategy.isDown('up')).toBeFalse();
      expect(strategy.justPressed('up')).toBeFalse();
    });
  });
});
