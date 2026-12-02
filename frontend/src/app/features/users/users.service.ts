import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from '../../core/api/api.service';
import { CreateUserPayload, UpdateUserPayload, UserItem } from './users.model';

/** API operations for administrator user management (US-02). */
@Injectable({ providedIn: 'root' })
export class UsersService {
  private readonly api = inject(ApiService);

  list(): Observable<UserItem[]> {
    return this.api.get<UserItem[]>('/users');
  }

  create(payload: CreateUserPayload): Observable<UserItem> {
    return this.api.post<UserItem>('/users', payload);
  }

  update(id: number, payload: UpdateUserPayload): Observable<UserItem> {
    return this.api.put<UserItem>(`/users/${id}`, payload);
  }

  deactivate(id: number): Observable<UserItem> {
    return this.api.patch<UserItem>(`/users/${id}/deactivate`);
  }

  activate(id: number): Observable<UserItem> {
    return this.api.patch<UserItem>(`/users/${id}/activate`);
  }
}
