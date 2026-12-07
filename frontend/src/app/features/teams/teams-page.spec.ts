import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { environment } from '../../../environments/environment';
import { SESSION_KEY } from '../../core/auth/auth.service';
import { TeamsPage } from './teams-page';

describe('TeamsPage', () => {
  let http: HttpTestingController;

  beforeEach(async () => {
    sessionStorage.setItem(
      SESSION_KEY,
      JSON.stringify({
        accessToken: 'jwt',
        expiresAt: Date.now() + 60_000,
        user: { id: 1, email: 'admin@agileflow.io', fullName: 'Amina', roles: ['ADMIN'] },
      }),
    );
    await TestBed.configureTestingModule({
      imports: [TeamsPage],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    sessionStorage.clear();
    http.verify();
  });

  it('lists teams and lets an admin create a team', () => {
    const fixture = TestBed.createComponent(TeamsPage);
    fixture.detectChanges();

    http.expectOne(`${environment.apiUrl}/teams`).flush([
      {
        id: 1,
        name: 'Core Platform',
        memberCount: 3,
        projectManagerId: 2,
        projectManagerName: 'Salma',
        productOwnerName: 'Nour',
        teamLeadName: null,
        completeLeadership: false,
      },
    ]);
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Core Platform');

    const component = fixture.componentInstance as unknown as {
      form: { setValue: (v: unknown) => void };
      createTeam: () => void;
    };
    component.form.setValue({ name: 'Delivery' });
    component.createTeam();

    const postReq = http.expectOne({ method: 'POST', url: `${environment.apiUrl}/teams` });
    expect(postReq.request.body).toEqual({ name: 'Delivery' });
    postReq.flush({
      id: 2,
      name: 'Delivery',
      members: [],
      completeLeadership: false,
      missingRequiredRoles: ['PROJECT_MANAGER', 'PRODUCT_OWNER', 'TEAM_LEAD'],
    });

    http.expectOne(`${environment.apiUrl}/teams`).flush([
      {
        id: 1,
        name: 'Core Platform',
        memberCount: 3,
        projectManagerId: 2,
        projectManagerName: 'Salma',
        productOwnerName: 'Nour',
        teamLeadName: null,
        completeLeadership: false,
      },
      {
        id: 2,
        name: 'Delivery',
        memberCount: 0,
        projectManagerId: null,
        projectManagerName: null,
        productOwnerName: null,
        teamLeadName: null,
        completeLeadership: false,
      },
    ]);
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Delivery');
  });

  it('shows the error with a retry that loads the teams again', () => {
    const fixture = TestBed.createComponent(TeamsPage);
    fixture.detectChanges();
    http
      .expectOne(`${environment.apiUrl}/teams`)
      .flush({ message: 'Server down' }, { status: 500, statusText: 'Server Error' });
    fixture.detectChanges();

    const page = fixture.nativeElement as HTMLElement;
    expect(page.textContent).toContain('Could not load the teams');
    page.querySelector<HTMLButtonElement>('app-error-state button')?.click();

    http.expectOne(`${environment.apiUrl}/teams`).flush([]);
  });

  it('asks an admin to create the first team when there is none', () => {
    const fixture = TestBed.createComponent(TeamsPage);
    fixture.detectChanges();
    http.expectOne(`${environment.apiUrl}/teams`).flush([]);
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement).textContent).toContain('No teams yet');
  });

  it('tells a user in no team that they are not in a team yet, without the create form', () => {
    sessionStorage.setItem(
      SESSION_KEY,
      JSON.stringify({
        accessToken: 'jwt',
        expiresAt: Date.now() + 60_000,
        user: { id: 5, email: 'dev@agileflow.io', fullName: 'Karim', roles: ['OPERATOR'] },
      }),
    );
    const fixture = TestBed.createComponent(TeamsPage);
    fixture.detectChanges();
    http.expectOne(`${environment.apiUrl}/teams`).flush([]);
    fixture.detectChanges();

    const page = fixture.nativeElement as HTMLElement;
    expect(page.textContent).toContain('You are not in a team yet');
    expect(page.querySelector('form')).toBeNull();
  });
});
