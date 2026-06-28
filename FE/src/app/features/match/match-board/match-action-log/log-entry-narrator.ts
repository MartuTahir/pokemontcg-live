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
  MODIFIER_INSTALLED: 'Se aplicó un modificador',
  MODIFIER_EXPIRED: 'Un modificador expiró',
  WEAKNESS_RESISTANCE_CANCELLED: 'El ataque ignoró debilidad o resistencia',
  COIN_FLIP_FOR_EFFECT: 'Lanzaron monedas para un efecto',
  FORCED_SWITCH_RESOLVED: 'Cambio forzado de Pokémon activo',
  DECK_SEARCH_RESOLVED: 'Búsqueda en el mazo',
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
    case 'CARD_DRAWN':
      return cardDrawnSegments(p, ctx);
    case 'HEALED':
      return healedSegments(p, ctx);
    case 'ENERGY_DISCARDED':
      return energyDiscardedSegments(p, ctx);
    case 'ENERGY_ATTACHED':
      return manualEnergyAttachedSegments(p, ctx);
    case 'EFFECT_DAMAGE':
      return effectDamageSegments(p);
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
    case 'MODIFIER_INSTALLED':
      return modifierInstalledSegments(p, ctx);
    case 'MODIFIER_EXPIRED':
      return modifierExpiredSegments(p);
    case 'WEAKNESS_RESISTANCE_CANCELLED':
      return weaknessResistanceCancelledSegments(p, ctx);
    case 'COIN_FLIP_FOR_EFFECT':
      return coinFlipForEffectSegments(p, ctx);
    case 'FORCED_SWITCH_RESOLVED':
      return forcedSwitchResolvedSegments(p, ctx);
    case 'DECK_SEARCH_RESOLVED':
      return deckSearchResolvedSegments(p, ctx);
    case 'SURRENDER':
      return surrenderSegments(p, ctx);
    case 'SUDDEN_DEATH_ROUND_START':
      return [text('Muerte súbita — ronda '), numberSeg(String(p['roundNumber'] ?? '?'))];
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
  const verb = isYou(player, ctx) ? ' adjuntaste una energía a ' : ' adjuntó una energía a ';
  return [actorSeg(player, ctx), text(verb), ...targetSeg, ...(energyType ? [text(' ('), text(energyTypeLabel(energyType)), text(')')] : [])];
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
  const verb = isYou(player, ctx) ? ' descartaste ' : ' descartó ';
  return [actorSeg(player, ctx), text(verb), text(tool), text(' de '), ...(target ? [pokemonSeg(target)] : [text('un Pokémon')])];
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
  const verb = isYou(player, ctx) ? ' curaste ' : ' curó ';
  return [actorSeg(player, ctx), text(verb), ...(target ? [pokemonSeg(target)] : [text('un Pokémon')]), text(removed.length > 0 ? ` (${removed.join(', ')})` : '')];
}

function handShuffledIntoDeckSegments(p: Payload, ctx: NarratorContext): LogTextSegment[] {
  const player = playerOf(p);
  if (player === null) return [text(GENERIC_LABELS.HAND_SHUFFLED_INTO_DECK)];
  const count = numberOf(p, 'cardsAffected') ?? 0;
  return [actorSeg(player, ctx), text(' barajó la mano y robó '), numberSeg(String(count)), text(count === 1 ? ' carta' : ' cartas')];
}

function modifierInstalledSegments(p: Payload, ctx: NarratorContext): LogTextSegment[] {
  const player = playerOf(p);
  if (player === null) return [text(GENERIC_LABELS.MODIFIER_INSTALLED)];
  const targetName = stringOf(p, 'modifierTargetCardName');
  const modifierType = stringOf(p, 'modifierType');
  const turns = numberOf(p, 'turnsRemaining');
  const label = modifierTypeLabel(modifierType);
  const targetSeg: LogTextSegment[] = targetName ? [pokemonSeg(targetName)] : [text('un Pokémon')];
  const verb = isYou(player, ctx) ? ' aplicaste ' : ' aplicó ';
  const segments: LogTextSegment[] = [actorSeg(player, ctx), text(verb), text(label), text(' sobre '), ...targetSeg];
  if (turns !== null) {
    segments.push(text(' por '), numberSeg(String(turns)), text(turns === 1 ? ' turno' : ' turnos'));
  }
  return segments;
}

function modifierExpiredSegments(p: Payload): LogTextSegment[] {
  const player = playerOf(p);
  if (player === null) return [text(GENERIC_LABELS.MODIFIER_EXPIRED)];
  const targetName = stringOf(p, 'modifierTargetCardName');
  const modifierType = stringOf(p, 'modifierType');
  const label = modifierTypeLabel(modifierType);
  const targetSeg: LogTextSegment[] = targetName ? [pokemonSeg(targetName)] : [text('un Pokémon')];
  return [text('Expiró '), text(label), text(' de '), ...targetSeg];
}

function weaknessResistanceCancelledSegments(p: Payload, ctx: NarratorContext): LogTextSegment[] {
  const player = playerOf(p);
  if (player === null) return [text(GENERIC_LABELS.WEAKNESS_RESISTANCE_CANCELLED)];
  const attackName = stringOf(p, 'attackName');
  const defenderName = stringOf(p, 'modifierTargetCardName');
  const allCancelled = p['allDefenderEffectsCancelled'] === true;
  const weakness = p['weaknessCancelled'] === true;
  const resistance = p['resistanceCancelled'] === true;
  let canceledLabel: string;
  if (allCancelled || (weakness && resistance)) {
    canceledLabel = 'debilidad y resistencia';
  } else if (weakness) {
    canceledLabel = 'la debilidad';
  } else if (resistance) {
    canceledLabel = 'la resistencia';
  } else {
    canceledLabel = 'los modificadores del defensor';
  }
  const verb = isYou(player, ctx) ? ' cancelaste' : ' canceló';
  const segments: LogTextSegment[] = [actorSeg(player, ctx), text(verb)];
  if (attackName) {
    segments.push(text(' con '), text(attackName));
  }
  segments.push(text(' ' + canceledLabel));
  if (defenderName) {
    segments.push(text(' de '), pokemonSeg(defenderName));
  }
  return segments;
}

function coinFlipForEffectSegments(p: Payload, ctx: NarratorContext): LogTextSegment[] {
  const player = playerOf(p);
  if (player === null) return [text(GENERIC_LABELS.COIN_FLIP_FOR_EFFECT)];
  const attackName = stringOf(p, 'attackName');
  const flipResults = Array.isArray(p['flipResults']) ? (p['flipResults'] as unknown[]).filter((v): v is string => typeof v === 'string') : [];
  const tally = numberOf(p, 'tally');
  const verb = isYou(player, ctx) ? ' lanzaste ' : ' lanzó ';
  const segments: LogTextSegment[] = [actorSeg(player, ctx), text(verb)];
  if (flipResults.length === 1) {
    segments.push(text('una moneda'));
  } else if (flipResults.length > 1) {
    segments.push(numberSeg(String(flipResults.length)), text(' monedas'));
  } else {
    segments.push(text('monedas'));
  }
  if (attackName) {
    segments.push(text(' para '), text(attackName));
  }
  if (flipResults.length > 0) {
    segments.push(text(': '), text(flipResults.map(coinLabel).join(', ')));
  }
  if (tally !== null && flipResults.length > 1) {
    segments.push(text(' ('), numberSeg(String(tally)), text(' a favor)'));
  }
  return segments;
}

function forcedSwitchResolvedSegments(p: Payload, ctx: NarratorContext): LogTextSegment[] {
  const player = playerOf(p);
  if (player === null) return [text(GENERIC_LABELS.FORCED_SWITCH_RESOLVED)];
  const newActiveName = stringOf(p, 'newActiveCardName');
  const targetSeg: LogTextSegment[] = newActiveName ? [pokemonSeg(newActiveName)] : [text('otro Pokémon de la banca')];
  const yours = isYou(player, ctx);
  const verb = yours ? ' cambiaste tu activo por ' : ' cambió su activo por ';
  return [actorSeg(player, ctx), text(verb), ...targetSeg];
}

function deckSearchResolvedSegments(p: Payload, ctx: NarratorContext): LogTextSegment[] {
  const player = playerOf(p);
  if (player === null) return [text(GENERIC_LABELS.DECK_SEARCH_RESOLVED)];
  const attackName = stringOf(p, 'attackName');
  const picked = Array.isArray(p['pickedCardNames']) ? (p['pickedCardNames'] as unknown[]).filter((v): v is string => typeof v === 'string') : [];
  const destination = stringOf(p, 'deckSearchDestination');
  const yours = isYou(player, ctx);
  const segments: LogTextSegment[] = [actorSeg(player, ctx)];
  const searchVerb = yours ? ' buscaste en tu mazo' : ' buscó en su mazo';
  if (attackName) {
    segments.push(text(searchVerb + ' con '), text(attackName));
  } else {
    segments.push(text(searchVerb));
  }
  if (picked.length > 0) {
    segments.push(text(yours ? ' y elegiste ' : ' y eligió '));
    picked.forEach((name, index) => {
      if (index > 0) segments.push(text(', '));
      segments.push(pokemonSeg(name));
    });
  } else {
    segments.push(text(' sin elegir cartas'));
  }
  if (destination) {
    segments.push(text(' ('), text(deckSearchDestinationLabel(destination)), text(')'));
  }
  return segments;
}

function modifierTypeLabel(type: string | null): string {
  switch (type) {
    case 'DamageReductionModifier': return 'reducción de daño';
    case 'DisableAbilityModifier': return 'bloqueo de habilidad';
    case 'DisableAttackModifier': return 'bloqueo de ataque';
    case 'DisableRetreatModifier': return 'bloqueo de retirada';
    case 'ParryOnAttackModifier': return 'parry al recibir un ataque';
    case 'PreventDamageModifier': return 'prevención de daño';
    case 'ReuseLockModifier': return 'bloqueo de reutilización';
    default: return 'un modificador';
  }
}

function coinLabel(value: string): string {
  return value === 'HEADS' ? 'cara' : value === 'TAILS' ? 'cruz' : value.toLowerCase();
}

function deckSearchDestinationLabel(destination: string): string {
  switch (destination) {
    case 'HAND': return 'a la mano';
    case 'BENCH': return 'a la banca';
    case 'ATTACH_TO_ANY': return 'adjunto a un Pokémon';
    default: return destination.toLowerCase();
  }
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

function manualEnergyAttachedSegments(p: Payload, ctx: NarratorContext): LogTextSegment[] {
  const player = playerOf(p);
  if (player === null) return [text(GENERIC_LABELS.ENERGY_ATTACHED)];
  const cardName = stringOf(p, 'cardName') ?? 'una energía';
  const targetName = stringOf(p, 'targetCardName');
  const verb = isYou(player, ctx) ? ' adjuntaste ' : ' adjuntó ';
  const segments: LogTextSegment[] = [actorSeg(player, ctx), text(verb), text(cardName)];
  if (targetName !== null) {
    segments.push(text(' a '), pokemonSeg(targetName));
  }
  return segments;
}

function effectDamageSegments(p: Payload): LogTextSegment[] {
  const targetName = stringOf(p, 'damagedCardName');
  const damage = numberOf(p, 'damage') ?? 0;
  const source = stringOf(p, 'damageSourceName') ?? 'un efecto';
  const segments: LogTextSegment[] = targetName ? [pokemonSeg(targetName)] : [text('Un Pokémon')];
  segments.push(text(' recibió '), damageSeg(`${damage} PS`), text(' de daño por '), text(source));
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
