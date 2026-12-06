import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from '../../core/api/api.service';
import { CreateReleasePayload, Planning, Release } from './planning.model';

/** API operations for a project's planning (US-14). */
@Injectable({ providedIn: 'root' })
export class PlanningService {
  private readonly api = inject(ApiService);

  planning(projectId: number): Observable<Planning> {
    return this.api.get<Planning>(`/projects/${projectId}/planning`);
  }

  createRelease(projectId: number, payload: CreateReleasePayload): Observable<Release> {
    return this.api.post<Release>(`/projects/${projectId}/releases`, payload);
  }
}
