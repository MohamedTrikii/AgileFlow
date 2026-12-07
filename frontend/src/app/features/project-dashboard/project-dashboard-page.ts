import { DatePipe } from '@angular/common';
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
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { RouterLink } from '@angular/router';
import { errorMessage } from '../../core/api/api-error';
import { EmptyState, ErrorState } from '../../shared/states';
import {
  BURNDOWN_FRAME,
  burndownGeometry,
  percentDone,
  ProjectDashboard,
  STATE_ROWS,
} from './dashboard.model';
import { ProjectDashboardService } from './dashboard.service';

/**
 * The dashboard of a project (US-23): the current sprint's progress, its burndown against the ideal line, its
 * items per board column and its late items.
 */
@Component({
  selector: 'app-project-dashboard-page',
  imports: [
    DatePipe,
    RouterLink,
    MatButtonModule,
    MatIconModule,
    MatProgressSpinnerModule,
    EmptyState,
    ErrorState,
  ],
  templateUrl: './project-dashboard-page.html',
  styleUrl: './project-dashboard-page.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ProjectDashboardPage implements OnInit {
  private readonly service = inject(ProjectDashboardService);

  /** Route parameter `/projects/:id/dashboard`. */
  readonly id = input.required<string>();

  protected readonly dashboard = signal<ProjectDashboard | null>(null);
  protected readonly loading = signal(true);
  protected readonly error = signal<string | null>(null);
  /** The burndown day under the pointer or the keyboard focus, for the tooltip. */
  protected readonly hovered = signal<number | null>(null);
  /** The burndown shown as a table instead of a chart. */
  protected readonly asTable = signal(false);

  protected readonly frame = BURNDOWN_FRAME;
  protected readonly stateRows = STATE_ROWS;
  protected readonly geometry = computed(() => burndownGeometry(this.dashboard()?.burndown ?? []));
  protected readonly percent = computed(() => {
    const dashboard = this.dashboard();
    return dashboard ? percentDone(dashboard.progress) : 0;
  });
  protected readonly maxByState = computed(() =>
    Math.max(1, ...Object.values(this.dashboard()?.byState ?? {})),
  );
  protected readonly hoveredDay = computed(() => {
    const index = this.hovered();
    return index === null ? null : (this.geometry().days[index] ?? null);
  });

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.loading.set(true);
    this.error.set(null);
    this.service.dashboard(Number(this.id())).subscribe({
      next: (dashboard) => {
        this.dashboard.set(dashboard);
        this.loading.set(false);
      },
      error: (err: unknown) => {
        this.error.set(errorMessage(err));
        this.loading.set(false);
      },
    });
  }

  /** The day nearest to the pointer, in the SVG's own coordinates. */
  protected hover(event: MouseEvent, svg: Element): void {
    const days = this.geometry().days;
    if (days.length === 0) {
      return;
    }
    const box = svg.getBoundingClientRect();
    const x = box.width === 0 ? 0 : ((event.clientX - box.left) / box.width) * this.frame.width;
    let nearest = 0;
    days.forEach((day, index) => {
      if (Math.abs(day.x - x) < Math.abs(days[nearest].x - x)) {
        nearest = index;
      }
    });
    this.hovered.set(nearest);
  }

  /** Left and right arrows walk the days from the keyboard. */
  protected step(event: KeyboardEvent): void {
    const count = this.geometry().days.length;
    if (count === 0 || (event.key !== 'ArrowLeft' && event.key !== 'ArrowRight')) {
      return;
    }
    event.preventDefault();
    const current = this.hovered() ?? (event.key === 'ArrowRight' ? -1 : count);
    const next = current + (event.key === 'ArrowRight' ? 1 : -1);
    this.hovered.set(Math.min(count - 1, Math.max(0, next)));
  }

  protected barWidth(count: number): number {
    return (count / this.maxByState()) * 100;
  }
}
