import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { environment } from '../../../environments/environment';
import { ApiService } from './api.service';

describe('ApiService', () => {
  let api: ApiService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    api = TestBed.inject(ApiService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('prefixes paths with the API base URL', () => {
    api.get('/projects').subscribe();
    const req = http.expectOne(`${environment.apiUrl}/projects`);
    expect(req.request.method).toBe('GET');
    req.flush([]);
  });

  it('sends only non-empty query parameters', () => {
    api.get('projects', { status: 'ACTIVE', search: '', page: null }).subscribe();
    const req = http.expectOne((r) => r.url === `${environment.apiUrl}/projects`);
    expect(req.request.params.get('status')).toBe('ACTIVE');
    expect(req.request.params.has('search')).toBe(false);
    expect(req.request.params.has('page')).toBe(false);
    req.flush([]);
  });

  it('uses the right HTTP verb for writes', () => {
    api.post('/projects', { name: 'A' }).subscribe();
    api.put('/projects/1', { name: 'B' }).subscribe();
    api.patch('/projects/1/activate').subscribe();
    api.delete('/projects/1').subscribe();
    expect(http.expectOne({ method: 'POST' }).request.body).toEqual({ name: 'A' });
    expect(http.expectOne({ method: 'PUT' }).request.url).toBe(`${environment.apiUrl}/projects/1`);
    expect(http.expectOne({ method: 'PATCH' }).request.url).toBe(
      `${environment.apiUrl}/projects/1/activate`,
    );
    http.expectOne({ method: 'DELETE' }).flush(null);
  });
});
