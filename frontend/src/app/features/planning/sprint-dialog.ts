import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { provideNativeDateAdapter } from '@angular/material/core';
import { MatDatepickerModule } from '@angular/material/datepicker';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { applyFieldErrors, errorMessage, toApiError } from '../../core/api/api-error';
import { fromIsoDate, toIsoDate } from '../projects/project-form/dates';
import {
  NAME_MAX,
  NAME_MIN,
  Release,
  Sprint,
  SPRINT_CAPACITY_MAX,
  SPRINT_CAPACITY_MIN,
  SPRINT_GOAL_MAX,
  SPRINT_MAX_DAYS,
} from './planning.model';
import {
  atMostDays,
  clearServerDateErrorsTogether,
  endAfterStart,
  notBlank,
} from './planning-forms';
import { PlanningService } from './planning.service';

export interface SprintDialogData {
  readonly projectId: number;
  readonly release: Release;
}

/** Form to create a planned sprint in a release; closes with the saved sprint (US-15). */
@Component({
  selector: 'app-sprint-dialog',
  imports: [
    ReactiveFormsModule,
    MatButtonModule,
    MatDatepickerModule,
    MatDialogModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatProgressSpinnerModule,
  ],
  providers: [provideNativeDateAdapter()],
  templateUrl: './sprint-dialog.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SprintDialog {
  private readonly service = inject(PlanningService);
  private readonly dialogRef = inject<MatDialogRef<SprintDialog, Sprint>>(MatDialogRef);
  protected readonly data = inject<SprintDialogData>(MAT_DIALOG_DATA);

  /** The datepickers offer only the release's days. */
  protected readonly releaseStart = fromIsoDate(this.data.release.startDate);
  protected readonly releaseEnd = fromIsoDate(this.data.release.endDate);
  protected readonly limits = {
    nameMin: NAME_MIN,
    nameMax: NAME_MAX,
    goalMax: SPRINT_GOAL_MAX,
    maxDays: SPRINT_MAX_DAYS,
    capacityMin: SPRINT_CAPACITY_MIN,
    capacityMax: SPRINT_CAPACITY_MAX,
  };
  protected readonly saving = signal(false);
  protected readonly formError = signal<string | null>(null);

  protected readonly form = new FormGroup(
    {
      name: new FormControl('', {
        nonNullable: true,
        validators: [notBlank, Validators.minLength(NAME_MIN), Validators.maxLength(NAME_MAX)],
      }),
      goal: new FormControl('', {
        nonNullable: true,
        validators: [Validators.maxLength(SPRINT_GOAL_MAX)],
      }),
      startDate: new FormControl<Date | null>(null, { validators: [Validators.required] }),
      endDate: new FormControl<Date | null>(null, { validators: [Validators.required] }),
      capacity: new FormControl<number | null>(null, {
        validators: [
          Validators.required,
          Validators.min(SPRINT_CAPACITY_MIN),
          Validators.max(SPRINT_CAPACITY_MAX),
          Validators.pattern(/^\d+$/),
        ],
      }),
    },
    { validators: [endAfterStart, atMostDays(SPRINT_MAX_DAYS)] },
  );

  constructor() {
    clearServerDateErrorsTogether(this.form.controls.startDate, this.form.controls.endDate);
  }

  protected save(): void {
    this.formError.set(null);
    if (this.form.invalid || this.saving()) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    this.saving.set(true);
    this.service
      .createSprint(this.data.projectId, this.data.release.id, {
        name: v.name.trim(),
        goal: v.goal.trim() || null,
        startDate: toIsoDate(v.startDate) ?? '',
        endDate: toIsoDate(v.endDate) ?? '',
        capacity: v.capacity ?? 0,
      })
      .subscribe({
        next: (saved) => this.dialogRef.close(saved),
        error: (err: unknown) => {
          this.saving.set(false);
          applyFieldErrors(this.form, err);
          if ((toApiError(err)?.fieldErrors.length ?? 0) === 0) {
            this.formError.set(errorMessage(err));
          }
        },
      });
  }
}
