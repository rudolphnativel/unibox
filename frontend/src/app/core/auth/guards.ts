import { inject } from '@angular/core';
import { CanMatchFn, Router } from '@angular/router';
import { Session } from './session';

export const authGuard: CanMatchFn = (_route, segments) => {
  if (inject(Session).authenticated()) {
    return true;
  }
  const returnUrl = '/' + segments.map((segment) => segment.path).join('/');
  return inject(Router).createUrlTree(['/login'], { queryParams: { returnUrl } });
};

export const guestGuard: CanMatchFn = () =>
  !inject(Session).authenticated() || inject(Router).createUrlTree(['/inbox']);
