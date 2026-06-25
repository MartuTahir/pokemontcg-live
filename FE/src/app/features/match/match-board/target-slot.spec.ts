import {
  activeSlotId,
  benchSlotId,
  BOARD_BENCH_INDEXES,
  isSlotId,
  normalizeSlotIds,
  targetSlotState,
  TARGETABLE_SLOT_IDS,
  type SlotId,
} from './target-slot';

describe('target-slot', () => {
  it('builds active slot ids for both board owners', () => {
    expect(activeSlotId('player')).toBe('player-active');
    expect(activeSlotId('opponent')).toBe('opponent-active');
  });

  it('builds indexed bench slot ids for both board owners', () => {
    expect(benchSlotId('player', 0)).toBe('player-bench-0');
    expect(benchSlotId('player', 4)).toBe('player-bench-4');
    expect(benchSlotId('opponent', 0)).toBe('opponent-bench-0');
    expect(benchSlotId('opponent', 4)).toBe('opponent-bench-4');
  });

  it('keeps the RF-01 bench index range explicit and ordered', () => {
    expect(BOARD_BENCH_INDEXES).toEqual([0, 1, 2, 3, 4]);
  });

  it('lists every targetable slot exactly once', () => {
    const uniqueIds = new Set(TARGETABLE_SLOT_IDS);

    expect(uniqueIds.size).toBe(TARGETABLE_SLOT_IDS.length);
    expect(TARGETABLE_SLOT_IDS).toContain('opponent-active');
    expect(TARGETABLE_SLOT_IDS).toContain('player-active');
    expect(TARGETABLE_SLOT_IDS).toContain('shared-stadium');

    for (const index of BOARD_BENCH_INDEXES) {
      expect(TARGETABLE_SLOT_IDS).toContain(`opponent-bench-${index}`);
      expect(TARGETABLE_SLOT_IDS).toContain(`player-bench-${index}`);
    }
  });

  it('accepts only known visual slot ids', () => {
    expect(isSlotId('player-active')).toBeTrue();
    expect(isSlotId('opponent-bench-3')).toBeTrue();
    expect(isSlotId('shared-stadium')).toBeTrue();
    expect(isSlotId('player-bench-5')).toBeFalse();
    expect(isSlotId('player-deck')).toBeFalse();
    expect(isSlotId(null)).toBeFalse();
  });

  it('normalizes valid target ids without changing their first-seen order', () => {
    const targets: readonly SlotId[] = [
      'player-bench-2',
      'player-active',
      'player-bench-2',
      'opponent-active',
    ];

    expect(normalizeSlotIds(targets)).toEqual([
      'player-bench-2',
      'player-active',
      'opponent-active',
    ]);
  });

  it('classifies target state from active flag and valid target set', () => {
    const validTargets = new Set<SlotId>(['player-active']);

    expect(targetSlotState('player-active', false, validTargets)).toBe('idle');
    expect(targetSlotState('player-active', true, validTargets)).toBe('valid');
    expect(targetSlotState('player-bench-0', true, validTargets)).toBe('invalid');
  });
});
