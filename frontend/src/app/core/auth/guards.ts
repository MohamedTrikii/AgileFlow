import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { map } from 'rxjs';
import { AccessRule } from './access';
import { AccessService } from './access.service';
import { AuthService } from './auth.service';

/** The layout needs a valid session; otherwise sign in, then come back to the page asked for (US-06). */
export const authGuard: CanActivateFn = (_route, state) => {
  const auth = inject(AuthService);
  if (auth.accessToken() !== null) {
    return true;
  }
  return inject(Router).createUrlTree(['/login'], { queryParams: { returnUrl: state.url } });
};

/** A signed-in user has nothing to do on the sign-in page. */
export const guestGuard: CanActivateFn = () =>
  inject(AuthService).accessToken() === null ? true : inject(Router).createUrlTree(['/']);

/** Opens the route when `rule` allows the user's access, else shows the 403 page (US-06). */
export function accessGuard(rule: AccessRule): CanActivateFn {
  return () => {
    const router = inject(Router);
    return inject(AccessService)
      .load()
      .pipe(map((access) => (rule(access) ? true : router.createUrlTree(['/forbidden']))));
  };
}
