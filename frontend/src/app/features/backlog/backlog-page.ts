import { CdkDrag, CdkDragDrop, CdkDragHandle, CdkDropList } from '@angular/cdk/drag-drop';
import { NgTemplateOutlet } from '@angular/common';
import {
  ChangeDetectionStrategy,
  Component,
  computed,
  inject,
  input,
  OnInit,
  signal,
} from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSelectModule } from '@angular/material/select';
import { MatTooltipModule } from '@angular/material/tooltip';
import { RouterLink } from '@angular/router';
import { filter, finalize } from 'rxjs';
import { errorMessage, toApiError } from '../../core/api/api-error';
import { EmptyState, ErrorState } from '../../shared/states';
import {
  Backlog,
  BacklogFilter,
  buildTree,
  canEditType,
  CHILD_TYPE,
  filterTree,
  initials,
  isAssignable,
  isDone,
  isFiltering,
  mergeGroup,
  moveInGroup,
  NO_FILTER,
  PRIORITIES,
  priorityLabel,
  sortByRank,
  STATE_LABELS,
  TYPE_LABELS,
  WorkItem,
  WorkItemNode,
  WorkItemState,
  WorkItemType,
} from './backlog.model';
import { BacklogService } from './backlog.service';
import { AssignDialog, AssignDialogData } from './assign-dialog';
import { WorkItemDialog, WorkItemDialogData } from './work-item-dialog';

/**
 * The backlog of a project as a ranked tree: epics, features, user stories, tasks (US-07 to US-09). Items are
 * reordered among their siblings by drag and drop or from the keyboard, and filtered (US-11).
 */
@Component({
  selector: 'app-backlog-page',
  imports: [
    NgTemplateOutlet,
    RouterLink,
    CdkDropList,
    CdkDrag,
    CdkDragHandle,
    MatButtonModule,
    MatFormFieldModule,
    MatIconModule,
    MatProgressSpinnerModule,
    MatSelectModule,
    MatTooltipModule,
    EmptyState,
    ErrorState,
  ],
  templateUrl: './backlog-page.html',
  styleUrl: './backlog-page.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class BacklogPage implements OnInit {
  private readonly service = inject(BacklogService);
  private readonly dialog = inject(MatDialog);

  /** Route parameter `/projects/:id/backlog`. */
  readonly id = input.required<string>();

  protected readonly backlog = signal<Backlog | null>(null);
  protected readonly loading = signal(true);
  protected readonly error = signal<string | null>(null);
  /** What the server refused last (a move, a state change), with the reason and the field gaps. */
  protected readonly actionError = signal<ActionError | null>(null);
  /** A move is waiting for the server: the next one waits (US-11). */
  protected readonly moving = signal(false);

  protected readonly filters = signal<BacklogFilter>(NO_FILTER);
  protected readonly filtering = computed(() => isFiltering(this.filters()));

  protected readonly tree = computed(() =>
    filterTree(buildTree(sortByRank(this.backlog()?.items ?? [])), this.filters()),
  );

  protected readonly typeOptions = Object.entries(TYPE_LABELS) as [WorkItemType, string][];
  protected readonly stateOptions = Object.entries(STATE_LABELS) as [WorkItemState, string][];
  protected readonly priorityOptions = PRIORITIES;
  protected readonly priorityLabel = priorityLabel;
  protected readonly canEditType = canEditType;
  protected readonly isAssignable = isAssignable;
  protected readonly isDone = isDone;
  protected readonly initials = initials;

  protected typeLabel(type: WorkItemType): string {
    return TYPE_LABELS[type];
  }

  /** The type that can be added under this item (US-10), or null. */
  protected childType(item: WorkItem): WorkItemType | null {
    return CHILD_TYPE[item.type];
  }

  protected pointsLabel(item: WorkItem): string {
    return item.storyPoints === null ? 'Not estimated' : `${item.storyPoints} story points`;
  }

  protected hoursLabel(item: WorkItem): string {
    return `${item.remainingHours} hours remaining`;
  }

  protected stateLabel(item: WorkItem): string {
    return STATE_LABELS[item.state];
  }

  /** New ⇄ Ready on a user story, for whoever edits the stories (US-13). */
  protected canChangeReadiness(backlog: Backlog, item: WorkItem): boolean {
    return (
      backlog.canEdit &&
      item.type === 'USER_STORY' &&
      (item.state === 'NEW' || item.state === 'READY')
    );
  }

  protected toggleReady(item: WorkItem): void {
    const projectId = this.projectId();
    const change =
      item.state === 'NEW'
        ? this.service.markReady(projectId, item.id)
        : this.service.backToNew(projectId, item.id);
    this.actionError.set(null);
    change.subscribe({
      next: (saved) => this.upsert(saved),
      error: (err: unknown) =>
        this.actionError.set(
          actionError(item.state === 'NEW' ? 'Not marked Ready' : 'Not sent back to New', err),
        ),
    });
  }

  /** Whether the user may move this item: the same right as editing it, and no filter hiding siblings. */
  protected canMove(backlog: Backlog, item: WorkItem): boolean {
    return !this.filtering() && canEditType(backlog, item.type);
  }

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.loading.set(true);
    this.error.set(null);
    this.service.backlog(this.projectId()).subscribe({
      next: (backlog) => {
        this.backlog.set(backlog);
        this.loading.set(false);
      },
      error: (err: unknown) => {
        this.error.set(errorMessage(err));
        this.loading.set(false);
      },
    });
  }

  protected setFilter(change: Partial<BacklogFilter>): void {
    this.filters.update((current) => ({ ...current, ...change }));
  }

  protected clearFilters(): void {
    this.filters.set(NO_FILTER);
  }

  protected drop(
    event: CdkDragDrop<readonly WorkItemNode[], readonly WorkItemNode[], WorkItem>,
  ): void {
    if (event.previousIndex !== event.currentIndex) {
      this.move(event.item.data, event.currentIndex);
    }
  }

  /**
   * Shows the new order at once, then puts the server's answer in place. One move at a time, so answers
   * never arrive out of order. If the server refuses, the tree goes back to the order it had, then to the
   * server's current order (someone else may have moved items meanwhile).
   */
  protected move(item: WorkItem, target: number): void {
    const before = this.backlog();
    if (!before || this.moving()) {
      return;
    }
    this.moving.set(true);
    this.actionError.set(null);
    this.backlog.set({ ...before, items: moveInGroup(before.items, item, target) });
    this.service
      .move(this.projectId(), item.id, target)
      .pipe(finalize(() => this.moving.set(false)))
      .subscribe({
        next: (group) =>
          this.backlog.update((current) =>
            current ? { ...current, items: mergeGroup(current.items, group) } : current,
          ),
        error: (err: unknown) => {
          this.backlog.set(before);
          this.actionError.set(actionError('The new order was not saved', err));
          this.refresh();
        },
      });
  }

  /** Reloads the backlog without the loading state; on failure the restored order stays. */
  private refresh(): void {
    this.service.backlog(this.projectId()).subscribe({
      next: (backlog) => this.backlog.set(backlog),
      error: () => undefined,
    });
  }

  protected createEpic(): void {
    this.openDialog({ mode: 'create', projectId: this.projectId(), type: 'EPIC', parent: null });
  }

  protected createChild(parent: WorkItem, type: WorkItemType): void {
    this.openDialog({ mode: 'create', projectId: this.projectId(), type, parent });
  }

  protected edit(item: WorkItem): void {
    this.openDialog({ mode: 'edit', projectId: this.projectId(), item });
  }

  /** Who works on the item, read out for screen readers (US-19). */
  protected assignmentLabel(item: WorkItem): string {
    if (!item.assignee) {
      return 'Unassigned';
    }
    const backup = item.backup ? `, backup ${item.backup.fullName}` : '';
    return `Assigned to ${item.assignee.fullName}${backup}`;
  }

  /** The team lead chooses the assignee and the backup among the team's members (US-19). */
  protected assign(item: WorkItem): void {
    const members = this.backlog()?.members ?? [];
    this.dialog
      .open<AssignDialog, AssignDialogData, WorkItem>(AssignDialog, {
        data: { projectId: this.projectId(), item, members },
        width: '420px',
      })
      .afterClosed()
      .pipe(filter((saved): saved is WorkItem => !!saved))
      .subscribe((saved) => this.upsert(saved));
  }

  private projectId(): number {
    return Number(this.id());
  }

  /** Saved items are merged into the list without reloading the whole backlog. */
  private openDialog(data: WorkItemDialogData): void {
    this.dialog
      .open<WorkItemDialog, WorkItemDialogData, WorkItem>(WorkItemDialog, { data, width: '520px' })
      .afterClosed()
      .pipe(filter((saved): saved is WorkItem => !!saved))
      .subscribe((saved) => this.upsert(saved));
  }

  private upsert(saved: WorkItem): void {
    this.backlog.update((current) => {
      if (!current) {
        return current;
      }
      const exists = current.items.some((item) => item.id === saved.id);
      const items = exists
        ? current.items.map((item) => (item.id === saved.id ? saved : item))
        : [...current.items, saved];
      return { ...current, items };
    });
  }
}

/** A refused action as the page shows it: what failed, why, and each field gap (US-13). */
interface ActionError {
  readonly title: string;
  readonly message: string;
  readonly details: readonly string[];
}

function actionError(title: string, err: unknown): ActionError {
  return {
    title,
    message: errorMessage(err),
    details: (toApiError(err)?.fieldErrors ?? []).map((gap) => gap.message),
  };
}
