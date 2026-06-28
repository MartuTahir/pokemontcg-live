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
  /**
   * Bouncing ▼ indicator rendered above this NPC in Phaser (#478).
   * `'once'` — disappears after first interaction (e.g. professor during onboarding).
   * `'always'` — persists for the lifetime of the scene (e.g. nurse, gym desk).
   */
  indicator?: 'once' | 'always';
  /**
   * localStorage key used to suppress the indicator after the first interaction.
   * Only meaningful when `indicator === 'once'`. If the key is already set, the
   * indicator is never created — so returning players don't see it again.
   */
  indicatorPersistKey?: string;
}

/** A non-NPC interactable over a Tiled rectangle object (e.g. an empty table). */
export interface ObjectInteractableSpec {
  /** Name of the rectangle object in the map's `objects` layer. */
  object: string;
  interact: (bridge: GameBridge) => void;
  /** Bouncing ▼ indicator rendered above this object in Phaser (#478). */
  indicator?: boolean;
  /** When true, the interaction triggers when the player steps on it instead of pressing E. */
  triggerOnStep?: boolean;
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
      'Oh... primera vez por acá. Un consejito:',
      '¡Nunca! Pero ¡NUNCA! toques las ppt del maestro pokemon Hernán',
    ],
  },
  cartel_caidos: {
    speaker: 'Cartel',
    lines: [
      'En este jardín descansan quienes se quedaron sin tokens... QEPD.',
      'El comando secreto para revivir es...',
      '¡Ups! Te quedaste sin tokens.',
    ],
    actions: [{ blockIndex: 1, label: 'REVIVIR' }],
  },
  cartel_museo: {
    speaker: 'Cartel del museo',
    lines: [
      'Acá está la casa del maestro Pokémon Hernán y el museo de sus patrones.',
      'Pero esto ya lo deberías saber...',
    ],
  },
};

/** Builds the sign interactables that open their easter-egg dialog. */
const signObjects = (): ObjectInteractableSpec[] =>
  Object.entries(SIGN_EGGS).map(([object, dialog]) => ({
    object,
    interact: (bridge) => bridge.openDialog(dialog),
  }));

/** Dialogs for Pewter doors that block entry — dissuade without hinting at missing features. */
const DOOR_DIALOGS: Record<string, DialogPayload> = {
  museo_door: {
    speaker: '',
    lines: ['El museo del Prof. Hernán. Adentro duermen los patrones de diseño que cambiaron el curso de los parciales.'],
  },
  santoro_house: {
    speaker: '',
    lines: ['Es la casa de Santoro. Debe andar con los parciales de MSI — mejor no interrumpir.'],
  },
  mart_door: {
    speaker: 'Cartel',
    lines: ['El dueño salió a cazar Pokémon. Volvé pronto.'],
  },
  home: {
    speaker: 'Mamá',
    lines: ['¿Volvés a casa tan pronto? ¡Tu aventura recién empieza!'],
  },
};

/** Builds the door interactables that show a dissuasion dialog. */
const doorObjects = (): ObjectInteractableSpec[] =>
  Object.entries(DOOR_DIALOGS).map(([object, dialog]) => ({
    object,
    interact: (bridge) => {
      const isInternalVoice = object === 'museo_door' || object === 'santoro_house';
      const speaker = isInternalVoice ? (bridge.username || '') : dialog.speaker;
      bridge.openDialog({
        ...dialog,
        speaker,
      });
    },
    triggerOnStep: true,
  }));

/** Pewter City — the professor greets the player and unlocks the Pokédex. */
export const PEWTER_NPCS: LocationNpcs = {
  npcs: [
    {
      object: 'npc_profesor',
      textureKey: 'profesor',
      facing: 'down',
      routine: idle,
      indicator: 'once',
      indicatorPersistKey: 'pewter_prof_dialog_seen',
      interact: (bridge) =>
        bridge.openDialog({
          ...PROFESOR_DIALOG,
          onClose: () => bridge.unlockPokedex(),
        }),
    },
  ],
  objects: [...signObjects(), ...doorObjects()],
};

/**
 * Nurse greeting (Centro Pokémon). Tono de voz GBA: voseo neutro, cálido,
 * sin vocativos genéricos. She opens the deck builder once the dialog closes.
 */
export const ENFERMERA_DIALOG = {
  speaker: 'Enfermera',
  lines: [
    '¡Bienvenido al Centro Pokémon!',
    'Acá podés armar nuevos mazos. ¿Empezamos?',
  ],
};

/** Centro Pokémon — the nurse greets the player, then opens the deck builder. */
export const CENTRO_NPCS: LocationNpcs = {
  npcs: [
    {
      object: 'npc_enfermera',
      textureKey: 'enfermera',
      facing: 'down',
      routine: idle,
      indicator: 'always',
      interact: (bridge) =>
        bridge.openDialog({
          ...ENFERMERA_DIALOG,
          onClose: () => bridge.openDeckBuilder(),
        }),
    },
  ],
  objects: [],
};

/**
 * Short greeting from the attendant at the lower Gym desk (FD-13 / #478).
 * Shown before browse matchmaking opens — tone of voice: warm, voseo neutro,
 * sin masculino genérico (docs/design-system.md § "Tono de voz").
 */
const GYM_ATTENDANT_DIALOG = {
  speaker: 'Asistente',
  lines: ['¿Una partida? ¡Que el mejor equipo gane!'],
};

/**
 * Gym / Trainer Fan Club — the attendant at the lower staffed table greets the
 * player then opens matchmaking to browse; the upper empty table opens it to
 * create a new one.
 */
export const GYM_NPCS: LocationNpcs = {
  npcs: [
    {
      object: 'mesa_npc',
      textureKey: 'npc_m2',
      facing: 'down',
      routine: idle,
      indicator: 'always',
      interact: (bridge) =>
        bridge.openDialog({
          ...GYM_ATTENDANT_DIALOG,
          onClose: () => bridge.openMatchmaking('browse'),
        }),
    },
  ],
  objects: [
    {
      object: 'mesa_vacia',
      indicator: true,
      interact: (bridge) => bridge.openMatchmaking('create'),
    },
  ],
};
