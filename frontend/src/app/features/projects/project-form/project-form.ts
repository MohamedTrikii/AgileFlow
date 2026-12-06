import {
  ChangeDetectionStrategy,
  Component,
  computed,
  inject,
  input,
  OnInit,
  signal,
} from '@angular/core';
import {
  AbstractControl,
  FormControl,
  FormGroup,
  ReactiveFormsModule,
  ValidationErrors,
  Validators,
} from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { provideNativeDateAdapter } from '@angular/material/core';
import { MatDatepickerModule } from '@angular/material/datepicker';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSelectModule } from '@angular/material/select';
import { MatSnackBar } from '@angular/material/snack-bar';
import { Router, RouterLink } from '@angular/router';
import { applyFieldErrors, errorMessage, toApiError } from '../../../core/api/api-error';
import { AuthService } from '../../../core/auth/auth.service';
import { ErrorState } from '../../../shared/states';
import { TeamSummary } from '../../teams/teams.model';
import { TeamsService } from '../../teams/teams.service';
import {
  Project,
  PROJECT_DESCRIPTION_MAX,
  PROJECT_KEY_PATTERN,
  PROJECT_NAME_MAX,
  PROJECT_NAME_MIN,
  PROJECT_STATUSES,
  ProjectRequest,
  ProjectStatus,
} from '../project.model';
import { ProjectService } from '../project.service';
import { fromIsoDate, toIsoDate } from './dates';

/** End date must not be before start date (same rule as the backend). */
function dateRange(group: AbstractControl): ValidationErrors | null {
  const start = group.get('startDate')?.value as Date | null;
  const end = group.get('endDate')?.value as Date | null;
  return start && end && end < start ? { dateRange: true } : null;
}

interface TeamOption {
  readonly id: number;
  readonly name: string;
}

type ProjectForm = FormGroup<{
  name: FormControl<string>;
  key: FormControl<string>;
  description: FormControl<string>;
  status: FormControl<ProjectStatus>;
  startDate: FormControl<Date | null>;
  endDate: FormControl<Date | null>;
  teamId: FormControl<number | null>;
}>;

/** Create (`/projects/new`) and edit (`/projects/:id/edit`) a project. */
@Component({
  selector: 'app-project-form',
  imports: [
    ReactiveFormsModule,
    RouterLink,
    MatButtonModule,
    MatDatepickerModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatProgressSpinnerModule,
    MatSelectModule,
    ErrorState,
  ],
  providers: [provideNativeDateAdapter()],
  templateUrl: './project-form.html',
  styleUrl: './project-form.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ProjectFormPage implements OnInit {
  private readonly service = inject(ProjectService);
  private readonly teamsService = inject(TeamsService);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly snackBar = inject(MatSnackBar);

  /** Route parameter; absent when creating. */
  readonly id = input<string>();

  protected readonly statuses = PROJECT_STATUSES;
  protected readonly limits = {
    nameMin: PROJECT_NAME_MIN,
    nameMax: PROJECT_NAME_MAX,
    descriptionMax: PROJECT_DESCRIPTION_MAX,
  };
  protected readonly loading = signal(false);
  protected readonly loadError = signal<string | null>(null);
  protected readonly saving = signal(false);
  protected readonly formError = signal<string | null>(null);
  protected readonly project = signal<Project | null>(null);
  private readonly teams = signal<TeamSummary[]>([]);

  protected readonly editing = computed(() => !!this.id());

  /**
   * Editing: the project's own team (it cannot change). Creating: every team for an admin,
   * else the teams the user manages.
   */
  protected readonly teamOptions = computed<readonly TeamOption[]>(() => {
    const current = this.project();
    if (current) {
      return [{ id: current.teamId, name: current.teamName }];
    }
    if (this.auth.isAdmin()) {
      return this.teams();
    }
    const userId = this.auth.user()?.id;
    return this.teams().filter((team) => team.projectManagerId === userId);
  });

  protected readonly teamHint = computed(() => {
    if (this.editing()) {
      return 'The team of a project cannot change.';
    }
    return this.teamOptions().length === 0 && !this.loading()
      ? "Only a team's project manager or an administrator can create a project."
      : null;
  });

  protected readonly form: ProjectForm = new FormGroup(
    {
      name: new FormControl('', {
        nonNullable: true,
        validators: [
          Validators.required,
          Validators.minLength(PROJECT_NAME_MIN),
          Validators.maxLength(PROJECT_NAME_MAX),
        ],
      }),
      key: new FormControl('', {
        nonNullable: true,
        validators: [Validators.required, Validators.pattern(PROJECT_KEY_PATTERN)],
      }),
      description: new FormControl('', {
        nonNullable: true,
        validators: [Validators.maxLength(PROJECT_DESCRIPTION_MAX)],
      }),
      status: new FormControl<ProjectStatus>('PLANNED', { nonNullable: true }),
      startDate: new FormControl<Date | null>(null),
      endDate: new FormControl<Date | null>(null),
      teamId: new FormControl<number | null>(null, { validators: [Validators.required] }),
    },
    { validators: dateRange },
  );

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    if (this.editing()) {
      this.loadProject(Number(this.id()));
    } else {
      this.loadTeams();
    }
  }

  /** Keys are stored in upper case: show them that way while typing. */
  protected upperCaseKey(): void {
    const key = this.form.controls.key;
    const upper = key.value.toUpperCase();
    if (upper !== key.value) {
      key.setValue(upper, { emitEvent: false });
    }
  }

  protected submit(): void {
    this.formError.set(null);
    if (this.form.invalid || this.saving()) {
      this.form.markAllAsTouched();
      return;
    }
    const request = this.toRequest();
    const id = this.project()?.id;
    const save$ = id ? this.service.update(id, request) : this.service.create(request);

    this.saving.set(true);
    save$.subscribe({
      next: (saved) => {
        this.saving.set(false);
        this.snackBar.open(id ? 'Project updated' : `Project ${saved.key} created`, 'OK', {
          duration: 3000,
        });
        void this.router.navigate(['/projects', saved.id]);
      },
      error: (err: unknown) => {
        this.saving.set(false);
        this.showServerErrors(err);
      },
    });
  }

  private loadProject(id: number): void {
    this.loading.set(true);
    this.loadError.set(null);
    this.service.get(id).subscribe({
      next: (p) => {
        this.project.set(p);
        this.form.setValue({
          name: p.name,
          key: p.key,
          description: p.description ?? '',
          status: p.status,
          startDate: fromIsoDate(p.startDate),
          endDate: fromIsoDate(p.endDate),
          teamId: p.teamId,
        });
        this.form.controls.teamId.disable();
        this.loading.set(false);
      },
      error: (err: unknown) => {
        this.loadError.set(errorMessage(err));
        this.loading.set(false);
      },
    });
  }

  private loadTeams(): void {
    this.loading.set(true);
    this.loadError.set(null);
    this.teamsService.list().subscribe({
      next: (teams) => {
        this.teams.set(teams);
        const options = this.teamOptions();
        if (options.length === 1) {
          this.form.controls.teamId.setValue(options[0].id);
        }
        this.loading.set(false);
      },
      error: (err: unknown) => {
        this.loadError.set(errorMessage(err));
        this.loading.set(false);
      },
    });
  }

  private toRequest(): ProjectRequest {
    const v = this.form.getRawValue();
    return {
      name: v.name.trim(),
      key: v.key.trim().toUpperCase(),
      description: v.description.trim() || null,
      status: v.status,
      startDate: toIsoDate(v.startDate),
      endDate: toIsoDate(v.endDate),
      teamId: v.teamId as number,
    };
  }

  /** Field errors go on their control; anything else goes in the banner. */
  private showServerErrors(err: unknown): void {
    applyFieldErrors(this.form, err);
    const hasFieldErrors = (toApiError(err)?.fieldErrors.length ?? 0) > 0;
    if (!hasFieldErrors) {
      this.formError.set(errorMessage(err));
    }
  }
}
