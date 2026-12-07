import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { MatDialog } from '@angular/material/dialog';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { Planning, Release, Sprint } from './planning.model';
import { PlanningPage } from './planning-page';
import { PlanningService } from './planning.service';

const r1: Release = {
  id: 1,
  name: 'R1 Foundations',
  startDate: '2027-01-04',
  endDate: '2027-02-26',
  weeks: 8,
  sprints: [],
};
const r2: Release = {
  id: 2,
  name: 'R2 Planning',
  startDate: '2027-03-01',
  endDate: '2027-04-30',
  weeks: 9,
  sprints: [],
};

function planning(canManage: boolean, releases: Release[]): Planning {
  return { projectId: 7, projectKey: 'AGF', projectName: 'AgileFlow', canManage, releases };
}

describe('PlanningPage', () => {
  const service = { planning: vi.fn(), createRelease: vi.fn() };
  const dialog = { open: vi.fn() };

  beforeEach(async () => {
    vi.resetAllMocks();
    await TestBed.configureTestingModule({
      imports: [PlanningPage],
      providers: [provideRouter([]), { provide: PlanningService, useValue: service }],
    })
      .overrideProvider(MatDialog, { useValue: dialog })
      .compileComponents();
  });

  function render() {
    const fixture = TestBed.createComponent(PlanningPage);
    fixture.componentRef.setInput('id', '7');
    fixture.detectChanges();
    return { fixture, el: fixture.nativeElement as HTMLElement };
  }

  it('lists each release with its dates and length in weeks', () => {
    service.planning.mockReturnValue(of(planning(false, [r1, r2])));
    const { el } = render();

    expect(service.planning).toHaveBeenCalledWith(7);
    expect(el.textContent).toContain('Planning · AGF');
    const rows = el.querySelectorAll('.release');
    expect(rows).toHaveLength(2);
    expect(rows[0].textContent).toContain('R1 Foundations');
    expect(rows[0].textContent).toContain('Jan 4, 2027');
    expect(rows[0].textContent).toContain('Feb 26, 2027');
    expect(rows[0].textContent).toContain('8 weeks');
  });

  it('offers New release to the team lead only', () => {
    service.planning.mockReturnValue(of(planning(false, [r1])));
    const { el } = render();

    expect(el.querySelector('[data-action="new-release"]')).toBeNull();
  });

  it('tells a member who cannot plan that no release exists yet', () => {
    service.planning.mockReturnValue(of(planning(false, [])));
    const { el } = render();

    expect(el.textContent).toContain('No release yet');
    expect(el.textContent).toContain('The team lead has not planned any release yet.');
    expect(el.textContent).not.toContain('Create the first release');
  });

  it('puts a created release in its place without reloading', () => {
    service.planning.mockReturnValue(of(planning(true, [r2])));
    dialog.open.mockReturnValue({ afterClosed: () => of(r1) });
    const { fixture, el } = render();

    (el.querySelector('[data-action="new-release"]') as HTMLButtonElement).click();
    fixture.detectChanges();

    expect(dialog.open.mock.calls[0][1].data).toEqual({ projectId: 7 });
    const names = [...el.querySelectorAll('.release h2')].map((h) => h.textContent?.trim());
    expect(names).toEqual(['R1 Foundations', 'R2 Planning']);
    expect(service.planning).toHaveBeenCalledTimes(1);
  });

  it('changes nothing when the dialog is cancelled', () => {
    service.planning.mockReturnValue(of(planning(true, [r1])));
    dialog.open.mockReturnValue({ afterClosed: () => of(undefined) });
    const { fixture, el } = render();

    (el.querySelector('[data-action="new-release"]') as HTMLButtonElement).click();
    fixture.detectChanges();

    expect(el.querySelectorAll('.release')).toHaveLength(1);
  });

  it('shows the server message when the planning cannot be loaded', () => {
    service.planning.mockReturnValue(
      throwError(
        () =>
          new HttpErrorResponse({
            status: 403,
            error: {
              status: 403,
              message: 'You are not a member of this project',
              fieldErrors: [],
            },
          }),
      ),
    );
    const { el } = render();

    expect(el.textContent).toContain('Could not load the planning');
    expect(el.textContent).toContain('You are not a member of this project');
  });

  describe('sprints (US-15)', () => {
    const sprint1: Sprint = {
      id: 10,
      releaseId: 1,
      name: 'Sprint 1',
      goal: 'Plan releases',
      startDate: '2027-01-04',
      endDate: '2027-01-15',
      capacity: 30,
      state: 'PLANNED',
      load: 0,
    };
    const sprint2: Sprint = { ...sprint1, id: 11, name: 'Sprint 2', startDate: '2027-01-18' };

    it('lists the sprints of each release with dates, goal, capacity and state', () => {
      service.planning.mockReturnValue(of(planning(false, [{ ...r1, sprints: [sprint1] }, r2])));
      const { el } = render();

      const rows = el.querySelectorAll('.release');
      const sprint = rows[0].querySelector('.sprint');
      expect(sprint?.textContent).toContain('Sprint 1');
      expect(sprint?.textContent).toContain('Jan 15, 2027');
      expect(sprint?.textContent).toContain('Plan releases');
      expect(sprint?.textContent).toContain('0 / 30 pts');
      expect(sprint?.querySelector('.state')?.textContent?.trim()).toBe('Planned');
      expect(rows[1].textContent).toContain('No sprint in this release yet.');
    });

    it('shows the points a closed sprint delivered (US-18)', () => {
      service.planning.mockReturnValue(
        of(planning(false, [{ ...r1, sprints: [{ ...sprint1, state: 'CLOSED', load: 8 }] }])),
      );
      const { el } = render();

      expect(el.querySelector('.sprint .capacity')?.textContent?.trim()).toBe(
        '8 of 30 pts delivered',
      );
    });

    it('shows the load of each sprint, red over the capacity, and opens its screen (US-16)', () => {
      service.planning.mockReturnValue(
        of(
          planning(false, [
            {
              ...r1,
              sprints: [
                { ...sprint1, load: 21 },
                { ...sprint2, load: 34 },
              ],
            },
          ]),
        ),
      );
      const { el } = render();

      const loads = el.querySelectorAll('.sprint .capacity');
      expect(loads[0].textContent?.trim()).toBe('21 / 30 pts');
      expect(loads[0].classList).not.toContain('over');
      expect(loads[1].classList).toContain('over');
      expect(el.querySelector('.sprint h3 a')?.getAttribute('href')).toBe('/projects/7/sprints/10');
    });

    it('offers New sprint on each release to the team lead only', () => {
      service.planning.mockReturnValue(of(planning(false, [r1, r2])));
      expect(render().el.querySelector('[data-action="new-sprint"]')).toBeNull();
    });

    it('puts a created sprint in its place in its release', () => {
      service.planning.mockReturnValue(of(planning(true, [{ ...r1, sprints: [sprint2] }, r2])));
      dialog.open.mockReturnValue({ afterClosed: () => of(sprint1) });
      const { fixture, el } = render();

      expect(el.querySelectorAll('[data-action="new-sprint"]')).toHaveLength(2);
      (el.querySelector('[data-action="new-sprint"]') as HTMLButtonElement).click();
      fixture.detectChanges();

      expect(dialog.open.mock.calls[0][1].data).toEqual({
        projectId: 7,
        release: { ...r1, sprints: [sprint2] },
      });
      const names = [...el.querySelectorAll('.release')[0].querySelectorAll('.sprint h3')].map(
        (h) => h.textContent?.trim(),
      );
      expect(names).toEqual(['Sprint 1', 'Sprint 2']);
      expect(el.querySelectorAll('.release')[1].querySelectorAll('.sprint')).toHaveLength(0);
    });
  });
});
