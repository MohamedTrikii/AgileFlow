import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { environment } from '../../../environments/environment';
import { authInterceptor } from './auth.interceptor';
import { AuthService } from './auth.service';

describe('authInterceptor', () => {
  const auth = { accessToken: vi.fn<() => string | null>(), requireLogin: vi.fn() };
  let http: HttpClient;
  let backend: HttpTestingController;

  beforeEach(() => {
    vi.resetAllMocks();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
        provideRouter([]),
        { provide: AuthService, useValue: auth },
      ],
    });
    http = TestBed.inject(HttpClient);
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => backend.verify());

  it('sends the token to our API', () => {
    auth.accessToken.mockReturnValue('jwt');
    http.get(`${environment.apiUrl}/projects`).subscribe();

    const req = backend.expectOne(`${environment.apiUrl}/projects`);
    expect(req.request.headers.get('Authorization')).toBe('Bearer jwt');
    req.flush([]);
  });

  it('never sends the token to another host', () => {
    auth.accessToken.mockReturnValue('jwt');
    http.get('https://fonts.example.com/font.css').subscribe();

    const req = backend.expectOne('https://fonts.example.com/font.css');
    expect(req.request.headers.has('Authorization')).toBe(false);
    req.flush('');
  });

  it('sends no header when signed out', () => {
    auth.accessToken.mockReturnValue(null);
    http.get(`${environment.apiUrl}/projects`).subscribe();

    const req = backend.expectOne(`${environment.apiUrl}/projects`);
    expect(req.request.headers.has('Authorization')).toBe(false);
    req.flush([]);
  });

  it('asks to sign in again when the API answers 401, flagging an expired session', () => {
    auth.accessToken.mockReturnValue('old-jwt');
    http.get(`${environment.apiUrl}/projects`).subscribe({ error: () => undefined });

    backend
      .expectOne(`${environment.apiUrl}/projects`)
      .flush({ status: 401 }, { status: 401, statusText: 'Unauthorized' });

    expect(auth.requireLogin).toHaveBeenCalledWith('/', { expired: true });
  });

  it('does not treat a refused login as an expired session', () => {
    auth.accessToken.mockReturnValue(null);
    http.post(`${environment.apiUrl}/auth/login`, {}).subscribe({ error: () => undefined });

    backend
      .expectOne(`${environment.apiUrl}/auth/login`)
      .flush({ status: 401 }, { status: 401, statusText: 'Unauthorized' });

    expect(auth.requireLogin).not.toHaveBeenCalled();
  });
});
