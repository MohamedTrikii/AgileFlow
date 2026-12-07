import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { MAT_DIALOG_DATA, MatDialogRef } from '@angular/material/dialog';
import { of, throwError } from 'rxjs';
import { WorkItem } from './backlog.model';
import { BacklogService } from './backlog.service';
import { WorkItemDialog, WorkItemDialogData } from './work-item-dialog';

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

describe('WorkItemDialog', () => {
  const service = { create: vi.fn(), update: vi.fn() };
  const dialogRef = { close: vi.fn() };

  async function setup(data: WorkItemDialogData) {
    vi.resetAllMocks();
    await TestBed.configureTestingModule({
      imports: [WorkItemDialog],
      providers: [
        { provide: BacklogService, useValue: service },
        { provide: MatDialogRef, useValue: dialogRef },
        { provide: MAT_DIALOG_DATA, useValue: data },
      ],
    }).compileComponents();
    const fixture = TestBed.createComponent(WorkItemDialog);
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    const type = (name: string, value: string) => {
      const input = el.querySelector(`[formControlName="${name}"]`) as HTMLInputElement;
      input.value = value;
      input.dispatchEvent(new Event('input'));
    };
    const submit = () => {
      (el.querySelector('button[type="submit"]') as HTMLButtonElement).click();
      fixture.detectChanges();
    };
    return { fixture, el, type, submit };
  }

  it('creates a feature under its epic with a trimmed title', async () => {
    const saved = { ...epic, id: 2, type: 'FEATURE' as const, parentId: 1, title: 'Releases' };
    const { el, type, submit } = await setup({
      mode: 'create',
      projectId: 7,
      type: 'FEATURE',
      parent: epic,
    });
    service.create.mockReturnValue(of(saved));

    expect(el.textContent).toContain('New feature');
    expect(el.textContent).toContain('Under: Sprint planning');
    type('title', '  Releases  ');
    submit();

    expect(service.create).toHaveBeenCalledWith(7, {
      type: 'FEATURE',
      parentId: 1,
      title: 'Releases',
      description: null,
      priority: 'SHOULD',
      storyPoints: null,
      acceptanceCriteria: null,
      remainingHours: null,
    });
    expect(dialogRef.close).toHaveBeenCalledWith(saved);
  });

  it('does not call the API with a title shorter than 3 characters', async () => {
    const { el, type, submit } = await setup({
      mode: 'create',
      projectId: 7,
      type: 'EPIC',
      parent: null,
    });
    type('title', 'ab');
    submit();

    expect(service.create).not.toHaveBeenCalled();
    expect(el.textContent).toContain('At least 3 characters');
  });

  it('edits an item and shows a server error on the parent in the banner', async () => {
    const { el, submit } = await setup({ mode: 'edit', projectId: 7, item: epic });
    service.update.mockReturnValue(
      throwError(
        () =>
          new HttpErrorResponse({
            status: 403,
            error: { status: 403, message: 'Only the product owner', fieldErrors: [] },
          }),
      ),
    );

    expect(el.textContent).toContain('Edit epic');
    submit();

    expect(service.update).toHaveBeenCalledWith(7, 1, {
      title: 'Sprint planning',
      description: null,
      priority: 'MUST',
      storyPoints: null,
      acceptanceCriteria: null,
      remainingHours: null,
    });
    expect(el.querySelector('[role="alert"]')?.textContent).toContain('Only the product owner');
    expect(dialogRef.close).not.toHaveBeenCalled();
  });

  it('sends the story points and acceptance criteria of a user story', async () => {
    const feature = { ...epic, id: 2, type: 'FEATURE' as const, parentId: 1, title: 'Releases' };
    const { fixture, el, type, submit } = await setup({
      mode: 'create',
      projectId: 7,
      type: 'USER_STORY',
      parent: feature,
    });
    service.create.mockReturnValue(of({ ...feature, id: 3, type: 'USER_STORY', parentId: 2 }));
    const component = fixture.componentInstance as unknown as {
      form: { controls: { storyPoints: { setValue(v: number): void } } };
    };

    expect(el.textContent).toContain('Story points');
    type('title', 'Plan a sprint');
    type('acceptanceCriteria', '  Given a ready item  ');
    component.form.controls.storyPoints.setValue(5);
    submit();

    expect(service.create).toHaveBeenCalledWith(7, {
      type: 'USER_STORY',
      parentId: 2,
      title: 'Plan a sprint',
      description: null,
      priority: 'SHOULD',
      storyPoints: 5,
      acceptanceCriteria: 'Given a ready item',
      remainingHours: null,
    });
  });

  it('does not show the story fields for an epic', async () => {
    const { el } = await setup({ mode: 'create', projectId: 7, type: 'EPIC', parent: null });

    expect(el.textContent).not.toContain('Story points');
    expect(el.querySelector('[formControlName="acceptanceCriteria"]')).toBeNull();
  });

  describe('task (US-09)', () => {
    const userStory = {
      ...epic,
      id: 3,
      type: 'USER_STORY' as const,
      parentId: 2,
      title: 'Plan a sprint',
    };
    const createTask = () =>
      setup({ mode: 'create', projectId: 7, type: 'TASK', parent: userStory });

    it('sends the remaining hours of a task under its story', async () => {
      const { el, type, submit } = await createTask();
      service.create.mockReturnValue(of({ ...epic, id: 4, type: 'TASK', remainingHours: 6 }));

      expect(el.textContent).toContain('New task');
      expect(el.textContent).not.toContain('Story points');
      type('title', 'Write the migration');
      type('remainingHours', '6');
      submit();

      expect(service.create).toHaveBeenCalledWith(7, {
        type: 'TASK',
        parentId: 3,
        title: 'Write the migration',
        description: null,
        priority: 'SHOULD',
        storyPoints: null,
        acceptanceCriteria: null,
        remainingHours: 6,
      });
    });

    it('requires the remaining hours', async () => {
      const { el, type, submit } = await createTask();
      type('title', 'Write the migration');
      submit();

      expect(service.create).not.toHaveBeenCalled();
      expect(el.textContent).toContain('Remaining hours are required');
    });

    it.each([
      ['-1', 'Between 0 and 999.5 hours'],
      ['1000', 'Between 0 and 999.5 hours'],
      ['2.25', 'Use steps of 0.5 hour'],
    ])('refuses %s hours', async (hours, message) => {
      const { el, type, submit } = await createTask();
      type('title', 'Write the migration');
      type('remainingHours', hours);
      submit();

      expect(service.create).not.toHaveBeenCalled();
      expect(el.textContent).toContain(message);
    });

    it('does not ask for hours on a user story', async () => {
      const feature = { ...epic, id: 2, type: 'FEATURE' as const, parentId: 1 };
      const { el } = await setup({
        mode: 'create',
        projectId: 7,
        type: 'USER_STORY',
        parent: feature,
      });

      expect(el.querySelector('[formControlName="remainingHours"]')).toBeNull();
    });
  });

  describe('Ready story (US-13)', () => {
    const readyStory = {
      ...epic,
      id: 3,
      type: 'USER_STORY' as const,
      parentId: 2,
      title: 'Plan a sprint',
      state: 'READY' as const,
      storyPoints: 5,
      acceptanceCriteria: 'Given a ready item',
    };

    it('keeps the Definition of Ready: no 13, no "not estimated", criteria required', async () => {
      const { fixture, el, type, submit } = await setup({
        mode: 'edit',
        projectId: 7,
        item: readyStory,
      });
      const component = fixture.componentInstance as unknown as { storyPoints: number[] };

      expect(component.storyPoints).toEqual([1, 2, 3, 5, 8]);
      expect(el.textContent).toContain('The story is Ready: it keeps 8 points or less.');
      type('acceptanceCriteria', '   ');
      submit();

      expect(service.update).not.toHaveBeenCalled();
      expect(el.textContent).toContain('A Ready story keeps its acceptance criteria');
    });

    it('still offers every value on a New story', async () => {
      const { fixture } = await setup({
        mode: 'edit',
        projectId: 7,
        item: { ...readyStory, state: 'NEW' },
      });

      expect(
        (fixture.componentInstance as unknown as { storyPoints: number[] }).storyPoints,
      ).toEqual([1, 2, 3, 5, 8, 13]);
    });
  });
});
