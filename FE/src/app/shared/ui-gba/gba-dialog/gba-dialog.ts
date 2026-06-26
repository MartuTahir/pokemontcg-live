import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  HostListener,
  computed,
  effect,
  inject,
  input,
  signal,
} from '@angular/core';

import { DialogPayload, GameBridge } from '../../../core/services/game-bridge';
import { GbaBox } from '../gba-box/gba-box';
import { GbaButton } from '../gba-button/gba-button';

/**
 * GBA NPC dialog box (FD-16). Renders the FireRed/LeafGreen message box with a
 * typewriter effect, an optional per-character blip and a blinking `ESPACIO ▸`
 * advance indicator. It NEVER appears on its own — it mirrors the bridge's
 * `dialog` signal, so the only way to show it is `GameBridge.openDialog(...)`.
 *
 * Multi-block: `payload.lines` is an array; each line is typed independently and
 * advanced one at a time. Input is paused game-side automatically while open
 * (the bridge's `inputEnabled` goes false whenever `dialog` is non-null).
 * See docs/design-system.md and frontend-design-plan.md §6 (FD-16).
 */
@Component({
  selector: 'gba-dialog',
  imports: [GbaBox, GbaButton],
  templateUrl: './gba-dialog.html',
  styleUrl: './gba-dialog.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class GbaDialog {
  private readonly bridge = inject(GameBridge);

  /** Typewriter speed, ms per character (design-system: ~22ms). */
  readonly charDelayMs = input(22);

  /** Active payload, mirrored from the bridge. `null` → nothing is shown. */
  readonly payload = this.bridge.dialog;

  /** Index of the block (line) currently on screen. */
  private readonly blockIndex = signal(0);
  /** Characters revealed so far in the current block (typewriter cursor). */
  private readonly visibleCount = signal(0);

  /** Full text of the current block. */
  readonly currentBlock = computed(
    () => this.payload()?.lines[this.blockIndex()] ?? '',
  );
  /** Visible slice of the current block (grows as the typewriter runs). */
  readonly visibleText = computed(() =>
    this.currentBlock().slice(0, this.visibleCount()),
  );
  /** Whether the whole current block is already on screen. */
  readonly blockDone = computed(
    () => this.visibleCount() >= this.currentBlock().length,
  );
  /** Optional button action attached to the current dialog block. */
  readonly currentAction = computed(
    () =>
      this.payload()?.actions?.find(
        (action) => action.blockIndex === this.blockIndex(),
      ) ?? null,
  );

  /** Plays one short blip every Nth character (throttled per the issue). */
  private static readonly BLIP_EVERY = 3;

  private timer: ReturnType<typeof setInterval> | null = null;
  private audioCtx: AudioContext | null = null;
  /** The payload we last started typing — used to detect a fresh openDialog. */
  private startedPayload: DialogPayload | null = null;

  constructor() {
    // Start typing whenever the bridge hands us a new payload, stop on close.
    // We only READ `payload()` here and WRITE unrelated signals, so no loop.
    effect(() => {
      const next = this.payload();
      if (next === this.startedPayload) {
        return;
      }
      this.startedPayload = next;
      this.stopTimer();
      this.blockIndex.set(0);
      if (next) {
        this.startTyping();
      }
    });

    inject(DestroyRef).onDestroy(() => this.stopTimer());
  }

  // --- Keyboard / touch input ------------------------------------------------

  /** Space / Enter / `A` advance the dialog (FD-04). */
  @HostListener('document:keydown.space', ['$event'])
  @HostListener('document:keydown.enter', ['$event'])
  @HostListener('document:keydown.a', ['$event'])
  onAdvanceKey(event: Event): void {
    if (!this.payload()) {
      return;
    }
    event.preventDefault();
    this.advance();
  }

  /** ESC skips to the end of the current block (H7 efficiency). */
  @HostListener('document:keydown.escape')
  onEscape(): void {
    this.skipToEnd();
  }

  /** Pointer/touch advance. A visible action block must be advanced by its button. */
  onDialogClick(): void {
    if (this.currentAction() && this.blockDone()) {
      return;
    }
    this.advance();
  }

  /**
   * Advance: if the block is still printing, complete it; if it is done, move to
   * the next block, or close on the last one.
   */
  advance(): void {
    const payload = this.payload();
    if (!payload) {
      return;
    }
    if (!this.blockDone()) {
      this.completeBlock();
      return;
    }
    if (this.blockIndex() < payload.lines.length - 1) {
      this.blockIndex.update((i) => i + 1);
      this.startTyping();
    } else {
      this.close();
    }
  }

  /** Reveal the rest of the current block at once (ESC / tap while printing). */
  skipToEnd(): void {
    if (!this.payload() || this.blockDone()) {
      return;
    }
    this.completeBlock();
  }

  /** Button action: currently actions are explicit advances with custom copy. */
  activateAction(): void {
    if (!this.payload() || !this.blockDone()) {
      return;
    }
    this.advance();
  }

  // --- Internals -------------------------------------------------------------

  private startTyping(): void {
    this.stopTimer();
    this.visibleCount.set(0);
    // setInterval (not `await sleep`) so the UI never freezes while printing.
    this.timer = setInterval(() => {
      const total = this.currentBlock().length;
      const shown = this.visibleCount() + 1;
      this.visibleCount.set(shown);
      if (shown % GbaDialog.BLIP_EVERY === 0) {
        this.playBlip();
      }
      if (shown >= total) {
        this.stopTimer();
      }
    }, this.charDelayMs());
  }

  private completeBlock(): void {
    this.stopTimer();
    this.visibleCount.set(this.currentBlock().length);
  }

  private close(): void {
    // Capture the callback BEFORE closing — closeDialog() nulls the payload.
    const onClose = this.payload()?.onClose;
    this.stopTimer();
    this.bridge.closeDialog();
    onClose?.();
  }

  private stopTimer(): void {
    if (this.timer !== null) {
      clearInterval(this.timer);
      this.timer = null;
    }
  }

  /** Short square-wave blip. Silent fallback if audio is unavailable/blocked. */
  private playBlip(): void {
    try {
      const Ctor =
        window.AudioContext ??
        (window as unknown as { webkitAudioContext?: typeof AudioContext })
          .webkitAudioContext;
      if (!Ctor) {
        return;
      }
      this.audioCtx ??= new Ctor();
      const ctx = this.audioCtx;
      if (ctx.state === 'suspended') {
        void ctx.resume().catch(() => undefined);
      }
      const osc = ctx.createOscillator();
      const gain = ctx.createGain();
      osc.type = 'square';
      osc.frequency.value = 660;
      gain.gain.value = 0.02;
      osc.connect(gain).connect(ctx.destination);
      const now = ctx.currentTime;
      osc.start(now);
      osc.stop(now + 0.02);
    } catch {
      // Browser blocked audio (no user gesture) or unsupported — stay silent.
    }
  }
}
