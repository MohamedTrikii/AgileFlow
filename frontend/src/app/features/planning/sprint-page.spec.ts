import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { WorkItem } from '../backlog/backlog.model';
import { SprintPlan } from './planning.model';
import { PlanningService } from './planning.service';
import { SprintPage } from './sprint-page';

const story: WorkItem = {
  id: 30,
  type: 'USER_STORY',
  parentId: 20,
  title: 'Plan a sprint',
  description: null,
  priority: 'MUST',
  state: 'READY',
  storyPoints: 5,
  acceptanceCriteria: 'Criteria',
  remainingHours: null,
  rank: 0,
  assignee: { id: 2, fullName: 'Karim Dev' },
  backup: null,
  createdAt: '2026-12-06T08:00:00Z',
  updatedAt: '2026-12-06T08:00:00Z',
};
const other: WorkItem = {
  ...story,
  id: 31,
  title: 'Close a sprint',
  storyPoints: 3,
  assignee: null,
};

function plan(change: Partial<SprintPlan> = {}): SprintPlan {
  return {
    projectId: 7,
    projectKey: 'AGF',
    projectName: 'AgileFlow',
    canManage: true,
    sprint: {
      id: 1,
      releaseId: 3,
      name: 'Sprint 1',
      goal: 'Plan releases',
      startDate: '2027-01-04',
      endDate: '2027-01-15',
      capacity: 30,
      state: 'PLANNED',
      load: 0,
    },
    stories: [],
    candidates: [story, other],
    ...change,
  };
}

describe('SprintPage', () => {
  const service = { sprint: vi.fn(), planItem: vi.fn(), unplanItem: vi.fn() };

  beforeEach(async () => {
    vi.resetAllMocks();
    await TestBed.configureTestingModule({
      imports: [SprintPage],
      providers: [provideRouter([]), { provide: PlanningService, useValue: service }],
    }).compileComponents();
  });

  function render() {
    const fixture = TestBed.createComponent(SprintPage);
    fixture.componentRef.setInput('id', '7');
    fixture.componentRef.setInput('sprintId', '1');
    fixture.detectChanges();
    return { fixture, el: fixture.nativeElement as HTMLElement };
  }

  it('shows the sprint, its load bar and the Ready stories', () => {
    service.sprint.mockReturnValue(of(plan()));
    const { el } = render();

    expect(service.sprint).toHaveBeenCalledWith(7, 1);
    expect(el.textContent).toContain('Sprint 1 · AGF');
    expect(el.textContent).toContain('Plan releases');
    expect(el.querySelector('[role="meter"]')?.getAttribute('aria-valuetext')).toBe(
      '0 of 30 story points',
    );
    expect(el.textContent).toContain('Close a sprint');
    expect(el.textContent).toContain('KD');
  });

  it('plans a story and shows the new load from the server', () => {
    service.sprint.mockReturnValue(of(plan()));
    service.planItem.mockReturnValue(
      of(
        plan({
          stories: [{ ...story, state: 'TO_DO' }],
          candidates: [other],
          sprint: { ...plan().sprint, load: 5 },
        }),
      ),
    );
    const { fixture, el } = render();

    (
      el.querySelector('[aria-label="Add Plan a sprint to the sprint"]') as HTMLButtonElement
    ).click();
    fixture.detectChanges();

    expect(service.planItem).toHaveBeenCalledWith(7, 1, 30);
    expect(el.querySelector('[role="meter"]')?.getAttribute('aria-valuenow')).toBe('5');
    expect(el.querySelector('[aria-label="Take Plan a sprint out of the sprint"]')).not.toBeNull();
  });

  it('takes a story out of the sprint', () => {
    service.sprint.mockReturnValue(of(plan({ stories: [story], candidates: [other] })));
    service.unplanItem.mockReturnValue(of(plan()));
    const { fixture, el } = render();

    (
      el.querySelector('[aria-label="Take Plan a sprint out of the sprint"]') as HTMLButtonElement
    ).click();
    fixture.detectChanges();

    expect(service.unplanItem).toHaveBeenCalledWith(7, 1, 30);
  });

  it('flags a load over the capacity', () => {
    service.sprint.mockReturnValue(of(plan({ sprint: { ...plan().sprint, load: 36 } })));
    const { el } = render();

    expect(el.textContent).toContain('6 pts over capacity');
  });

  it('shows a refusal and reloads the sprint to show what is really there', () => {
    service.sprint
      .mockReturnValueOnce(of(plan()))
      .mockReturnValueOnce(of(plan({ candidates: [other] })));
    service.planItem.mockReturnValue(
      throwError(
        () =>
          new HttpErrorResponse({
            status: 409,
            error: {
              status: 409,
              message: 'Only a READY item can be planned in a sprint; this one is NEW',
              fieldErrors: [],
            },
          }),
      ),
    );
    const { fixture, el } = render();

    (
      el.querySelector('[aria-label="Add Plan a sprint to the sprint"]') as HTMLButtonElement
    ).click();
    fixture.detectChanges();

    expect(el.querySelector('[role="alert"]')?.textContent).toContain('this one is NEW');
    expect(service.sprint).toHaveBeenCalledTimes(2);
    expect(el.querySelector('[aria-label="Add Plan a sprint to the sprint"]')).toBeNull();
  });

  it('offers no change to a member who does not plan, or once the sprint has started', () => {
    service.sprint.mockReturnValue(of(plan({ canManage: false, stories: [story] })));
    const first = render();
    expect(first.el.querySelector('[aria-label^="Add "]')).toBeNull();
    expect(first.el.querySelector('[aria-label^="Take "]')).toBeNull();
    expect(first.el.textContent).not.toContain('Ready stories');

    service.sprint.mockReturnValue(
      of(plan({ stories: [story], sprint: { ...plan().sprint, state: 'ACTIVE' } })),
    );
    const started = render();
    expect(started.el.querySelector('[aria-label^="Take "]')).toBeNull();
    expect(started.el.textContent).toContain('This sprint has started');
  });

  it('shows the server error with a retry', () => {
    service.sprint.mockReturnValue(
      throwError(
        () =>
          new HttpErrorResponse({
            status: 404,
            error: { status: 404, message: 'Sprint 1 not found in this project', fieldErrors: [] },
          }),
      ),
    );
    const { el } = render();

    expect(el.querySelector('[role="alert"]')?.textContent).toContain('not found in this project');
  });
});
