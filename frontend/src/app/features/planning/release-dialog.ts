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
import { toIsoDate } from '../projects/project-form/dates';
import { NAME_MAX, NAME_MIN, Release } from './planning.model';
import { clearServerDateErrorsTogether, endAfterStart, notBlank } from './planning-forms';
import { PlanningService } from './planning.service';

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

  protected readonly limits = { nameMin: NAME_MIN, nameMax: NAME_MAX };
  protected readonly saving = signal(false);
  protected readonly formError = signal<string | null>(null);

  protected readonly form = new FormGroup(
    {
      name: new FormControl('', {
        nonNullable: true,
        validators: [notBlank, Validators.minLength(NAME_MIN), Validators.maxLength(NAME_MAX)],
      }),
      startDate: new FormControl<Date | null>(null, { validators: [Validators.required] }),
      endDate: new FormControl<Date | null>(null, { validators: [Validators.required] }),
    },
    { validators: endAfterStart },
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
