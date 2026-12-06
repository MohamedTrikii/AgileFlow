import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { environment } from '../../../environments/environment';
import { AccessService } from './access.service';
import { UserSummary } from './auth.model';
import { AuthService } from './auth.service';

const ROLES_URL = `${environment.apiUrl}/me/project-roles`;

function user(id: number): UserSummary {
  return { id, email: `u${id}@agileflow.io`, fullName: `User ${id}`, roles: ['OPERATOR'] };
}

describe('AccessService', () => {
  const current = signal<UserSummary | null>(user(1));
  let service: AccessService;
  let http: HttpTestingController;

  beforeEach(() => {
    current.set(user(1));
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: AuthService, useValue: { user: current, isAdmin: () => false } },
      ],
    });
    service = TestBed.inject(AccessService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('loads the project roles once for the signed-in user', () => {
    service.load().subscribe();
    http.expectOne(ROLES_URL).flush({ projectRoles: ['PROJECT_MANAGER'] });
    service.load().subscribe();

    http.expectNone(ROLES_URL);
    expect(service.access()).toEqual({ admin: false, projectRoles: ['PROJECT_MANAGER'] });
  });

  it("never gives one user's roles to the next user", () => {
    service.load().subscribe();
    http.expectOne(ROLES_URL).flush({ projectRoles: ['PROJECT_MANAGER'] });

    current.set(user(2));
    expect(service.access().projectRoles).toEqual([]);
    service.load().subscribe();
    http.expectOne(ROLES_URL).flush({ projectRoles: ['DEVELOPER'] });

    expect(service.access().projectRoles).toEqual(['DEVELOPER']);
  });

  it('does not cache a failure: the next load asks again', () => {
    let afterFailure: unknown;
    service.load().subscribe((access) => (afterFailure = access));
    http.expectOne(ROLES_URL).flush(null, { status: 500, statusText: 'Server Error' });

    expect(afterFailure).toEqual({ admin: false, projectRoles: [] });
    service.load().subscribe();
    http.expectOne(ROLES_URL).flush({ projectRoles: ['DEVELOPER'] });
    expect(service.access().projectRoles).toEqual(['DEVELOPER']);
  });

  it('asks nothing when nobody is signed in', () => {
    current.set(null);
    service.load().subscribe();

    http.expectNone(ROLES_URL);
  });
});
