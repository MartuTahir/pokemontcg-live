import {
  AfterViewInit,
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  NgZone,
  OnDestroy,
  inject,
  viewChild,
} from '@angular/core';
import * as Phaser from 'phaser';

import { INPUT_STRATEGY } from '../../../core/input/input-strategy.token';
import { DeckService } from '../../../core/services/deck.service';
import { GameBridge } from '../../../core/services/game-bridge';
import { BootScene } from '../scenes/boot.scene';
import { CentroScene } from '../scenes/centro.scene';
import { GymScene } from '../scenes/gym.scene';
import { PewterScene } from '../scenes/pewter.scene';
import { PhaserGameFactory } from './phaser-game.factory';

/**
 * Logical base resolution of the overworld canvas (issue #230 / FD-01).
 *
 * 320×240 (4:3) was chosen over GBA-native 240×160 for multi-device fit and
 * HUD/dialog headroom. Both axes are multiples of the 16px GBA tile (320/16=20,
 * 240/16=15), so tilemaps stay exact and GBA sprites render pixel-perfect. The
 * Scale Manager (FIT) upscales this canvas to any viewport while preserving the
 * aspect ratio — sprites are never distorted; the leftover axis is letterboxed.
 */
const BASE_WIDTH = 320;
const BASE_HEIGHT = 240;

/**
 * GameHost (#230 / FD-01) — the bridge between Angular and Phaser 3.
 *
 * It mounts the Phaser canvas into a `<div>`, configures the Scale Manager and
 * tears the game down on destroy. It is the foundational overworld piece that
 * FD-03 (GameBridge), FD-04 (input) and FD-10 (BootScene) build on, so it
 * deliberately does the minimum: NO input listeners (FD-04), NO asset loading
 * (FD-10), and NO Angular rendering inside the canvas (hard rule 5).
 */
@Component({
  selector: 'app-game-host',
  templateUrl: './game-host.html',
  styleUrl: './game-host.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class GameHost implements AfterViewInit, OnDestroy {
  private readonly zone = inject(NgZone);
  private readonly gameFactory = inject(PhaserGameFactory);

  // Angular singletons the Phaser scenes consume. The scenes run OUTSIDE
  // Angular, so they can't inject these — GameHost is the only Angular-aware
  // seam, so it injects them here and hands them to Phaser via the registry.
  private readonly input = inject(INPUT_STRATEGY);
  private readonly bridge = inject(GameBridge);
  private readonly decks = inject(DeckService);

  /** The `<div>` Phaser injects its `<canvas>` into. */
  private readonly host = viewChild.required<ElementRef<HTMLDivElement>>('host');

  private game?: Phaser.Game;

  ngAfterViewInit(): void {
    // Phaser drives a ~60fps render loop. Created inside Angular's zone, every
    // frame would trigger change detection and melt the app. Booting the game
    // OUTSIDE the zone is the whole reason GameHost exists as an isolated seam.
    // (Created in ngAfterViewInit, not ngOnInit, because the parent <div> must
    // already be in the DOM for Phaser to attach the canvas to it.)
    this.zone.runOutsideAngular(() => {
      this.game = this.gameFactory.create({
        type: Phaser.AUTO,
        parent: this.host().nativeElement,
        width: BASE_WIDTH,
        height: BASE_HEIGHT,
        pixelArt: true,
        roundPixels: true,
        scale: {
          mode: Phaser.Scale.FIT,
          autoCenter: Phaser.Scale.CENTER_BOTH,
        },
        // preBoot runs before any scene boots, so the input/dialog seams are on
        // the registry by the time PewterScene.create() reads them (FD-12).
        callbacks: {
          preBoot: (game) => {
            game.registry.set('input', this.input);
            game.registry.set('bridge', this.bridge);
            game.registry.set('decks', this.decks);
          },
        },
        // BootScene preloads + hands off to the first location scene (FD-10).
        // Only the first scene auto-starts; Pewter/Centro/Gym stay dormant until
        // a teleport (FD-14) starts them, lazily preloading their assets then.
        scene: [BootScene, PewterScene, CentroScene, GymScene],
      });

      window.addEventListener('resize', this.onResize);
    });
  }

  ngOnDestroy(): void {
    window.removeEventListener('resize', this.onResize);
    // destroy(removeCanvas=true): frees the WebGL context, textures and the
    // <canvas> node. Without it, every visit to /overworld leaks GPU memory and
    // listeners. (issue #230 DoD: mounts and destroys without leaking).
    this.game?.destroy(true, false);
    this.game = undefined;
  }

  // Arrow property so add/removeEventListener share the SAME reference — that
  // is what lets ngOnDestroy actually remove the listener (no leak).
  private readonly onResize = (): void => {
    this.game?.scale.refresh();
  };
}
