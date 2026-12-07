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
  assignee: null,
  backup: null,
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
    canAssign: false,
    members: [],
    items,
  };
}

describe('BacklogPage', () => {
  const service = { backlog: vi.fn(), move: vi.fn(), markReady: vi.fn(), backToNew: vi.fn() };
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

  describe('ranking and filters (US-11)', () => {
    const second: WorkItem = { ...feature, id: 3, title: 'Planning', rank: 1 };
    const titles = (el: HTMLElement) =>
      Array.from(el.querySelectorAll('.children .title')).map((t) => t.textContent?.trim());
    const button = (el: HTMLElement, label: string) =>
      el.querySelector(`[aria-label="${label}"]`) as HTMLButtonElement;

    it('moves a feature down from the keyboard and keeps the server order', () => {
      service.backlog.mockReturnValue(of(backlog(true, [epic, feature, second])));
      service.move.mockReturnValue(
        of([
          { ...second, rank: 0 },
          { ...feature, rank: 1 },
        ]),
      );
      const { fixture, el } = render();
      expect(titles(el)).toEqual(['Releases', 'Planning']);
      expect(button(el, 'Move Releases up').disabled).toBe(true);

      button(el, 'Move Releases down').click();
      fixture.detectChanges();

      expect(service.move).toHaveBeenCalledWith(7, 2, 1);
      expect(titles(el)).toEqual(['Planning', 'Releases']);
    });

    it('goes back to the server order and says why when a move is refused', () => {
      service.backlog.mockReturnValue(of(backlog(true, [epic, feature, second])));
      service.move.mockReturnValue(
        throwError(
          () =>
            new HttpErrorResponse({
              status: 403,
              error: { status: 403, message: 'Only the product owner', fieldErrors: [] },
            }),
        ),
      );
      const { fixture, el } = render();

      button(el, 'Move Releases down').click();
      fixture.detectChanges();

      expect(titles(el)).toEqual(['Releases', 'Planning']);
      expect(el.querySelector('[role="alert"]')?.textContent).toContain(
        'The new order was not saved: Only the product owner',
      );
      expect(service.backlog).toHaveBeenCalledTimes(2);
    });

    it('offers no reordering to someone who cannot edit the items', () => {
      service.backlog.mockReturnValue(of(backlog(false, [epic, feature, second], false)));
      const { el } = render();

      expect(el.querySelector('[aria-label^="Move "]')).toBeNull();
      expect(el.querySelector('.handle')).toBeNull();
    });

    it('filters by type, keeps the ancestors and turns reordering off', () => {
      const story: WorkItem = { ...epic, id: 4, type: 'USER_STORY', parentId: 2, title: 'Plan it' };
      service.backlog.mockReturnValue(of(backlog(true, [epic, feature, second, story])));
      const { fixture, el } = render();

      (fixture.componentInstance as unknown as { setFilter(f: object): void }).setFilter({
        type: 'USER_STORY',
      });
      fixture.detectChanges();

      expect(titles(el)).toEqual(['Releases', 'Plan it']);
      expect(el.querySelector('.epic')?.classList).toContain('dimmed');
      expect(el.textContent).toContain('Reordering is off while a filter is on.');
      expect(el.querySelector('[aria-label^="Move "]')).toBeNull();
    });

    it('says when no item matches the filters', () => {
      service.backlog.mockReturnValue(of(backlog(true, [epic, feature])));
      const { fixture, el } = render();

      (fixture.componentInstance as unknown as { setFilter(f: object): void }).setFilter({
        priority: 'WONT',
      });
      fixture.detectChanges();

      expect(el.textContent).toContain('No item matches the filters');
    });
  });

  describe('Ready (US-13)', () => {
    const userStory: WorkItem = {
      ...epic,
      id: 3,
      type: 'USER_STORY',
      parentId: 2,
      title: 'Plan a sprint',
      storyPoints: 5,
      acceptanceCriteria: 'Given…',
    };
    const badge = (el: HTMLElement) =>
      el.querySelector('.children .children .state')?.textContent?.trim();

    it('lets the product owner mark a story Ready, then shows the new badge', () => {
      service.backlog.mockReturnValue(of(backlog(true, [epic, feature, userStory])));
      service.markReady.mockReturnValue(of({ ...userStory, state: 'READY' }));
      const { fixture, el } = render();
      expect(badge(el)).toBe('New');

      (el.querySelector('[aria-label="Mark Ready Plan a sprint"]') as HTMLButtonElement).click();
      fixture.detectChanges();

      expect(service.markReady).toHaveBeenCalledWith(7, 3);
      expect(badge(el)).toBe('Ready');
      expect(el.querySelector('[aria-label="Send back to New Plan a sprint"]')).not.toBeNull();
    });

    it('sends a Ready story back to New', () => {
      service.backlog.mockReturnValue(
        of(backlog(true, [epic, feature, { ...userStory, state: 'READY' }])),
      );
      service.backToNew.mockReturnValue(of(userStory));
      const { fixture, el } = render();

      (
        el.querySelector('[aria-label="Send back to New Plan a sprint"]') as HTMLButtonElement
      ).click();
      fixture.detectChanges();

      expect(service.backToNew).toHaveBeenCalledWith(7, 3);
      expect(badge(el)).toBe('New');
    });

    it('lists every gap of the Definition of Ready when the server refuses', () => {
      service.backlog.mockReturnValue(of(backlog(true, [epic, feature, userStory])));
      service.markReady.mockReturnValue(
        throwError(
          () =>
            new HttpErrorResponse({
              status: 409,
              error: {
                status: 409,
                message: 'The story does not meet the Definition of Ready',
                fieldErrors: [
                  { field: 'storyPoints', message: 'Estimate the story in story points' },
                  { field: 'acceptanceCriteria', message: 'Write the acceptance criteria' },
                ],
              },
            }),
        ),
      );
      const { fixture, el } = render();

      (el.querySelector('[aria-label="Mark Ready Plan a sprint"]') as HTMLButtonElement).click();
      fixture.detectChanges();

      const alert = el.querySelector('[role="alert"]');
      expect(alert?.textContent).toContain(
        'Not marked Ready: The story does not meet the Definition of Ready',
      );
      expect(Array.from(alert?.querySelectorAll('li') ?? []).map((li) => li.textContent)).toEqual([
        'Estimate the story in story points',
        'Write the acceptance criteria',
      ]);
      expect(badge(el)).toBe('New');
    });

    it('offers no Ready button to a developer or on another type', () => {
      service.backlog.mockReturnValue(of(backlog(false, [epic, feature, userStory], true)));
      const { el } = render();

      expect(el.querySelector('[aria-label^="Mark Ready"]')).toBeNull();
      expect(badge(el)).toBe('New');
    });
  });

  describe('assignment (US-19)', () => {
    const story: WorkItem = {
      ...epic,
      id: 4,
      type: 'USER_STORY',
      parentId: 2,
      title: 'Plan it',
      assignee: { id: 2, fullName: 'Karim Dev' },
      backup: { id: 3, fullName: 'Nour PO' },
    };
    const members = [
      { id: 2, fullName: 'Karim Dev' },
      { id: 3, fullName: 'Nour PO' },
    ];

    it('shows the assignee and the backup of a story, and Unassigned otherwise', () => {
      const task: WorkItem = {
        ...story,
        id: 5,
        type: 'TASK',
        parentId: 4,
        assignee: null,
        backup: null,
      };
      service.backlog.mockReturnValue(of(backlog(false, [epic, feature, story, task])));
      const { el } = render();

      const people = el.querySelector('[aria-label="Assigned to Karim Dev, backup Nour PO"]');
      expect(people?.textContent).toContain('KD');
      expect(people?.textContent).toContain('NP');
      expect(el.querySelector('[aria-label="Unassigned"]')).not.toBeNull();
      expect(el.querySelector('[aria-label^="Assign "]')).toBeNull();
    });

    it("lets the team lead assign, with the team's members, and shows the saved pair", () => {
      service.backlog.mockReturnValue(
        of({
          ...backlog(false, [epic, feature, { ...story, assignee: null, backup: null }]),
          canAssign: true,
          members,
        }),
      );
      dialog.open.mockReturnValue({ afterClosed: () => of(story) });
      const { fixture, el } = render();

      expect(el.querySelectorAll('[aria-label^="Assign "]')).toHaveLength(1);
      (el.querySelector('[aria-label="Assign Plan it"]') as HTMLButtonElement).click();
      fixture.detectChanges();

      expect(dialog.open.mock.calls[0][1].data).toEqual({
        projectId: 7,
        item: { ...story, assignee: null, backup: null },
        members,
      });
      expect(
        el.querySelector('[aria-label="Assigned to Karim Dev, backup Nour PO"]'),
      ).not.toBeNull();
    });

    it('offers no edit, assignment nor new task on a Done story', () => {
      const done: WorkItem = { ...story, state: 'DONE' };
      service.backlog.mockReturnValue(
        of({ ...backlog(true, [epic, feature, done]), canAssign: true, members }),
      );
      const { el } = render();

      expect(el.querySelector('[aria-label="Assign Plan it"]')).toBeNull();
      expect(el.querySelector('[aria-label="Edit user story Plan it"]')).toBeNull();
      expect(el.querySelector('[aria-label="Add a task to Plan it"]')).toBeNull();
      expect(el.querySelector('[aria-label="Edit feature Releases"]')).not.toBeNull();
    });
  });
});
