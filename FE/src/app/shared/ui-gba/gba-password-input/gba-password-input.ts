import {
  ChangeDetectionStrategy,
  ChangeDetectorRef,
  Component,
  forwardRef,
  inject,
  input,
  signal,
} from '@angular/core';
import { ControlValueAccessor, NG_VALUE_ACCESSOR } from '@angular/forms';

/**
 * Campo de contraseña reutilizable del design system GBA.
 *
 * Implementa ControlValueAccessor — se usa con `formControlName` o
 * `[formControl]` sin necesidad de código extra en el padre.
 * Cada instancia tiene su propio toggle independiente (👁 / 🙈).
 * Touch target del botón ≥ 44px (H7). Ver docs/design-system.md.
 */
@Component({
  selector: 'gba-password-input',
  imports: [],
  templateUrl: './gba-password-input.html',
  styleUrl: './gba-password-input.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
  providers: [
    {
      provide: NG_VALUE_ACCESSOR,
      useExisting: forwardRef(() => GbaPasswordInput),
      multi: true,
    },
  ],
})
export class GbaPasswordInput implements ControlValueAccessor {
  private readonly cdr = inject(ChangeDetectorRef);

  readonly inputId = input<string>('');
  readonly autocomplete = input<string>('current-password');
  readonly placeholder = input<string>('');
  readonly invalid = input(false);
  readonly ariaDescribedBy = input<string | undefined>(undefined);
  readonly testId = input<string>('password-input');

  protected readonly showPassword = signal(false);
  protected value = '';
  protected isDisabled = false;

  // eslint-disable-next-line @typescript-eslint/no-empty-function
  private _onChange: (value: string) => void = () => {};
  // eslint-disable-next-line @typescript-eslint/no-empty-function
  private _onTouched: () => void = () => {};

  writeValue(value: string): void {
    this.value = value ?? '';
    this.cdr.markForCheck();
  }

  registerOnChange(fn: (value: string) => void): void {
    this._onChange = fn;
  }

  registerOnTouched(fn: () => void): void {
    this._onTouched = fn;
  }

  setDisabledState(isDisabled: boolean): void {
    this.isDisabled = isDisabled;
    this.cdr.markForCheck();
  }

  protected toggleVisibility(): void {
    this.showPassword.update((v) => !v);
  }

  protected onInput(event: Event): void {
    const value = (event.target as HTMLInputElement).value;
    this.value = value;
    this._onChange(value);
  }

  protected onBlur(): void {
    this._onTouched();
  }
}
