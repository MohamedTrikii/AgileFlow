import { DatePipe } from '@angular/common';
import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  inject,
  OnInit,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatChipsModule } from '@angular/material/chips';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { RouterLink } from '@angular/router';
import {
  BehaviorSubject,
  catchError,
  combineLatest,
  debounceTime,
  distinctUntilChanged,
  map,
  of,
  startWith,
  switchMap,
  tap,
} from 'rxjs';
import { errorMessage } from '../../../core/api/api-error';
import { EmptyState, ErrorState } from '../../../shared/states';
import { Project, PROJECT_STATUSES, ProjectStatus } from '../project.model';
import { ProjectService } from '../project.service';
import { StatusChip } from '../status-chip';

const ALL_STATUSES = 'ALL';

/** Projects of the user's teams, with a text search and a status filter (US-05). */
@Component({
  selector: 'app-project-list',
  imports: [
    DatePipe,
    ReactiveFormsModule,
    RouterLink,
    MatButtonModule,
    MatChipsModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatProgressBarModule,
    StatusChip,
    EmptyState,
    ErrorState,
  ],
  templateUrl: './project-list.html',
  styleUrl: './project-list.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ProjectList implements OnInit {
  private readonly service = inject(ProjectService);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly statuses = PROJECT_STATUSES;
  protected readonly search = new FormControl('', { nonNullable: true });
  protected readonly status = signal<ProjectStatus | null>(null);
  protected readonly searchText = signal('');

  protected readonly projects = signal<Project[]>([]);
  protected readonly loading = signal(true);
  protected readonly error = signal<string | null>(null);

  private readonly status$ = new BehaviorSubject<ProjectStatus | null>(null);
  private readonly reload$ = new BehaviorSubject<void>(undefined);

  ngOnInit(): void {
    const search$ = this.search.valueChanges.pipe(
      startWith(this.search.value),
      debounceTime(300),
      map((s) => s.trim()),
      distinctUntilChanged(),
      tap((s) => this.searchText.set(s)),
    );
    combineLatest([search$, this.status$, this.reload$])
      .pipe(
        tap(() => {
          this.loading.set(true);
          this.error.set(null);
        }),
        switchMap(([search, status]) =>
          this.service.list({ search, status }).pipe(
            catchError((err: unknown) => {
              this.error.set(errorMessage(err));
              return of(null);
            }),
          ),
        ),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe((projects) => {
        if (projects) {
          this.projects.set(projects);
        }
        this.loading.set(false);
      });
  }

  protected readonly allStatuses = ALL_STATUSES;

  /** A chip listbox emits `undefined` when the selected chip is clicked again: back to "All". */
  protected onStatusChange(value: ProjectStatus | typeof ALL_STATUSES | undefined): void {
    this.setStatus(value === undefined || value === ALL_STATUSES ? null : value);
  }

  protected setStatus(status: ProjectStatus | null): void {
    this.status.set(status);
    this.status$.next(status);
  }

  protected retry(): void {
    this.reload$.next();
  }

  protected clearFilters(): void {
    this.search.setValue('');
    this.setStatus(null);
  }

  protected isFiltered(): boolean {
    return !!this.searchText() || this.status() !== null;
  }
}
