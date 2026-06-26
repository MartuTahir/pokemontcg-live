import type { ActionLogEntry } from '../board.models';
import {
  MATCH_EVENT_TYPES,
  type MatchEventType,
  isMatchEventType,
} from '../../domain/match-event';
import type { PlayerSlot } from '../../domain/match-state';

export interface NarratorContext {
  readonly myUsername: string;
  readonly opponentUsername: string;
  readonly youSlot: 1 | 2;
}

export interface NarratedLogEntry {
  readonly seq: number;
  readonly turnNumber: number;
  readonly eventType: string;
  readonly icon: string;
  readonly text: string;
}

const DEFAULT_ICON = '•';

const EVENT_ICONS: Record<MatchEventType, string> = {
  TURN_STARTED: '▸',
  ATTACK_RESOLVED: '⚔',
  CONDITION_APPLIED: '☣',
  KNOCKOUT: '✖',
  PRIZE_TAKEN: '★',
  MATCH_FINISHED: '🏁',
  COIN_FLIP_QUESTION: '◉',
  COIN_FLIP_RESOLVED: '◉',
  CHOOSE_STARTER_QUESTION: '?',
  SETUP_PLACEMENT_START: '⇩',
  MULLIGAN_DECLARED: '↺',
  MATCH_SETUP_COMPLETED: '✓',
};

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
  MATCH_SETUP_COMPLETED: 'Preparación lista',
};

type Payload = Record<string, unknown> & { type: MatchEventType };

export function narrate(entry: ActionLogEntry, ctx: NarratorContext): NarratedLogEntry {
  const parsed = tryParse(entry.payload);

  if (parsed === null || !isMatchEventType(parsed.type)) {
    return fallback(entry);
  }

  const payload = parsed as Payload;
  const icon = EVENT_ICONS[payload.type];
  const text = textFor(payload, entry, ctx);
  return { seq: entry.seq, turnNumber: entry.turnNumber, eventType: entry.eventType, icon, text };
}

function fallback(entry: ActionLogEntry): NarratedLogEntry {
  const known = isMatchEventTypeName(entry.eventType);
  const icon = known ? EVENT_ICONS[entry.eventType as MatchEventType] : DEFAULT_ICON;
  const text = known ? GENERIC_LABELS[entry.eventType as MatchEventType] : entry.eventType;
  return { seq: entry.seq, turnNumber: entry.turnNumber, eventType: entry.eventType, icon, text };
}

function tryParse(payload: string): { type?: unknown } | null {
  try {
    const value = JSON.parse(payload);
    return value && typeof value === 'object' ? (value as { type?: unknown }) : null;
  } catch {
    return null;
  }
}

function isMatchEventTypeName(name: string): name is MatchEventType {
  return (MATCH_EVENT_TYPES as readonly string[]).includes(name);
}

function textFor(p: Payload, entry: ActionLogEntry, ctx: NarratorContext): string {
  switch (p.type) {
    case 'TURN_STARTED':
      return `Empieza el turno ${entry.turnNumber}`;
    case 'ATTACK_RESOLVED': {
      const player = playerOf(p);
      if (player === null) return GENERIC_LABELS.ATTACK_RESOLVED;
      const defenderDamage = numberOf(p, 'defenderDamage') ?? 0;
      const selfDamage = numberOf(p, 'attackerSelfDamage') ?? 0;
      const verb = isYou(player, ctx) ? 'atacaste' : 'atacó';
      const base = `${actorFor(player, ctx)} ${verb} — ${defenderDamage} de daño al rival`;
      return selfDamage > 0 ? `${base} (+${selfDamage} a sí mismo)` : base;
    }
    case 'CONDITION_APPLIED':
      return 'Se aplicó una condición especial';
    case 'KNOCKOUT': {
      const player = playerOf(p);
      if (player === null) return GENERIC_LABELS.KNOCKOUT;
      const name = stringOf(p, 'knockedOutCardName');
      if (name) {
        const poss = isYou(player, ctx) ? 'Tu' : 'El';
        const suffix = isYou(player, ctx) ? '' : ' del rival';
        return `${poss} ${name}${suffix} fue debilitado`;
      }
      return `Un Pokémon de ${actorFor(player, ctx)} fue debilitado`;
    }
    case 'PRIZE_TAKEN': {
      const player = playerOf(p);
      const remaining = numberOf(p, 'prizesRemaining') ?? 0;
      if (player === null) return GENERIC_LABELS.PRIZE_TAKEN;
      const subject = isYou(player, ctx) ? 'Tomaste' : `${ctx.opponentUsername} tomó`;
      return `${subject} un premio (quedan ${remaining})`;
    }
    case 'MATCH_FINISHED':
      return 'Fin de la partida';
    case 'COIN_FLIP_QUESTION': {
      const player = playerOf(p);
      if (player === null) return GENERIC_LABELS.COIN_FLIP_QUESTION;
      return `${actorFor(player, ctx)} ${isYou(player, ctx) ? 'elegís' : 'elige'} cara o cruz`;
    }
    case 'COIN_FLIP_RESOLVED':
      return 'Sorteo resuelto';
    case 'CHOOSE_STARTER_QUESTION': {
      const player = playerOf(p);
      if (player === null) return GENERIC_LABELS.CHOOSE_STARTER_QUESTION;
      return `${actorFor(player, ctx)} ${isYou(player, ctx) ? 'decidís' : 'decide'} quién empieza`;
    }
    case 'SETUP_PLACEMENT_START':
      return 'Empieza la colocación de básicos';
    case 'MULLIGAN_DECLARED': {
      const player = playerOf(p);
      if (player === null) return GENERIC_LABELS.MULLIGAN_DECLARED;
      return `${actorFor(player, ctx)} declaró mulligan`;
    }
    case 'MATCH_SETUP_COMPLETED':
      return 'Preparación lista';
  }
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

function actorFor(player: PlayerSlot, ctx: NarratorContext): string {
  return isYou(player, ctx) ? 'Vos' : ctx.opponentUsername;
}

function playerToSlot(player: PlayerSlot): 1 | 2 {
  return player === 'ONE' ? 1 : 2;
}
