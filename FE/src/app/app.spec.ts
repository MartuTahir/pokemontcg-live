import { provideHttpClient } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { App } from './app';
import { GbaToastService } from './shared/ui-gba/gba-toast/gba-toast.service';

describe('App', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter([]), provideHttpClient()]
    }).compileComponents();
  });

  it('should create the app', () => {
    const fixture = TestBed.createComponent(App);
    const app = fixture.componentInstance;
    expect(app).toBeTruthy();
  });

  it('monta <gba-toast> en el shell global para que las notificaciones sean visibles desde cualquier ruta (#336)', () => {
    const fixture = TestBed.createComponent(App);
    const toasts = TestBed.inject(GbaToastService);
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('gba-toast'))
      .withContext('el container <gba-toast> debe vivir en el shell, no en una feature')
      .not.toBeNull();

    toasts.show('acción inválida', 'error', 0);
    fixture.detectChanges();

    const rendered = fixture.nativeElement.querySelector(
      '[data-testid="gba-toast"]',
    ) as HTMLElement | null;
    expect(rendered).not.toBeNull();
    expect(rendered?.getAttribute('data-type')).toBe('error');
    expect(rendered?.textContent).toContain('acción inválida');

    toasts.clear();
  });
});
