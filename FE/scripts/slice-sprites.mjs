#!/usr/bin/env node
// FD-05 — Recorte de sub-sheets de player y NPCs desde `npc_overworld_full.png`.
//
// Layout REAL medido del sheet (corrige docs/frontend-assets-spec.md §4/§9):
//   - Frame: 16 × 24 px (no 16×16 como decía la spec original).
//   - Cada personaje ocupa UNA fila de 12 frames horizontales:
//       [down·A, down·B, down·C, up·A, up·B, up·C, left·A, left·B, left·C, right·A, right·B, right·C]
//   - 1 px de separación horizontal entre frames y 1 px vertical entre filas.
//   - Las 2 primeras filas son los personajes principales (Red/Leaf), por lo que
//     `player_sprites_full.png` queda como referencia histórica y no se usa.
//
// Salida (sub-sheets limpios sin gaps):
//   - Personajes con 12 frames → 48 × 96 (3 cols × 4 filas de 16×24).
//     Mapeo: row0=down, row1=up, row2=left, row3=right. Idle = frame central de cada fila (1/4/7/10).
//   - Enfermera (4 frames idle) → 64 × 24 (4 cols × 1 fila): down, up, left, right.
//
// Uso (desde FE/):
//   npm run sprites:slice:inspect          # medir el sheet fuente
//   npm run sprites:slice                  # generar los 8 sub-sheets
//   npm run sprites:slice -- --only player_male   # un personaje
//
// Verificación visual obligatoria post-recorte: ver FE/scripts/README.md y
// docs/frontend-assets-spec.md §9.6.

import sharp from 'sharp';
import { mkdir } from 'node:fs/promises';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const here = dirname(fileURLToPath(import.meta.url));
const FE = resolve(here, '..');
const SPRITES = `${FE}/public/assets/sprites`;
const SOURCE = `${SPRITES}/npcs/npc_overworld_full.png`;

const FRAME_W = 16;
const FRAME_H = 24;
const GAP_X = 1;
const GAP_Y = 1;
const ROW_STRIDE = FRAME_H + GAP_Y; // 25
const COL_STRIDE = FRAME_W + GAP_X; // 17
const ORIGIN_LEFT = 9;
const ORIGIN_TOP = 42;

// Chroma key por FRAME: el sheet mezcla zonas naranja/verde/blanco e incluso varía dentro
// de una misma fila (ej. enfermera: 3 frames naranja + 1 verde). Sampleamos el píxel (0,0)
// del frame extraído, que siempre cae en bg porque el sprite va centrado abajo.
const CHROMA_TOLERANCE = 8;

async function transparentize(buffer) {
  const { data, info } = await sharp(buffer)
    .ensureAlpha()
    .raw()
    .toBuffer({ resolveWithObject: true });
  const key = { r: data[0], g: data[1], b: data[2] };
  for (let i = 0; i < data.length; i += 4) {
    const dr = data[i] - key.r;
    const dg = data[i + 1] - key.g;
    const db = data[i + 2] - key.b;
    if (Math.abs(dr) <= CHROMA_TOLERANCE && Math.abs(dg) <= CHROMA_TOLERANCE && Math.abs(db) <= CHROMA_TOLERANCE) {
      data[i + 3] = 0;
    }
  }
  return sharp(data, { raw: { width: info.width, height: info.height, channels: 4 } })
    .png()
    .toBuffer();
}

// Cada personaje: fila en el sheet + folder de salida + (opcional) modo 'idle4' para la enfermera.
const TARGETS = [
  { name: 'player_male', row: 0, folder: 'player' },
  { name: 'player_female', row: 1, folder: 'player' },
  { name: 'profesor', row: 3, folder: 'npcs' },
  { name: 'npc_f2', row: 5, folder: 'npcs' }, // niña vestido verde
  { name: 'npc_m2', row: 7, folder: 'npcs' }, // chico gordito
  { name: 'npc_m1', row: 11, folder: 'npcs' }, // sr. explorador / guardaparque
  { name: 'enfermera', row: 12, folder: 'npcs', mode: 'idle4' },
  { name: 'npc_f1', row: 23, folder: 'npcs' }, // chica coleta
];

function frameRect(row, col) {
  return {
    left: ORIGIN_LEFT + col * COL_STRIDE,
    top: ORIGIN_TOP + row * ROW_STRIDE,
    width: FRAME_W,
    height: FRAME_H,
  };
}

async function extractFrame(row, col) {
  const raw = await sharp(SOURCE).extract(frameRect(row, col)).png().toBuffer();
  return transparentize(raw);
}

async function composeWalking(name, row, outFile) {
  // 12 frames → 48 × 96 (3 cols × 4 filas), orden: down(0,1,2) up(3,4,5) left(6,7,8) right(9,10,11).
  const frames = await Promise.all(
    Array.from({ length: 12 }, (_, k) => extractFrame(row, k)),
  );
  const composites = frames.map((buf, k) => ({
    input: buf,
    left: (k % 3) * FRAME_W,
    top: Math.floor(k / 3) * FRAME_H,
  }));
  await sharp({
    create: {
      width: FRAME_W * 3,
      height: FRAME_H * 4,
      channels: 4,
      background: { r: 0, g: 0, b: 0, alpha: 0 },
    },
  })
    .composite(composites)
    .png()
    .toFile(outFile);
}

async function composeIdle4(name, row, outFile) {
  // 4 frames idle → 64 × 24 (4 cols × 1 fila): down, up, left, right.
  // La enfermera tiene SOLO 4 frames consecutivos en su fila (uno por dirección).
  const idleCols = [0, 1, 2, 3];
  const frames = await Promise.all(idleCols.map((c) => extractFrame(row, c)));
  const composites = frames.map((buf, k) => ({
    input: buf,
    left: k * FRAME_W,
    top: 0,
  }));
  await sharp({
    create: {
      width: FRAME_W * 4,
      height: FRAME_H,
      channels: 4,
      background: { r: 0, g: 0, b: 0, alpha: 0 },
    },
  })
    .composite(composites)
    .png()
    .toFile(outFile);
}

async function inspect() {
  const meta = await sharp(SOURCE).metadata();
  console.log(
    `[npcs] ${SOURCE.replace(FE + '/', '')}\n` +
      `  dim: ${meta.width}×${meta.height}px\n` +
      `  origin: left=${ORIGIN_LEFT}, top=${ORIGIN_TOP}\n` +
      `  frame: ${FRAME_W}×${FRAME_H}  stride_x=${COL_STRIDE}  stride_y=${ROW_STRIDE}\n` +
      `  filas calculadas: ${TARGETS.map((t) => `${t.name}=${t.row}(top=${ORIGIN_TOP + t.row * ROW_STRIDE})`).join(', ')}\n`,
  );
}

async function extract(only) {
  const targets = only ? TARGETS.filter((t) => t.name === only) : TARGETS;
  if (targets.length === 0) {
    console.error(`Sin targets ${only ? `que coincidan con "${only}"` : 'definidos'}.`);
    process.exit(1);
  }
  console.log(`chroma key auto-detectado por frame (tolerancia ±${CHROMA_TOLERANCE}):`);
  for (const t of targets) {
    const out = `${SPRITES}/${t.folder}/${t.name}.png`;
    await mkdir(dirname(out), { recursive: true });
    if (t.mode === 'idle4') {
      await composeIdle4(t.name, t.row, out);
    } else {
      await composeWalking(t.name, t.row, out);
    }
    console.log(`  ✓ ${t.name.padEnd(15)} fila=${String(t.row).padStart(2)} → ${out.replace(FE + '/', '')}`);
  }
}

const args = process.argv.slice(2);
const mode = args.includes('--inspect') ? 'inspect' : 'extract';
const onlyIdx = args.indexOf('--only');
const only = onlyIdx >= 0 ? args[onlyIdx + 1] : null;

if (mode === 'inspect') {
  await inspect();
} else {
  await extract(only);
}
