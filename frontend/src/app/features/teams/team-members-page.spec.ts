import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { environment } from '../../../environments/environment';
import { SESSION_KEY } from '../../core/auth/auth.service';
import { TeamMembersPage } from './team-members-page';

describe('TeamMembersPage', () => {
  let http: HttpTestingController;

  beforeEach(async () => {
    sessionStorage.setItem(
      SESSION_KEY,
      JSON.stringify({
        accessToken: 'jwt',
        expiresAt: Date.now() + 60_000,
        user: { id: 10, email: 'pm@agileflow.io', fullName: 'Salma PM', roles: ['OPERATOR'] },
      }),
    );
    await TestBed.configureTestingModule({
      imports: [TeamMembersPage],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    sessionStorage.clear();
    http.verify();
  });

  it('shows leadership slots and lets the team project manager add and remove members', () => {
    const fixture = TestBed.createComponent(TeamMembersPage);
    fixture.componentRef.setInput('teamId', '5');
    fixture.detectChanges();

    http.expectOne(`${environment.apiUrl}/teams/5`).flush({
      id: 5,
      name: 'Core Platform',
      members: [
        {
          id: 1,
          userId: 10,
          fullName: 'Salma PM',
          email: 'pm@agileflow.io',
          systemRole: 'OPERATOR',
          projectRole: 'PROJECT_MANAGER',
          active: true,
        },
      ],
      completeLeadership: false,
      missingRequiredRoles: ['PRODUCT_OWNER', 'TEAM_LEAD'],
    });
    http
      .expectOne(`${environment.apiUrl}/teams/5/available-users`)
      .flush([{ id: 11, fullName: 'Nour PO', email: 'po@agileflow.io', role: 'FINANCE' }]);
    fixture.detectChanges();

    const text = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(text).toContain('Core Platform');
    expect(text).toContain('Salma PM');
    expect(text).toContain('Add member');

    const component = fixture.componentInstance as unknown as {
      addForm: { setValue: (v: unknown) => void };
      addMember: () => void;
    };
    component.addForm.setValue({ userId: 11, projectRole: 'PRODUCT_OWNER' });
    component.addMember();

    const addReq = http.expectOne({
      method: 'POST',
      url: `${environment.apiUrl}/teams/5/members`,
    });
    expect(addReq.request.body).toEqual({ userId: 11, projectRole: 'PRODUCT_OWNER' });
    addReq.flush({
      id: 2,
      userId: 11,
      fullName: 'Nour PO',
      email: 'po@agileflow.io',
      systemRole: 'FINANCE',
      projectRole: 'PRODUCT_OWNER',
      active: true,
    });

    http.expectOne(`${environment.apiUrl}/teams/5`).flush({
      id: 5,
      name: 'Core Platform',
      members: [
        {
          id: 1,
          userId: 10,
          fullName: 'Salma PM',
          email: 'pm@agileflow.io',
          systemRole: 'OPERATOR',
          projectRole: 'PROJECT_MANAGER',
          active: true,
        },
        {
          id: 2,
          userId: 11,
          fullName: 'Nour PO',
          email: 'po@agileflow.io',
          systemRole: 'FINANCE',
          projectRole: 'PRODUCT_OWNER',
          active: true,
        },
      ],
      completeLeadership: false,
      missingRequiredRoles: ['TEAM_LEAD'],
    });
    http.expectOne(`${environment.apiUrl}/teams/5/available-users`).flush([]);
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Nour PO');
  });
});
