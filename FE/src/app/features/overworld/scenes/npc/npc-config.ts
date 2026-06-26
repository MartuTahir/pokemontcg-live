import { DialogPayload, GameBridge } from '../../../../core/services/game-bridge';
import { Direction } from '../player/direction';

import { NpcContext } from './npc-context';
import { IdleStrategy, NpcRoutineStrategy } from './npc-routine';

/**
 * Declarative NPC + interactable wiring per location (FD-13).
 *
 * The Tiled maps mark NPC spots as named objects with no custom properties, so
 * which sprite, routine and interaction each one gets is decided here, keyed by
 * the object's name. The {@link LocationScene} reads this, looks the object up in
 * the map and spawns the NPC at that tile — no per-scene code, the same way the
 * `exits` table drives teleports.
 */

/** A sprite NPC anchored on a single Tiled point object. */
export interface NpcSpec {
  /** Name of the point object in the map's `objects` layer. */
  object: string;
  /** Preloaded actor sheet key (loaded globally at boot, FD-10). */
  textureKey: string;
  /** Direction the NPC faces at rest. */
  facing: Direction;
  /** Routine bound to the placed NPC (Strategy — defaults to standing still). */
  routine: (ctx: NpcContext) => NpcRoutineStrategy;
  /** What pressing `interact` while facing this NPC does. */
  interact: (bridge: GameBridge) => void;
}

/** A non-NPC interactable over a Tiled rectangle object (e.g. an empty table). */
export interface ObjectInteractableSpec {
  /** Name of the rectangle object in the map's `objects` layer. */
  object: string;
  interact: (bridge: GameBridge) => void;
}

/** Everything FD-13 adds to one location. */
export interface LocationNpcs {
  readonly npcs: readonly NpcSpec[];
  readonly objects: readonly ObjectInteractableSpec[];
}

/** Convenience: a standing-still routine, the default for greeter NPCs. */
const idle = (): NpcRoutineStrategy => new IdleStrategy();

/**
 * Professor intro (Pewter). Warm mentor voice per docs/design-system.md "Tono de
 * voz": voseo neutro, sin vocativos genéricos, exclamaciones puntuales. He hands
 * the Pokédex over on close — the NPC owns the callback, FD-16 only fires it.
 */
export const PROFESOR_DIALOG = {
  speaker: 'Profesor',
  lines: [
    '¡Hola! Soy el Profesor. Te estaba esperando.',
    'Toda gran aventura arranca conociendo a los Pokémon. Esta Pokédex es tuya: con ella vas a estudiar cada carta del set.',
    'El primer paso es armar tu equipo. Pasá por el Centro Pokémon y la enfermera te ayuda a crear tu mazo.',
    'Cuando lo tengas listo, andá al Gym: ahí vas a poder buscar rival y entrar en combate.',
    '¡Mucha suerte! Nos vemos en la aventura.',
  ],
};

/**
 * Easter eggs on the Pewter signs — a joke/fact about a Pokémon that lives in
 * the loaded xy1 set, so it always matches a real card. Keyed by the Tiled
 * sign object's name. Tono de voz GBA (docs/design-system.md): voseo, cálido,
 * sin emojis.
 */
const SIGN_EGGS: Record<string, DialogPayload> = {
  cartel_spawn: {
    speaker: 'Cartel',
    lines: [
      'Oh eres nuevo por aqui, un consejito...',
      'NUNCA! PERO NUNCA, TOQUES LAS PPT DEL MAESTRO POKEMON!!',
    ],
  },
  cartel_caidos: {
    speaker: 'Cartel',
    lines: [
      'En este jardin estan las tumbas de aquellos guerreros que se le acabaron los tokens... QEPD.',
      'El comando secreto para revivirlos es...',
      'Ups! te has quedado sin tokens',
    ],
    actions: [{ blockIndex: 1, label: 'REVIVIR' }],
  },
  cartel_museo: {
    speaker: 'Cartel del museo',
    lines: [
      'Aqui esta la casa de el Maestro pokemon Hernan y el museo de sus patrones ',
      'Pero esto ya lo deberias de saber...',
    ],
  },
};

/** Builds the sign interactables that open their easter-egg dialog. */
const signObjects = (): ObjectInteractableSpec[] =>
  Object.entries(SIGN_EGGS).map(([object, dialog]) => ({
    object,
    interact: (bridge) => bridge.openDialog(dialog),
  }));

/** Pewter City — the professor greets the player and unlocks the Pokédex. */
export const PEWTER_NPCS: LocationNpcs = {
  npcs: [
    {
      object: 'npc_profesor',
      textureKey: 'profesor',
      facing: 'down',
      routine: idle,
      interact: (bridge) =>
        bridge.openDialog({
          ...PROFESOR_DIALOG,
          onClose: () => bridge.unlockPokedex(),
        }),
    },
  ],
  objects: signObjects(),
};

/** Centro Pokémon — the nurse opens the deck builder. */
export const CENTRO_NPCS: LocationNpcs = {
  npcs: [
    {
      object: 'npc_enfermera',
      textureKey: 'enfermera',
      facing: 'down',
      routine: idle,
      interact: (bridge) => bridge.openDeckBuilder(),
    },
  ],
  objects: [],
};

/**
 * Gym / Trainer Fan Club — the attendant at the staffed table opens matchmaking
 * to browse open tables; the empty table opens it to create a new one.
 */
export const GYM_NPCS: LocationNpcs = {
  npcs: [
    {
      object: 'mesa_npc',
      textureKey: 'npc_m2',
      facing: 'down',
      routine: idle,
      interact: (bridge) => bridge.openMatchmaking('browse'),
    },
  ],
  objects: [
    {
      object: 'mesa_vacia',
      interact: (bridge) => bridge.openMatchmaking('create'),
    },
  ],
};
