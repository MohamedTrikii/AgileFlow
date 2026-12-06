import { ChangeDetectionStrategy, Component, inject, OnInit, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { RouterLink } from '@angular/router';
import { errorMessage } from '../../core/api/api-error';
import { EmptyState, ErrorState } from '../../shared/states';
import { PROJECT_STATUSES, ProjectStats } from '../projects/project.model';
import { ProjectService } from '../projects/project.service';

/** Landing page: real project figures from GET /api/projects/stats. */
@Component({
  selector: 'app-dashboard',
  imports: [MatButtonModule, MatIconModule, RouterLink, EmptyState, ErrorState],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Dashboard implements OnInit {
  private readonly projects = inject(ProjectService);

  protected readonly statuses = PROJECT_STATUSES;
  protected readonly stats = signal<ProjectStats | null>(null);
  protected readonly loading = signal(true);
  protected readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.loading.set(true);
    this.error.set(null);
    this.projects.stats().subscribe({
      next: (s) => {
        this.stats.set(s);
        this.loading.set(false);
      },
      error: (err: unknown) => {
        this.error.set(errorMessage(err));
        this.loading.set(false);
      },
    });
  }

  /** Share of the total, for the bar under each figure. */
  protected share(count: number, total: number): number {
    return total === 0 ? 0 : Math.round((count / total) * 100);
  }
}
