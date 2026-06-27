import { renderTrainerToast, TRAINER_EFFECT_CATALOG } from './trainer-effect-catalog';

describe('trainer-effect-catalog', () => {
  it('cubre las cartas xy1 implementadas en el BE', () => {
    const expected = [
      'xy1-122', 'xy1-126', 'xy1-125', 'xy1-124', 'xy1-127', 'xy1-117', // none
      'xy1-128', 'xy1-121', 'xy1-119', 'xy1-116', 'xy1-115', 'xy1-129', // board
      'xy1-120', // discard
    ];
    expected.forEach((id) => {
      expect(TRAINER_EFFECT_CATALOG[id]).withContext(id).toBeDefined();
    });
  });

  describe('renderTrainerToast', () => {
    it('reemplaza `{name}` por el nombre del target', () => {
      expect(renderTrainerToast('xy1-128', 'Charmander'))
        .toBe('¡Super Potion! Curaste a Charmander.');
    });

    it('reemplaza `{name}` por string vacío cuando no hay target', () => {
      expect(renderTrainerToast('xy1-122', null))
        .toBe('¡Profesor Sycamore! Descartaste tu mano y robaste 7.');
    });

    it('devuelve null para cartas no catalogadas', () => {
      expect(renderTrainerToast('xy1-999', 'X')).toBeNull();
    });
  });

  it('marca cada carta board con su side (self|opponent)', () => {
    expect(TRAINER_EFFECT_CATALOG['xy1-129'].side).toBe('opponent');
    expect(TRAINER_EFFECT_CATALOG['xy1-128'].side).toBe('self');
  });
});
