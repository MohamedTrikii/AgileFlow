import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { MatDialog } from '@angular/material/dialog';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { Backlog, WorkItem } from './backlog.model';
import { BacklogPage } from './backlog-page';
import { BacklogService } from './backlog.service';

const epic: WorkItem = {
  id: 1,
  type: 'EPIC',
  parentId: null,
  title: 'Sprint planning',
  description: null,
  priority: 'MUST',
  state: 'NEW',
  storyPoints: null,
  acceptanceCriteria: null,
  remainingHours: null,
  rank: 0,
  createdAt: '2026-12-06T08:00:00Z',
  updatedAt: '2026-12-06T08:00:00Z',
};
const feature: WorkItem = { ...epic, id: 2, type: 'FEATURE', parentId: 1, title: 'Releases' };

function backlog(canEdit: boolean, items: WorkItem[], canEditTasks = canEdit): Backlog {
  return {
    projectId: 7,
    projectKey: 'AGF',
    projectName: 'AgileFlow',
    canEdit,
    canEditTasks,
    items,
  };
}

describe('BacklogPage', () => {
  const service = { backlog: vi.fn() };
  const dialog = { open: vi.fn() };

  beforeEach(async () => {
    vi.resetAllMocks();
    await TestBed.configureTestingModule({
      imports: [BacklogPage],
      providers: [provideRouter([]), { provide: BacklogService, useValue: service }],
    })
      .overrideProvider(MatDialog, { useValue: dialog })
      .compileComponents();
  });

  function render() {
    const fixture = TestBed.createComponent(BacklogPage);
    fixture.componentRef.setInput('id', '7');
    fixture.detectChanges();
    return { fixture, el: fixture.nativeElement as HTMLElement };
  }

  it('shows each epic with its features', () => {
    service.backlog.mockReturnValue(of(backlog(true, [epic, feature])));
    const { el } = render();

    expect(el.textContent).toContain('Backlog · AGF');
    expect(el.querySelector('.epic .title')?.textContent).toContain('Sprint planning');
    expect(el.querySelector('.children .title')?.textContent).toContain('Releases');
  });

  it('offers creation only to someone who can edit', () => {
    service.backlog.mockReturnValue(of(backlog(false, [epic])));
    const { el } = render();

    expect(el.textContent).not.toContain('New epic');
    expect(el.querySelector('[aria-label^="Add a feature"]')).toBeNull();
  });

  it('adds the saved feature under its epic without reloading', () => {
    service.backlog.mockReturnValue(of(backlog(true, [epic])));
    dialog.open.mockReturnValue({ afterClosed: () => of(feature) });
    const { fixture, el } = render();

    (el.querySelector('[aria-label^="Add a feature"]') as HTMLButtonElement).click();
    fixture.detectChanges();

    expect(dialog.open.mock.calls[0][1].data).toEqual({
      mode: 'create',
      projectId: 7,
      type: 'FEATURE',
      parent: epic,
    });
    expect(el.querySelector('.children .title')?.textContent).toContain('Releases');
    expect(service.backlog).toHaveBeenCalledTimes(1);
  });

  it('shows an empty state with a call to action', () => {
    service.backlog.mockReturnValue(of(backlog(true, [])));
    const { el } = render();

    expect(el.textContent).toContain('The backlog is empty');
    expect(el.textContent).toContain('Create the first epic');
  });

  it('shows the server error with a retry', () => {
    service.backlog.mockReturnValue(
      throwError(
        () =>
          new HttpErrorResponse({
            status: 403,
            error: { status: 403, message: 'Only the members of this project', fieldErrors: [] },
          }),
      ),
    );
    const { el } = render();

    expect(el.querySelector('[role="alert"]')?.textContent).toContain(
      'Only the members of this project',
    );
  });

  it('shows user stories under their feature with their points and offers to add one', () => {
    const userStory: WorkItem = {
      ...epic,
      id: 3,
      type: 'USER_STORY',
      parentId: 2,
      title: 'Plan a sprint',
      storyPoints: 5,
    };
    service.backlog.mockReturnValue(of(backlog(true, [epic, feature, userStory])));
    const { el } = render();

    expect(el.querySelector('.children .children .title')?.textContent).toContain('Plan a sprint');
    expect(el.querySelector('.points')?.textContent?.trim()).toBe('5');
    expect(el.querySelector('[aria-label="Add a user story to Releases"]')).not.toBeNull();
  });

  describe('tasks (US-09)', () => {
    const userStory: WorkItem = {
      ...epic,
      id: 3,
      type: 'USER_STORY',
      parentId: 2,
      title: 'Plan a sprint',
    };
    const task: WorkItem = {
      ...epic,
      id: 4,
      type: 'TASK',
      parentId: 3,
      title: 'Write the migration',
      remainingHours: 6,
    };

    it('shows a task under its story with its remaining hours', () => {
      service.backlog.mockReturnValue(of(backlog(true, [epic, feature, userStory, task])));
      const { el } = render();

      expect(el.querySelector('.children .children .children .title')?.textContent).toContain(
        'Write the migration',
      );
      const hours = el.querySelector('.hours');
      expect(hours?.textContent?.trim()).toBe('6 h');
      expect(hours?.getAttribute('aria-label')).toBe('6 hours remaining');
    });

    it('lets a team member add and edit tasks but nothing above them', () => {
      service.backlog.mockReturnValue(of(backlog(false, [epic, feature, userStory, task], true)));
      const { el } = render();

      expect(el.querySelector('[aria-label="Add a task to Plan a sprint"]')).not.toBeNull();
      expect(el.querySelector('[aria-label="Edit task Write the migration"]')).not.toBeNull();
      expect(el.querySelector('[aria-label="Edit user story Plan a sprint"]')).toBeNull();
      expect(el.querySelector('[aria-label^="Add a user story"]')).toBeNull();
      expect(el.textContent).not.toContain('New epic');
    });

    it('opens the task dialog under the story', () => {
      service.backlog.mockReturnValue(of(backlog(false, [epic, feature, userStory], true)));
      dialog.open.mockReturnValue({ afterClosed: () => of(task) });
      const { fixture, el } = render();

      (el.querySelector('[aria-label="Add a task to Plan a sprint"]') as HTMLButtonElement).click();
      fixture.detectChanges();

      expect(dialog.open.mock.calls[0][1].data).toEqual({
        mode: 'create',
        projectId: 7,
        type: 'TASK',
        parent: userStory,
      });
      expect(el.querySelector('.hours')?.textContent?.trim()).toBe('6 h');
    });
  });
});
