import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { map } from 'rxjs';
import { AccessRule } from './access';
import { AccessService } from './access.service';
import { AuthService } from './auth.service';

/**
 * The layout needs a valid session; otherwise sign in, then come back to the page asked for (US-06).
 * A session that existed but has run out says so on the sign-in page, as a refused API call does.
 */
export const authGuard: CanActivateFn = (_route, state) => {
  const auth = inject(AuthService);
  const hadSession = auth.isAuthenticated();
  if (auth.accessToken() !== null) {
    return true;
  }
  const queryParams = hadSession ? { returnUrl: state.url, expired: 1 } : { returnUrl: state.url };
  return inject(Router).createUrlTree(['/login'], { queryParams });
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
