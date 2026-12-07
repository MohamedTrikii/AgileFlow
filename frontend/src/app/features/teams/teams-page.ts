import { ChangeDetectionStrategy, Component, inject, OnInit, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { RouterLink } from '@angular/router';
import { applyFieldErrors, errorMessage } from '../../core/api/api-error';
import { AuthService } from '../../core/auth/auth.service';
import { EmptyState, ErrorState } from '../../shared/states';
import { TEAM_NAME_MAX, TeamSummary } from './teams.model';
import { TeamsService } from './teams.service';

/** Teams directory and ADMIN team creation screen (US-03). */
@Component({
  selector: 'app-teams-page',
  imports: [
    EmptyState,
    ErrorState,
    ReactiveFormsModule,
    RouterLink,
    MatButtonModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatProgressSpinnerModule,
  ],
  templateUrl: './teams-page.html',
  styleUrl: './teams-page.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class TeamsPage implements OnInit {
  private readonly teamsService = inject(TeamsService);
  private readonly auth = inject(AuthService);

  protected readonly isAdmin = this.auth.isAdmin;
  protected readonly teams = signal<TeamSummary[]>([]);
  protected readonly loading = signal(true);
  protected readonly loadError = signal<string | null>(null);
  protected readonly actionError = signal<string | null>(null);
  protected readonly submitting = signal(false);

  protected readonly teamNameMax = TEAM_NAME_MAX;

  protected readonly form = new FormGroup({
    name: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.maxLength(TEAM_NAME_MAX)],
    }),
  });

  ngOnInit(): void {
    this.loadTeams();
  }

  protected loadTeams(): void {
    this.loading.set(true);
    this.loadError.set(null);
    this.teamsService.list().subscribe({
      next: (list) => {
        this.teams.set(list);
        this.loading.set(false);
      },
      error: (err: unknown) => {
        this.loadError.set(errorMessage(err));
        this.loading.set(false);
      },
    });
  }

  protected createTeam(): void {
    if (this.form.invalid || this.submitting()) {
      this.form.markAllAsTouched();
      return;
    }
    const name = this.form.controls.name.getRawValue().trim();
    if (!name) {
      this.form.controls.name.setErrors({ required: true });
      this.form.controls.name.markAsTouched();
      return;
    }
    this.submitting.set(true);
    this.actionError.set(null);
    this.teamsService.create({ name }).subscribe({
      next: () => {
        this.form.reset({ name: '' });
        this.submitting.set(false);
        this.loadTeams();
      },
      error: (err: unknown) => {
        this.submitting.set(false);
        applyFieldErrors(this.form, err);
        this.actionError.set(errorMessage(err));
      },
    });
  }
}
