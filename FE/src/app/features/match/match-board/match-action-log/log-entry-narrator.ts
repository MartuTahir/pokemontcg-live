import type { ActionLogEntry } from '../board.models';
import { type MatchEventType, isMatchEventType } from '../../domain/match-event';
import type { PlayerSlot } from '../../domain/match-state';

export interface NarratorContext {
  readonly myUsername: string;
  readonly opponentUsername: string;
  readonly youSlot: 1 | 2;
}

/**
 * Fragmento estilizable de la narración de un log. El template lo renderiza
 * con una clase por `kind` para resaltar Pokémon (rojo), cartas/lugares
 * (azul) y números de daño/premios (énfasis) sobre el cuerpo plano.
 */
export type LogTextSegment =
  | { readonly kind: 'text'; readonly text: string }
  | { readonly kind: 'player'; readonly text: string }
  | { readonly kind: 'pokemon'; readonly text: string }
  | { readonly kind: 'damage'; readonly text: string }
  | { readonly kind: 'number'; readonly text: string };

export interface NarratedLogEntry {
  readonly seq: number;
  readonly turnNumber: number;
  readonly eventType: string;
  readonly segments: readonly LogTextSegment[];
}

const GENERIC_LABELS: Record<MatchEventType, string> = {
  TURN_STARTED: 'Empieza el turno',
  ATTACK_RESOLVED: 'Ataque',
  CONDITION_APPLIED: 'Condición especial',
  KNOCKOUT: 'Pokémon debilitado',
  PRIZE_TAKEN: 'Premio tomado',
  MATCH_FINISHED: 'Fin de la partida',
  COIN_FLIP_QUESTION: 'Sorteo: eligen cara/cruz',
  COIN_FLIP_RESOLVED: 'Sorteo resuelto',
  CHOOSE_STARTER_QUESTION: 'Eligen quién empieza',
  SETUP_PLACEMENT_START: 'Empieza la colocación de básicos',
  MULLIGAN_DECLARED: 'Mulligan',
  MULLIGAN_BONUS_DRAWN: 'Bonus por mulligan',
  MATCH_SETUP_COMPLETED: 'Preparación lista',
  PLAY_CARD: 'Jugaron una carta de Entrenador',
  ENERGY_ATTACHED: 'Energía adjuntada',
  EFFECT_DAMAGE: 'Daño por efecto',
  SURRENDER: 'Un jugador se rindió',
  SUDDEN_DEATH_ROUND_START: 'Ronda de muerte súbita',
};

type Payload = Record<string, unknown>;

export function narrate(entry: ActionLogEntry, ctx: NarratorContext): NarratedLogEntry {
  // El eventType del entry es la fuente de verdad — manda más fuerte que el
  // payload, que puede no incluir `type` (caso SURRENDER del BE) o venir roto.
  const parsed = tryParse(entry.payload) ?? {};
  const segments = isMatchEventType(entry.eventType)
    ? segmentsFor(entry.eventType, parsed, entry, ctx)
    : [text(entry.eventType)];
  return {
    seq: entry.seq,
    turnNumber: entry.turnNumber,
    eventType: entry.eventType,
    segments,
  };
}

// ---- segment builders -------------------------------------------------------

function text(t: string): LogTextSegment {
  return { kind: 'text', text: t };
}

function playerSeg(t: string): LogTextSegment {
  return { kind: 'player', text: t };
}

function pokemonSeg(t: string): LogTextSegment {
  return { kind: 'pokemon', text: t };
}

function damageSeg(t: string): LogTextSegment {
  return { kind: 'damage', text: t };
}

function numberSeg(t: string): LogTextSegment {
  return { kind: 'number', text: t };
}

function tryParse(payload: string): Payload | null {
  try {
    const value = JSON.parse(payload);
    return value && typeof value === 'object' ? (value as Payload) : null;
  } catch {
    return null;
  }
}

// ---- narration --------------------------------------------------------------

function segmentsFor(
  type: MatchEventType,
  p: Payload,
  entry: ActionLogEntry,
  ctx: NarratorContext,
): LogTextSegment[] {
  switch (type) {
    case 'TURN_STARTED':
      return [text('Empieza el turno '), numberSeg(String(entry.turnNumber))];
    case 'ATTACK_RESOLVED':
      return attackSegments(p, ctx);
    case 'CONDITION_APPLIED':
      return [text('Se aplicó una condición especial')];
    case 'KNOCKOUT':
      return knockoutSegments(p, ctx);
    case 'PRIZE_TAKEN':
      return prizeSegments(p, ctx);
    case 'MATCH_FINISHED':
      return [text('Fin de la partida')];
    case 'COIN_FLIP_QUESTION':
      return chooserSegments(p, ctx, 'elegís cara o cruz', 'elige cara o cruz');
    case 'COIN_FLIP_RESOLVED':
      return [text('Sorteo resuelto')];
    case 'CHOOSE_STARTER_QUESTION':
      return chooserSegments(p, ctx, 'decidís quién empieza', 'decide quién empieza');
    case 'SETUP_PLACEMENT_START':
      return [text('Empieza la colocación de básicos')];
    case 'MULLIGAN_DECLARED':
      return mulliganSegments(p, ctx);
    case 'MULLIGAN_BONUS_DRAWN':
      return mulliganBonusSegments(p, ctx);
    case 'MATCH_SETUP_COMPLETED':
      return [text('Preparación lista')];
    case 'PLAY_CARD':
      return playCardSegments(p, ctx);
    case 'ENERGY_ATTACHED':
      return energyAttachedSegments(p, ctx);
    case 'EFFECT_DAMAGE':
      return effectDamageSegments(p);
    case 'SURRENDER':
      return surrenderSegments(p, ctx);
    case 'SUDDEN_DEATH_ROUND_START':
      return [text('Muerte súbita — ronda '), numberSeg(String(p['roundNumber'] ?? '?'))];
  }
}

function playCardSegments(p: Payload, ctx: NarratorContext): LogTextSegment[] {
  // El BE manda `player` (1|2), `cardId` (xy1-122, ...), `cardName` y
  // opcionalmente `targetCardName` (nombre del Pokémon/carta target).
  // Para el registro mostramos `cardName` (el id solo se usa de fallback).
  const player = playerOf(p);
  if (player === null) return [text(GENERIC_LABELS.PLAY_CARD)];
  const cardName = typeof p['cardName'] === 'string' ? (p['cardName'] as string) : null;
  const cardId = typeof p['cardId'] === 'string' ? (p['cardId'] as string) : null;
  const targetName = typeof p['targetCardName'] === 'string' ? (p['targetCardName'] as string) : null;
  const youPlayed = isYou(player, ctx);
  const cardLabel = cardName ?? cardId ?? 'una carta';
  const verbAction = youPlayed ? 'jugaste' : 'jugó';
  const segments: LogTextSegment[] = [
    actorSeg(player, ctx),
    text(` ${verbAction} `),
    text(cardLabel),
  ];
  if (targetName !== null) {
    segments.push(text(' sobre '), text(targetName));
  }
  return segments;
}

function energyAttachedSegments(p: Payload, ctx: NarratorContext): LogTextSegment[] {
  const player = playerOf(p);
  if (player === null) return [text(GENERIC_LABELS.ENERGY_ATTACHED)];
  const cardName = stringOf(p, 'cardName') ?? stringOf(p, 'cardId') ?? 'una energía';
  const targetName = stringOf(p, 'targetCardName') ?? 'un Pokémon';
  const youAttached = isYou(player, ctx);
  return [
    actorSeg(player, ctx),
    text(youAttached ? ' adjuntaste ' : ' adjuntó '),
    text(cardName),
    text(' a '),
    pokemonSeg(targetName),
  ];
}

function effectDamageSegments(p: Payload): LogTextSegment[] {
  const pokemonName = stringOf(p, 'damagedCardName') ?? 'Un Pokémon';
  const damage = numberOf(p, 'damage') ?? 0;
  const source = stringOf(p, 'damageSourceName') ?? 'un efecto';
  return [
    pokemonSeg(pokemonName),
    text(' recibió '),
    damageSeg(`${damage} PS de daño`),
    text(' por '),
    text(source),
  ];
}
function surrenderSegments(p: Payload, ctx: NarratorContext): LogTextSegment[] {
  // BE manda `surrenderedBy` como número de slot (1|2), no como PlayerSlot enum.
  const slot = numberOf(p, 'surrenderedBy');
  if (slot !== 1 && slot !== 2) return [text(GENERIC_LABELS.SURRENDER)];
  if (slot === ctx.youSlot) return [playerSeg('Vos'), text(' te rendiste')];
  return [playerSeg(ctx.opponentUsername), text(' se rindió')];
}

function attackSegments(p: Payload, ctx: NarratorContext): LogTextSegment[] {
  const player = playerOf(p);
  if (player === null) return [text(GENERIC_LABELS.ATTACK_RESOLVED)];
  const defenderDamage = numberOf(p, 'defenderDamage') ?? 0;
  const selfDamage = numberOf(p, 'attackerSelfDamage') ?? 0;
  const youAttacked = isYou(player, ctx);
  const segments: LogTextSegment[] = [
    actorSeg(player, ctx),
    text(` ${youAttacked ? 'atacaste' : 'atacó'} — `),
    damageSeg(`${defenderDamage} de daño`),
    text(' al rival'),
  ];
  if (selfDamage > 0) {
    segments.push(text(' (+'), damageSeg(`${selfDamage} a sí mismo`), text(')'));
  }
  return segments;
}

function knockoutSegments(p: Payload, ctx: NarratorContext): LogTextSegment[] {
  const player = playerOf(p);
  if (player === null) return [text(GENERIC_LABELS.KNOCKOUT)];
  const name = stringOf(p, 'knockedOutCardName');
  if (name) {
    const yours = isYou(player, ctx);
    return yours
      ? [text('Tu '), pokemonSeg(name), text(' fue debilitado')]
      : [text('El '), pokemonSeg(name), text(' del rival fue debilitado')];
  }
  return [text('Un Pokémon de '), actorSeg(player, ctx), text(' fue debilitado')];
}

function prizeSegments(p: Payload, ctx: NarratorContext): LogTextSegment[] {
  const player = playerOf(p);
  const remaining = numberOf(p, 'prizesRemaining') ?? 0;
  if (player === null) return [text(GENERIC_LABELS.PRIZE_TAKEN)];
  const youTook = isYou(player, ctx);
  const subject: LogTextSegment[] = youTook
    ? [text('Tomaste')]
    : [actorSeg(player, ctx), text(' tomó')];
  return [
    ...subject,
    text(' un premio (quedan '),
    numberSeg(String(remaining)),
    text(')'),
  ];
}

function chooserSegments(
  p: Payload,
  ctx: NarratorContext,
  youVerb: string,
  rivalVerb: string,
): LogTextSegment[] {
  const player = playerOf(p);
  if (player === null) return [text(GENERIC_LABELS.COIN_FLIP_QUESTION)];
  return [actorSeg(player, ctx), text(` ${isYou(player, ctx) ? youVerb : rivalVerb}`)];
}

function mulliganSegments(p: Payload, ctx: NarratorContext): LogTextSegment[] {
  const player = playerOf(p);
  if (player === null) return [text(GENERIC_LABELS.MULLIGAN_DECLARED)];
  return [actorSeg(player, ctx), text(' declaró mulligan')];
}

function mulliganBonusSegments(p: Payload, ctx: NarratorContext): LogTextSegment[] {
  const player = playerOf(p);
  const cardsDrawn = numberOf(p, 'cardsDrawn') ?? 0;
  if (player === null) return [text(GENERIC_LABELS.MULLIGAN_BONUS_DRAWN)];
  return [
    actorSeg(player, ctx),
    text(isYou(player, ctx) ? ' robaste ' : ' robó '),
    numberSeg(String(cardsDrawn)),
    text(cardsDrawn === 1 ? ' carta bonus por mulligan' : ' cartas bonus por mulligan'),
  ];
}

// ---- player helpers ---------------------------------------------------------

function actorSeg(player: PlayerSlot, ctx: NarratorContext): LogTextSegment {
  return playerSeg(isYou(player, ctx) ? 'Vos' : ctx.opponentUsername);
}

function playerOf(p: Payload): PlayerSlot | null {
  const value = p['player'];
  return value === 'ONE' || value === 'TWO' ? value : null;
}

function numberOf(p: Payload, key: string): number | null {
  const value = p[key];
  return typeof value === 'number' ? value : null;
}

function stringOf(p: Payload, key: string): string | null {
  const value = p[key];
  return typeof value === 'string' && value.length > 0 ? value : null;
}

function isYou(player: PlayerSlot, ctx: NarratorContext): boolean {
  return playerToSlot(player) === ctx.youSlot;
}

function playerToSlot(player: PlayerSlot): 1 | 2 {
  return player === 'ONE' ? 1 : 2;
}
