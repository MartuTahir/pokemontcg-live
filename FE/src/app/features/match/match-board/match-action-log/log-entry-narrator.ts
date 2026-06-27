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
  CARD_DRAWN: 'Robaron cartas',
  HEALED: 'Curaron un Pokémon',
  ENERGY_DISCARDED: 'Descartaron una energía',
  ENERGY_ATTACHED_BY_EFFECT: 'Adjuntaron una energía',
  ENERGY_MOVED: 'Movieron una energía',
  TOOL_DISCARDED: 'Descartaron una herramienta',
  CARDS_DISCARDED_FROM_DECK: 'Descartaron cartas del mazo',
  CONDITIONS_REMOVED: 'Cura de condiciones',
  HAND_SHUFFLED_INTO_DECK: 'Barajaron la mano',
  BENCH_DAMAGED: 'Le pegaron a un Pokémon de la banca',
  RECOIL_APPLIED: 'Retroceso del atacante',
  DAMAGE_COUNTERS_MOVED: 'Movieron contadores de daño',
  SURRENDER: 'Un jugador se rindió',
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
    case 'CARD_DRAWN':
      return cardDrawnSegments(p, ctx);
    case 'HEALED':
      return healedSegments(p, ctx);
    case 'ENERGY_DISCARDED':
      return energyDiscardedSegments(p, ctx);
    case 'ENERGY_ATTACHED_BY_EFFECT':
      return energyAttachedSegments(p, ctx);
    case 'ENERGY_MOVED':
      return energyMovedSegments(p, ctx);
    case 'TOOL_DISCARDED':
      return toolDiscardedSegments(p, ctx);
    case 'CARDS_DISCARDED_FROM_DECK':
      return cardsDiscardedFromDeckSegments(p, ctx);
    case 'CONDITIONS_REMOVED':
      return conditionsRemovedSegments(p, ctx);
    case 'HAND_SHUFFLED_INTO_DECK':
      return handShuffledIntoDeckSegments(p, ctx);
    case 'BENCH_DAMAGED':
      return benchDamagedSegments(p, ctx);
    case 'RECOIL_APPLIED':
      return recoilAppliedSegments(p, ctx);
    case 'DAMAGE_COUNTERS_MOVED':
      return damageCountersMovedSegments(p, ctx);
    case 'SURRENDER':
      return surrenderSegments(p, ctx);
  }
}

function benchDamagedSegments(p: Payload, ctx: NarratorContext): LogTextSegment[] {
  const player = playerOf(p);
  if (player === null) return [text(GENERIC_LABELS.BENCH_DAMAGED)];
  const name = stringOf(p, 'targetCardName');
  const amount = numberOf(p, 'amount') ?? 0;
  const youAttacked = isYou(player, ctx);
  const verb = youAttacked ? ' golpeaste a ' : ' golpeó a ';
  const targetSeg = name
    ? [pokemonSeg(name), text(' (banca rival)')]
    : [text('un Pokémon de la banca rival')];
  return [actorSeg(player, ctx), text(verb), ...targetSeg, text(' — '), damageSeg(`${amount} de daño`)];
}

function recoilAppliedSegments(p: Payload, ctx: NarratorContext): LogTextSegment[] {
  const player = playerOf(p);
  if (player === null) return [text(GENERIC_LABELS.RECOIL_APPLIED)];
  const name = stringOf(p, 'targetCardName');
  const amount = numberOf(p, 'amount') ?? 0;
  const yours = isYou(player, ctx);
  const subject: LogTextSegment[] = name
    ? yours
      ? [text('Tu '), pokemonSeg(name), text(' se hizo daño a sí mismo')]
      : [text('El '), pokemonSeg(name), text(' del rival se hizo daño a sí mismo')]
    : [actorSeg(player, ctx), text(yours ? ' te hiciste daño con el ataque' : ' se hizo daño con el ataque')];
  return [...subject, text(' (+'), damageSeg(`${amount}`), text(')')];
}

function damageCountersMovedSegments(p: Payload, ctx: NarratorContext): LogTextSegment[] {
  const player = playerOf(p);
  if (player === null) return [text(GENERIC_LABELS.DAMAGE_COUNTERS_MOVED)];
  const from = stringOf(p, 'fromCardName');
  const to = stringOf(p, 'toCardName');
  const count = numberOf(p, 'count') ?? 0;
  const youMoved = isYou(player, ctx);
  const verb = youMoved ? ' moviste ' : ' movió ';
  const segments: LogTextSegment[] = [
    actorSeg(player, ctx),
    text(verb),
    numberSeg(String(count)),
    text(count === 1 ? ' contador de daño' : ' contadores de daño'),
  ];
  if (from && to) {
    segments.push(text(' de '), pokemonSeg(from), text(' a '), pokemonSeg(to));
  }
  return segments;
}

function cardDrawnSegments(p: Payload, ctx: NarratorContext): LogTextSegment[] {
  const player = playerOf(p);
  if (player === null) return [text(GENERIC_LABELS.CARD_DRAWN)];
  const cardsDrawn = numberOf(p, 'cardsDrawn') ?? 0;
  const youDrew = isYou(player, ctx);
  return [
    actorSeg(player, ctx),
    text(youDrew ? ' robaste ' : ' robó '),
    numberSeg(String(cardsDrawn)),
    text(cardsDrawn === 1 ? ' carta' : ' cartas'),
  ];
}

function healedSegments(p: Payload, ctx: NarratorContext): LogTextSegment[] {
  const player = playerOf(p);
  if (player === null) return [text(GENERIC_LABELS.HEALED)];
  const healed = numberOf(p, 'healed') ?? 0;
  const name = stringOf(p, 'healedCardName');
  const yours = isYou(player, ctx);
  const subject: LogTextSegment[] = name
    ? yours
      ? [text('Tu '), pokemonSeg(name), text(' se curó')]
      : [text('El '), pokemonSeg(name), text(' del rival se curó')]
    : [actorSeg(player, ctx), text(yours ? ' curaste un Pokémon' : ' curó un Pokémon')];
  return [...subject, text(' (+'), damageSeg(`${healed} PS`), text(')')];
}

function energyDiscardedSegments(p: Payload, ctx: NarratorContext): LogTextSegment[] {
  const player = playerOf(p);
  if (player === null) return [text(GENERIC_LABELS.ENERGY_DISCARDED)];
  const energyType = stringOf(p, 'energyType');
  const yours = isYou(player, ctx);
  const subject: LogTextSegment[] = yours
    ? [text('Tu Pokémon perdió una energía')]
    : [actorSeg(player, ctx), text(' perdió una energía de su Pokémon')];
  if (energyType) {
    subject.push(text(' ('), text(energyTypeLabel(energyType)), text(')'));
  }
  return subject;
}

function energyAttachedSegments(p: Payload, ctx: NarratorContext): LogTextSegment[] {
  const player = playerOf(p);
  if (player === null) return [text(GENERIC_LABELS.ENERGY_ATTACHED_BY_EFFECT)];
  const target = stringOf(p, 'targetCardName');
  const energyType = stringOf(p, 'energyType');
  const targetSeg = target ? [pokemonSeg(target)] : [text('un Pokémon')];
  return [actorSeg(player, ctx), text(' adjuntó una energía a '), ...targetSeg, ...(energyType ? [text(' ('), text(energyTypeLabel(energyType)), text(')')] : [])];
}

function energyMovedSegments(p: Payload, ctx: NarratorContext): LogTextSegment[] {
  const player = playerOf(p);
  if (player === null) return [text(GENERIC_LABELS.ENERGY_MOVED)];
  const from = stringOf(p, 'fromCardName');
  const to = stringOf(p, 'toCardName');
  const energyType = stringOf(p, 'energyType');
  return [
    actorSeg(player, ctx),
    text(' movió una energía'),
    ...(energyType ? [text(' ('), text(energyTypeLabel(energyType)), text(')')] : []),
    ...(from && to ? [text(' de '), pokemonSeg(from), text(' a '), pokemonSeg(to)] : []),
  ];
}

function toolDiscardedSegments(p: Payload, ctx: NarratorContext): LogTextSegment[] {
  const player = playerOf(p);
  if (player === null) return [text(GENERIC_LABELS.TOOL_DISCARDED)];
  const target = stringOf(p, 'targetCardName');
  const tool = stringOf(p, 'cardName') ?? 'una herramienta';
  return [actorSeg(player, ctx), text(' descartó '), text(tool), text(' de '), ...(target ? [pokemonSeg(target)] : [text('un Pokémon')])];
}

function cardsDiscardedFromDeckSegments(p: Payload, ctx: NarratorContext): LogTextSegment[] {
  const player = playerOf(p);
  if (player === null) return [text(GENERIC_LABELS.CARDS_DISCARDED_FROM_DECK)];
  const count = numberOf(p, 'count') ?? 0;
  return [actorSeg(player, ctx), text(' descartó '), numberSeg(String(count)), text(count === 1 ? ' carta del mazo' : ' cartas del mazo')];
}

function conditionsRemovedSegments(p: Payload, ctx: NarratorContext): LogTextSegment[] {
  const player = playerOf(p);
  if (player === null) return [text(GENERIC_LABELS.CONDITIONS_REMOVED)];
  const target = stringOf(p, 'targetCardName');
  const removed = Array.isArray(p['removedConditions']) ? (p['removedConditions'] as string[]) : [];
  return [actorSeg(player, ctx), text(' curó '), ...(target ? [pokemonSeg(target)] : [text('un Pokémon')]), text(removed.length > 0 ? ` (${removed.join(', ')})` : '')];
}

function handShuffledIntoDeckSegments(p: Payload, ctx: NarratorContext): LogTextSegment[] {
  const player = playerOf(p);
  if (player === null) return [text(GENERIC_LABELS.HAND_SHUFFLED_INTO_DECK)];
  const count = numberOf(p, 'cardsAffected') ?? 0;
  return [actorSeg(player, ctx), text(' barajó la mano y robó '), numberSeg(String(count)), text(count === 1 ? ' carta' : ' cartas')];
}

function energyTypeLabel(name: string): string {
  switch (name) {
    case 'FIRE': return 'Fuego';
    case 'WATER': return 'Agua';
    case 'GRASS': return 'Planta';
    case 'LIGHTNING': return 'Eléctrica';
    case 'PSYCHIC': return 'Psíquica';
    case 'FIGHTING': return 'Lucha';
    case 'DARKNESS': return 'Siniestra';
    case 'METAL': return 'Metálica';
    case 'FAIRY': return 'Hada';
    case 'DRAGON': return 'Dragón';
    case 'COLORLESS': return 'Incolora';
    default: return name.toLowerCase();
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
