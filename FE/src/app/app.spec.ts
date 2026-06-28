import { provideHttpClient } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { App } from './app';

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

  // El mount de <gba-toast> se movió al tablero del match (#402) para que la
  // cola de toasts respete el layout pedido por diseño (al lado de los botones
  // Terminar turno / Rendirse). Hoy el servicio solo lo consume el flujo de
  // match, así que el shell global ya no necesita renderizarlo.
  it('NO monta <gba-toast> en el shell global (vive en match-board)', () => {
    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('gba-toast')).toBeNull();
  });
});
