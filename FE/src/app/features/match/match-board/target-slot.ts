/**
 * Visual identifiers for targetable board slots.
 *
 * These IDs belong to the board presentation layer. They deliberately do not
 * encode rule validity; parents decide which IDs are valid for the current
 * selected card/action and pass that list to the board.
 */

export const BOARD_BENCH_INDEXES = [0, 1, 2, 3, 4] as const;

export type BoardBenchIndex = (typeof BOARD_BENCH_INDEXES)[number];

export type BoardTargetOwner = 'player' | 'opponent';

export type ActiveSlotId = `${BoardTargetOwner}-active`;

export type BenchSlotId = `${BoardTargetOwner}-bench-${BoardBenchIndex}`;

export type StadiumSlotId = 'shared-stadium';

export type TrainerSlotId = `${BoardTargetOwner}-tool`;

export type SlotId = ActiveSlotId | BenchSlotId | StadiumSlotId | TrainerSlotId;

export type TargetSlotState = 'idle' | 'valid' | 'invalid';

export const TARGETABLE_SLOT_IDS = [
  'opponent-active',
  'opponent-bench-0',
  'opponent-bench-1',
  'opponent-bench-2',
  'opponent-bench-3',
  'opponent-bench-4',
  'opponent-tool',
  'player-active',
  'player-bench-0',
  'player-bench-1',
  'player-bench-2',
  'player-bench-3',
  'player-bench-4',
  'player-tool',
  'shared-stadium',
] as const satisfies readonly SlotId[];

export function activeSlotId(owner: BoardTargetOwner): ActiveSlotId {
  return `${owner}-active`;
}

export function benchSlotId(owner: BoardTargetOwner, index: BoardBenchIndex): BenchSlotId {
  return `${owner}-bench-${index}`;
}

export function isSlotId(value: unknown): value is SlotId {
  return (
    typeof value === 'string' &&
    (TARGETABLE_SLOT_IDS as readonly string[]).includes(value)
  );
}

export function normalizeSlotIds(values: readonly SlotId[]): readonly SlotId[] {
  const seen = new Set<SlotId>();
  const normalized: SlotId[] = [];

  for (const value of values) {
    if (!isSlotId(value) || seen.has(value)) {
      continue;
    }

    seen.add(value);
    normalized.push(value);
  }

  return normalized;
}

export function targetSlotState(
  slotId: SlotId,
  active: boolean,
  validTargets: ReadonlySet<SlotId>,
): TargetSlotState {
  if (!active) {
    return 'idle';
  }

  return validTargets.has(slotId) ? 'valid' : 'invalid';
}
