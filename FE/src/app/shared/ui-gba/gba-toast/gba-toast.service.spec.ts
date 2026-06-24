import { fakeAsync, tick } from '@angular/core/testing';

import { GbaToastService } from './gba-toast.service';

describe('GbaToastService (MB-07)', () => {
  let service: GbaToastService;

  beforeEach(() => {
    service = new GbaToastService();
  });

  it('encola un toast con tipo info por defecto', () => {
    service.show('Hola');
    const toasts = service.toasts();
    expect(toasts.length).toBe(1);
    expect(toasts[0].type).toBe('info');
    expect(toasts[0].message).toBe('Hola');
  });

  it('auto-descarta tras la duración por defecto', fakeAsync(() => {
    service.show('temporal');
    expect(service.toasts().length).toBe(1);
    tick(GbaToastService.DEFAULT_DURATION_MS);
    expect(service.toasts().length).toBe(0);
  }));

  it('no auto-descarta cuando la duración es 0', fakeAsync(() => {
    service.show('persistente', 'error', 0);
    tick(10_000);
    expect(service.toasts().length).toBe(1);
  }));

  it('mantiene como mucho MAX_VISIBLE descartando el más viejo', () => {
    const first = service.show('1', 'info', 0);
    service.show('2', 'info', 0);
    service.show('3', 'info', 0);
    service.show('4', 'info', 0);

    expect(service.toasts().length).toBe(GbaToastService.MAX_VISIBLE);
    expect(service.toasts().map((t) => t.id)).not.toContain(first);
    expect(service.toasts().map((t) => t.message)).toEqual(['2', '3', '4']);
  });

  it('dismiss elimina el toast por id', () => {
    const id = service.show('borrame', 'warning', 0);
    service.dismiss(id);
    expect(service.toasts().length).toBe(0);
  });

  it('dismiss de un id inexistente es no-op', () => {
    service.show('a', 'info', 0);
    service.dismiss(999);
    expect(service.toasts().length).toBe(1);
  });

  it('clear vacía el stack y cancela los timers pendientes', fakeAsync(() => {
    service.show('a');
    service.show('b');
    service.clear();
    expect(service.toasts().length).toBe(0);
    tick(GbaToastService.DEFAULT_DURATION_MS);
    expect(service.toasts().length).toBe(0);
  }));

  it('descartar por overflow cancela el timer del toast viejo', fakeAsync(() => {
    service.show('viejo'); // duración default; será descartado por overflow
    service.show('b', 'info', 0);
    service.show('c', 'info', 0);
    service.show('d', 'info', 0); // overflow → tira 'viejo' y limpia su timer

    expect(service.toasts().map((t) => t.message)).toEqual(['b', 'c', 'd']);
    tick(GbaToastService.DEFAULT_DURATION_MS);
    expect(service.toasts().map((t) => t.message)).toEqual(['b', 'c', 'd']);
  }));
});
