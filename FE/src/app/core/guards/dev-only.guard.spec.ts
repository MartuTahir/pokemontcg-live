import { TestBed } from '@angular/core/testing';
import { Router, UrlTree, provideRouter } from '@angular/router';

import { devOnlyGuard } from './dev-only.guard';
import { environment } from '../../../environments/environment';

describe('devOnlyGuard', () => {
  let original: boolean;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideRouter([])] });
    original = environment.production;
  });

  afterEach(() => {
    environment.production = original;
  });

  function run(): boolean | UrlTree {
    return TestBed.runInInjectionContext(
      () => devOnlyGuard({} as never, []),
    ) as boolean | UrlTree;
  }

  it('permite la ruta fuera de producción', () => {
    environment.production = false;
    expect(run()).toBeTrue();
  });

  it('redirige a la raíz en producción', () => {
    environment.production = true;

    const result = run();

    expect(result instanceof UrlTree).toBeTrue();
    expect(TestBed.inject(Router).serializeUrl(result as UrlTree)).toBe('/');
  });
});
