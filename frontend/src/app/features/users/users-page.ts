import { ChangeDetectionStrategy, Component, inject, OnInit, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSelectModule } from '@angular/material/select';
import { applyFieldErrors, errorMessage } from '../../core/api/api-error';
import { EMAIL_MAX, FULL_NAME_MAX, PASSWORD_MAX, PASSWORD_MIN } from '../../core/auth/auth.model';
import { AuthService } from '../../core/auth/auth.service';
import { EmptyState, ErrorState } from '../../shared/states';
import { SYSTEM_ROLES, SystemRole, UserItem } from './users.model';
import { UsersService } from './users.service';

/** A new password: optional when editing, so 'required' is added only on creation. */
const PASSWORD_LENGTH = [Validators.minLength(PASSWORD_MIN), Validators.maxLength(PASSWORD_MAX)];

/** Administrator screen to create, edit, and activate/deactivate users (US-02). */
@Component({
  selector: 'app-users-page',
  imports: [
    EmptyState,
    ErrorState,
    ReactiveFormsModule,
    MatButtonModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatProgressSpinnerModule,
    MatSelectModule,
  ],
  templateUrl: './users-page.html',
  styleUrl: './users-page.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class UsersPage implements OnInit {
  private readonly usersService = inject(UsersService);
  private readonly auth = inject(AuthService);

  protected readonly roles = SYSTEM_ROLES;
  protected readonly currentUserId = () => this.auth.user()?.id ?? null;

  protected readonly users = signal<UserItem[]>([]);
  protected readonly loading = signal(true);
  protected readonly loadError = signal<string | null>(null);
  protected readonly actionError = signal<string | null>(null);
  protected readonly submitting = signal(false);
  protected readonly busyUserId = signal<number | null>(null);
  protected readonly formOpen = signal(false);
  protected readonly editingUserId = signal<number | null>(null);

  protected readonly limits = { fullNameMax: FULL_NAME_MAX, passwordMin: PASSWORD_MIN };

  protected readonly form = new FormGroup({
    fullName: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.maxLength(FULL_NAME_MAX)],
    }),
    email: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.email, Validators.maxLength(EMAIL_MAX)],
    }),
    role: new FormControl<SystemRole>('OPERATOR', {
      nonNullable: true,
      validators: [Validators.required],
    }),
    password: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, ...PASSWORD_LENGTH],
    }),
  });

  ngOnInit(): void {
    this.loadUsers();
  }

  protected loadUsers(): void {
    this.loading.set(true);
    this.loadError.set(null);
    this.usersService.list().subscribe({
      next: (list) => {
        this.users.set(list);
        this.loading.set(false);
      },
      error: (err: unknown) => {
        this.loadError.set(errorMessage(err));
        this.loading.set(false);
      },
    });
  }

  protected openCreateForm(): void {
    this.editingUserId.set(null);
    this.actionError.set(null);
    this.form.reset({ fullName: '', email: '', role: 'OPERATOR', password: '' });
    this.form.controls.password.setValidators([Validators.required, ...PASSWORD_LENGTH]);
    this.form.controls.password.updateValueAndValidity();
    this.formOpen.set(true);
  }

  protected openEditForm(user: UserItem): void {
    this.editingUserId.set(user.id);
    this.actionError.set(null);
    this.form.reset({
      fullName: user.fullName,
      email: user.email,
      role: user.role,
      password: '',
    });
    this.form.controls.password.setValidators(PASSWORD_LENGTH);
    this.form.controls.password.updateValueAndValidity();
    this.formOpen.set(true);
  }

  protected closeForm(): void {
    this.formOpen.set(false);
    this.editingUserId.set(null);
    this.actionError.set(null);
  }

  protected submitForm(): void {
    if (this.form.invalid || this.submitting()) {
      this.form.markAllAsTouched();
      return;
    }

    const { fullName, email, role, password } = this.form.getRawValue();
    const editingId = this.editingUserId();
    this.submitting.set(true);
    this.actionError.set(null);

    const request$ =
      editingId === null
        ? this.usersService.create({
            fullName: fullName.trim(),
            email: email.trim(),
            role,
            password,
          })
        : this.usersService.update(editingId, {
            fullName: fullName.trim(),
            email: email.trim(),
            role,
            password: password.trim() ? password : null,
          });

    request$.subscribe({
      next: (saved) => {
        this.users.update((list) =>
          editingId === null
            ? [...list, saved]
            : list.map((item) => (item.id === saved.id ? saved : item)),
        );
        this.submitting.set(false);
        this.closeForm();
      },
      error: (err: unknown) => {
        this.submitting.set(false);
        applyFieldErrors(this.form, err);
        this.actionError.set(errorMessage(err));
      },
    });
  }

  protected toggleActive(user: UserItem): void {
    if (this.busyUserId() !== null) {
      return;
    }
    this.busyUserId.set(user.id);
    this.actionError.set(null);
    const request$ = user.active
      ? this.usersService.deactivate(user.id)
      : this.usersService.activate(user.id);

    request$.subscribe({
      next: (updated) => {
        this.users.update((list) => list.map((u) => (u.id === updated.id ? updated : u)));
        this.busyUserId.set(null);
      },
      error: (err: unknown) => {
        this.actionError.set(errorMessage(err));
        this.busyUserId.set(null);
      },
    });
  }
}
