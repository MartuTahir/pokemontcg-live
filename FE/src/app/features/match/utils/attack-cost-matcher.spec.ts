import { matchAttackCost } from './attack-cost-matcher';

describe('matchAttackCost', () => {
  describe('costo vacío', () => {
    it('un ataque sin costo siempre es pagable', () => {
      expect(matchAttackCost([], [])).toEqual({ canPay: true, missing: [] });
      expect(matchAttackCost(['fire'], [])).toEqual({ canPay: true, missing: [] });
    });
  });

  describe('solo costos de color específico', () => {
    it('paga cuando los colores coinciden exactamente', () => {
      expect(matchAttackCost(['fire', 'fire'], ['Fire', 'Fire'])).toEqual({
        canPay: true,
        missing: [],
      });
    });

    it('falta el color exacto aunque haya otras energías', () => {
      expect(matchAttackCost(['water', 'grass'], ['Fire'])).toEqual({
        canPay: false,
        missing: ['FIRE'],
      });
    });

    it('cubre parcialmente y reporta solo lo que falta', () => {
      expect(matchAttackCost(['fire'], ['Fire', 'Fire'])).toEqual({
        canPay: false,
        missing: ['FIRE'],
      });
    });
  });

  describe('costos incoloros', () => {
    it('cualquier energía paga un símbolo COLORLESS', () => {
      expect(matchAttackCost(['fire', 'water'], ['Colorless', 'Colorless'])).toEqual({
        canPay: true,
        missing: [],
      });
    });

    it('faltan energías para cubrir todos los incoloros', () => {
      expect(matchAttackCost(['fire'], ['Colorless', 'Colorless'])).toEqual({
        canPay: false,
        missing: ['COLORLESS'],
      });
    });
  });

  describe('mezcla de color específico + incoloro', () => {
    it('paga el específico con su color y el incoloro con el sobrante', () => {
      expect(matchAttackCost(['fire', 'grass'], ['Fire', 'Colorless'])).toEqual({
        canPay: true,
        missing: [],
      });
    });

    it('el greedy de dos pasadas: el específico se resuelve antes que el incoloro', () => {
      // Si el incoloro se procesara primero (orden del costo), consumiría el FIRE
      // y dejaría el costo Fire sin pagar. La pasada de específicos primero lo evita.
      expect(matchAttackCost(['fire', 'water'], ['Colorless', 'Fire'])).toEqual({
        canPay: true,
        missing: [],
      });
    });
  });

  describe('exceso de energías', () => {
    it('ignora las energías sobrantes', () => {
      expect(matchAttackCost(['fire', 'fire', 'water'], ['Fire'])).toEqual({
        canPay: true,
        missing: [],
      });
    });
  });

  describe('normalización de formato', () => {
    it('es insensible al case entre el wire (minúsculas) y el set (Title-Case)', () => {
      expect(matchAttackCost(['FiRe'], ['fire'])).toEqual({ canPay: true, missing: [] });
    });

    it('una energía no reconocida cae a COLORLESS: paga un incoloro', () => {
      expect(matchAttackCost(['rainbow'], ['Colorless'])).toEqual({
        canPay: true,
        missing: [],
      });
    });

    it('una energía no reconocida (COLORLESS) no paga un color específico', () => {
      expect(matchAttackCost(['rainbow'], ['Fire'])).toEqual({
        canPay: false,
        missing: ['FIRE'],
      });
    });
  });
});
