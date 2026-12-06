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
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatTooltipModule } from '@angular/material/tooltip';
import { NgTemplateOutlet } from '@angular/common';
import { RouterLink } from '@angular/router';
import { filter } from 'rxjs';
import { errorMessage } from '../../core/api/api-error';
import { EmptyState, ErrorState } from '../../shared/states';
import {
  Backlog,
  buildTree,
  canEditType,
  CHILD_TYPE,
  priorityLabel,
  TYPE_LABELS,
  WorkItem,
  WorkItemType,
} from './backlog.model';
import { BacklogService } from './backlog.service';
import { WorkItemDialog, WorkItemDialogData } from './work-item-dialog';

/** The backlog of a project as a tree: epics, features, user stories, tasks (US-07, US-08, US-09). */
@Component({
  selector: 'app-backlog-page',
  imports: [
    NgTemplateOutlet,
    RouterLink,
    MatButtonModule,
    MatIconModule,
    MatProgressSpinnerModule,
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

  protected readonly tree = computed(() => buildTree(this.backlog()?.items ?? []));
  protected readonly priorityLabel = priorityLabel;
  protected readonly canEditType = canEditType;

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

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.loading.set(true);
    this.error.set(null);
    this.service.backlog(Number(this.id())).subscribe({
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

  protected createEpic(): void {
    this.openDialog({ mode: 'create', projectId: this.projectId(), type: 'EPIC', parent: null });
  }

  protected createChild(parent: WorkItem, type: WorkItemType): void {
    this.openDialog({ mode: 'create', projectId: this.projectId(), type, parent });
  }

  protected edit(item: WorkItem): void {
    this.openDialog({ mode: 'edit', projectId: this.projectId(), item });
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
