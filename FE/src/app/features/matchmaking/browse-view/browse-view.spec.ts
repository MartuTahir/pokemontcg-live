import { ComponentFixture, TestBed, fakeAsync, tick } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { Subject, of, throwError } from 'rxjs';

import { MatchService } from '../../../core/services/match.service';
import type { OpenMatch } from '../../../shared/models/match.model';

import { BrowseView } from './browse-view';

describe('BrowseView (FD-21)', () => {
  let fixture: ComponentFixture<BrowseView>;

  const sample: readonly OpenMatch[] = [
    { id: 1, creatorUsername: 'Ana', deckId: 10, deckName: 'Burn', createdAt: '' },
    { id: 2, creatorUsername: 'Leo', deckId: 11, deckName: 'Tank', createdAt: '' },
  ];

  function mockMatches(matches: readonly OpenMatch[]): jasmine.SpyObj<MatchService> {
    const spy = jasmine.createSpyObj<MatchService>('MatchService', ['listOpen']);
    spy.listOpen.and.returnValue(of([...matches]));
    return spy;
  }

  function mountWith(spy: jasmine.SpyObj<MatchService>): void {
    TestBed.configureTestingModule({
      imports: [BrowseView],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: MatchService, useValue: spy },
      ],
    });
    fixture = TestBed.createComponent(BrowseView);
    fixture.detectChanges();
  }

  function el(testId: string): HTMLElement | null {
    return fixture.nativeElement.querySelector(`[data-testid="${testId}"]`);
  }

  it('muestra un loading inicial mientras llega la primera respuesta', () => {
    const spy = jasmine.createSpyObj<MatchService>('MatchService', ['listOpen']);
    const stream = new Subject<OpenMatch[]>();
    spy.listOpen.and.returnValue(stream.asObservable());

    mountWith(spy);

    expect(el('browse-loading')).not.toBeNull();
  });

  it('renderiza una fila por mesa abierta cuando hay datos', fakeAsync(() => {
    mountWith(mockMatches(sample));
    tick();
    fixture.detectChanges();

    expect(el('browse-list')).not.toBeNull();
    expect(el('browse-row-1')).not.toBeNull();
    expect(el('browse-row-2')).not.toBeNull();
    expect(el('browse-row-1')!.textContent).toContain('Ana');
    expect(el('browse-row-2')!.textContent).toContain('Leo');
  }));

  it('emite requestJoin con el id de la mesa al apretar UNIRSE', fakeAsync(() => {
    mountWith(mockMatches(sample));
    tick();
    fixture.detectChanges();
    const spy = jasmine.createSpy('requestJoin');
    fixture.componentInstance.requestJoin.subscribe(spy);

    el('browse-join-1')!.querySelector('button')!.click();

    expect(spy).toHaveBeenCalledOnceWith(1);
  }));

  it('muestra empty state con CTA cuando la lista viene vacía', fakeAsync(() => {
    mountWith(mockMatches([]));
    tick();
    fixture.detectChanges();

    expect(el('browse-empty')).not.toBeNull();
    expect(el('browse-list')).toBeNull();
  }));

  it('emite requestCreate al apretar el CTA del empty state', fakeAsync(() => {
    mountWith(mockMatches([]));
    tick();
    fixture.detectChanges();
    const spy = jasmine.createSpy('requestCreate');
    fixture.componentInstance.requestCreate.subscribe(spy);

    el('browse-cta-create')!.querySelector('button')!.click();

    expect(spy).toHaveBeenCalledTimes(1);
  }));

  it('emite back al apretar ATRÁS', fakeAsync(() => {
    mountWith(mockMatches(sample));
    tick();
    fixture.detectChanges();
    const spy = jasmine.createSpy('back');
    fixture.componentInstance.back.subscribe(spy);

    el('browse-back')!.querySelector('button')!.click();

    expect(spy).toHaveBeenCalledTimes(1);
  }));

  it('muestra estado de error si el polling falla', fakeAsync(() => {
    const spy = jasmine.createSpyObj<MatchService>('MatchService', ['listOpen']);
    spy.listOpen.and.returnValue(throwError(() => new Error('network')));

    mountWith(spy);
    tick();
    fixture.detectChanges();

    expect(el('browse-error')).not.toBeNull();
  }));
});
