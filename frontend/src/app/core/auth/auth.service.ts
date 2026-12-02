import { computed, inject, Injectable, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import { ApiService } from '../api/api.service';
import { LoginResponse, Session, UserSummary } from './auth.model';

export const SESSION_KEY = 'agileflow.session';

/** Holds the signed-in user and their token; the single place that reads or writes the session. */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly api = inject(ApiService);
  private readonly router = inject(Router);

  private readonly session = signal<Session | null>(readStoredSession());

  readonly user = computed<UserSummary | null>(() => this.session()?.user ?? null);
  readonly isAuthenticated = computed(() => this.session() !== null);
  readonly isAdmin = computed(() => this.user()?.roles.includes('ADMIN') ?? false);

  login(email: string, password: string): Observable<LoginResponse> {
    return this.api.post<LoginResponse>('/auth/login', { email, password }).pipe(
      tap((res) =>
        this.store({
          accessToken: res.accessToken,
          expiresAt: Date.now() + res.expiresIn * 1000,
          user: res.user,
        }),
      ),
    );
  }

  /** The token to send, or null when there is none or it has expired. */
  accessToken(): string | null {
    const current = this.session();
    if (!current) {
      return null;
    }
    if (current.expiresAt <= Date.now()) {
      this.clear();
      return null;
    }
    return current.accessToken;
  }

  logout(): void {
    this.clear();
    void this.router.navigate(['/login']);
  }

  /**
   * The API refused the call (no session, or the token expired or was revoked):
   * sign in again, then come back to `returnUrl`.
   */
  requireLogin(returnUrl: string, options: { expired: boolean }): void {
    this.clear();
    const queryParams = options.expired ? { returnUrl, expired: 1 } : { returnUrl };
    void this.router.navigate(['/login'], { queryParams });
  }

  private store(session: Session): void {
    sessionStorage.setItem(SESSION_KEY, JSON.stringify(session));
    this.session.set(session);
  }

  private clear(): void {
    sessionStorage.removeItem(SESSION_KEY);
    this.session.set(null);
  }
}

function readStoredSession(): Session | null {
  try {
    const raw = sessionStorage.getItem(SESSION_KEY);
    const session = raw ? (JSON.parse(raw) as Session) : null;
    return session && session.expiresAt > Date.now() ? session : null;
  } catch {
    return null;
  }
}
