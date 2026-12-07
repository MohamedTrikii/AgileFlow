import { CdkDrag, CdkDragDrop, CdkDropList, CdkDropListGroup } from '@angular/cdk/drag-drop';
import { DatePipe, NgTemplateOutlet } from '@angular/common';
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
import { RouterLink } from '@angular/router';
import { filter, finalize, Observable } from 'rxjs';
import { errorMessage } from '../../core/api/api-error';
import { ConfirmDialog, ConfirmDialogData } from '../../shared/confirm-dialog';
import { EmptyState, ErrorState } from '../../shared/states';
import { initials, priorityLabel, WorkItem } from '../backlog/backlog.model';
import { LoadBar } from './load-bar';
import {
  isOpenForPlanning,
  SPRINT_STATE_LABELS,
  SprintPlan,
  expectedOutcome,
  outcomeLabel,
  SprintOutcome,
  startBlocker,
  storiesLabel,
} from './planning.model';
import { PlanningService } from './planning.service';

/**
 * The planning screen of one sprint (US-16): the project's Ready stories on one side, the sprint's on the other,
 * and its load against its capacity. The team lead moves stories between them with buttons or by drag and drop.
 */
@Component({
  selector: 'app-sprint-page',
  imports: [
    DatePipe,
    NgTemplateOutlet,
    RouterLink,
    CdkDropListGroup,
    CdkDropList,
    CdkDrag,
    MatButtonModule,
    MatIconModule,
    MatProgressSpinnerModule,
    MatTooltipModule,
    EmptyState,
    ErrorState,
    LoadBar,
  ],
  templateUrl: './sprint-page.html',
  styleUrl: './sprint-page.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SprintPage implements OnInit {
  private readonly service = inject(PlanningService);
  private readonly dialog = inject(MatDialog);

  /** Route parameters `/projects/:id/sprints/:sprintId`. */
  readonly id = input.required<string>();
  readonly sprintId = input.required<string>();

  protected readonly plan = signal<SprintPlan | null>(null);
  protected readonly loading = signal(true);
  protected readonly error = signal<string | null>(null);
  /** What the server refused last. */
  protected readonly actionError = signal<string | null>(null);
  /** A change is waiting for the server: the next one waits. */
  protected readonly busy = signal(false);
  /** What the sprint delivered, once the team lead has closed it here (US-18). */
  protected readonly outcome = signal<SprintOutcome | null>(null);
  protected readonly outcomeLabel = outcomeLabel;

  /** The team lead closes the active sprint. */
  protected readonly canClose = computed(() => {
    const plan = this.plan();
    return !!plan && plan.canManage && plan.sprint.state === 'ACTIVE';
  });

  /** The team lead changes what the sprint holds, until it starts. */
  protected readonly canPlan = computed(() => {
    const plan = this.plan();
    return !!plan && plan.canManage && isOpenForPlanning(plan.sprint);
  });

  /** Why the sprint cannot start yet, shown before the team lead tries (US-17). */
  protected readonly blocker = computed(() => {
    const plan = this.plan();
    return plan ? startBlocker(plan) : null;
  });

  protected readonly priorityLabel = priorityLabel;
  protected readonly initials = initials;

  protected stateLabel(plan: SprintPlan): string {
    return SPRINT_STATE_LABELS[plan.sprint.state];
  }

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.loading.set(true);
    this.error.set(null);
    this.service.sprint(this.projectId(), Number(this.sprintId())).subscribe({
      next: (plan) => {
        this.plan.set(plan);
        this.loading.set(false);
      },
      error: (err: unknown) => {
        this.error.set(errorMessage(err));
        this.loading.set(false);
      },
    });
  }

  /**
   * Starts the sprint after a confirmation (US-17). The server checks the capacity and that no other sprint is
   * active; a refusal shows its reason in the banner.
   */
  protected start(plan: SprintPlan): void {
    const data: ConfirmDialogData = {
      title: `Start ${plan.sprint.name}?`,
      message:
        `${storiesLabel(plan.stories.length)}, ${plan.sprint.load} of ${plan.sprint.capacity} points. ` +
        'Once started, what the sprint holds no longer changes.',
      confirmLabel: 'Start sprint',
    };
    this.dialog
      .open<ConfirmDialog, ConfirmDialogData, boolean>(ConfirmDialog, { data, width: '420px' })
      .afterClosed()
      .pipe(filter((confirmed) => confirmed === true))
      .subscribe(() =>
        this.change(
          this.service.startSprint(this.projectId(), Number(this.sprintId())),
          `${plan.sprint.name} was not started`,
        ),
      );
  }

  /**
   * Closes the active sprint after a confirmation that gives its outcome (US-18); the stories not Done go back to
   * the backlog. The outcome stays on the screen.
   */
  protected close(plan: SprintPlan): void {
    const data: ConfirmDialogData = {
      title: `Close ${plan.sprint.name}?`,
      message: `${outcomeLabel(expectedOutcome(plan))} A closed sprint never changes again.`,
      confirmLabel: 'Close sprint',
    };
    this.dialog
      .open<ConfirmDialog, ConfirmDialogData, boolean>(ConfirmDialog, { data, width: '440px' })
      .afterClosed()
      .pipe(filter((confirmed) => confirmed === true))
      .subscribe(() => {
        this.busy.set(true);
        this.actionError.set(null);
        this.service
          .closeSprint(this.projectId(), Number(this.sprintId()))
          .pipe(finalize(() => this.busy.set(false)))
          .subscribe({
            next: (closed) => {
              this.plan.set(closed.plan);
              this.outcome.set(closed.summary);
            },
            error: (err: unknown) => {
              this.actionError.set(`${plan.sprint.name} was not closed: ${errorMessage(err)}`);
              this.refresh();
            },
          });
      });
  }

  protected add(story: WorkItem): void {
    this.change(
      this.service.planItem(this.projectId(), Number(this.sprintId()), story.id),
      `"${story.title}" was not planned`,
    );
  }

  protected remove(story: WorkItem): void {
    this.change(
      this.service.unplanItem(this.projectId(), Number(this.sprintId()), story.id),
      `"${story.title}" was not taken out`,
    );
  }

  /** A story dropped on the other list is planned or taken out; a drop on its own list changes nothing. */
  protected drop(event: CdkDragDrop<string, string, WorkItem>): void {
    if (event.previousContainer === event.container) {
      return;
    }
    if (event.container.data === 'sprint') {
      this.add(event.item.data);
    } else {
      this.remove(event.item.data);
    }
  }

  /**
   * One change at a time; the page shows the server's answer, which holds the new load. After a refusal the
   * page reloads the sprint: someone may have changed it meanwhile (the product owner sent the story back to
   * New, the sprint was started), and the lists must show what is really there.
   */
  private change(request: Observable<SprintPlan>, failure: string): void {
    if (this.busy()) {
      return;
    }
    this.busy.set(true);
    this.actionError.set(null);
    request.pipe(finalize(() => this.busy.set(false))).subscribe({
      next: (plan) => this.plan.set(plan),
      error: (err: unknown) => {
        this.actionError.set(`${failure}: ${errorMessage(err)}`);
        this.refresh();
      },
    });
  }

  /** Reloads the sprint without the loading state; on failure the page keeps what it shows. */
  private refresh(): void {
    this.service.sprint(this.projectId(), Number(this.sprintId())).subscribe({
      next: (plan) => this.plan.set(plan),
      error: () => undefined,
    });
  }

  private projectId(): number {
    return Number(this.id());
  }
}
