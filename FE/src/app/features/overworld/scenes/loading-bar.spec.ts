import { fillWidth } from './loading-bar';

describe('loading-bar · fillWidth (#232)', () => {
  it('is 0 at no progress', () => {
    expect(fillWidth(0, 200)).toBe(0);
  });

  it('is the full track at complete', () => {
    expect(fillWidth(1, 200)).toBe(200);
  });

  it('is proportional mid-way', () => {
    expect(fillWidth(0.5, 200)).toBe(100);
  });

  it('clamps out-of-range progress', () => {
    expect(fillWidth(-0.5, 200)).toBe(0);
    expect(fillWidth(2, 200)).toBe(200);
  });
});
