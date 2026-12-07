import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { MAT_DIALOG_DATA, MatDialogRef } from '@angular/material/dialog';
import { of, throwError } from 'rxjs';
import { Release, Sprint } from './planning.model';
import { PlanningService } from './planning.service';
import { SprintDialog } from './sprint-dialog';

const r1: Release = {
  id: 3,
  name: 'R1 Foundations',
  startDate: '2027-01-04',
  endDate: '2027-02-26',
  weeks: 8,
  sprints: [],
};
const saved: Sprint = {
  id: 1,
  releaseId: 3,
  name: 'Sprint 1',
  goal: 'Plan releases',
  startDate: '2027-01-04',
  endDate: '2027-01-15',
  capacity: 30,
  state: 'PLANNED',
  load: 0,
};

describe('SprintDialog', () => {
  const service = { createSprint: vi.fn() };
  const dialogRef = { close: vi.fn() };

  async function setup() {
    vi.resetAllMocks();
    await TestBed.configureTestingModule({
      imports: [SprintDialog],
      providers: [
        { provide: PlanningService, useValue: service },
        { provide: MatDialogRef, useValue: dialogRef },
        { provide: MAT_DIALOG_DATA, useValue: { projectId: 7, release: r1 } },
      ],
    }).compileComponents();
    const fixture = TestBed.createComponent(SprintDialog);
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    const form = fixture.componentInstance['form'];
    const fill = (
      name: string,
      start: Date | null,
      end: Date | null,
      capacity: number | null,
      goal = '',
    ) => {
      form.setValue({ name, goal, startDate: start, endDate: end, capacity });
      fixture.detectChanges();
    };
    const submit = () => {
      (el.querySelector('button[type="submit"]') as HTMLButtonElement).click();
      fixture.detectChanges();
    };
    return { el, form, fill, submit };
  }

  it('creates the sprint in its release with trimmed text and calendar dates', async () => {
    const { el, fill, submit } = await setup();
    service.createSprint.mockReturnValue(of(saved));

    expect(el.textContent).toContain('In: R1 Foundations');
    fill('  Sprint 1 ', new Date(2027, 0, 4), new Date(2027, 0, 15), 30, '  Plan releases  ');
    submit();

    expect(service.createSprint).toHaveBeenCalledWith(7, 3, {
      name: 'Sprint 1',
      goal: 'Plan releases',
      startDate: '2027-01-04',
      endDate: '2027-01-15',
      capacity: 30,
    });
    expect(dialogRef.close).toHaveBeenCalledWith(saved);
  });

  it('sends no goal when it is left blank', async () => {
    const { fill, submit } = await setup();
    service.createSprint.mockReturnValue(of(saved));

    fill('Sprint 1', new Date(2027, 0, 4), new Date(2027, 0, 15), 30, '   ');
    submit();

    expect(service.createSprint.mock.calls[0][2].goal).toBeNull();
  });

  it('wants a whole capacity from 1 to 999', async () => {
    const { el, form, fill, submit } = await setup();

    for (const capacity of [null, 0, 1000, 2.5]) {
      fill('Sprint 1', new Date(2027, 0, 4), new Date(2027, 0, 15), capacity);
      submit();
      expect(form.controls.capacity.invalid).toBe(true);
    }
    expect(service.createSprint).not.toHaveBeenCalled();
    expect(el.textContent).toContain('A whole number from 1 to 999');
  });

  it('refuses a sprint longer than four weeks', async () => {
    const { el, fill, submit } = await setup();

    fill('Sprint 1', new Date(2027, 0, 4), new Date(2027, 1, 1), 30);
    submit();

    expect(service.createSprint).not.toHaveBeenCalled();
    expect(el.textContent).toContain('A sprint lasts at most 4 weeks (28 days).');
  });

  it('refuses dates outside the release', async () => {
    const { form, fill, submit } = await setup();

    fill('Sprint 1', new Date(2027, 0, 3), new Date(2027, 0, 15), 30);
    submit();

    expect(form.controls.startDate.hasError('matDatepickerMin')).toBe(true);
    expect(service.createSprint).not.toHaveBeenCalled();
  });

  it('shows an overlap under the start date and lets a new date clear it', async () => {
    const { el, form, fill, submit } = await setup();
    const message = 'Overlaps the sprint "Sprint 0"';
    service.createSprint.mockReturnValueOnce(
      throwError(
        () =>
          new HttpErrorResponse({
            status: 409,
            error: { status: 409, message, fieldErrors: [{ field: 'startDate', message }] },
          }),
      ),
    );

    fill('Sprint 1', new Date(2027, 0, 4), new Date(2027, 0, 15), 30);
    submit();

    expect(el.textContent).toContain(message);
    form.controls.startDate.setValue(new Date(2027, 0, 5));
    expect(form.controls.startDate.hasError('server')).toBe(false);
    expect(dialogRef.close).not.toHaveBeenCalled();
  });
});
