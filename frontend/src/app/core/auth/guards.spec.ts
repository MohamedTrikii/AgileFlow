import { TestBed } from '@angular/core/testing';
import {
  ActivatedRouteSnapshot,
  provideRouter,
  Router,
  RouterStateSnapshot,
  UrlTree,
} from '@angular/router';
import { firstValueFrom, isObservable, Observable, of } from 'rxjs';
import { Access, teamManagers } from './access';
import { AccessService } from './access.service';
import { AuthService } from './auth.service';
import { accessGuard, authGuard, guestGuard } from './guards';

describe('route guards', () => {
  const auth = { isAuthenticated: vi.fn(), accessToken: vi.fn() };
  const access = { load: vi.fn() };
  const route = {} as ActivatedRouteSnapshot;
  const state = { url: '/projects/7/backlog' } as RouterStateSnapshot;

  beforeEach(() => {
    vi.resetAllMocks();
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        { provide: AuthService, useValue: auth },
        { provide: AccessService, useValue: access },
      ],
    });
  });

  const serialize = (result: unknown) =>
    result instanceof UrlTree ? TestBed.inject(Router).serializeUrl(result) : result;

  async function run(guard: typeof authGuard): Promise<unknown> {
    const result = TestBed.runInInjectionContext(() => guard(route, state));
    const value = isObservable(result)
      ? await firstValueFrom(result as Observable<unknown>)
      : result;
    return serialize(value);
  }

  describe('authGuard', () => {
    it('opens the layout with a valid session', async () => {
      auth.isAuthenticated.mockReturnValue(true);
      auth.accessToken.mockReturnValue('token');

      expect(await run(authGuard)).toBe(true);
    });

    it('sends a visitor to sign in, then back to the page asked for', async () => {
      auth.isAuthenticated.mockReturnValue(false);
      auth.accessToken.mockReturnValue(null);

      expect(await run(authGuard)).toBe('/login?returnUrl=%2Fprojects%2F7%2Fbacklog');
    });

    it('says the session expired when it ran out', async () => {
      auth.isAuthenticated.mockReturnValue(true);
      auth.accessToken.mockReturnValue(null);

      expect(await run(authGuard)).toBe('/login?returnUrl=%2Fprojects%2F7%2Fbacklog&expired=1');
    });
  });

  describe('guestGuard', () => {
    it('sends a signed-in user home', async () => {
      auth.accessToken.mockReturnValue('token');

      expect(await run(guestGuard)).toBe('/');
    });

    it('opens the sign-in page to a visitor', async () => {
      auth.accessToken.mockReturnValue(null);

      expect(await run(guestGuard)).toBe(true);
    });
  });

  describe('accessGuard', () => {
    const developer: Access = { admin: false, projectRoles: ['DEVELOPER'] };
    const projectManager: Access = { admin: false, projectRoles: ['PROJECT_MANAGER'] };

    it('opens the route when the rule allows the access', async () => {
      access.load.mockReturnValue(of(projectManager));

      expect(await run(accessGuard(teamManagers))).toBe(true);
    });

    it('shows the 403 page otherwise', async () => {
      access.load.mockReturnValue(of(developer));

      expect(await run(accessGuard(teamManagers))).toBe('/forbidden');
    });
  });
});
