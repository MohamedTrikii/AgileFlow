import { computed, inject, Injectable, signal } from '@angular/core';
import { catchError, map, Observable, of, tap } from 'rxjs';
import { ApiService } from '../api/api.service';
import { Access, ProjectRole } from './access';
import { AuthService } from './auth.service';

interface MyProjectRoles {
  readonly projectRoles: ProjectRole[];
}

/**
 * The signed-in user's access: admin from the session, project roles loaded once per user from
 * `GET /api/me/project-roles`. A change of user (logout, another sign-in) loads them again.
 */
@Injectable({ providedIn: 'root' })
export class AccessService {
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthService);

  /** Project roles with the user they were loaded for, so they never leak to the next user. */
  private readonly loaded = signal<{ userId: number; roles: readonly ProjectRole[] } | null>(null);

  readonly access = computed<Access>(() => {
    const userId = this.auth.user()?.id;
    const loaded = this.loaded();
    return {
      admin: this.auth.isAdmin(),
      projectRoles: loaded && loaded.userId === userId ? loaded.roles : [],
    };
  });

  /** The access, loading the project roles first if they are not known for the current user. */
  load(): Observable<Access> {
    const userId = this.auth.user()?.id;
    if (userId === undefined) {
      return of(this.access());
    }
    if (this.loaded()?.userId === userId) {
      return of(this.access());
    }
    return this.api.get<MyProjectRoles>('/me/project-roles').pipe(
      tap((res) => this.loaded.set({ userId, roles: res.projectRoles })),
      map(() => this.access()),
      // Not cached: the next navigation tries again. Meanwhile only what needs no project role shows.
      catchError(() => of(this.access())),
    );
  }
}
