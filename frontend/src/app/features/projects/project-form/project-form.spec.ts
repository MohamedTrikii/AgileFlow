import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { of, throwError } from 'rxjs';
import { SESSION_KEY } from '../../../core/auth/auth.service';
import { TeamSummary } from '../../teams/teams.model';
import { TeamsService } from '../../teams/teams.service';
import { Project } from '../project.model';
import { ProjectService } from '../project.service';
import { ProjectFormPage } from './project-form';
import { toIsoDate } from './dates';

const PM_ID = 2;

const saved: Project = {
  id: 7,
  name: 'AgileFlow',
  key: 'AGF',
  description: null,
  status: 'PLANNED',
  startDate: '2026-12-01',
  endDate: null,
  teamId: 5,
  teamName: 'Core',
  planningId: 3,
  canManage: true,
  createdAt: '2026-12-01T08:00:00Z',
  updatedAt: '2026-12-01T08:00:00Z',
};

function team(id: number, name: string, projectManagerId: number | null): TeamSummary {
  return {
    id,
    name,
    memberCount: 2,
    projectManagerId,
    projectManagerName: null,
    productOwnerName: null,
    teamLeadName: null,
    completeLeadership: false,
  };
}

function signIn(roles: string[]): void {
  sessionStorage.setItem(
    SESSION_KEY,
    JSON.stringify({
      accessToken: 'jwt',
      expiresAt: Date.now() + 60_000,
      user: { id: PM_ID, email: 'pm@agileflow.io', fullName: 'Salma PM', roles },
    }),
  );
}

describe('ProjectFormPage', () => {
  const service = { create: vi.fn(), update: vi.fn(), get: vi.fn() };
  const teamsService = { list: vi.fn() };

  beforeEach(async () => {
    vi.resetAllMocks();
    signIn(['OPERATOR']);
    teamsService.list.mockReturnValue(of([team(5, 'Core', PM_ID), team(6, 'Other', 99)]));
    await TestBed.configureTestingModule({
      imports: [ProjectFormPage],
      providers: [
        provideRouter([]),
        { provide: ProjectService, useValue: service },
        { provide: TeamsService, useValue: teamsService },
      ],
    }).compileComponents();
    vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
  });

  afterEach(() => sessionStorage.clear());

  function setup() {
    const fixture = TestBed.createComponent(ProjectFormPage);
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    const input = (name: string) =>
      el.querySelector(`[formControlName="${name}"]`) as HTMLInputElement;
    const type = (name: string, value: string) => {
      input(name).value = value;
      input(name).dispatchEvent(new Event('input'));
    };
    const submit = () => {
      (el.querySelector('button[type="submit"]') as HTMLButtonElement).click();
      fixture.detectChanges();
    };
    return { fixture, el, type, submit, input };
  }

  it('does not call the API when the form is invalid and shows the errors', () => {
    const { el, type, submit } = setup();
    type('name', 'ab');
    type('key', '1X');
    submit();

    expect(service.create).not.toHaveBeenCalled();
    const errors = Array.from(el.querySelectorAll('mat-error')).map((e) => e.textContent?.trim());
    expect(errors).toContain('At least 3 characters');
    expect(errors).toContain('2–10 letters or digits, starting with a letter');
  });

  it('preselects the only team the project manager manages and sends a clean request', () => {
    service.create.mockReturnValue(of(saved));
    const { type, submit, input } = setup();
    type('name', '  AgileFlow  ');
    type('key', 'agf');
    expect(input('key').value).toBe('AGF');
    submit();

    expect(service.create).toHaveBeenCalledWith({
      name: 'AgileFlow',
      key: 'AGF',
      description: null,
      status: 'PLANNED',
      startDate: null,
      endDate: null,
      teamId: 5,
    });
    expect(TestBed.inject(Router).navigate).toHaveBeenCalledWith(['/projects', 7]);
  });

  it('explains who may create a project when the user manages no team', () => {
    teamsService.list.mockReturnValue(of([team(6, 'Other', 99)]));
    const { el, type, submit } = setup();
    type('name', 'AgileFlow');
    type('key', 'AGF');
    submit();

    expect(service.create).not.toHaveBeenCalled();
    expect(el.textContent).toContain(
      "Only a team's project manager or an administrator can create a project.",
    );
  });

  it('shows a 409 from the server on the key field', () => {
    service.create.mockReturnValue(
      throwError(
        () =>
          new HttpErrorResponse({
            status: 409,
            error: {
              status: 409,
              message: 'A project with key AGF already exists',
              fieldErrors: [{ field: 'key', message: 'A project with key AGF already exists' }],
            },
          }),
      ),
    );
    const { fixture, el, type, submit } = setup();
    type('name', 'AgileFlow');
    type('key', 'AGF');
    submit();
    fixture.detectChanges();

    expect(el.textContent).toContain('A project with key AGF already exists');
  });

  it('shows a 403 from the server in the banner', () => {
    service.create.mockReturnValue(
      throwError(
        () =>
          new HttpErrorResponse({
            status: 403,
            error: { status: 403, message: 'Not allowed', fieldErrors: [] },
          }),
      ),
    );
    const { el, type, submit } = setup();
    type('name', 'AgileFlow');
    type('key', 'AGF');
    submit();

    expect(el.querySelector('[role="alert"]')?.textContent).toContain('Not allowed');
  });

  it('formats dates without a time-zone shift', () => {
    expect(toIsoDate(new Date(2026, 11, 1))).toBe('2026-12-01');
    expect(toIsoDate(null)).toBeNull();
  });
});
