import { hexToInt } from './gba-palette';

describe('gba-palette · hexToInt (#232)', () => {
  it('parses a 6-digit hex with #', () => {
    expect(hexToInt('#f6b800', 0)).toBe(0xf6b800);
  });

  it('parses a 6-digit hex without #', () => {
    expect(hexToInt('2b3550', 0)).toBe(0x2b3550);
  });

  it('expands a 3-digit shorthand', () => {
    expect(hexToInt('#fff', 0)).toBe(0xffffff);
  });

  it('falls back on an invalid value', () => {
    expect(hexToInt('not-a-color', 0x123456)).toBe(0x123456);
    expect(hexToInt('', 0x123456)).toBe(0x123456);
  });
});
