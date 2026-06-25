/**
 * Bridges the GBA design-system color tokens (`_tokens.scss`) into Phaser, which
 * renders on a canvas and can't consume CSS `var(--token)` directly. Reading the
 * live custom properties keeps the overworld canvas in sync with the DOM design
 * system — no hardcoded hex (CLAUDE.md). The `fallback` is used only when the
 * token is unreadable (e.g. unit tests with no stylesheet attached).
 */

/** Parse `#rgb` / `#rrggbb` (with or without `#`) to a Phaser 0xRRGGBB int. */
export function hexToInt(hex: string, fallback: number): number {
  const m = /^#?([0-9a-f]{3}|[0-9a-f]{6})$/i.exec(hex.trim());
  if (!m) return fallback;
  let h = m[1];
  if (h.length === 3) h = h.split('').map((c) => c + c).join('');
  return parseInt(h, 16);
}

function readToken(token: string): string {
  if (typeof document === 'undefined' || typeof getComputedStyle !== 'function') return '';
  return getComputedStyle(document.documentElement).getPropertyValue(token).trim();
}

/** Token value as a Phaser color int (for Graphics fills/strokes). */
export function gbaColor(token: string, fallback: number): number {
  return hexToInt(readToken(token), fallback);
}

/** Token value as a CSS color string (for Phaser Text styles). */
export function gbaColorCss(token: string, fallback: string): string {
  const raw = readToken(token);
  if (!/^#?([0-9a-f]{3}|[0-9a-f]{6})$/i.test(raw)) return fallback;
  return raw.startsWith('#') ? raw : `#${raw}`;
}
