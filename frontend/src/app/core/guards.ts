import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService, homeFor } from './auth.service';
import { Role } from './models';

/** Only logged-in users with one of the given roles; others go to /login or to their own home page. */
export const roleGuard = (...roles: Role[]): CanActivateFn => () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  const u = auth.user();
  if (!u) return router.createUrlTree(['/login']);
  return roles.includes(u.role) ? true : router.createUrlTree([homeFor(u.role)]);
};

/** Login / register are for guests: a logged-in user is sent home. */
export const guestGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const u = auth.user();
  return u ? inject(Router).createUrlTree([homeFor(u.role)]) : true;
};
