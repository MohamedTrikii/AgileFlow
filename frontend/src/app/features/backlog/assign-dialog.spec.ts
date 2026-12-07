import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { MAT_DIALOG_DATA, MatDialogRef } from '@angular/material/dialog';
import { of, throwError } from 'rxjs';
import { AssignDialog, AssignDialogData } from './assign-dialog';
import { Person, WorkItem } from './backlog.model';
import { BacklogService } from './backlog.service';

const karim: Person = { id: 2, fullName: 'Karim Dev' };
const lina: Person = { id: 1, fullName: 'Lina Lead' };
const nour: Person = { id: 3, fullName: 'Nour PO' };
const story: WorkItem = {
  id: 30,
  type: 'USER_STORY',
  parentId: 20,
  title: 'Plan a sprint',
  description: null,
  priority: 'MUST',
  state: 'READY',
  storyPoints: 3,
  acceptanceCriteria: 'Criteria',
  remainingHours: null,
  rank: 0,
  assignee: null,
  backup: null,
  createdAt: '2026-12-06T08:00:00Z',
  updatedAt: '2026-12-06T08:00:00Z',
};

describe('AssignDialog', () => {
  const service = { assign: vi.fn() };
  const dialogRef = { close: vi.fn() };

  async function setup(item: WorkItem = story) {
    vi.resetAllMocks();
    const data: AssignDialogData = { projectId: 7, item, members: [karim, lina, nour] };
    await TestBed.configureTestingModule({
      imports: [AssignDialog],
      providers: [
        { provide: BacklogService, useValue: service },
        { provide: MatDialogRef, useValue: dialogRef },
        { provide: MAT_DIALOG_DATA, useValue: data },
      ],
    }).compileComponents();
    const fixture = TestBed.createComponent(AssignDialog);
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    const component = fixture.componentInstance;
    const form = component['form'];
    const submit = () => {
      (el.querySelector('button[type="submit"]') as HTMLButtonElement).click();
      fixture.detectChanges();
    };
    return { fixture, el, component, form, submit };
  }

  it('sends the chosen pair and closes with the saved item', async () => {
    const { form, submit } = await setup();
    const saved = { ...story, assignee: karim, backup: nour };
    service.assign.mockReturnValue(of(saved));

    form.controls.assigneeId.setValue(2);
    form.controls.backupId.setValue(3);
    submit();

    expect(service.assign).toHaveBeenCalledWith(7, 30, { assigneeId: 2, backupId: 3 });
    expect(dialogRef.close).toHaveBeenCalledWith(saved);
  });

  it('keeps the backup off until there is an assignee, and never offers the assignee', async () => {
    const { component, form } = await setup();

    expect(form.controls.backupId.disabled).toBe(true);
    form.controls.assigneeId.setValue(2);

    expect(form.controls.backupId.enabled).toBe(true);
    expect(component['backupChoices']().map((choice: Person) => choice.id)).toEqual([1, 3]);
  });

  it('drops the backup when it becomes the assignee or the assignee is cleared', async () => {
    const { form } = await setup({ ...story, assignee: karim, backup: nour });

    form.controls.assigneeId.setValue(3);
    expect(form.controls.backupId.value).toBeNull();

    form.controls.backupId.setValue(2);
    form.controls.assigneeId.setValue(null);
    expect(form.controls.backupId.value).toBeNull();
    expect(form.controls.backupId.disabled).toBe(true);
  });

  it('lists an assignee who left the team, marked as such', async () => {
    const sami: Person = { id: 4, fullName: 'Sami Gone' };
    const { component } = await setup({ ...story, assignee: sami });

    const former = component['choices'].find((choice: Person) => choice.id === 4);
    expect(former).toEqual({ ...sami, former: true });
  });

  it('shows the server field error under its picker', async () => {
    const { fixture, form, submit } = await setup();
    service.assign.mockReturnValue(
      throwError(
        () =>
          new HttpErrorResponse({
            status: 400,
            error: {
              status: 400,
              message: 'The assignee must be an active member of this project’s team',
              fieldErrors: [
                {
                  field: 'assigneeId',
                  message: "The assignee must be an active member of this project's team",
                },
              ],
            },
          }),
      ),
    );

    form.controls.assigneeId.setValue(2);
    submit();
    fixture.detectChanges();

    expect(form.controls.assigneeId.getError('server')).toContain('active member');
    expect(dialogRef.close).not.toHaveBeenCalled();
  });

  it('shows any other refusal in a banner', async () => {
    const { el, submit } = await setup();
    service.assign.mockReturnValue(
      throwError(
        () =>
          new HttpErrorResponse({
            status: 403,
            error: { status: 403, message: 'Only the team lead assigns', fieldErrors: [] },
          }),
      ),
    );

    submit();

    expect(el.querySelector('[role="alert"]')?.textContent).toContain('Only the team lead assigns');
  });
});
