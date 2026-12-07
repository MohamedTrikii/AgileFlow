import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import {
  AbstractControl,
  FormControl,
  FormGroup,
  ReactiveFormsModule,
  ValidationErrors,
  Validators,
} from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSelectModule } from '@angular/material/select';
import { Observable } from 'rxjs';
import { applyFieldErrors, errorMessage, toApiError } from '../../core/api/api-error';
import {
  ACCEPTANCE_CRITERIA_MAX,
  DESCRIPTION_MAX,
  isHalfHourStep,
  MAX_READY_POINTS,
  Priority,
  REMAINING_HOURS_MAX,
  REMAINING_HOURS_STEP,
  STORY_POINTS,
  PRIORITIES,
  TITLE_MAX,
  TITLE_MIN,
  TYPE_LABELS,
  UpdateWorkItemPayload,
  WorkItem,
  WorkItemType,
} from './backlog.model';
import { BacklogService } from './backlog.service';

/** Required, and spaces alone do not count (the server trims them away). */
function notBlank(control: AbstractControl<string>): ValidationErrors | null {
  return control.value.trim() ? null : { required: true };
}

/** A number of hours must be a whole number of half hours. */
function halfHourStep(control: AbstractControl<number | null>): ValidationErrors | null {
  const hours = control.value;
  return hours === null || isHalfHourStep(hours) ? null : { halfHour: true };
}

/** Create a child of `parent` (or an epic when `parent` is null), or edit `item`. */
export type WorkItemDialogData =
  | {
      readonly mode: 'create';
      readonly projectId: number;
      readonly type: WorkItemType;
      readonly parent: WorkItem | null;
    }
  | { readonly mode: 'edit'; readonly projectId: number; readonly item: WorkItem };

/** Form to create or edit a backlog item; closes with the saved item. */
@Component({
  selector: 'app-work-item-dialog',
  imports: [
    ReactiveFormsModule,
    MatButtonModule,
    MatDialogModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatProgressSpinnerModule,
    MatSelectModule,
  ],
  templateUrl: './work-item-dialog.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class WorkItemDialog {
  private readonly service = inject(BacklogService);
  private readonly dialogRef = inject<MatDialogRef<WorkItemDialog, WorkItem>>(MatDialogRef);
  protected readonly data = inject<WorkItemDialogData>(MAT_DIALOG_DATA);

  private readonly initial = this.data.mode === 'edit' ? this.data.item : null;

  protected readonly itemType: WorkItemType =
    this.data.mode === 'edit' ? this.data.item.type : this.data.type;
  /** Story points and acceptance criteria only exist on a user story (US-08). */
  protected readonly isStory = this.itemType === 'USER_STORY';
  /** A story past New keeps meeting the Definition of Ready (US-13): the form does not offer to break it. */
  protected readonly keepsReady = this.isStory && (this.initial?.state ?? 'NEW') !== 'NEW';
  /** Remaining hours only exist on a task, where they are required (US-09). */
  protected readonly isTask = this.itemType === 'TASK';

  protected readonly priorities = PRIORITIES;
  protected readonly storyPoints = this.keepsReady
    ? STORY_POINTS.filter((points) => points <= MAX_READY_POINTS)
    : STORY_POINTS;
  protected readonly maxReadyPoints = MAX_READY_POINTS;
  protected readonly limits = {
    titleMin: TITLE_MIN,
    titleMax: TITLE_MAX,
    descriptionMax: DESCRIPTION_MAX,
    criteriaMax: ACCEPTANCE_CRITERIA_MAX,
    hoursMax: REMAINING_HOURS_MAX,
    hoursStep: REMAINING_HOURS_STEP,
  };
  protected readonly saving = signal(false);
  protected readonly formError = signal<string | null>(null);

  protected readonly heading = `${this.initial ? 'Edit' : 'New'} ${TYPE_LABELS[this.itemType].toLowerCase()}`;
  protected readonly parentTitle =
    this.data.mode === 'create' ? (this.data.parent?.title ?? null) : null;

  protected readonly form = new FormGroup({
    title: new FormControl(this.initial?.title ?? '', {
      nonNullable: true,
      validators: [
        Validators.required,
        Validators.minLength(TITLE_MIN),
        Validators.maxLength(TITLE_MAX),
      ],
    }),
    description: new FormControl(this.initial?.description ?? '', {
      nonNullable: true,
      validators: [Validators.maxLength(DESCRIPTION_MAX)],
    }),
    priority: new FormControl<Priority>(this.initial?.priority ?? 'SHOULD', {
      nonNullable: true,
      validators: [Validators.required],
    }),
    storyPoints: new FormControl<number | null>(this.initial?.storyPoints ?? null, {
      validators: this.keepsReady ? [Validators.required] : [],
    }),
    acceptanceCriteria: new FormControl(this.initial?.acceptanceCriteria ?? '', {
      nonNullable: true,
      validators: this.keepsReady
        ? [notBlank, Validators.maxLength(ACCEPTANCE_CRITERIA_MAX)]
        : [Validators.maxLength(ACCEPTANCE_CRITERIA_MAX)],
    }),
    remainingHours: new FormControl<number | null>(this.initial?.remainingHours ?? null, {
      validators: this.isTask
        ? [
            Validators.required,
            Validators.min(0),
            Validators.max(REMAINING_HOURS_MAX),
            halfHourStep,
          ]
        : [],
    }),
  });

  protected save(): void {
    this.formError.set(null);
    if (this.form.invalid || this.saving()) {
      this.form.markAllAsTouched();
      return;
    }
    this.saving.set(true);
    this.save$().subscribe({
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

  private save$(): Observable<WorkItem> {
    const content = this.content();
    const data = this.data;
    if (data.mode === 'edit') {
      return this.service.update(data.projectId, data.item.id, content);
    }
    return this.service.create(data.projectId, {
      ...content,
      type: data.type,
      parentId: data.parent?.id ?? null,
    });
  }

  private content(): UpdateWorkItemPayload {
    const v = this.form.getRawValue();
    return {
      title: v.title.trim(),
      description: v.description.trim() || null,
      priority: v.priority,
      storyPoints: this.isStory ? v.storyPoints : null,
      acceptanceCriteria: this.isStory ? v.acceptanceCriteria.trim() || null : null,
      remainingHours: this.isTask ? v.remainingHours : null,
    };
  }
}
