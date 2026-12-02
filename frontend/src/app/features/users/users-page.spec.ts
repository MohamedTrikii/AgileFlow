import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { environment } from '../../../environments/environment';
import { UserItem } from './users.model';
import { UsersPage } from './users-page';

describe('UsersPage', () => {
  let http: HttpTestingController;

  const sampleUsers: UserItem[] = [
    {
      id: 1,
      email: 'admin@agileflow.io',
      fullName: 'Amina Kallel',
      role: 'ADMIN',
      active: true,
      createdAt: '2026-12-01T10:00:00Z',
      updatedAt: '2026-12-01T10:00:00Z',
    },
    {
      id: 2,
      email: 'dev@agileflow.io',
      fullName: 'Karim Dev',
      role: 'OPERATOR',
      active: true,
      createdAt: '2026-12-01T10:00:00Z',
      updatedAt: '2026-12-01T10:00:00Z',
    },
  ];

  beforeEach(async () => {
    sessionStorage.clear();
    await TestBed.configureTestingModule({
      imports: [UsersPage],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('loads and renders the users table', () => {
    const fixture = TestBed.createComponent(UsersPage);
    fixture.detectChanges();

    http.expectOne(`${environment.apiUrl}/users`).flush(sampleUsers);
    fixture.detectChanges();

    const text = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(text).toContain('Amina Kallel');
    expect(text).toContain('karim'.replace('k', 'K'));
    expect(text).toContain('ADMIN');
    expect(text).toContain('OPERATOR');
  });

  it('creates a new user and appends it to the table', () => {
    const fixture = TestBed.createComponent(UsersPage);
    fixture.detectChanges();
    http.expectOne(`${environment.apiUrl}/users`).flush(sampleUsers);
    fixture.detectChanges();

    const el = fixture.nativeElement as HTMLElement;
    const newBtn = Array.from(el.querySelectorAll('button')).find((b) =>
      b.textContent?.includes('New user'),
    );
    newBtn?.click();
    fixture.detectChanges();

    const component = fixture.componentInstance as unknown as {
      form: { setValue: (v: unknown) => void };
      submitForm: () => void;
    };
    component.form.setValue({
      fullName: 'Nour Finance',
      email: 'nour@agileflow.io',
      role: 'FINANCE',
      password: 'Password123!',
    });
    component.submitForm();

    const postReq = http.expectOne({ method: 'POST', url: `${environment.apiUrl}/users` });
    expect(postReq.request.body).toEqual({
      fullName: 'Nour Finance',
      email: 'nour@agileflow.io',
      role: 'FINANCE',
      password: 'Password123!',
    });
    postReq.flush({
      id: 3,
      email: 'nour@agileflow.io',
      fullName: 'Nour Finance',
      role: 'FINANCE',
      active: true,
      createdAt: '2026-12-01T10:00:00Z',
      updatedAt: '2026-12-01T10:00:00Z',
    });
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Nour Finance');
  });

  it('deactivates an active user', () => {
    const fixture = TestBed.createComponent(UsersPage);
    fixture.detectChanges();
    http.expectOne(`${environment.apiUrl}/users`).flush(sampleUsers);
    fixture.detectChanges();

    const el = fixture.nativeElement as HTMLElement;
    const deactivateBtn = Array.from(el.querySelectorAll('button')).find((b) =>
      b.textContent?.includes('Deactivate'),
    );
    deactivateBtn?.click();

    const patchReq = http.expectOne({
      method: 'PATCH',
      url: `${environment.apiUrl}/users/1/deactivate`,
    });
    patchReq.flush({ ...sampleUsers[0], active: false });
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Inactive');
  });
});
