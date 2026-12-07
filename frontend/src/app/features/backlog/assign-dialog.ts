import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormControl, FormGroup, ReactiveFormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSelectModule } from '@angular/material/select';
import { applyFieldErrors, errorMessage, toApiError } from '../../core/api/api-error';
import { Person, TYPE_LABELS, WorkItem } from './backlog.model';
import { BacklogService } from './backlog.service';

export interface AssignDialogData {
  readonly projectId: number;
  readonly item: WorkItem;
  /** The team's active members, by name. */
  readonly members: readonly Person[];
}

/** Chooses the assignee and the backup of a story or a task (US-19); closes with the saved item. */
@Component({
  selector: 'app-assign-dialog',
  imports: [
    ReactiveFormsModule,
    MatButtonModule,
    MatDialogModule,
    MatFormFieldModule,
    MatIconModule,
    MatProgressSpinnerModule,
    MatSelectModule,
  ],
  templateUrl: './assign-dialog.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AssignDialog {
  private readonly service = inject(BacklogService);
  private readonly dialogRef = inject<MatDialogRef<AssignDialog, WorkItem>>(MatDialogRef);
  protected readonly data = inject<AssignDialogData>(MAT_DIALOG_DATA);

  protected readonly heading = `Assign the ${TYPE_LABELS[this.data.item.type].toLowerCase()}`;
  protected readonly saving = signal(false);
  protected readonly formError = signal<string | null>(null);

  protected readonly form = new FormGroup({
    assigneeId: new FormControl<number | null>(this.data.item.assignee?.id ?? null),
    backupId: new FormControl<number | null>(this.data.item.backup?.id ?? null),
  });

  private readonly assigneeId = toSignal(this.form.controls.assigneeId.valueChanges, {
    initialValue: this.form.controls.assigneeId.value,
  });

  /**
   * The team's active members, and whoever is assigned now but no longer is one (left the team or was
   * deactivated): shown so the picker is not blank, and refused by the server until replaced.
   */
  protected readonly choices: readonly Choice[] = withFormerMembers(this.data.members, [
    this.data.item.assignee,
    this.data.item.backup,
  ]);

  /** The backup is someone else than the assignee, and only once there is an assignee. */
  protected readonly backupChoices = computed(() =>
    this.choices.filter((choice) => choice.id !== this.assigneeId()),
  );

  constructor() {
    this.followAssignee(this.form.controls.assigneeId.value);
    this.form.controls.assigneeId.valueChanges.subscribe((assigneeId) =>
      this.followAssignee(assigneeId),
    );
  }

  /** No backup without an assignee, and never the assignee as their own backup. */
  private followAssignee(assigneeId: number | null): void {
    const backup = this.form.controls.backupId;
    if (assigneeId === null || backup.value === assigneeId) {
      backup.setValue(null);
    }
    if (assigneeId === null) {
      backup.disable({ emitEvent: false });
    } else {
      backup.enable({ emitEvent: false });
    }
  }

  protected save(): void {
    if (this.saving()) {
      return;
    }
    this.formError.set(null);
    this.saving.set(true);
    const { assigneeId, backupId } = this.form.getRawValue();
    this.service
      .assign(this.data.projectId, this.data.item.id, { assigneeId, backupId })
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

/** A person the pickers offer; `former` when no longer an active member of the team. */
interface Choice extends Person {
  readonly former: boolean;
}

function withFormerMembers(
  members: readonly Person[],
  assigned: readonly (Person | null)[],
): Choice[] {
  const choices: Choice[] = members.map((member) => ({ ...member, former: false }));
  for (const person of assigned) {
    if (person && !choices.some((choice) => choice.id === person.id)) {
      choices.push({ ...person, former: true });
    }
  }
  return choices;
}
