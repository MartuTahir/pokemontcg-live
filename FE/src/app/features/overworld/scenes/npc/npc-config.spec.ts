import { DialogPayload, GameBridge, MatchmakingMode } from '../../../../core/services/game-bridge';

import {
  CENTRO_NPCS,
  ENFERMERA_DIALOG,
  GYM_NPCS,
  PEWTER_NPCS,
  PROFESOR_DIALOG,
} from './npc-config';

interface BridgeRec {
  bridge: GameBridge;
  dialogs: DialogPayload[];
  deckBuilders: number;
  matchmakings: MatchmakingMode[];
  unlocks: number;
}

/**
 * GameBridge double recording the overlay/dialog calls the NPCs trigger.
 * Returns the live record itself (no spread) so counter mutations are visible.
 */
function fakeBridge(username: string | null = 'test_user'): BridgeRec {
  const rec: BridgeRec = {
    bridge: null as unknown as GameBridge,
    dialogs: [],
    deckBuilders: 0,
    matchmakings: [],
    unlocks: 0,
  };
  rec.bridge = {
    openDialog: (p: DialogPayload) => rec.dialogs.push(p),
    openDeckBuilder: () => (rec.deckBuilders += 1),
    openMatchmaking: (m: MatchmakingMode) => rec.matchmakings.push(m),
    unlockPokedex: () => (rec.unlocks += 1),
    username,
  } as unknown as GameBridge;
  return rec;
}

describe('NPC config (FD-13 wiring)', () => {
  it('anchors each NPC on the matching Tiled object name', () => {
    expect(PEWTER_NPCS.npcs[0].object).toBe('npc_profesor');
    expect(CENTRO_NPCS.npcs[0].object).toBe('npc_enfermera');
    expect(GYM_NPCS.npcs[0].object).toBe('mesa_npc');
    expect(GYM_NPCS.objects[0].object).toBe('mesa_vacia');
  });

  it('wires the Pewter signs to easter-egg dialogs', () => {
    const signs = PEWTER_NPCS.objects.filter((o) => o.object.startsWith('cartel_'));
    expect(signs.length).toBeGreaterThan(0);

    const rec = fakeBridge();
    signs.forEach((s) => s.interact(rec.bridge));

    expect(rec.dialogs.length).toBe(signs.length);
    // Every sign shows at least one line of flavour text.
    rec.dialogs.forEach((d) => expect(d.lines.join(' ').length).toBeGreaterThan(10));
  });

  it('wires cartel_caidos with the REVIVIR action before the token punchline', () => {
    const rec = fakeBridge();
    const sign = PEWTER_NPCS.objects.find((o) => o.object === 'cartel_caidos');

    sign?.interact(rec.bridge);

    expect(rec.dialogs[0].lines).toEqual([
      'En este jardín descansan quienes se quedaron sin tokens... QEPD.',
      'El comando secreto para revivir es...',
      '¡Ups! Te quedaste sin tokens.',
    ]);
    expect(rec.dialogs[0].actions).toEqual([{ blockIndex: 1, label: 'REVIVIR' }]);
  });

  it('the professor opens a dialog and unlocks the Pokédex on close', () => {
    const rec = fakeBridge();

    PEWTER_NPCS.npcs[0].interact(rec.bridge);

    expect(rec.dialogs.length).toBe(1);
    expect(rec.dialogs[0].speaker).toBe('Profesor');
    expect(rec.dialogs[0].lines.length).toBeGreaterThan(0);

    // The unlock is deferred to the dialog's onClose (the NPC owns the callback).
    expect(rec.unlocks).toBe(0);
    rec.dialogs[0].onClose?.();
    expect(rec.unlocks).toBe(1);
  });

  it('the nurse opens a dialog and opens the deck builder on close', () => {
    const rec = fakeBridge();
    CENTRO_NPCS.npcs[0].interact(rec.bridge);

    expect(rec.dialogs.length).toBe(1);
    expect(rec.dialogs[0].speaker).toBe('Enfermera');
    expect(rec.dialogs[0].lines.length).toBeGreaterThan(0);

    // The deck builder is deferred to onClose, same pattern as the professor.
    expect(rec.deckBuilders).toBe(0);
    rec.dialogs[0].onClose?.();
    expect(rec.deckBuilders).toBe(1);
  });

  it('keeps the nurse copy within the GBA tone (no emojis)', () => {
    const text = ENFERMERA_DIALOG.lines.join(' ');
    expect(/[\u{1F000}-\u{1FAFF}\u{2600}-\u{27BF}]/u.test(text)).toBeFalse();
  });

  it('the staffed table shows a dialog then browses matches on close; the empty table creates one', () => {
    const rec = fakeBridge();

    // The attendant opens a dialog first; matchmaking fires on onClose.
    GYM_NPCS.npcs[0].interact(rec.bridge);
    expect(rec.dialogs.length).toBe(1);
    expect(rec.dialogs[0].speaker).toBe('Asistente');
    expect(rec.dialogs[0].lines.length).toBe(1);
    expect(rec.matchmakings).toEqual([]);
    rec.dialogs[0].onClose?.();
    expect(rec.matchmakings).toEqual(['browse']);

    GYM_NPCS.objects[0].interact(rec.bridge);
    expect(rec.matchmakings).toEqual(['browse', 'create']);
  });

  it('wires each blocked door to a dissuasion dialog', () => {
    const doors = PEWTER_NPCS.objects.filter(
      (o) => ['museo_door', 'santoro_house', 'mart_door', 'home'].includes(o.object),
    );
    expect(doors.length).toBe(4);

    // Verify all doors are step-triggered
    doors.forEach((d) => expect(d.triggerOnStep).toBeTrue());

    const rec = fakeBridge('Red');
    doors.forEach((d) => d.interact(rec.bridge));

    expect(rec.dialogs.length).toBe(4);
    rec.dialogs.forEach((d) => expect(d.lines.join(' ').length).toBeGreaterThan(10));

    // Dynamic speaker for internal voice (museo and santoro) should be the username
    const museoDialog = rec.dialogs.find((d) => d.lines[0].includes('museum') || d.lines[0].includes('museo') || d.lines[0].includes('Hernán'));
    const santoroDialog = rec.dialogs.find((d) => d.lines[0].includes('Santoro'));
    const martDialog = rec.dialogs.find((d) => d.lines[0].includes('cazar'));
    const homeDialog = rec.dialogs.find((d) => d.lines[0].includes('aventura'));

    expect(museoDialog).toBeDefined();
    expect(museoDialog!.speaker).toBe('Red');

    expect(santoroDialog).toBeDefined();
    expect(santoroDialog!.speaker).toBe('Red');

    expect(martDialog).toBeDefined();
    expect(martDialog!.speaker).toBe('Cartel');

    expect(homeDialog).toBeDefined();
    expect(homeDialog!.speaker).toBe('Mamá');
  });

  it('keeps the professor copy within the GBA tone (no emojis)', () => {
    const text = PROFESOR_DIALOG.lines.join(' ');
    expect(/[\u{1F000}-\u{1FAFF}\u{2600}-\u{27BF}]/u.test(text)).toBeFalse();
  });
});
