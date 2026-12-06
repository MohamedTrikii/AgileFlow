import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { MAT_DIALOG_DATA, MatDialogRef } from '@angular/material/dialog';
import { of, throwError } from 'rxjs';
import { Release } from './planning.model';
import { PlanningService } from './planning.service';
import { ReleaseDialog } from './release-dialog';

const saved: Release = {
  id: 1,
  name: 'R1 Foundations',
  startDate: '2027-01-04',
  endDate: '2027-02-26',
  weeks: 8,
  sprints: [],
};

function conflict(field: string, message: string): HttpErrorResponse {
  return new HttpErrorResponse({
    status: 409,
    error: { status: 409, message, fieldErrors: [{ field, message }] },
  });
}

describe('ReleaseDialog', () => {
  const service = { createRelease: vi.fn() };
  const dialogRef = { close: vi.fn() };

  async function setup() {
    vi.resetAllMocks();
    await TestBed.configureTestingModule({
      imports: [ReleaseDialog],
      providers: [
        { provide: PlanningService, useValue: service },
        { provide: MatDialogRef, useValue: dialogRef },
        { provide: MAT_DIALOG_DATA, useValue: { projectId: 7 } },
      ],
    }).compileComponents();
    const fixture = TestBed.createComponent(ReleaseDialog);
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    const form = fixture.componentInstance['form'];
    const fill = (name: string, start: Date | null, end: Date | null) => {
      form.setValue({ name, startDate: start, endDate: end });
      fixture.detectChanges();
    };
    const submit = () => {
      (el.querySelector('button[type="submit"]') as HTMLButtonElement).click();
      fixture.detectChanges();
    };
    return { fixture, el, form, fill, submit };
  }

  it('creates the release with a trimmed name and calendar dates', async () => {
    const { fill, submit } = await setup();
    service.createRelease.mockReturnValue(of(saved));

    fill('  R1 Foundations  ', new Date(2027, 0, 4), new Date(2027, 1, 26));
    submit();

    expect(service.createRelease).toHaveBeenCalledWith(7, {
      name: 'R1 Foundations',
      startDate: '2027-01-04',
      endDate: '2027-02-26',
    });
    expect(dialogRef.close).toHaveBeenCalledWith(saved);
  });

  it('sends nothing while the name or a date is missing', async () => {
    const { el, fill, submit } = await setup();

    fill('   ', null, null);
    submit();

    expect(service.createRelease).not.toHaveBeenCalled();
    expect(el.textContent).toContain('Name is required');
    expect(el.textContent).toContain('Start date is required');
    expect(el.textContent).toContain('End date is required');
  });

  it('refuses an end on or before the start', async () => {
    const { el, fill, submit } = await setup();

    fill('R1 Foundations', new Date(2027, 0, 4), new Date(2027, 0, 4));
    submit();

    expect(service.createRelease).not.toHaveBeenCalled();
    expect(el.textContent).toContain('The end date must be after the start date.');
  });

  it('shows an overlap under the start date and lets a new end date clear it', async () => {
    const { el, form, fill, submit } = await setup();
    service.createRelease.mockReturnValueOnce(
      throwError(() => conflict('startDate', 'Overlaps the release "R0 Early"')),
    );

    fill('R1 Foundations', new Date(2027, 0, 4), new Date(2027, 1, 26));
    submit();

    expect(dialogRef.close).not.toHaveBeenCalled();
    expect(el.textContent).toContain('Overlaps the release "R0 Early"');
    expect(form.controls.startDate.hasError('server')).toBe(true);

    form.controls.endDate.setValue(new Date(2027, 1, 19));
    expect(form.controls.startDate.hasError('server')).toBe(false);

    service.createRelease.mockReturnValueOnce(of(saved));
    submit();
    expect(service.createRelease).toHaveBeenCalledTimes(2);
    expect(dialogRef.close).toHaveBeenCalledWith(saved);
  });

  it('shows a duplicate name under the name', async () => {
    const { el, form, fill, submit } = await setup();
    service.createRelease.mockReturnValue(
      throwError(() => conflict('name', 'A release named "R1 Foundations" already exists')),
    );

    fill('r1 foundations', new Date(2027, 0, 4), new Date(2027, 1, 26));
    submit();

    expect(form.controls.name.hasError('server')).toBe(true);
    expect(el.textContent).toContain('already exists');
  });

  it('shows a refusal without a field above the form', async () => {
    const { el, fill, submit } = await setup();
    service.createRelease.mockReturnValue(
      throwError(
        () =>
          new HttpErrorResponse({
            status: 403,
            error: {
              status: 403,
              message: 'Only an administrator or the team lead can create releases',
              fieldErrors: [],
            },
          }),
      ),
    );

    fill('R1 Foundations', new Date(2027, 0, 4), new Date(2027, 1, 26));
    submit();

    expect(el.querySelector('.banner.error')?.textContent).toContain('team lead');
    expect(dialogRef.close).not.toHaveBeenCalled();
  });
});
