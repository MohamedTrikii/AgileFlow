import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { environment } from '../../../environments/environment';
import { LoginResponse } from './auth.model';
import { AuthService, SESSION_KEY } from './auth.service';

const response: LoginResponse = {
  accessToken: 'jwt-token',
  tokenType: 'Bearer',
  expiresIn: 3600,
  user: { id: 1, email: 'lead@agileflow.io', fullName: 'Mohamed Triki', roles: ['ADMIN'] },
};

describe('AuthService', () => {
  let http: HttpTestingController;

  function setup(): AuthService {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    http = TestBed.inject(HttpTestingController);
    vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    return TestBed.inject(AuthService);
  }

  beforeEach(() => sessionStorage.clear());
  afterEach(() => vi.useRealTimers());

  it('stores the session after a successful login', () => {
    const auth = setup();
    auth.login('lead@agileflow.io', 'pw').subscribe();

    const req = http.expectOne(`${environment.apiUrl}/auth/login`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ email: 'lead@agileflow.io', password: 'pw' });
    req.flush(response);

    expect(auth.isAuthenticated()).toBe(true);
    expect(auth.user()?.fullName).toBe('Mohamed Triki');
    expect(auth.accessToken()).toBe('jwt-token');
    expect(sessionStorage.getItem(SESSION_KEY)).toContain('jwt-token');
  });

  it('restores a valid session after a reload', () => {
    sessionStorage.setItem(
      SESSION_KEY,
      JSON.stringify({ accessToken: 'saved', expiresAt: Date.now() + 60_000, user: response.user }),
    );
    expect(setup().accessToken()).toBe('saved');
  });

  it('drops an expired token instead of sending it', () => {
    vi.useFakeTimers();
    const auth = setup();
    auth.login('lead@agileflow.io', 'pw').subscribe();
    http.expectOne(`${environment.apiUrl}/auth/login`).flush({ ...response, expiresIn: 60 });

    vi.advanceTimersByTime(61_000);

    expect(auth.accessToken()).toBeNull();
    expect(auth.isAuthenticated()).toBe(false);
    expect(sessionStorage.getItem(SESSION_KEY)).toBeNull();
  });

  it('logout clears the session and opens the login page', () => {
    const auth = setup();
    auth.login('lead@agileflow.io', 'pw').subscribe();
    http.expectOne(`${environment.apiUrl}/auth/login`).flush(response);

    auth.logout();

    expect(auth.isAuthenticated()).toBe(false);
    expect(sessionStorage.getItem(SESSION_KEY)).toBeNull();
    expect(TestBed.inject(Router).navigate).toHaveBeenCalledWith(['/login']);
  });

  it('requireLogin keeps the return URL and flags an expired session only when asked', () => {
    const auth = setup();
    const router = TestBed.inject(Router);

    auth.requireLogin('/projects', { expired: true });
    expect(router.navigate).toHaveBeenLastCalledWith(['/login'], {
      queryParams: { returnUrl: '/projects', expired: 1 },
    });

    auth.requireLogin('/projects', { expired: false });
    expect(router.navigate).toHaveBeenLastCalledWith(['/login'], {
      queryParams: { returnUrl: '/projects' },
    });
  });
});
