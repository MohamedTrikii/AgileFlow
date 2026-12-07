import {
  ChangeDetectionStrategy,
  Component,
  computed,
  inject,
  input,
  OnInit,
  signal,
} from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSelectModule } from '@angular/material/select';
import { RouterLink } from '@angular/router';
import { applyFieldErrors, errorMessage } from '../../core/api/api-error';
import { teamManagers } from '../../core/auth/access';
import { AccessService } from '../../core/auth/access.service';
import { AuthService } from '../../core/auth/auth.service';
import {
  MemberCandidate,
  PROJECT_ROLES,
  ProjectRole,
  projectRoleLabel,
  TeamDetail,
  TeamMemberItem,
} from './teams.model';
import { EmptyState, ErrorState } from '../../shared/states';
import { TeamsService } from './teams.service';

/** Team members and project roles management screen (US-04). */
@Component({
  selector: 'app-team-members-page',
  imports: [
    EmptyState,
    ErrorState,
    ReactiveFormsModule,
    RouterLink,
    MatButtonModule,
    MatFormFieldModule,
    MatIconModule,
    MatProgressSpinnerModule,
    MatSelectModule,
  ],
  templateUrl: './team-members-page.html',
  styleUrl: './team-members-page.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class TeamMembersPage implements OnInit {
  private readonly teamsService = inject(TeamsService);
  private readonly auth = inject(AuthService);
  private readonly access = inject(AccessService);

  /** Route parameter `/teams/:teamId` via router input binding. */
  readonly teamId = input.required<string>();

  protected readonly projectRoles = PROJECT_ROLES;
  protected readonly roleLabel = projectRoleLabel;

  protected readonly team = signal<TeamDetail | null>(null);
  protected readonly availableUsers = signal<MemberCandidate[]>([]);
  protected readonly loading = signal(true);
  protected readonly loadError = signal<string | null>(null);
  protected readonly actionError = signal<string | null>(null);
  protected readonly submitting = signal(false);
  protected readonly busyUserId = signal<number | null>(null);

  /** The teams list is only for team managers (US-06); others came from a project. */
  protected readonly canListTeams = computed(() => teamManagers(this.access.access()));

  protected readonly canManageMembers = computed(() => {
    const current = this.team();
    const currentUser = this.auth.user();
    if (!current || !currentUser) {
      return false;
    }
    return (
      this.auth.isAdmin() ||
      current.members.some(
        (m) => m.userId === currentUser.id && m.projectRole === 'PROJECT_MANAGER',
      )
    );
  });

  protected readonly leadershipSlots = computed(() => {
    const members = this.team()?.members ?? [];
    return (['PROJECT_MANAGER', 'PRODUCT_OWNER', 'TEAM_LEAD'] as const).map((role) => ({
      role,
      label: projectRoleLabel(role),
      holder: members.find((m) => m.projectRole === role) ?? null,
    }));
  });

  protected readonly addForm = new FormGroup({
    userId: new FormControl<number | null>(null, { validators: [Validators.required] }),
    projectRole: new FormControl<ProjectRole>('DEVELOPER', {
      nonNullable: true,
      validators: [Validators.required],
    }),
  });

  ngOnInit(): void {
    this.loadTeam();
  }

  protected loadTeam(): void {
    const id = Number(this.teamId());
    if (!Number.isInteger(id) || id <= 0) {
      this.loadError.set('Invalid team identifier');
      this.loading.set(false);
      return;
    }

    this.loading.set(true);
    this.loadError.set(null);
    this.teamsService.get(id).subscribe({
      next: (detail) => {
        this.team.set(detail);
        this.loading.set(false);
        this.refreshAvailableUsers(id);
      },
      error: (err: unknown) => {
        this.loadError.set(errorMessage(err));
        this.loading.set(false);
      },
    });
  }

  protected addMember(): void {
    const current = this.team();
    if (!current || this.addForm.invalid || this.submitting()) {
      this.addForm.markAllAsTouched();
      return;
    }

    const { userId, projectRole } = this.addForm.getRawValue();
    if (userId === null) {
      return;
    }

    this.submitting.set(true);
    this.actionError.set(null);
    this.teamsService.addMember(current.id, { userId, projectRole }).subscribe({
      next: () => {
        this.addForm.reset({ userId: null, projectRole: 'DEVELOPER' });
        this.submitting.set(false);
        this.loadTeam();
      },
      error: (err: unknown) => {
        this.submitting.set(false);
        applyFieldErrors(this.addForm, err);
        this.actionError.set(errorMessage(err));
      },
    });
  }

  protected changeRole(member: TeamMemberItem, newRole: ProjectRole): void {
    const current = this.team();
    if (!current || member.projectRole === newRole || this.busyUserId() !== null) {
      return;
    }
    this.busyUserId.set(member.userId);
    this.actionError.set(null);
    this.teamsService.changeMemberRole(current.id, member.userId, newRole).subscribe({
      next: () => {
        this.busyUserId.set(null);
        this.loadTeam();
      },
      error: (err: unknown) => {
        this.busyUserId.set(null);
        this.actionError.set(errorMessage(err));
        this.loadTeam();
      },
    });
  }

  protected removeMember(member: TeamMemberItem): void {
    const current = this.team();
    if (!current || this.busyUserId() !== null) {
      return;
    }
    this.busyUserId.set(member.userId);
    this.actionError.set(null);
    this.teamsService.removeMember(current.id, member.userId).subscribe({
      next: () => {
        this.busyUserId.set(null);
        this.loadTeam();
      },
      error: (err: unknown) => {
        this.busyUserId.set(null);
        this.actionError.set(errorMessage(err));
      },
    });
  }

  private refreshAvailableUsers(teamId: number): void {
    if (!this.canManageMembers()) {
      this.availableUsers.set([]);
      return;
    }
    this.teamsService.listAvailableUsers(teamId).subscribe({
      next: (candidates) => this.availableUsers.set(candidates),
      error: () => this.availableUsers.set([]),
    });
  }
}
