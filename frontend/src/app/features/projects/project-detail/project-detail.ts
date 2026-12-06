import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, inject, input, OnInit, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSnackBar } from '@angular/material/snack-bar';
import { Router, RouterLink } from '@angular/router';
import { filter, switchMap } from 'rxjs';
import { errorMessage } from '../../../core/api/api-error';
import { ConfirmDialog, ConfirmDialogData } from '../../../shared/confirm-dialog';
import { ErrorState } from '../../../shared/states';
import { Project } from '../project.model';
import { ProjectService } from '../project.service';
import { StatusChip } from '../status-chip';

/** One project: description, dates, team, and the edit / delete actions (US-05). */
@Component({
  selector: 'app-project-detail',
  imports: [
    DatePipe,
    RouterLink,
    MatButtonModule,
    MatIconModule,
    MatProgressSpinnerModule,
    StatusChip,
    ErrorState,
  ],
  templateUrl: './project-detail.html',
  styleUrl: './project-detail.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ProjectDetail implements OnInit {
  private readonly service = inject(ProjectService);
  private readonly dialog = inject(MatDialog);
  private readonly snackBar = inject(MatSnackBar);
  private readonly router = inject(Router);

  readonly id = input.required<string>();

  protected readonly project = signal<Project | null>(null);
  protected readonly loading = signal(true);
  protected readonly error = signal<string | null>(null);
  protected readonly deleting = signal(false);

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.loading.set(true);
    this.error.set(null);
    this.service.get(Number(this.id())).subscribe({
      next: (p) => {
        this.project.set(p);
        this.loading.set(false);
      },
      error: (err: unknown) => {
        this.error.set(errorMessage(err));
        this.loading.set(false);
      },
    });
  }

  protected confirmDelete(p: Project): void {
    const data: ConfirmDialogData = {
      title: `Delete ${p.key}?`,
      message: `"${p.name}" and its planning will be deleted. This cannot be undone.`,
      confirmLabel: 'Delete',
      danger: true,
    };
    this.dialog
      .open(ConfirmDialog, { data, width: '420px' })
      .afterClosed()
      .pipe(
        filter((confirmed) => confirmed === true),
        switchMap(() => {
          this.deleting.set(true);
          return this.service.delete(p.id);
        }),
      )
      .subscribe({
        next: () => {
          this.snackBar.open(`Project ${p.key} deleted`, 'OK', { duration: 3000 });
          void this.router.navigate(['/projects']);
        },
        error: (err: unknown) => {
          this.deleting.set(false);
          this.snackBar.open(errorMessage(err), 'Close', { duration: 5000 });
        },
      });
  }
}
