import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import {
  AbstractControl,
  FormControl,
  FormGroup,
  ReactiveFormsModule,
  ValidationErrors,
  Validators,
} from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { provideNativeDateAdapter } from '@angular/material/core';
import { MatDatepickerModule } from '@angular/material/datepicker';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { merge } from 'rxjs';
import { applyFieldErrors, errorMessage, toApiError } from '../../core/api/api-error';
import { toIsoDate } from '../projects/project-form/dates';
import { Release, RELEASE_NAME_MAX, RELEASE_NAME_MIN } from './planning.model';
import { PlanningService } from './planning.service';

/** Required, and spaces alone do not count (the server trims them away). */
function notBlank(control: AbstractControl<string>): ValidationErrors | null {
  return control.value.trim() ? null : { required: true };
}

/** The end must be strictly after the start (same rule as the backend). */
function endAfterStart(group: AbstractControl): ValidationErrors | null {
  const start = group.get('startDate')?.value as Date | null;
  const end = group.get('endDate')?.value as Date | null;
  return start && end && end <= start ? { endAfterStart: true } : null;
}

export interface ReleaseDialogData {
  readonly projectId: number;
}

/** Form to create a release; closes with the saved release (US-14). */
@Component({
  selector: 'app-release-dialog',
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
  templateUrl: './release-dialog.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ReleaseDialog {
  private readonly service = inject(PlanningService);
  private readonly dialogRef = inject<MatDialogRef<ReleaseDialog, Release>>(MatDialogRef);
  private readonly data = inject<ReleaseDialogData>(MAT_DIALOG_DATA);

  protected readonly limits = { nameMin: RELEASE_NAME_MIN, nameMax: RELEASE_NAME_MAX };
  protected readonly saving = signal(false);
  protected readonly formError = signal<string | null>(null);

  protected readonly form = new FormGroup(
    {
      name: new FormControl('', {
        nonNullable: true,
        validators: [
          notBlank,
          Validators.minLength(RELEASE_NAME_MIN),
          Validators.maxLength(RELEASE_NAME_MAX),
        ],
      }),
      startDate: new FormControl<Date | null>(null, { validators: [Validators.required] }),
      endDate: new FormControl<Date | null>(null, { validators: [Validators.required] }),
    },
    { validators: endAfterStart },
  );

  constructor() {
    // The server reports an overlap or a date outside the project on one date, but either date can fix it:
    // a change to one date clears the server's message on both, so the form can be sent again.
    const { startDate, endDate } = this.form.controls;
    merge(startDate.valueChanges, endDate.valueChanges)
      .pipe(takeUntilDestroyed())
      .subscribe(() => {
        for (const control of [startDate, endDate]) {
          if (control.hasError('server')) {
            control.updateValueAndValidity({ emitEvent: false });
          }
        }
      });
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
      .createRelease(this.data.projectId, {
        name: v.name.trim(),
        startDate: toIsoDate(v.startDate) ?? '',
        endDate: toIsoDate(v.endDate) ?? '',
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
