import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { lireSession } from './session.storage';

export const roleGuard = (roles: string[]): CanActivateFn => () => {
  const router = inject(Router);
  const session = lireSession();
  if (!session) {
    return router.createUrlTree(['/login']);
  }
  return roles.includes(session.role) ? true : router.createUrlTree(['/login']);
};
