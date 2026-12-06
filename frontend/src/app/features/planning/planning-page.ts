import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, inject, input, OnInit, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { RouterLink } from '@angular/router';
import { filter } from 'rxjs';
import { errorMessage } from '../../core/api/api-error';
import { EmptyState, ErrorState } from '../../shared/states';
import { addRelease, Planning, Release, weeksLabel } from './planning.model';
import { PlanningService } from './planning.service';
import { ReleaseDialog, ReleaseDialogData } from './release-dialog';

/** The planning of a project: its releases by start date; the team lead adds them (US-14). */
@Component({
  selector: 'app-planning-page',
  imports: [
    DatePipe,
    RouterLink,
    MatButtonModule,
    MatIconModule,
    MatProgressSpinnerModule,
    EmptyState,
    ErrorState,
  ],
  templateUrl: './planning-page.html',
  styleUrl: './planning-page.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PlanningPage implements OnInit {
  private readonly service = inject(PlanningService);
  private readonly dialog = inject(MatDialog);

  /** Route parameter `/projects/:id/planning`. */
  readonly id = input.required<string>();

  protected readonly planning = signal<Planning | null>(null);
  protected readonly loading = signal(true);
  protected readonly error = signal<string | null>(null);
  protected readonly weeksLabel = weeksLabel;

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.loading.set(true);
    this.error.set(null);
    this.service.planning(Number(this.id())).subscribe({
      next: (planning) => {
        this.planning.set(planning);
        this.loading.set(false);
      },
      error: (err: unknown) => {
        this.error.set(errorMessage(err));
        this.loading.set(false);
      },
    });
  }

  protected createRelease(): void {
    this.dialog
      .open<ReleaseDialog, ReleaseDialogData, Release>(ReleaseDialog, {
        data: { projectId: Number(this.id()) },
        width: '460px',
      })
      .afterClosed()
      .pipe(filter((saved): saved is Release => !!saved))
      .subscribe((saved) =>
        this.planning.update((current) =>
          current ? { ...current, releases: addRelease(current.releases, saved) } : current,
        ),
      );
  }
}
