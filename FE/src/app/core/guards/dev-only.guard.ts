import { inject } from '@angular/core';
import { CanMatchFn, Router } from '@angular/router';

import { environment } from '../../../environments/environment';

/** Keeps dev-only routes (e.g. /dev/ds playground) out of production builds. */
export const devOnlyGuard: CanMatchFn = () => {
  if (!environment.production) {
    return true;
  }
  return inject(Router).parseUrl('');
};
